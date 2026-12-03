package com.example.autoservice.service;

import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.port.LatestNotificationLookup;
import com.example.autoservice.integration.port.NotificationCountLookup;
import com.example.autoservice.integration.port.NotificationHistoryLookup;
import org.springframework.stereotype.Service;

import java.util.List;

// Використовує ТІЛЬКИ порти: не знає, чи дані приходять по HTTP, чи по gRPC.
// Спершу перевіряємо, що замовлення існує (його дані належать цьому сервісу), потім питаємо notification-service.
@Service
public class OrderNotificationsService {

    private final RepairOrderService orders;
    private final NotificationCountLookup counts;
    private final LatestNotificationLookup latest;
    private final NotificationHistoryLookup history;

    public OrderNotificationsService(RepairOrderService orders,
                                     NotificationCountLookup counts,
                                     LatestNotificationLookup latest,
                                     NotificationHistoryLookup history) {
        this.orders = orders;
        this.counts = counts;
        this.latest = latest;
        this.history = history;
    }

    public long count(Long orderId) {
        orders.findById(orderId);
        return counts.countForOrder(orderId);
    }

    public NotificationInfo latest(Long orderId) {
        orders.findById(orderId);
        return latest.latestForOrder(orderId);
    }

    public List<NotificationInfo> history(Long orderId) {
        orders.findById(orderId);
        return history.historyForOrder(orderId);
    }
}
