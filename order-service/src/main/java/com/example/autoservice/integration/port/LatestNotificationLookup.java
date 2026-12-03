package com.example.autoservice.integration.port;

import com.example.autoservice.integration.NotificationInfo;

// Порт №2: останнє сповіщення по замовленню.
public interface LatestNotificationLookup {

    /** @throws com.example.autoservice.integration.error.NotificationNotFoundException якщо сповіщень немає */
    NotificationInfo latestForOrder(long orderId);
}
