package com.example.autoservice.audit;

import com.example.autoservice.entity.Mechanic;
import com.example.autoservice.entity.RepairOrder;
import com.example.autoservice.entity.SparePart;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Лаба №11: читання історії змін із Envers - кожна версія сутності, автор і час ревізії.
@Service
public class AuditHistoryService {

    // дозволені типи сутностей у URL: /api/admin/history/{type}/{id}
    static final Map<String, Class<?>> TYPES = Map.of(
            "orders", RepairOrder.class,
            "parts", SparePart.class,
            "mechanics", Mechanic.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<RevisionView> history(String type, Long id) {
        Class<?> entityClass = TYPES.get(type);
        if (entityClass == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Невідомий тип сутності '" + type + "'. Доступні: " + String.join(", ", TYPES.keySet()));
        }
        AuditReader reader = AuditReaderFactory.get(entityManager);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = reader.createQuery()
                // false, true: повертати трійки (сутність, ревізія, тип) і включати ревізії видалення
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        List<RevisionView> result = new ArrayList<>();
        for (Object[] row : rows) {
            AuditRevisionEntity revision = (AuditRevisionEntity) row[1];
            RevisionType revisionType = (RevisionType) row[2];
            result.add(new RevisionView(revision.getRev(), Instant.ofEpochMilli(revision.getTimestamp()),
                    revision.getUsername(), revisionType.name(), row[0]));
        }
        if (result.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Історії для " + type + "/" + id + " немає");
        }
        return result;
    }
}
