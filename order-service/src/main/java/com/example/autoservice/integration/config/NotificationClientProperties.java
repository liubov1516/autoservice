package com.example.autoservice.integration.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// Усі параметри клієнта беруться з application.yml (префікс notification-client).
// Значень за замовчуванням тут навмисно немає: тайм-аути мають бути задані явно в конфігурації,
// а якщо їх забули - застосунок не стартує.
@Validated
@ConfigurationProperties(prefix = "notification-client")
public class NotificationClientProperties {

    /** Який адаптер використовувати: http або grpc. */
    @NotBlank
    private String adapter;

    @Valid
    @NotNull
    private Http http = new Http();

    @Valid
    @NotNull
    private Grpc grpc = new Grpc();

    public String getAdapter() { return adapter; }
    public void setAdapter(String adapter) { this.adapter = adapter; }

    public Http getHttp() { return http; }
    public void setHttp(Http http) { this.http = http; }

    public Grpc getGrpc() { return grpc; }
    public void setGrpc(Grpc grpc) { this.grpc = grpc; }

    public static class Http {

        @NotBlank
        private String baseUrl;

        @NotNull
        private Duration connectTimeout;

        @NotNull
        private Duration readTimeout;

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public Duration getConnectTimeout() { return connectTimeout; }
        public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }

        public Duration getReadTimeout() { return readTimeout; }
        public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }
    }

    public static class Grpc {

        /** host:port gRPC-сервера. */
        @NotBlank
        private String target;

        /** Граничний час виконання кожного виклику (deadline). */
        @NotNull
        private Duration deadline;

        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }

        public Duration getDeadline() { return deadline; }
        public void setDeadline(Duration deadline) { this.deadline = deadline; }
    }
}
