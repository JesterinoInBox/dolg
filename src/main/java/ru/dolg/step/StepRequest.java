package ru.dolg.step;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Один шаг во входном запросе. */
public record StepRequest(
        @NotBlank @Size(max = 500) String text,
        @Min(value = 5, message = "шаг короче 5 минут — это не блок") @Max(25) int minutes
) {
}
