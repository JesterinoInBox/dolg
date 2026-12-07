package ru.dolg.common;

/** Единый формат ошибки API: клиенту нужен машинный код и человеческий текст. */
public record ApiError(String code, String message) {
}
