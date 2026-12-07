package ru.dolg.step;

import org.springframework.stereotype.Component;

import java.util.List;

/** Шаги из YAML-библиотеки: дёшево, офлайн, предсказуемо. */
@Component
public class LibraryStepsAdapter implements StepsSource {

    private final StepsLibrary library;

    public LibraryStepsAdapter(StepsLibrary library) {
        this.library = library;
    }

    @Override
    public String name() {
        return "library";
    }

    @Override
    public List<StepTemplate> stepsFor(String kind, String title) {
        return library.find(kind, title);
    }
}
