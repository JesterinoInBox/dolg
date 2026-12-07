package ru.dolg.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Тело PUT /api/profile. Отдельный от сущности тип: клиент не может прислать
 * id или createdAt, а валидация живёт на границе API.
 */
public record ProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 60) String groupName,
        @Size(max = 200) String university
) {
}
