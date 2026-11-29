package com.example.autoservice.messaging;

// Відправка події в брокер. Інтерфейс потрібен, щоб тести могли підмінити RabbitMQ записувачем.
public interface OrderEventSender {

    void send(String routingKey, Object event);
}
