package ru.dolg.step;

import jakarta.validation.constraints.NotNull;

/** Переключение шага: done=true закрывает, done=false возвращает в работу. */
public record StepDoneRequest(@NotNull Boolean done) {
}
