package com.example.autoservice.integration.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Лаба №10: логи ходу виконання - окремий запис для КОЖНОЇ повторної спроби
// та для КОЖНОЇ зміни стану автоматичного вимикача.
@Configuration
public class ResilienceLoggingConfig {

    private static final Logger log = LoggerFactory.getLogger(ResilienceLoggingConfig.class);

    @Bean
    public RegistryEventConsumer<Retry> retryLoggingConsumer() {
        return new RegistryEventConsumer<Retry>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<Retry> event) {
                Retry retry = event.getAddedEntry();
                retry.getEventPublisher()
                        .onRetry(e -> log.warn("Retry '{}': повторна спроба №{} (усього спроб - {}) після помилки: {}",
                                e.getName(), e.getNumberOfRetryAttempts(),
                                retry.getRetryConfig().getMaxAttempts(), message(e.getLastThrowable())))
                        .onError(e -> log.error("Retry '{}': усі {} спроб вичерпано, остання помилка: {}",
                                e.getName(), e.getNumberOfRetryAttempts() + 1, message(e.getLastThrowable())));
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<Retry> event) {
                // нічого
            }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<Retry> event) {
                // нічого
            }
        };
    }

    @Bean
    public RegistryEventConsumer<CircuitBreaker> circuitBreakerLoggingConsumer() {
        return new RegistryEventConsumer<CircuitBreaker>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> event) {
                event.getAddedEntry().getEventPublisher()
                        .onStateTransition(e -> log.warn("CircuitBreaker '{}': стан змінено {} -> {}",
                                e.getCircuitBreakerName(),
                                e.getStateTransition().getFromState(),
                                e.getStateTransition().getToState()))
                        .onCallNotPermitted(e -> log.warn(
                                "CircuitBreaker '{}': виклик відхилено, вимикач розімкнений (до сервісу B не йде)",
                                e.getCircuitBreakerName()));
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> event) {
                // нічого
            }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> event) {
                // нічого
            }
        };
    }

    private static String message(Throwable t) {
        return t == null ? "-" : t.getClass().getSimpleName() + ": " + t.getMessage();
    }
}
