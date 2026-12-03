package com.example.autoservice.notification.grpc;

import com.example.autoservice.contracts.notification.CountReply;
import com.example.autoservice.contracts.notification.HistoryReply;
import com.example.autoservice.contracts.notification.NotificationLookupGrpc;
import com.example.autoservice.contracts.notification.NotificationMessage;
import com.example.autoservice.contracts.notification.OrderRequest;
import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.service.NotificationQueryService;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Справжні gRPC-виклики через in-process транспорт (мережа і порти не потрібні).
class NotificationGrpcServiceTest {

    private NotificationQueryService queries;
    private Server server;
    private ManagedChannel channel;
    private NotificationLookupGrpc.NotificationLookupBlockingStub stub;

    @BeforeEach
    void setUp() throws Exception {
        queries = mock(NotificationQueryService.class);
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor()
                .addService(new NotificationGrpcService(queries)).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        stub = NotificationLookupGrpc.newBlockingStub(channel);
    }

    @AfterEach
    void tearDown() throws Exception {
        channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    @Test
    void countForOrderReturnsCount() {
        when(queries.count(5L)).thenReturn(4L);

        CountReply reply = stub.countForOrder(OrderRequest.newBuilder().setOrderId(5).build());

        assertThat(reply.getCount()).isEqualTo(4);
    }

    @Test
    void latestForOrderReturnsMappedNotification() {
        when(queries.latest(5L)).thenReturn(Optional.of(sample(5L, "ORDER_CREATED")));

        NotificationMessage reply = stub.latestForOrder(OrderRequest.newBuilder().setOrderId(5).build());

        assertThat(reply.getOrderId()).isEqualTo(5);
        assertThat(reply.getEventType()).isEqualTo("ORDER_CREATED");
        assertThat(reply.getCreatedAt()).isEqualTo("2026-11-01T12:00");
    }

    @Test
    void latestForOrderReturnsNotFoundStatusWhenNothingExists() {
        when(queries.latest(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stub.latestForOrder(OrderRequest.newBuilder().setOrderId(99).build()))
                .isInstanceOfSatisfying(StatusRuntimeException.class,
                        e -> assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.NOT_FOUND));
    }

    @Test
    void historyForOrderReturnsAllItemsInGivenOrder() {
        when(queries.history(5L)).thenReturn(List.of(sample(5L, "ORDER_CREATED"), sample(5L, "ORDER_DELETED")));

        HistoryReply reply = stub.historyForOrder(OrderRequest.newBuilder().setOrderId(5).build());

        assertThat(reply.getItemsList()).extracting(NotificationMessage::getEventType)
                .containsExactly("ORDER_CREATED", "ORDER_DELETED");
    }

    @Test
    void historyForOrderIsEmptyWhenNothingExists() {
        when(queries.history(99L)).thenReturn(List.of());

        assertThat(stub.historyForOrder(OrderRequest.newBuilder().setOrderId(99).build()).getItemsList()).isEmpty();
    }

    private static Notification sample(Long orderId, String type) {
        // id сутності генерує БД; у тесті без БД задаємо його вручну (інакше setId(null) у builder дав би NPE)
        Notification n = new Notification(UUID.randomUUID(), orderId, type, "Замовлення #" + orderId,
                LocalDateTime.of(2026, 11, 1, 12, 0));
        org.springframework.test.util.ReflectionTestUtils.setField(n, "id", 1L);
        return n;
    }
}
