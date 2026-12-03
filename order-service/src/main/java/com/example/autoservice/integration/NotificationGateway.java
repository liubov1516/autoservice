package com.example.autoservice.integration;

import com.example.autoservice.integration.port.LatestNotificationLookup;
import com.example.autoservice.integration.port.NotificationCountLookup;
import com.example.autoservice.integration.port.NotificationHistoryLookup;

// Усі три порти разом: це те, що реалізує кожен адаптер (HTTP або gRPC).
// Решта коду залежить лише від вузьких портів, а не від цього інтерфейсу чи конкретного адаптера.
public interface NotificationGateway extends NotificationCountLookup, LatestNotificationLookup, NotificationHistoryLookup {
}
