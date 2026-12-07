package ru.dolg.step;

/**
 * Шаблон шага из библиотеки: текст и его длительность в минутах.
 * Живёт только в конфиге, в базу попадает уже как {@link Step}.
 */
public record StepTemplate(String text, int minutes) {
}
