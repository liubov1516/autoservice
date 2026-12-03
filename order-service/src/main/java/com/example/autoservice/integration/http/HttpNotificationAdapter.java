package com.example.autoservice.integration.http;

import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

// Адаптер №1 до портів: ходить у notification-service по HTTP.
// Усі винятки RestClient (RestClientException та нащадки) перетворюються на наші власні -
// далі по коду вони не просочуються.
public class HttpNotificationAdapter implements NotificationGateway {

    private final NotificationHttpApi api;

    public HttpNotificationAdapter(NotificationHttpApi api) {
        this.api = api;
    }

    @Override
    public long countForOrder(long orderId) {
        NotificationCountHttpResponse response = call("кількість сповіщень", orderId, () -> api.count(orderId));
        return requireBody(response, "count", orderId).count();
    }

    @Override
    public NotificationInfo latestForOrder(long orderId) {
        NotificationHttpResponse response = call("останнє сповіщення", orderId, () -> api.latest(orderId));
        return toInfo(requireBody(response, "latest", orderId));
    }

    @Override
    public List<NotificationInfo> historyForOrder(long orderId) {
        List<NotificationHttpResponse> response = call("історія сповіщень", orderId, () -> api.history(orderId));
        return requireBody(response, "history", orderId).stream().map(HttpNotificationAdapter::toInfo).toList();
    }

    private <T> T call(String action, long orderId, Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotificationNotFoundException(
                    "notification-service: " + action + " по замовленню #" + orderId + " не знайдено", e);
        } catch (RestClientException e) {
            // з'єднання відмовлено, тайм-аут, 5xx, будь-який інший статус 4xx
            throw new NotificationServiceUnavailableException(
                    "notification-service (HTTP) недоступний: " + action + ", замовлення #" + orderId, e);
        }
    }

    private static <T> T requireBody(T body, String what, long orderId) {
        if (body == null) {
            throw new NotificationServiceUnavailableException(
                    "notification-service (HTTP) повернув порожню відповідь: " + what + ", замовлення #" + orderId);
        }
        return body;
    }

    private static NotificationInfo toInfo(NotificationHttpResponse r) {
        return new NotificationInfo(r.id(), r.orderId(), r.eventType(), r.message(), r.createdAt());
    }
}
