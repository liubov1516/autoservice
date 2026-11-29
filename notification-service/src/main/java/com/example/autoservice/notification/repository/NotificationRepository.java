package com.example.autoservice.notification.repository;

import com.example.autoservice.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // чи подію з таким ідентифікатором уже оброблено
    boolean existsByEventId(UUID eventId);

    List<Notification> findAllByOrderByIdDesc();
}
