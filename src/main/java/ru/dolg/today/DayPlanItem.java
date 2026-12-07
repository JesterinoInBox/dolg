package ru.dolg.today;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Пункт плана дня: какой шаг работы человек собирается закрыть сегодня.
 * Один шаг — не больше одного раза в день (уникальный ключ plan_date + step_id).
 */
@Entity
@Table(name = "day_plan_item",
        uniqueConstraints = @UniqueConstraint(name = "uk_day_plan_step",
                columnNames = {"plan_date", "step_id"}),
        indexes = @Index(name = "idx_day_plan_date", columnList = "plan_date"))
public class DayPlanItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_date", nullable = false)
    private LocalDate planDate;

    @Column(name = "step_id", nullable = false)
    private Long stepId;

    @Column(name = "work_id", nullable = false)
    private Long workId;

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public DayPlanItem() {
    }

    public DayPlanItem(LocalDate planDate, Long stepId, Long workId, int position) {
        this.planDate = planDate;
        this.stepId = stepId;
        this.workId = workId;
        this.position = position;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public LocalDate getPlanDate() {
        return planDate;
    }

    public void setPlanDate(LocalDate planDate) {
        this.planDate = planDate;
    }

    public Long getStepId() {
        return stepId;
    }

    public void setStepId(Long stepId) {
        this.stepId = stepId;
    }

    public Long getWorkId() {
        return workId;
    }

    public void setWorkId(Long workId) {
        this.workId = workId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}