package ru.dolg.step;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Приводит свободный текст «тип работы» к ключу библиотеки.
 *
 * <p>В форме пользователь пишет что угодно: «лабораторная», «Лаба №3»,
 * «лаб. работа». Хранить это в базе можно как есть (поле {@code work.kind}),
 * но искать шаги нужно по каноническому ключу — иначе библиотека будет
 * находиться только при точном совпадении строки.
 */
public final class KindAliases {

    /** Порядок важен: «курсовая работа» должна попасть в coursework, а не в «работа». */
    private static final List<Map.Entry<String, List<String>>> ALIASES = List.of(
            Map.entry("coursework", List.of("курсов")),
            Map.entry("essay", List.of("реферат", "эссе", "сочинени")),
            Map.entry("report", List.of("отчёт", "отчет", "практик", "дневник")),
            Map.entry("calculus", List.of("расчёт", "расчет", "задач", "задани")),
            Map.entry("lab", List.of("лаборатор", "лаб")),
            Map.entry("other", List.of("друг", "проч", "иное"))
    );

    private KindAliases() {
    }

    /** Канонический ключ библиотеки или null, если тип не распознан. */
    public static String canonical(String kind) {
        if (kind == null || kind.isBlank()) {
            return null;
        }
        return match(kind);
    }

    /** Тип не указан — пробуем угадать по названию работы («Реферат по истории»). */
    public static String fromTitle(String title) {
        if (title == null || title.isBlank()) {
            return null;
        }
        return match(title);
    }

    private static String match(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : ALIASES) {
            for (String alias : entry.getValue()) {
                if (normalized.contains(alias)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }
}
