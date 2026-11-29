package com.example.autoservice.messaging;

import java.util.ArrayList;
import java.util.List;

// Замість справжнього RabbitMQ запам'ятовує, що саме "відправлено" - так тести бачать, чи була подія
class RecordingOrderEventSender implements OrderEventSender {

    record Sent(String routingKey, Object event) {
    }

    final List<Sent> sent = new ArrayList<>();

    @Override
    public void send(String routingKey, Object event) {
        sent.add(new Sent(routingKey, event));
    }

    void clear() {
        sent.clear();
    }
}
