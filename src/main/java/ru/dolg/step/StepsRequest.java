package ru.dolg.step;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Полная замена списка шагов: порядок массива = порядок шагов.
 * Пустой массив допустим — это «убрать все шаги», статус вернётся в NEW.
 */
public record StepsRequest(
        @Valid @Size(max = 20, message = "больше 20 шагов — это уже проект, а не работа") List<StepRequest> steps
) {
    public List<StepRequest> stepsOrEmpty() {
        return steps == null ? List.of() : steps;
    }
}
