package ru.dolg.session;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.ConflictException;
import ru.dolg.common.NotFoundException;
import ru.dolg.motivation.MotivationDto;
import ru.dolg.motivation.MotivationService;
import ru.dolg.motivation.PhrasesService;
import ru.dolg.reward.RewardDto;
import ru.dolg.reward.RewardService;
import ru.dolg.step.Step;
import ru.dolg.step.StepRepository;
import ru.dolg.step.StepService;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;

import java.time.LocalDateTime;

/**
 * Один блок в конкретный момент: начать, поставить на паузу, продолжить,
 * закрыть. Фактические минуты считает сервер по своим часам — таймер в
 * браузере только показывает, что уже натикало.
 */
@Service
@Transactional(readOnly = true)
public class SessionService {

    private final SessionRepository sessions;
    private final WorkRepository works;
    private final StepRepository steps;
    private final StepService stepService;
    private final MotivationService motivation;
    private final RewardService rewards;
    private final PhrasesService phrases;

    public SessionService(SessionRepository sessions,
                          WorkRepository works,
                          StepRepository steps,
                          StepService stepService,
                          MotivationService motivation,
                          RewardService rewards,
                          PhrasesService phrases) {
        this.sessions = sessions;
        this.works = works;
        this.steps = steps;
        this.stepService = stepService;
        this.motivation = motivation;
        this.rewards = rewards;
        this.phrases = phrases;
    }

    @Transactional
    public SessionDto start(Long workId, SessionStartRequest request) {
        Work work = works.findById(workId)
                .orElseThrow(() -> new NotFoundException("работа " + workId + " не найдена"));

        sessions.findFirstByCompletedFalseOrderByStartedAtDesc().ifPresent(running -> {
            throw new ConflictException("блок уже идёт: сначала закройте текущий, потом начинайте новый");
        });

        Long stepId = request == null ? null : request.stepId();
        if (stepId != null) {
            Step step = steps.findById(stepId)
                    .orElseThrow(() -> new NotFoundException("шаг " + stepId + " не найден"));
            if (!step.getWork().getId().equals(workId)) {
                throw new ConflictException("шаг относится к другой работе");
            }
        }

        int planned = request != null && request.plannedMinutes() != null ? request.plannedMinutes() : 25;
        Session session = new Session(work, stepId, LocalDateTime.now(), planned);
        sessions.save(session);
        return SessionDto.from(session, LocalDateTime.now());
    }

    /** Незакрытый блок этой работы; null — блока нет. */
    public SessionDto active(Long workId) {
        return sessions.findFirstByWork_IdAndCompletedFalseOrderByStartedAtDesc(workId)
                .map(session -> SessionDto.from(session, LocalDateTime.now()))
                .orElse(null);
    }

    @Transactional
    public SessionDto pause(Long sessionId) {
        Session session = running(sessionId);
        session.pause(LocalDateTime.now());
        sessions.save(session);
        return SessionDto.from(session, LocalDateTime.now());
    }

    @Transactional
    public SessionDto resume(Long sessionId) {
        Session session = running(sessionId);
        if (session.isRunning()) {
            throw new ConflictException("блок и так идёт");
        }
        session.resume(LocalDateTime.now());
        sessions.save(session);
        return SessionDto.from(session, LocalDateTime.now());
    }

    /**
     * Закрыть блок. Шаг, по которому шёл таймер, тоже закрывается: шаг по
     * замыслу не длиннее блока, отдельная галочка — лишний клик.
     */
    @Transactional
    public SessionResult complete(Long sessionId) {
        Session session = running(sessionId);
        LocalDateTime now = LocalDateTime.now();
        session.pause(now);
        long seconds = session.elapsedSeconds(now);
        int actual = (int) Math.min(240, Math.max(1, Math.round(seconds / 60.0)));
        session.complete(actual);
        sessions.save(session);

        if (session.getStepId() != null) {
            try {
                stepService.setDone(session.getStepId(), true);
            } catch (NotFoundException ignored) {
                // шаг могли удалить, пока шёл блок — сессию это не отменяет
            }
        }

        MotivationDto snapshot = motivation.snapshot();
        RewardDto reward = rewards.unlock(snapshot.completedTotal(), snapshot.streakDays());
        String praise = phrases.afterBlock(session.getId());
        return new SessionResult(
                SessionDto.from(session, now),
                praise.isBlank() ? "Блок закрыт." : praise,
                snapshot.streakDays(),
                reward);
    }

    /** Отменить блок: он не попадёт в статистику вообще. */
    @Transactional
    public void cancel(Long sessionId) {
        Session session = running(sessionId);
        sessions.delete(session);
    }

    private Session running(Long sessionId) {
        Session session = sessions.findById(sessionId)
                .orElseThrow(() -> new NotFoundException("блок " + sessionId + " не найден"));
        if (session.isCompleted()) {
            throw new ConflictException("блок уже завершён");
        }
        return session;
    }
}