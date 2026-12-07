package ru.dolg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа приложения «Долг».
 *
 * Локальное приложение: запускает встроенный Tomcat на 127.0.0.1:8080,
 * интерфейс открывается в браузере, данные лежат в ./data/dolg.mv.db.
 */
@SpringBootApplication
public class DolgApplication {

    public static void main(String[] args) {
        SpringApplication.run(DolgApplication.class, args);
    }
}
