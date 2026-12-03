package com.example.autoservice.integration.config;

import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.grpc.GrpcNotificationAdapter;
import com.example.autoservice.integration.http.HttpNotificationAdapter;
import com.example.autoservice.integration.port.LatestNotificationLookup;
import com.example.autoservice.integration.port.NotificationCountLookup;
import com.example.autoservice.integration.port.NotificationHistoryLookup;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

// Вибір адаптера властивістю notification-client.adapter. Невідоме значення - застосунок не стартує.
class NotificationClientConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(NotificationClientConfig.class)
            .withPropertyValues(
                    "notification-client.http.base-url=http://localhost:8081",
                    "notification-client.http.connect-timeout=1s",
                    "notification-client.http.read-timeout=2s",
                    "notification-client.grpc.target=localhost:9090",
                    "notification-client.grpc.deadline=2s");

    @Test
    void httpValueSelectsHttpAdapterForAllThreePorts() {
        runner.withPropertyValues("notification-client.adapter=http").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(NotificationGateway.class)).isInstanceOf(HttpNotificationAdapter.class);
            assertThat(context.getBean(NotificationCountLookup.class)).isInstanceOf(HttpNotificationAdapter.class);
            assertThat(context.getBean(LatestNotificationLookup.class)).isInstanceOf(HttpNotificationAdapter.class);
            assertThat(context.getBean(NotificationHistoryLookup.class)).isInstanceOf(HttpNotificationAdapter.class);
        });
    }

    @Test
    void grpcValueSelectsGrpcAdapterForAllThreePorts() {
        runner.withPropertyValues("notification-client.adapter=grpc").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(NotificationCountLookup.class)).isInstanceOf(GrpcNotificationAdapter.class);
            assertThat(context.getBean(LatestNotificationLookup.class)).isInstanceOf(GrpcNotificationAdapter.class);
            assertThat(context.getBean(NotificationHistoryLookup.class)).isInstanceOf(GrpcNotificationAdapter.class);
        });
    }

    @Test
    void valueIsCaseInsensitive() {
        runner.withPropertyValues("notification-client.adapter=GRPC").run(context ->
                assertThat(context.getBean(NotificationGateway.class)).isInstanceOf(GrpcNotificationAdapter.class));
    }

    @Test
    void unknownValueStopsApplicationStartup() {
        runner.withPropertyValues("notification-client.adapter=soap").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalStateException.class);
            assertThat(rootMessage(context.getStartupFailure())).contains("soap").contains("http, grpc");
        });
    }

    @Test
    void missingAdapterValueStopsApplicationStartup() {
        runner.run(context -> assertThat(context).hasFailed());
    }

    @Test
    void missingTimeoutStopsApplicationStartup() {
        new ApplicationContextRunner()
                .withUserConfiguration(NotificationClientConfig.class)
                .withPropertyValues(
                        "notification-client.adapter=http",
                        "notification-client.http.base-url=http://localhost:8081",
                        "notification-client.grpc.target=localhost:9090",
                        "notification-client.grpc.deadline=2s")
                .run(context -> assertThat(context).hasFailed());
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage();
    }
}
