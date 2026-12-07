package ru.dolg.step;

import java.time.LocalDateTime;

/** Шаг в ответе API. */
public record StepDto(
        Long id,
        int orderIndex,
        String text,
        int minutes,
        boolean done,
        LocalDateTime doneAt
) {
    public static StepDto from(Step step) {
        return new StepDto(
                step.getId(),
                step.getOrderIndex(),
                step.getText(),
                step.getMinutes(),
                step.isDone(),
                step.getDoneAt()
        );
    }
}
