package ru.dolg.step;

import java.util.List;

/**
 * Источник шагов: библиотека сейчас, LLM — позже (D4).
 * Интерфейс существует ради этой замены, а не «на будущее».
 */
public interface StepsSource {

    /** Имя источника для ответа API: "library", позже "llm". */
    String name();

    /** Пустой список — «не знаю такой тип»; вызывающий решает, что делать. */
    List<StepTemplate> stepsFor(String kind, String title);
}
