package com.example.autoservice.integration.http;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

// Декларативний HTTP-клієнт (Spring HTTP Interface, @HttpExchange): реалізацію створює Spring під час виконання.
// Шляхи відповідають NotificationLookupController у notification-service.
@HttpExchange("/api/notifications/orders")
public interface NotificationHttpApi {

    @GetExchange("/{orderId}/count")
    NotificationCountHttpResponse count(@PathVariable("orderId") long orderId);

    @GetExchange("/{orderId}/latest")
    NotificationHttpResponse latest(@PathVariable("orderId") long orderId);

    @GetExchange("/{orderId}/history")
    List<NotificationHttpResponse> history(@PathVariable("orderId") long orderId);
}
