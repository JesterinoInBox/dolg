package ru.dolg.step;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StepsLibraryTest {

    private static StepsLibrary library() {
        StepsLibrary library = new StepsLibrary();
        library.setLibrary(Map.of(
                "lab", List.of(new StepTemplate("Открыть методичку", 15), new StepTemplate("Сдать", 10)),
                "essay", List.of(new StepTemplate("Составить план", 15))
        ));
        return library;
    }

    @Test
    void findsStepsByKindInAnySpelling() {
        assertThat(library().find("лабораторная", null)).hasSize(2);
        assertThat(library().find("ЛАБА", null)).hasSize(2);
        assertThat(library().find("лаб. работа №3", null)).hasSize(2);
        assertThat(library().find("essay", null)).hasSize(1);
        assertThat(library().find("реферат", null)).hasSize(1);
    }

    @Test
    void guessesKindFromTitleWhenFieldIsEmpty() {
        assertThat(library().find(null, "Реферат по истории")).hasSize(1);
        assertThat(library().find("", "Курсовая работа")).isEmpty(); // курсовой нет в этой библиотеке
    }

    @Test
    void returnsEmptyInsteadOfThrowingForUnknownKind() {
        assertThat(library().find("что-то своё", null)).isEmpty();
        assertThat(library().find(null, null)).isEmpty();
    }
}
