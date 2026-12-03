package com.example.autoservice.notification.grpc;

import com.example.autoservice.notification.service.NotificationQueryService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

// gRPC-сервер: вимкнений за замовчуванням, а коли ввімкнений - стартує і зупиняється разом із контекстом.
class GrpcServerConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(GrpcServerConfig.class)
            .withBean(NotificationQueryService.class, () -> Mockito.mock(NotificationQueryService.class));

    @Test
    void serverIsDisabledByDefault() {
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(GrpcServerLifecycle.class);
            assertThat(context).doesNotHaveBean(NotificationGrpcService.class);
        });
    }

    @Test
    void serverIsDisabledWhenPropertyIsFalse() {
        runner.withPropertyValues("notification.grpc.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(GrpcServerLifecycle.class));
    }

    @Test
    void serverStartsAndStopsTogetherWithContext() {
        AtomicReference<GrpcServerLifecycle> lifecycle = new AtomicReference<>();

        runner.withPropertyValues("notification.grpc.enabled=true", "notification.grpc.port=0")
                .run(context -> {
                    lifecycle.set(context.getBean(GrpcServerLifecycle.class));
                    assertThat(lifecycle.get().isRunning()).isTrue();
                });

        // run(...) закриває контекст - сервер має зупинитися
        assertThat(lifecycle.get().isRunning()).isFalse();
    }
}
