package ru.dolg.session;

import java.time.LocalDateTime;

/** Состояние блока для таймера: клиент считает остаток по серверному времени. */
public record SessionDto(Long id,
                         Long workId,
                         Long stepId,
                         LocalDateTime startedAt,
                         int plannedMin,
                         Integer actualMin,
                         boolean completed,
                         boolean running,
                         long elapsedSeconds,
                         long remainingSeconds) {

    public static SessionDto from(Session session, LocalDateTime now) {
        long elapsed = session.elapsedSeconds(now);
        long planned = session.getPlannedMin() * 60L;
        return new SessionDto(
                session.getId(),
                session.getWork().getId(),
                session.getStepId(),
                session.getStartedAt(),
                session.getPlannedMin(),
                session.getActualMin(),
                session.isCompleted(),
                session.isRunning(),
                elapsed,
                Math.max(0, planned - elapsed));
    }
}