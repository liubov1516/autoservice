package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.service.NotificationQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Лаба №9: REST-варіант тих самих трьох дій, що є й у gRPC (NotificationLookup).
@RestController
@RequestMapping("/api/notifications/orders/{orderId}")
public class NotificationLookupController {

    private final NotificationQueryService queries;

    public NotificationLookupController(NotificationQueryService queries) {
        this.queries = queries;
    }

    @GetMapping("/count")
    public NotificationCountResponse count(@PathVariable("orderId") Long orderId) {
        return new NotificationCountResponse(orderId, queries.count(orderId));
    }

    // 404, якщо сповіщень по замовленню ще немає (у gRPC це статус NOT_FOUND)
    @GetMapping("/latest")
    public NotificationResponse latest(@PathVariable("orderId") Long orderId) {
        return queries.latest(orderId)
                .map(NotificationResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Сповіщень по замовленню #" + orderId + " немає"));
    }

    @GetMapping("/history")
    public List<NotificationResponse> history(@PathVariable("orderId") Long orderId) {
        return queries.history(orderId).stream().map(NotificationResponse::from).toList();
    }
}
