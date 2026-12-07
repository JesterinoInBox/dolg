package ru.dolg.session;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** pause, resume, complete, cancel — других действий у блока нет. */
public record SessionActionRequest(
        @NotBlank
        @Pattern(regexp = "pause|resume|complete|cancel",
                message = "допустимые действия: pause, resume, complete, cancel")
        String action) {
}