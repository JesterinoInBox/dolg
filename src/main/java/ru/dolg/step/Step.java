package ru.dolg.step;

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
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.dolg.work.Work;

import java.time.LocalDateTime;

/**
 * Один шаг работы: «открыть методичку и выписать требования», 10–25 минут.
 * Именно шаг, а не работа, попадает в блок «сегодня» (D3).
 */
@Entity
@Table(name = "step", indexes = {
        @Index(name = "idx_step_work_order", columnList = "work_id, order_index")
})
public class Step {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Связь настоящая, а не «голый» work_id: база не даст осиротевший шаг,
     * а удаление работы не оставит мусора.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_step_work"))
    private Work work;

    /** Порядок шага внутри работы, с нуля. */
    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @NotBlank
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String text;

    /** Минуты на шаг: больше 25 — это уже не блок, а вечер. */
    @Min(5)
    @Max(25)
    @Column(nullable = false)
    private int minutes;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "done_at")
    private LocalDateTime doneAt;

    /** Нужен Hibernate: сущность создаётся через no-arg конструктор. */
    public Step() {
    }

    public Step(Work work, int orderIndex, String text, int minutes) {
        this.work = work;
        this.orderIndex = orderIndex;
        this.text = text;
        this.minutes = minutes;
    }

    /** Отметить шаг выполненным: done + время закрытия одним движением. */
    public void markDone() {
        this.done = true;
        this.doneAt = LocalDateTime.now();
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

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public int getMinutes() {
        return minutes;
    }

    public void setMinutes(int minutes) {
        this.minutes = minutes;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public LocalDateTime getDoneAt() {
        return doneAt;
    }

    public void setDoneAt(LocalDateTime doneAt) {
        this.doneAt = doneAt;
    }
}
