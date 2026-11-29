package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.repository.NotificationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Через цей ендпоінт видно результат обробки подій: збережені сповіщення (найновіші зверху)
@RestController
@RequestMapping("/api/notifications")
public class StoredNotificationController {

    private final NotificationRepository repository;

    public StoredNotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<NotificationResponse> list() {
        return repository.findAllByOrderByIdDesc().stream().map(NotificationResponse::from).toList();
    }
}
