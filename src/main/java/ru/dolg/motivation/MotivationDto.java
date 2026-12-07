package ru.dolg.motivation;

import ru.dolg.reward.RewardDto;

import java.util.List;

/** Цифры и награды для дашборда: сколько закрыто, серия, что следующее. */
public record MotivationDto(long completedToday,
                            long completedTotal,
                            int streakDays,
                            List<RewardDto> rewards,
                            RewardDto nextReward,
                            String praise) {
}