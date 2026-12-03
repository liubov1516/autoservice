package com.example.autoservice.integration.resilience;

import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationCircuitOpenException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

// Лаба №10: декоратор порту. Реалізує той самий інтерфейс (три порти), огортає адаптер із лаби №9
// і додає Retry + Circuit Breaker + Fallback. Контролери й сервіси його не змінювали і про Resilience4j
// не знають: вони залежать лише від портів, а Spring підставляє цей @Primary-бін.
//
// Порядок аспектів Resilience4j: Retry (зовнішній) -> CircuitBreaker (внутрішній) -> виклик адаптера.
// Тобто кожна спроба проходить через вимикач; коли він розімкнений, Fallback одразу кидає
// NotificationCircuitOpenException, а Retry її не повторює (її немає в retry-exceptions).
// Усі числові параметри - в application.yml (resilience4j.retry / resilience4j.circuitbreaker).
@Component
@Primary
public class ResilientNotificationGateway implements NotificationGateway {

    /** Назва інстансів у application.yml: resilience4j.retry.instances.notificationService тощо. */
    public static final String INSTANCE = "notificationService";

    private final NotificationGateway delegate;

    public ResilientNotificationGateway(@Qualifier("rawNotificationGateway") NotificationGateway delegate) {
        this.delegate = delegate;
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "countRejected")
    public long countForOrder(long orderId) {
        return delegate.countForOrder(orderId);
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "latestRejected")
    public NotificationInfo latestForOrder(long orderId) {
        return delegate.latestForOrder(orderId);
    }

    @Override
    @Retry(name = INSTANCE)
    @CircuitBreaker(name = INSTANCE, fallbackMethod = "historyRejected")
    public List<NotificationInfo> historyForOrder(long orderId) {
        return delegate.historyForOrder(orderId);
    }

    // ---- Fallback: лише для стану "відхилено" (вимикач розімкнений). Інші винятки проходять без змін. ----
    // Методи public, бо Resilience4j шукає їх рефлексією на цільовому класі.

    public long countRejected(long orderId, CallNotPermittedException e) {
        throw rejected(e);
    }

    public NotificationInfo latestRejected(long orderId, CallNotPermittedException e) {
        throw rejected(e);
    }

    public List<NotificationInfo> historyRejected(long orderId, CallNotPermittedException e) {
        throw rejected(e);
    }

    private static NotificationCircuitOpenException rejected(CallNotPermittedException e) {
        return new NotificationCircuitOpenException(
                "Сервіс сповіщень тимчасово недоступний: автоматичний вимикач розімкнений після серії збоїв, "
                        + "запити не надсилаються. Спробуйте пізніше.", e);
    }
}
