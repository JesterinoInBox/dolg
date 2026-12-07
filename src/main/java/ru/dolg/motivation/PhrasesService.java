package ru.dolg.motivation;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Фразы похвалы из praise.yml. Текст правится без Java-кода; если файл
 * пустой, сервис отдаёт пустую строку, а вызывающий код — запасную фразу.
 */
@Component
@ConfigurationProperties(prefix = "praise")
public class PhrasesService {

    private List<String> afterBlock = List.of();
    private List<String> streak = List.of();

    public void setAfterBlock(List<String> afterBlock) {
        this.afterBlock = afterBlock == null ? List.of() : afterBlock;
    }

    public void setStreak(List<String> streak) {
        this.streak = streak == null ? List.of() : streak;
    }

    public List<String> getAfterBlock() {
        return afterBlock;
    }

    public List<String> getStreak() {
        return streak;
    }

    /** Выбор по номеру: одна и та же фраза не повторяется по случайности. */
    public String afterBlock(long seed) {
        return pick(afterBlock, seed);
    }

    public String streak(long seed) {
        return pick(streak, seed);
    }

    private String pick(List<String> variants, long seed) {
        if (variants.isEmpty()) {
            return "";
        }
        return variants.get((int) Math.floorMod(seed, variants.size()));
    }
}