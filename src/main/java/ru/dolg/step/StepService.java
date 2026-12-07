package ru.dolg.step;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.ConflictException;
import ru.dolg.common.NotFoundException;
import ru.dolg.session.SessionRepository;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;
import ru.dolg.work.WorkStatusPolicy;

import java.util.ArrayList;
import java.util.List;

/**
 * Шаги работы: список, полная замена, отметка «сделано».
 * После любого изменения пересчитывается статус работы — см. ADR D7.
 */
@Service
@Transactional(readOnly = true)
public class StepService {

    private final StepRepository steps;
    private final WorkRepository works;
    private final SessionRepository sessions;

    public StepService(StepRepository steps, WorkRepository works, SessionRepository sessions) {
        this.steps = steps;
        this.works = works;
        this.sessions = sessions;
    }

    public List<StepDto> list(Long workId) {
        requireWork(workId);
        return steps.findByWork_IdOrderByOrderIndexAsc(workId).stream().map(StepDto::from).toList();
    }

    /**
     * Замена списка целиком: правка шагов — это «переписать план», а не
     * серия точечных патчей. Пока идёт блок, список менять нельзя: таймер
     * и шаги разъедутся.
     */
    @Transactional
    public List<StepDto> replace(Long workId, StepsRequest request) {
        Work work = requireWork(workId);
        if (sessions.existsByWork_IdAndCompletedFalse(workId)) {
            throw new ConflictException("идёт блок: сначала завершите сессию, потом меняйте шаги");
        }

        steps.deleteByWork_Id(workId);
        steps.flush();

        List<Step> saved = new ArrayList<>();
        int order = 0;
        for (StepRequest item : request.stepsOrEmpty()) {
            saved.add(steps.save(new Step(work, order++, item.text().trim(), item.minutes())));
        }
        recalculate(work);
        return saved.stream().map(StepDto::from).toList();
    }

    @Transactional
    public StepDto setDone(Long stepId, boolean done) {
        Step step = steps.findById(stepId)
                .orElseThrow(() -> new NotFoundException("шаг " + stepId + " не найден"));
        if (done) {
            step.markDone();
        } else {
            step.setDone(false);
            step.setDoneAt(null);
        }
        steps.save(step);
        recalculate(step.getWork());
        return StepDto.from(step);
    }

    /** Статус — функция от счётчиков шагов; хранится, чтобы фильтры работали в SQL. */
    private void recalculate(Work work) {
        long total = steps.countByWork_Id(work.getId());
        long done = steps.countByWork_IdAndDoneTrue(work.getId());
        work.setStatus(WorkStatusPolicy.evaluate(total, done));
        works.save(work);
    }

    private Work requireWork(Long workId) {
        return works.findById(workId)
                .orElseThrow(() -> new NotFoundException("работа " + workId + " не найдена"));
    }
}
