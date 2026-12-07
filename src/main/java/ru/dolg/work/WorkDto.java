package ru.dolg.work;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Проекция работы для API. Отдаём DTO, а не сущность: иначе в JSON уедут
 * служебные поля, а ленивые связи превратятся в LazyInitializationException
 * (open-in-view выключен).
 */
public record WorkDto(
        Long id,
        String subject,
        String title,
        String teacher,
        String kind,
        Difficulty difficulty,
        LocalDate deadline,
        WorkStatus status,
        Integer estimatedMinutes,
        int stepsTotal,
        int stepsDone,
        LocalDateTime createdAt
) {
    public static WorkDto from(Work work) {
        return from(work, 0, 0);
    }

    public static WorkDto from(Work work, int stepsTotal, int stepsDone) {
        return new WorkDto(
                work.getId(),
                work.getSubject(),
                work.getTitle(),
                work.getTeacher(),
                work.getKind(),
                work.getDifficulty(),
                work.getDeadline(),
                work.getStatus(),
                work.getEstimatedMinutes(),
                stepsTotal,
                stepsDone,
                work.getCreatedAt()
        );
    }
}
