package com.example.autoservice.notification.grpc;

import com.example.autoservice.contracts.notification.CountReply;
import com.example.autoservice.contracts.notification.HistoryReply;
import com.example.autoservice.contracts.notification.NotificationLookupGrpc;
import com.example.autoservice.contracts.notification.NotificationMessage;
import com.example.autoservice.contracts.notification.OrderRequest;
import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.service.NotificationQueryService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

// Лаба №9: реалізація rpc-методів із notification.proto.
// Якщо запитаного елемента немає - повертаємо статус gRPC NOT_FOUND.
public class NotificationGrpcService extends NotificationLookupGrpc.NotificationLookupImplBase {

    private final NotificationQueryService queries;

    public NotificationGrpcService(NotificationQueryService queries) {
        this.queries = queries;
    }

    @Override
    public void countForOrder(OrderRequest request, StreamObserver<CountReply> responseObserver) {
        long count = queries.count(request.getOrderId());
        responseObserver.onNext(CountReply.newBuilder().setCount(count).build());
        responseObserver.onCompleted();
    }

    @Override
    public void latestForOrder(OrderRequest request, StreamObserver<NotificationMessage> responseObserver) {
        queries.latest(request.getOrderId()).ifPresentOrElse(
                notification -> {
                    responseObserver.onNext(toMessage(notification));
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Сповіщень по замовленню #" + request.getOrderId() + " немає")
                        .asRuntimeException()));
    }

    @Override
    public void historyForOrder(OrderRequest request, StreamObserver<HistoryReply> responseObserver) {
        HistoryReply.Builder reply = HistoryReply.newBuilder();
        queries.history(request.getOrderId()).forEach(n -> reply.addItems(toMessage(n)));
        responseObserver.onNext(reply.build());
        responseObserver.onCompleted();
    }

    private static NotificationMessage toMessage(Notification n) {
        return NotificationMessage.newBuilder()
                .setId(n.getId())
                .setOrderId(n.getOrderId())
                .setEventType(n.getEventType())
                .setMessage(n.getMessage())
                .setCreatedAt(n.getCreatedAt().toString())
                .build();
    }
}
