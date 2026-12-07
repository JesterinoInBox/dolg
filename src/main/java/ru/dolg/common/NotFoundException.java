package ru.dolg.common;

/** 404 в формате API: ресурс есть в контракте, но строки в базе нет. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
