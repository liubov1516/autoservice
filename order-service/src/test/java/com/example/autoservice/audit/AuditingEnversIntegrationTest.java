package com.example.autoservice.audit;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.entity.RepairOrder;
import com.example.autoservice.entity.SparePart;
import com.example.autoservice.repository.RepairOrderRepository;
import com.example.autoservice.repository.SparePartRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Spring Data auditing + Hibernate Envers на реальних репозиторіях (H2). Без зовнішньої тестової транзакції:
// кожен save комітиться окремо - отже, кожна зміна дає власну ревізію Envers.
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({AuditingConfig.class, AuditHistoryService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AuditingEnversIntegrationTest {

    @Autowired
    private SparePartRepository parts;

    @Autowired
    private RepairOrderRepository orders;

    @Autowired
    private AuditHistoryService history;

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        parts.deleteAll();
        orders.deleteAll();
    }

    private static void actAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                username, "n/a", AuthorityUtils.createAuthorityList("ROLE_USER")));
    }

    private SparePart savePart(String sku) {
        return parts.save(new SparePart(sku, "Фільтр", new BigDecimal("10.00"), 5));
    }

    @Test
    void createdAndUpdatedFieldsAreFilledFromSecurityContext() {
        actAs("alice");
        Long id = savePart("AUD-1").getId();

        SparePart created = parts.findById(id).orElseThrow();
        assertThat(created.getCreatedBy()).isEqualTo("alice");
        assertThat(created.getUpdatedBy()).isEqualTo("alice");
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getUpdatedAt()).isNotNull();

        actAs("bob");
        created.setPrice(new BigDecimal("12.00"));
        parts.save(created);

        SparePart updated = parts.findById(id).orElseThrow();
        assertThat(updated.getCreatedBy()).isEqualTo("alice");   // автор створення не змінюється
        assertThat(updated.getUpdatedBy()).isEqualTo("bob");     // а автор останньої зміни - так
        assertThat(updated.getCreatedAt()).isEqualTo(created.getCreatedAt());
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(updated.getCreatedAt());
    }

    // Сценарій "користувач відсутній"
    @Test
    void whenThereIsNoUserTheSystemUserIsRecordedInsteadOfNull() {
        SecurityContextHolder.clearContext();
        Long id = savePart("AUD-2").getId();

        SparePart part = parts.findById(id).orElseThrow();
        assertThat(part.getCreatedBy()).isEqualTo(AuditorResolver.SYSTEM_USER);
        assertThat(part.getUpdatedBy()).isEqualTo(AuditorResolver.SYSTEM_USER);
        assertThat(history.history("parts", id).get(0).author()).isEqualTo(AuditorResolver.SYSTEM_USER);
    }

    @Test
    void historyContainsEveryVersionWithAuthorAndTime() {
        actAs("alice");
        SparePart part = savePart("AUD-3");
        Long id = part.getId();
        actAs("bob");
        part.setPrice(new BigDecimal("12.00"));
        part = parts.save(part);
        actAs("carol");
        part.setQuantity(99);
        parts.save(part);

        List<RevisionView> versions = history.history("parts", id);

        assertThat(versions).extracting(RevisionView::author).containsExactly("alice", "bob", "carol");
        assertThat(versions).extracting(RevisionView::type).containsExactly("ADD", "MOD", "MOD");
        assertThat(versions).extracting(RevisionView::revision).isSorted();
        assertThat(versions).allSatisfy(v -> assertThat(v.timestamp()).isNotNull());
        // кожна версія містить стан сутності на момент ревізії
        assertThat(((SparePart) versions.get(0).entity()).getPrice()).isEqualByComparingTo("10.00");
        assertThat(((SparePart) versions.get(1).entity()).getPrice()).isEqualByComparingTo("12.00");
        assertThat(((SparePart) versions.get(2).entity()).getQuantity()).isEqualTo(99);
    }

    @Test
    void deletionIsRecordedInHistoryToo() {
        actAs("alice");
        Long id = savePart("AUD-4").getId();
        actAs("admin");
        parts.deleteById(id);

        List<RevisionView> versions = history.history("parts", id);

        assertThat(versions).extracting(RevisionView::type).containsExactly("ADD", "DEL");
        assertThat(versions.get(1).author()).isEqualTo("admin");
    }

    // @NotAudited: зміна лише технічного поля lastReminderAt не створює нової версії в історії
    @Test
    void changeOfNotAuditedFieldDoesNotCreateRevision() {
        actAs("alice");
        RepairOrder order = new RepairOrder();
        order.setClientName("Іван");
        order.setCarModel("Skoda");
        order.setPlateNumber("AA1234BB");
        order.setStatus(OrderStatus.NEW);
        order = orders.save(order);
        Long id = order.getId();
        assertThat(history.history("orders", id)).hasSize(1);

        actAs("quartz-like");
        order.setLastReminderAt(LocalDateTime.now());
        order = orders.save(order);
        assertThat(history.history("orders", id)).hasSize(1);          // нової ревізії немає

        actAs("dave");
        order.setStatus(OrderStatus.DONE);
        orders.save(order);
        List<RevisionView> versions = history.history("orders", id);   // а бізнес-зміна - є
        assertThat(versions).hasSize(2);
        assertThat(versions.get(1).author()).isEqualTo("dave");
    }

    @Test
    void unknownEntityTypeAndUnknownIdAreReportedAs404() {
        assertThatThrownBy(() -> history.history("cars", 1L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> history.history("parts", 987654L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
    }
}
