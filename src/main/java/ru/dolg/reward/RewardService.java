package ru.dolg.reward;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RewardService {

    private final RewardRepository rewards;

    public RewardService(RewardRepository rewards) {
        this.rewards = rewards;
    }

    /**
     * Открывает самую раннюю заслуженную награду, если она ещё не открыта.
     * Возвращает null, когда открывать нечего.
     */
    @Transactional
    public RewardDto unlock(long completedTotal, int streakDays) {
        for (RewardCatalog.Definition definition : RewardCatalog.all()) {
            if (!RewardCatalog.earned(definition.code(), completedTotal, streakDays)) {
                continue;
            }
            if (rewards.existsByCode(definition.code())) {
                continue;
            }
            return RewardDto.from(rewards.save(new Reward(definition.code(), definition.title())));
        }
        return null;
    }

    public List<RewardDto> unlocked() {
        return rewards.findAllByOrderByUnlockedAtAsc().stream().map(RewardDto::from).toList();
    }

    /** Следующая цель: первая невыполненная награда, даже если она ещё не открыта. */
    public RewardDto next(long completedTotal, int streakDays) {
        for (RewardCatalog.Definition definition : RewardCatalog.all()) {
            if (!RewardCatalog.earned(definition.code(), completedTotal, streakDays)) {
                return new RewardDto(null, definition.code(), definition.title(), null);
            }
        }
        return null;
    }
}