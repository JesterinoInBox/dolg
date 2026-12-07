package ru.dolg.motivation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.reward.RewardDto;
import ru.dolg.reward.RewardService;
import ru.dolg.session.Session;
import ru.dolg.session.SessionRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Мотивация: сколько блоков закрыто, сколько дней подряд, что открылось.
 * День считается по Москве — учебный день не должен переезжать в полночь UTC.
 */
@Service
@Transactional(readOnly = true)
public class MotivationService {

    public static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    private final SessionRepository sessions;
    private final RewardService rewards;
    private final PhrasesService phrases;

    public MotivationService(SessionRepository sessions, RewardService rewards, PhrasesService phrases) {
        this.sessions = sessions;
        this.rewards = rewards;
        this.phrases = phrases;
    }

    public MotivationDto snapshot() {
        List<Session> completed = sessions.findByCompletedTrueOrderByStartedAtDesc();
        LocalDate today = LocalDate.now(ZONE);
        long completedToday = completed.stream()
                .filter(session -> session.getStartedAt().atZone(ZONE).toLocalDate().equals(today))
                .count();
        int streak = streakDays(completed, today);
        long total = completed.size();

        return new MotivationDto(
                completedToday,
                total,
                streak,
                rewards.unlocked(),
                rewards.next(total, streak),
                phrases.afterBlock(total));
    }

    /** Дни подряд с закрытым блоком, считая от сегодня или вчера. */
    public static int streakDays(List<Session> completed, LocalDate today) {
        Set<LocalDate> days = new LinkedHashSet<>();
        for (Session session : completed) {
            if (session.getStartedAt() == null) {
                continue;
            }
            days.add(session.getStartedAt().atZone(ZONE).toLocalDate());
        }

        LocalDate cursor = today;
        if (!days.contains(cursor)) {
            cursor = today.minusDays(1);
            if (!days.contains(cursor)) {
                return 0;
            }
        }
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}