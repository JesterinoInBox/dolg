package ru.dolg.step;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Библиотека шаблонов шагов из {@code steps-library.yml}.
 *
 * <p>Это и есть «0 ₽» из D4: типовые работы разбираются по шаблону мгновенно
 * и офлайн. Файл правится без пересборки, ключи — канонические
 * (см. {@link KindAliases}).
 */
@Component
@ConfigurationProperties(prefix = "steps")
public class StepsLibrary {

    /** canonical kind → шаблоны шагов. */
    private Map<String, List<StepTemplate>> library = new LinkedHashMap<>();

    public Map<String, List<StepTemplate>> getLibrary() {
        return library;
    }

    public void setLibrary(Map<String, List<StepTemplate>> library) {
        this.library = library == null ? new LinkedHashMap<>() : library;
    }

    /**
     * Шаги по типу работы. Пустой список означает «шаблона нет» —
     * решение о резервном наборе принимает {@link DecompositionService}.
     */
    public List<StepTemplate> find(String kind, String title) {
        String key = directKey(kind);
        if (key == null) {
            key = KindAliases.canonical(kind);
        }
        if (key == null) {
            key = KindAliases.fromTitle(title);
        }
        if (key == null) {
            return List.of();
        }
        List<StepTemplate> steps = library.get(key);
        return steps == null ? List.of() : List.copyOf(steps);
    }

    /** Канонический ключ можно передать напрямую (например, из LLM или теста). */
    private String directKey(String kind) {
        if (kind == null || kind.isBlank()) {
            return null;
        }
        String key = kind.trim().toLowerCase(java.util.Locale.ROOT);
        return library.containsKey(key) ? key : null;
    }
}
