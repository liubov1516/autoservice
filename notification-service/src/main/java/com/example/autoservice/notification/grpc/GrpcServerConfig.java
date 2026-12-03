package com.example.autoservice.notification.grpc;

import com.example.autoservice.notification.service.NotificationQueryService;
import io.grpc.ServerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Лаба №9: за замовчуванням gRPC-сервер ВИМКНЕНИЙ. Вмикається властивістю notification.grpc.enabled=true,
// порт береться з notification.grpc.port (див. application.yml).
@Configuration
@ConditionalOnProperty(prefix = "notification.grpc", name = "enabled", havingValue = "true")
public class GrpcServerConfig {

    @Bean
    NotificationGrpcService notificationGrpcService(NotificationQueryService queries) {
        return new NotificationGrpcService(queries);
    }

    @Bean
    GrpcServerLifecycle grpcServerLifecycle(NotificationGrpcService service,
                                            @Value("${notification.grpc.port}") int port) {
        return new GrpcServerLifecycle(ServerBuilder.forPort(port).addService(service).build());
    }
}
