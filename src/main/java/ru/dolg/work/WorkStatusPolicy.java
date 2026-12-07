package ru.dolg.work;

/**
 * Статус работы — производная от её шагов, а не отдельное поле, которое
 * пользователь забывает переключить (ADR D7).
 *
 * <p>Порог «почти готово» — 80 %: на пяти шагах это 4 закрытых, то есть
 * последний рывок действительно остаётся последним.
 */
public final class WorkStatusPolicy {

    private static final double ALMOST_DONE_RATIO = 0.8;

    private WorkStatusPolicy() {
    }

    public static WorkStatus evaluate(long totalSteps, long doneSteps) {
        if (totalSteps <= 0 || doneSteps <= 0) {
            return WorkStatus.NEW;
        }
        if (doneSteps >= totalSteps) {
            return WorkStatus.DONE;
        }
        if ((double) doneSteps / totalSteps >= ALMOST_DONE_RATIO) {
            return WorkStatus.ALMOST_DONE;
        }
        return WorkStatus.IN_PROGRESS;
    }
}
