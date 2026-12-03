package com.example.autoservice.notification.service;

import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// Лаба №9: одна логіка читання, якою користуються і REST-контролер, і gRPC-сервіс.
@Service
public class NotificationQueryService {

    private final NotificationRepository repository;

    public NotificationQueryService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public long count(long orderId) {
        return repository.countByOrderId(orderId);
    }

    @Transactional(readOnly = true)
    public Optional<Notification> latest(long orderId) {
        return repository.findFirstByOrderIdOrderByIdDesc(orderId);
    }

    @Transactional(readOnly = true)
    public List<Notification> history(long orderId) {
        return repository.findAllByOrderIdOrderByIdAsc(orderId);
    }
}
