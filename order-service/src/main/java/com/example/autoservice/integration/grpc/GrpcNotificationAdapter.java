package com.example.autoservice.integration.grpc;

import com.example.autoservice.contracts.notification.CountReply;
import com.example.autoservice.contracts.notification.HistoryReply;
import com.example.autoservice.contracts.notification.NotificationLookupGrpc;
import com.example.autoservice.contracts.notification.NotificationMessage;
import com.example.autoservice.contracts.notification.OrderRequest;
import com.example.autoservice.integration.NotificationGateway;
import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.beans.factory.DisposableBean;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

// Адаптер №2 до тих самих портів: ходить у notification-service по gRPC.
// Для КОЖНОГО виклику встановлюється deadline (значення з конфігурації).
public class GrpcNotificationAdapter implements NotificationGateway, DisposableBean {

    private final ManagedChannel channel;
    private final NotificationLookupGrpc.NotificationLookupBlockingStub stub;
    private final Duration deadline;

    public GrpcNotificationAdapter(ManagedChannel channel, Duration deadline) {
        this.channel = channel;
        this.stub = NotificationLookupGrpc.newBlockingStub(channel);
        this.deadline = deadline;
    }

    @Override
    public long countForOrder(long orderId) {
        CountReply reply = call("кількість сповіщень", orderId, s -> s.countForOrder(request(orderId)));
        return reply.getCount();
    }

    @Override
    public NotificationInfo latestForOrder(long orderId) {
        return toInfo(call("останнє сповіщення", orderId, s -> s.latestForOrder(request(orderId))));
    }

    @Override
    public List<NotificationInfo> historyForOrder(long orderId) {
        HistoryReply reply = call("історія сповіщень", orderId, s -> s.historyForOrder(request(orderId)));
        return reply.getItemsList().stream().map(GrpcNotificationAdapter::toInfo).toList();
    }

    private <T> T call(String action, long orderId,
                       Function<NotificationLookupGrpc.NotificationLookupBlockingStub, T> request) {
        try {
            // deadline рахується від моменту виклику, тому stub із ним створюється щоразу
            return request.apply(stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS));
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new NotificationNotFoundException(
                        "notification-service: " + action + " по замовленню #" + orderId + " не знайдено", e);
            }
            // UNAVAILABLE, DEADLINE_EXCEEDED, INTERNAL, UNKNOWN... - усе, що не NOT_FOUND
            throw new NotificationServiceUnavailableException("notification-service (gRPC) недоступний ("
                    + e.getStatus().getCode() + "): " + action + ", замовлення #" + orderId, e);
        }
    }

    private static OrderRequest request(long orderId) {
        return OrderRequest.newBuilder().setOrderId(orderId).build();
    }

    private static NotificationInfo toInfo(NotificationMessage m) {
        return new NotificationInfo(m.getId(), m.getOrderId(), m.getEventType(), m.getMessage(),
                LocalDateTime.parse(m.getCreatedAt()));
    }

    // викликається Spring при зупинці застосунку: закриваємо канал
    @Override
    public void destroy() throws InterruptedException {
        channel.shutdown();
        if (!channel.awaitTermination(5, TimeUnit.SECONDS)) {
            channel.shutdownNow();
        }
    }
}
