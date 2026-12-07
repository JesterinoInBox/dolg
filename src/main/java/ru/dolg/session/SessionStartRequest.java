package ru.dolg.session;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Тело запроса «начать блок». Шаг необязателен: можно работать без привязки. */
public record SessionStartRequest(Long stepId,
                                  @Min(5) @Max(120) Integer plannedMinutes) {
}