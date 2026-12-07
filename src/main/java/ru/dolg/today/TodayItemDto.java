package ru.dolg.today;

/** Пункт плана дня вместе с тем, что нужно показать: шаг, работа, предмет. */
public record TodayItemDto(Long id,
                           Long stepId,
                           Long workId,
                           int position,
                           String subject,
                           String workTitle,
                           String stepText,
                           int minutes,
                           boolean done) {
}