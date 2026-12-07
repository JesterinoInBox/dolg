@echo off
chcp 65001 >nul
title Долг — трекер задолженностей
cd /d "%~dp0"

echo Собираю проект (первый запуск может занять минуту)...
call mvn -q -DskipTests package
if errorlevel 1 (
    echo.
    echo Сборка не удалась. Смотри ошибки выше.
    pause
    exit /b 1
)

echo Запускаю...
start "" http://localhost:8080
java -jar target\dolg-0.1.0.jar
pause
