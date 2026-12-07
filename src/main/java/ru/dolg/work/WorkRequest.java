package ru.dolg.work;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Тело POST /api/works. Обязательны только предмет и название: остальное
 * можно дозаполнить позже, иначе форма станет барьером на входе.
 */
public record WorkRequest(
        @NotBlank @Size(max = 120) String subject,
        @NotBlank @Size(max = 300) String title,
        @Size(max = 120) String teacher,
        @Size(max = 40) String kind,
        Difficulty difficulty,
        LocalDate deadline,
        @Min(5) @Max(2400) Integer estimatedMinutes
) {
}
