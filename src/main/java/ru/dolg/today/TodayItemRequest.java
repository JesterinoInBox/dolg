package ru.dolg.today;

import jakarta.validation.constraints.NotNull;

public record TodayItemRequest(@NotNull Long stepId) {
}