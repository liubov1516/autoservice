package com.example.autoservice.integration.resilience;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationCircuitOpenException;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import com.example.autoservice.integration.port.LatestNotificationLookup;
import com.example.autoservice.integration.port.NotificationCountLookup;
import com.example.autoservice.integration.port.NotificationHistoryLookup;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot3.retry.autoconfigure.RetryAutoConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

// Справжній Spring AOP + Resilience4j (анотації працюють лише через проксі), але без мережі:
// замість адаптера - заглушка. Параметри - ті самі ключі, що в application.yml, лише менші значення.
class ResilientNotificationGatewayTest {

    private static final String NAME = ResilientNotificationGateway.INSTANCE;
    private static final String RETRY = "resilience4j.retry.instances." + NAME + ".";
    private static final String CB = "resilience4j.circuitbreaker.instances." + NAME + ".";

    private NotificationGateway delegate;
    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void setUp() {
        delegate = mock(NotificationGateway.class);
        logger = (Logger) LoggerFactory.getLogger(ResilienceLoggingConfig.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
    }

    private ApplicationContextRunner runner(int maxAttempts) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        AopAutoConfiguration.class, RetryAutoConfiguration.class, CircuitBreakerAutoConfiguration.class))
                .withUserConfiguration(ResilientNotificationGateway.class, ResilienceLoggingConfig.class)
                .withBean("rawNotificationGateway", NotificationGateway.class, () -> delegate)
                .withPropertyValues(
                        RETRY + "max-attempts=" + maxAttempts,
                        RETRY + "wait-duration=10ms",
                        RETRY + "retry-exceptions=" + NotificationServiceUnavailableException.class.getName(),
                        RETRY + "ignore-exceptions=" + NotificationNotFoundException.class.getName()
                                + "," + NotificationCircuitOpenException.class.getName(),
                        CB + "sliding-window-type=COUNT_BASED",
                        CB + "sliding-window-size=4",
                        CB + "minimum-number-of-calls=4",
                        CB + "failure-rate-threshold=50",
                        CB + "wait-duration-in-open-state=300ms",
                        CB + "permitted-number-of-calls-in-half-open-state=2",
                        CB + "record-exceptions=" + NotificationServiceUnavailableException.class.getName(),
                        CB + "ignore-exceptions=" + NotificationNotFoundException.class.getName());
    }

    // ---------------- Retry ----------------

    @Test
    void transientFailureIsRetriedAndEventuallySucceeds() {
        when(delegate.countForOrder(5))
                .thenThrow(new NotificationServiceUnavailableException("збій 1"))
                .thenThrow(new NotificationServiceUnavailableException("збій 2"))
                .thenReturn(7L);

        runner(3).run(context -> {
            NotificationCountLookup port = context.getBean(NotificationCountLookup.class);

            assertThat(port.countForOrder(5)).isEqualTo(7);
            verify(delegate, times(3)).countForOrder(5);
        });
    }

    @Test
    void whenAllAttemptsFailTheLastErrorIsThrown() {
        when(delegate.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("збій"));

        runner(3).run(context -> {
            NotificationCountLookup port = context.getBean(NotificationCountLookup.class);

            assertThatThrownBy(() -> port.countForOrder(5)).isInstanceOf(NotificationServiceUnavailableException.class);
            verify(delegate, times(3)).countForOrder(5);
        });
    }

    @Test
    void notFoundIsNotRetried() {
        when(delegate.latestForOrder(99)).thenThrow(new NotificationNotFoundException("немає", null));

        runner(3).run(context -> {
            LatestNotificationLookup port = context.getBean(LatestNotificationLookup.class);

            assertThatThrownBy(() -> port.latestForOrder(99)).isInstanceOf(NotificationNotFoundException.class);
            verify(delegate, times(1)).latestForOrder(99);
        });
    }

    @Test
    void successfulCallsPassThroughAllThreePorts() {
        NotificationInfo info = new NotificationInfo(1L, 5L, "ORDER_CREATED", "текст", null);
        when(delegate.latestForOrder(5)).thenReturn(info);
        when(delegate.historyForOrder(5)).thenReturn(List.of(info));
        when(delegate.countForOrder(5)).thenReturn(1L);

        runner(3).run(context -> {
            assertThat(context.getBean(LatestNotificationLookup.class).latestForOrder(5)).isSameAs(info);
            assertThat(context.getBean(NotificationHistoryLookup.class).historyForOrder(5)).containsExactly(info);
            assertThat(context.getBean(NotificationCountLookup.class).countForOrder(5)).isEqualTo(1);
        });
    }

    // ---------------- Circuit Breaker + Fallback ----------------

    @Test
    void breakerOpensAfterFailuresAndRejectsCallsWithoutReachingServiceB() {
        when(delegate.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("збій"));

        runner(1).run(context -> {
            NotificationCountLookup port = context.getBean(NotificationCountLookup.class);
            CircuitBreaker breaker = context.getBean(CircuitBreakerRegistry.class).circuitBreaker(NAME);

            for (int i = 0; i < 4; i++) {
                assertThatThrownBy(() -> port.countForOrder(5)).isInstanceOf(NotificationServiceUnavailableException.class);
            }
            assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

            // вимикач розімкнений: власний виняток (Fallback), а сервіс B не викликається
            assertThatThrownBy(() -> port.countForOrder(5))
                    .isInstanceOf(NotificationCircuitOpenException.class)
                    .isNotInstanceOf(NotificationServiceUnavailableException.class);
            verify(delegate, times(4)).countForOrder(5);
            verifyNoMoreInteractions(delegate);
        });
    }

    @Test
    void fallbackWorksForAllThreePorts() {
        when(delegate.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("збій"));

        runner(1).run(context -> {
            NotificationCountLookup count = context.getBean(NotificationCountLookup.class);
            for (int i = 0; i < 4; i++) {
                assertThatThrownBy(() -> count.countForOrder(5)).isInstanceOf(NotificationServiceUnavailableException.class);
            }

            // один вимикач на весь сервіс B: розімкнений для всіх трьох дій
            assertThatThrownBy(() -> context.getBean(LatestNotificationLookup.class).latestForOrder(5))
                    .isInstanceOf(NotificationCircuitOpenException.class);
            assertThatThrownBy(() -> context.getBean(NotificationHistoryLookup.class).historyForOrder(5))
                    .isInstanceOf(NotificationCircuitOpenException.class);
        });
    }

    @Test
    void notFoundIsNotCountedAsFailure() {
        when(delegate.latestForOrder(99)).thenThrow(new NotificationNotFoundException("немає", null));

        runner(1).run(context -> {
            LatestNotificationLookup port = context.getBean(LatestNotificationLookup.class);
            CircuitBreaker breaker = context.getBean(CircuitBreakerRegistry.class).circuitBreaker(NAME);

            for (int i = 0; i < 10; i++) {
                assertThatThrownBy(() -> port.latestForOrder(99)).isInstanceOf(NotificationNotFoundException.class);
            }

            assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
            assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
        });
    }

    @Test
    void breakerHalfOpensAfterWaitDurationAndClosesAfterSuccessfulTrialCalls() throws Exception {
        when(delegate.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("збій"));

        runner(1).run(context -> {
            NotificationCountLookup port = context.getBean(NotificationCountLookup.class);
            CircuitBreaker breaker = context.getBean(CircuitBreakerRegistry.class).circuitBreaker(NAME);
            for (int i = 0; i < 4; i++) {
                assertThatThrownBy(() -> port.countForOrder(5)).isInstanceOf(NotificationServiceUnavailableException.class);
            }
            assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

            Thread.sleep(400); // більше за wait-duration-in-open-state (300ms)
            reset(delegate);
            when(delegate.countForOrder(5)).thenReturn(1L);

            // два пробні запити (permitted-number-of-calls-in-half-open-state=2) успішні
            assertThat(port.countForOrder(5)).isEqualTo(1);
            assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
            assertThat(port.countForOrder(5)).isEqualTo(1);
            assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        });
    }

    // ---------------- Логи ----------------

    @Test
    void everyRetryAndEveryStateChangeIsLogged() throws Exception {
        when(delegate.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("збій"));

        runner(3).run(context -> {
            NotificationCountLookup port = context.getBean(NotificationCountLookup.class);
            // 3 спроби = 2 повторні; потім ще один виклик -> разом 4 невдалі виклики вимикача -> OPEN
            assertThatThrownBy(() -> port.countForOrder(5)).isInstanceOf(NotificationServiceUnavailableException.class);
            assertThatThrownBy(() -> port.countForOrder(5)).isInstanceOf(RuntimeException.class);
            Thread.sleep(400);
            reset(delegate);
            when(delegate.countForOrder(5)).thenReturn(1L);
            port.countForOrder(5);
            port.countForOrder(5);
        });

        List<String> messages = logs.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        assertThat(messages).anyMatch(m -> m.contains("Retry 'notificationService'") && m.contains("№1"));
        assertThat(messages).anyMatch(m -> m.contains("Retry 'notificationService'") && m.contains("№2"));
        assertThat(messages).anyMatch(m -> m.contains("CLOSED -> OPEN"));
        assertThat(messages).anyMatch(m -> m.contains("OPEN -> HALF_OPEN"));
        assertThat(messages).anyMatch(m -> m.contains("HALF_OPEN -> CLOSED"));
    }
}
