package ru.dolg.common;

/** Конфликт состояния: 409. Например, шаги меняют, пока идёт блок. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
