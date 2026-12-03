package com.example.autoservice.integration.http;

import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// Перевіряємо адаптер на "підмінному" HTTP-сервері: шляхи, мапінг відповіді та перетворення помилок.
class HttpNotificationAdapterTest {

    private static final String BASE = "http://notification-service";

    private MockRestServiceServer server;
    private HttpNotificationAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new HttpNotificationAdapter(NotificationHttpClientFactory.create(builder.build()));
    }

    @Test
    void countForOrderCallsCountEndpointAndReturnsNumber() {
        server.expect(requestTo(BASE + "/api/notifications/orders/5/count"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"orderId\":5,\"count\":3}", MediaType.APPLICATION_JSON));

        assertThat(adapter.countForOrder(5)).isEqualTo(3);
        server.verify();
    }

    @Test
    void latestForOrderMapsJsonToDomainModelAndIgnoresUnknownFields() {
        String json = """
                {"id":7,"eventId":"5b7f7a2e-0c45-4a5e-8f3c-0d3f2d1c9a11","orderId":5,
                 "eventType":"ORDER_CREATED","message":"Замовлення #5 створено","createdAt":"2026-11-01T12:00:00"}
                """;
        server.expect(requestTo(BASE + "/api/notifications/orders/5/latest"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        NotificationInfo info = adapter.latestForOrder(5);

        assertThat(info.id()).isEqualTo(7L);
        assertThat(info.orderId()).isEqualTo(5L);
        assertThat(info.eventType()).isEqualTo("ORDER_CREATED");
        assertThat(info.createdAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 12, 0));
    }

    @Test
    void historyForOrderReturnsListInGivenOrder() {
        String json = """
                [{"id":1,"orderId":5,"eventType":"ORDER_CREATED","message":"a","createdAt":"2026-11-01T12:00:00"},
                 {"id":2,"orderId":5,"eventType":"ORDER_DELETED","message":"b","createdAt":"2026-11-02T12:00:00"}]
                """;
        server.expect(requestTo(BASE + "/api/notifications/orders/5/history"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        List<NotificationInfo> history = adapter.historyForOrder(5);

        assertThat(history).extracting(NotificationInfo::eventType).containsExactly("ORDER_CREATED", "ORDER_DELETED");
    }

    @Test
    void http404BecomesNotFoundException() {
        server.expect(requestTo(BASE + "/api/notifications/orders/99/latest"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> adapter.latestForOrder(99))
                .isInstanceOf(NotificationNotFoundException.class);
    }

    @Test
    void http500BecomesUnavailableException() {
        server.expect(requestTo(BASE + "/api/notifications/orders/5/count"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    @Test
    void http503BecomesUnavailableException() {
        server.expect(requestTo(BASE + "/api/notifications/orders/5/history"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> adapter.historyForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    @Test
    void otherClientErrorsAreAlsoUnavailableNotNotFound() {
        server.expect(requestTo(BASE + "/api/notifications/orders/5/count"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    @Test
    void emptyBodyBecomesUnavailableException() {
        server.expect(requestTo(BASE + "/api/notifications/orders/5/latest"))
                .andRespond(withStatus(HttpStatus.OK));

        assertThatThrownBy(() -> adapter.latestForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }
}
