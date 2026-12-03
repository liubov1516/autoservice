package com.example.autoservice.integration.port;

import com.example.autoservice.integration.NotificationInfo;

import java.util.List;

// Порт №3: уся історія сповіщень по замовленню (від старих до нових).
public interface NotificationHistoryLookup {

    List<NotificationInfo> historyForOrder(long orderId);
}
