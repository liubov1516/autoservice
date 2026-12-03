package com.example.autoservice.integration.config;

import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.grpc.GrpcNotificationAdapter;
import com.example.autoservice.integration.http.HttpNotificationAdapter;
import com.example.autoservice.integration.http.NotificationHttpClientFactory;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;

// Єдине місце, де вибирається адаптер: за властивістю notification-client.adapter (http | grpc).
// Невідоме значення -> виняток під час створення біна -> застосунок НЕ стартує
// (а не "мовчки" обирає якийсь адаптер).
@Configuration
@EnableConfigurationProperties(NotificationClientProperties.class)
public class NotificationClientConfig {

    // Лаба №10: це "сирий" адаптер (HTTP або gRPC). Його огортає декоратор ResilientNotificationGateway
    // (@Primary), тож решта коду отримує вже захищену версію, а цей бін - лише як delegate декоратора.
    @Bean
    NotificationGateway rawNotificationGateway(NotificationClientProperties properties) {
        String adapter = properties.getAdapter().trim().toLowerCase(Locale.ROOT);
        return switch (adapter) {
            case "http" -> new HttpNotificationAdapter(NotificationHttpClientFactory.create(properties.getHttp()));
            case "grpc" -> new GrpcNotificationAdapter(createChannel(properties.getGrpc()),
                    properties.getGrpc().getDeadline());
            default -> throw new IllegalStateException("Невідоме значення notification-client.adapter='"
                    + properties.getAdapter() + "'. Допустимі значення: http, grpc");
        };
    }

    // plaintext - сервіси спілкуються всередині довіреної мережі (локально / Docker compose)
    private static ManagedChannel createChannel(NotificationClientProperties.Grpc grpc) {
        return ManagedChannelBuilder.forTarget(grpc.getTarget()).usePlaintext().build();
    }
}
