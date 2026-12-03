package com.example.autoservice.audit;

import java.time.Instant;

// Одна версія сутності в історії: номер ревізії, час, автор, тип зміни (ADD / MOD / DEL) і стан сутності в цій ревізії.
public record RevisionView(long revision, Instant timestamp, String author, String type, Object entity) {
}
