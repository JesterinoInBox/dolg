package ru.dolg.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ru.dolg.work.Work;

import java.time.LocalDateTime;

/**
 * Сессия — один блок работы по таймеру (D3: 3 раза по 25 минут, а не
 * «сделал лабу»). Из сессий считается метрика «сколько вечеров осталось».
 */
@Entity
@Table(name = "session", indexes = {
        @Index(name = "idx_session_work_started", columnList = "work_id, started_at"),
        @Index(name = "idx_session_started", columnList = "started_at")
})
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_session_work"))
    private Work work;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Min(5)
    @Max(120)
    @Column(name = "planned_min", nullable = false)
    private int plannedMin = 25;

    /** Сколько реально просидели; null — сессия ещё идёт. */
    @Min(0)
    @Max(240)
    @Column(name = "actual_min")
    private Integer actualMin;

    @Column(nullable = false)
    private boolean completed;

    /** Шаг, по которому идёт блок; null — блок без привязки к шагу. */
    @Column(name = "step_id")
    private Long stepId;

    /** Когда блок последний раз запускали; null — пауза или завершение. */
    @Column(name = "last_resume_at")
    private LocalDateTime lastResumeAt;

    /** Секунды, накопленные в предыдущих подходах (паузы не считаются). */
    @Column(name = "accumulated_seconds", nullable = false)
    private int accumulatedSeconds;

    /** Нужен Hibernate: сущность создаётся через no-arg конструктор. */
    public Session() {
    }

    public Session(Work work, LocalDateTime startedAt, int plannedMin) {
        this(work, null, startedAt, plannedMin);
    }

    public Session(Work work, Long stepId, LocalDateTime startedAt, int plannedMin) {
        this.work = work;
        this.stepId = stepId;
        this.startedAt = startedAt;
        this.lastResumeAt = startedAt;
        this.plannedMin = plannedMin;
    }

    /** Блок идёт прямо сейчас (не на паузе и не завершён). */
    public boolean isRunning() {
        return lastResumeAt != null && !completed;
    }

    /** Реально отработанные секунды: накопленное плюс текущий подход. */
    public long elapsedSeconds(LocalDateTime now) {
        long seconds = accumulatedSeconds;
        if (lastResumeAt != null) {
            seconds += java.time.Duration.between(lastResumeAt, now).toSeconds();
        }
        return Math.max(0, seconds);
    }

    /** Пауза: текущий подход вливается в накопленное. */
    public void pause(LocalDateTime now) {
        if (lastResumeAt != null) {
            accumulatedSeconds += Math.max(0, java.time.Duration.between(lastResumeAt, now).toSeconds());
            lastResumeAt = null;
        }
    }

    /** Продолжить после паузы. */
    public void resume(LocalDateTime now) {
        if (lastResumeAt == null) {
            lastResumeAt = now;
        }
    }
    @PrePersist
    void onCreate() {
        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }
    }

    /** Закрыть сессию: фиксируем фактические минуты и флаг завершения. */
    public void complete(int actualMinutes) {
        this.actualMin = actualMinutes;
        this.completed = true;
    }

    public Long getId() {
        return id;
    }

    public Work getWork() {
        return work;
    }

    public void setWork(Work work) {
        this.work = work;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public int getPlannedMin() {
        return plannedMin;
    }

    public void setPlannedMin(int plannedMin) {
        this.plannedMin = plannedMin;
    }

    public Integer getActualMin() {
        return actualMin;
    }

    public void setActualMin(Integer actualMin) {
        this.actualMin = actualMin;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Long getStepId() {
        return stepId;
    }

    public void setStepId(Long stepId) {
        this.stepId = stepId;
    }

    public LocalDateTime getLastResumeAt() {
        return lastResumeAt;
    }

    public void setLastResumeAt(LocalDateTime lastResumeAt) {
        this.lastResumeAt = lastResumeAt;
    }

    public int getAccumulatedSeconds() {
        return accumulatedSeconds;
    }

    public void setAccumulatedSeconds(int accumulatedSeconds) {
        this.accumulatedSeconds = accumulatedSeconds;
    }
    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
