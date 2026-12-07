package ru.dolg.work;

/**
 * Этапы жизни работы. Храним строкой ({@code @Enumerated(EnumType.STRING)}),
 * а не числом: в базе читаемо, при добавлении константы в середину ничего
 * не сдвигается.
 */
public enum WorkStatus {
    NEW,
    IN_PROGRESS,
    ALMOST_DONE,
    DONE
}
