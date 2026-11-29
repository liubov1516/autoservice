-- Окрема БД для notification-service (у кожного сервісу своя база).
-- Скрипт виконується лише при ПЕРШОМУ створенні контейнера Postgres.
CREATE DATABASE notifications;
