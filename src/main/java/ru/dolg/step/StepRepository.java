package ru.dolg.step;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StepRepository extends JpaRepository<Step, Long> {

    List<Step> findByWork_IdOrderByOrderIndexAsc(Long workId);

    long countByWork_IdAndDoneFalse(Long workId);

    void deleteByWork_Id(Long workId);
}
