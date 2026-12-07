package ru.dolg.reward;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RewardRepository extends JpaRepository<Reward, Long> {

    boolean existsByCode(String code);

    Optional<Reward> findByCode(String code);

    List<Reward> findAllByOrderByUnlockedAtAsc();
}