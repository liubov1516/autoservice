package com.example.autoservice.notification.grpc;

import io.grpc.Server;
import org.springframework.context.SmartLifecycle;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

// Лаба №9: gRPC-сервер запускається і зупиняється разом із застосунком (Spring-життєвий цикл).
public class GrpcServerLifecycle implements SmartLifecycle {

    private final Server server;
    private volatile boolean running;

    public GrpcServerLifecycle(Server server) {
        this.server = server;
    }

    @Override
    public void start() {
        try {
            server.start();
            running = true;
        } catch (IOException e) {
            // наприклад, порт зайнятий - застосунок не має "мовчки" працювати без gRPC
            throw new IllegalStateException("Не вдалося запустити gRPC-сервер", e);
        }
    }

    @Override
    public void stop() {
        server.shutdown();
        try {
            if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                server.shutdownNow();
            }
        } catch (InterruptedException e) {
            server.shutdownNow();
            Thread.currentThread().interrupt();
        } finally {
            running = false;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
