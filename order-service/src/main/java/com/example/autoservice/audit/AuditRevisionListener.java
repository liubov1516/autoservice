package com.example.autoservice.audit;

import org.hibernate.envers.RevisionListener;

// Лаба №11: під час створення кожної ревізії записуємо автора. Hibernate створює слухача сам (без Spring),
// тому користувача беремо зі статичного SecurityContextHolder - так само, як це робить AuditorAware.
public class AuditRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        ((AuditRevisionEntity) revisionEntity).setUsername(AuditorResolver.currentUser());
    }
}
