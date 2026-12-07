package ru.dolg.reward;

import java.util.List;

/**
 * Список наград и условия. Порядок важен: сначала выдают более ранние,
 * поэтому за один блок открывается максимум одна награда.
 */
public final class RewardCatalog {

    public record Definition(String code, String title) {
    }

    private static final List<Definition> ALL = List.of(
            new Definition("first_block", "Первый блок закрыт"),
            new Definition("ten_blocks", "Десять блоков"),
            new Definition("streak_3", "Три дня подряд"),
            new Definition("streak_7", "Неделя без срывов"),
            new Definition("streak_14", "Две недели без срывов"),
            new Definition("streak_30", "Месяц без срывов"));

    private RewardCatalog() {
    }

    public static List<Definition> all() {
        return ALL;
    }

    public static boolean earned(String code, long completedTotal, int streakDays) {
        return switch (code) {
            case "first_block" -> completedTotal >= 1;
            case "ten_blocks" -> completedTotal >= 10;
            case "streak_3" -> streakDays >= 3;
            case "streak_7" -> streakDays >= 7;
            case "streak_14" -> streakDays >= 14;
            case "streak_30" -> streakDays >= 30;
            default -> false;
        };
    }
}