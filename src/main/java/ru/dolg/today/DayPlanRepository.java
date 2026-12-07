package ru.dolg.today;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DayPlanRepository extends JpaRepository<DayPlanItem, Long> {

    List<DayPlanItem> findAllByPlanDateOrderByPositionAsc(LocalDate planDate);

    List<DayPlanItem> findByPlanDateBefore(LocalDate planDate);

    Optional<DayPlanItem> findByPlanDateAndStepId(LocalDate planDate, Long stepId);

    boolean existsByPlanDateAndStepId(LocalDate planDate, Long stepId);

    @Query("select coalesce(max(item.position), 0) from DayPlanItem item where item.planDate = :date")
    int maxPosition(@Param("date") LocalDate date);

    long countByPlanDate(LocalDate planDate);
}