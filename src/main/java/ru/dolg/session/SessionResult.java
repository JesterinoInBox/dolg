package ru.dolg.session;

import ru.dolg.reward.RewardDto;

/** Ответ на завершение блока: что записали, чем похвалили, что открыли. */
public record SessionResult(SessionDto session,
                            String praise,
                            int streakDays,
                            RewardDto reward) {
}