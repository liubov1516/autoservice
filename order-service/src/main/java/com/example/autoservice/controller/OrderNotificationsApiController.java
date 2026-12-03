package com.example.autoservice.controller;

import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.service.OrderNotificationsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Лаба №9: дані про сповіщення належать notification-service; тут вони доступні через порти.
// Шлях /api/** захищений JWT (див. SecurityConfig).
@RestController
@RequestMapping("/api/orders/{orderId}/notifications")
public class OrderNotificationsApiController {

    public record NotificationCount(Long orderId, long count) {
    }

    private final OrderNotificationsService service;

    public OrderNotificationsApiController(OrderNotificationsService service) {
        this.service = service;
    }

    @GetMapping("/count")
    public NotificationCount count(@PathVariable("orderId") Long orderId) {
        return new NotificationCount(orderId, service.count(orderId));
    }

    @GetMapping("/latest")
    public NotificationInfo latest(@PathVariable("orderId") Long orderId) {
        return service.latest(orderId);
    }

    @GetMapping("/history")
    public List<NotificationInfo> history(@PathVariable("orderId") Long orderId) {
        return service.history(orderId);
    }
}
