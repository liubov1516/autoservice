package com.example.autoservice.integration.grpc;

import com.example.autoservice.contracts.notification.CountReply;
import com.example.autoservice.contracts.notification.HistoryReply;
import com.example.autoservice.contracts.notification.NotificationLookupGrpc;
import com.example.autoservice.contracts.notification.NotificationMessage;
import com.example.autoservice.contracts.notification.OrderRequest;
import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Адаптер перевіряється на справжньому gRPC-сервері (in-process транспорт), який ми "програмуємо" в тесті.
class GrpcNotificationAdapterTest {

    private Server server;
    private ManagedChannel channel;

    @AfterEach
    void tearDown() throws Exception {
        if (channel != null) {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
        if (server != null) {
            server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void countForOrderReturnsNumber() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(new NotificationLookupGrpc.NotificationLookupImplBase() {
            @Override
            public void countForOrder(OrderRequest request, StreamObserver<CountReply> observer) {
                observer.onNext(CountReply.newBuilder().setCount(request.getOrderId() * 10).build());
                observer.onCompleted();
            }
        }, Duration.ofSeconds(2));

        assertThat(adapter.countForOrder(5)).isEqualTo(50);
    }

    @Test
    void latestForOrderMapsProtobufToDomainModel() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(new NotificationLookupGrpc.NotificationLookupImplBase() {
            @Override
            public void latestForOrder(OrderRequest request, StreamObserver<NotificationMessage> observer) {
                observer.onNext(message(7, request.getOrderId(), "ORDER_CREATED", "2026-11-01T12:00:00"));
                observer.onCompleted();
            }
        }, Duration.ofSeconds(2));

        NotificationInfo info = adapter.latestForOrder(5);

        assertThat(info.id()).isEqualTo(7L);
        assertThat(info.orderId()).isEqualTo(5L);
        assertThat(info.eventType()).isEqualTo("ORDER_CREATED");
        assertThat(info.createdAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 12, 0));
    }

    @Test
    void historyForOrderReturnsListInGivenOrder() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(new NotificationLookupGrpc.NotificationLookupImplBase() {
            @Override
            public void historyForOrder(OrderRequest request, StreamObserver<HistoryReply> observer) {
                observer.onNext(HistoryReply.newBuilder()
                        .addItems(message(1, 5, "ORDER_CREATED", "2026-11-01T12:00:00"))
                        .addItems(message(2, 5, "ORDER_DELETED", "2026-11-02T12:00:00"))
                        .build());
                observer.onCompleted();
            }
        }, Duration.ofSeconds(2));

        List<NotificationInfo> history = adapter.historyForOrder(5);

        assertThat(history).extracting(NotificationInfo::eventType).containsExactly("ORDER_CREATED", "ORDER_DELETED");
    }

    @Test
    void notFoundStatusBecomesNotFoundException() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(failingWith(Status.NOT_FOUND), Duration.ofSeconds(2));

        assertThatThrownBy(() -> adapter.latestForOrder(99))
                .isInstanceOf(NotificationNotFoundException.class);
    }

    @Test
    void anyOtherStatusBecomesUnavailableException() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(failingWith(Status.INTERNAL), Duration.ofSeconds(2));

        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
        assertThatThrownBy(() -> adapter.historyForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    @Test
    void exceededDeadlineBecomesUnavailableException() throws Exception {
        GrpcNotificationAdapter adapter = adapterWith(new NotificationLookupGrpc.NotificationLookupImplBase() {
            @Override
            public void countForOrder(OrderRequest request, StreamObserver<CountReply> observer) {
                try {
                    Thread.sleep(1500); // довше за deadline
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                observer.onNext(CountReply.newBuilder().setCount(1).build());
                observer.onCompleted();
            }
        }, Duration.ofMillis(200));

        long started = System.nanoTime();
        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        assertThat(elapsedMs).isLessThan(1200);
    }

    @Test
    void missingServerBecomesUnavailableException() {
        channel = InProcessChannelBuilder.forName("no-such-server-" + System.nanoTime()).build();
        GrpcNotificationAdapter adapter = new GrpcNotificationAdapter(channel, Duration.ofSeconds(1));

        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    private GrpcNotificationAdapter adapterWith(NotificationLookupGrpc.NotificationLookupImplBase service,
                                                Duration deadline) throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).addService(service).build().start();
        channel = InProcessChannelBuilder.forName(name).build();
        return new GrpcNotificationAdapter(channel, deadline);
    }

    private static NotificationLookupGrpc.NotificationLookupImplBase failingWith(Status status) {
        return new NotificationLookupGrpc.NotificationLookupImplBase() {
            @Override
            public void countForOrder(OrderRequest request, StreamObserver<CountReply> observer) {
                observer.onError(status.asRuntimeException());
            }

            @Override
            public void latestForOrder(OrderRequest request, StreamObserver<NotificationMessage> observer) {
                observer.onError(status.asRuntimeException());
            }

            @Override
            public void historyForOrder(OrderRequest request, StreamObserver<HistoryReply> observer) {
                observer.onError(status.asRuntimeException());
            }
        };
    }

    private static NotificationMessage message(long id, long orderId, String type, String createdAt) {
        return NotificationMessage.newBuilder().setId(id).setOrderId(orderId).setEventType(type)
                .setMessage("текст").setCreatedAt(createdAt).build();
    }
}
