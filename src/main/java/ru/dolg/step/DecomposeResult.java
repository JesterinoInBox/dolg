package ru.dolg.step;

import java.util.List;

/** Черновик шагов: источник + сами шаги. Ничего не сохранено. */
public record DecomposeResult(String source, List<StepTemplate> steps) {
}
