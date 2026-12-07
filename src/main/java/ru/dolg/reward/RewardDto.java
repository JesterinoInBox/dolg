package ru.dolg.reward;

import java.time.LocalDateTime;

public record RewardDto(Long id, String code, String title, LocalDateTime unlockedAt) {

    public static RewardDto from(Reward reward) {
        return new RewardDto(reward.getId(), reward.getCode(), reward.getTitle(), reward.getUnlockedAt());
    }
}