package com.example.autoservice.notification.controller;

import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.notification.async.OrderNotificationOrchestrator;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// Ендпоінт сервісу сповіщень. Раніше замовлення читалося з БД за id, а тепер сервіс незалежний
// від order-service і отримує дані замовлення (спільний DTO з модуля common) прямо в тілі запиту.
// Запускає два незалежні повільні сповіщення, чекає результат з обмеженим тайм-аутом
// і явно обробляє переповнення виконавця замість випадкової помилки 500.
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final OrderNotificationOrchestrator orchestrator;

    public NotificationController(OrderNotificationOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    // produces із charset=UTF-8, щоб українські повідомлення завжди читалися коректно
    @PostMapping(value = "/orders", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> notifyAboutOrder(@RequestBody RepairOrderDto order) {
        try {
            CompletableFuture<String> future = orchestrator.notifyAboutNewOrder(order);
            String result = future.get(3, TimeUnit.SECONDS); // очікування завжди обмежене в часі
            return ResponseEntity.ok(result);
        } catch (TaskRejectedException e) {
            // явне рішення щодо переповнення виконавця - зрозуміла відповідь, а не випадкова 500
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Сервіс сповіщень перевантажений, спробуйте пізніше");
        } catch (TimeoutException e) {
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body("Сповіщення ще обробляються, перевірте статус пізніше");
        } catch (ExecutionException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Не вдалося обробити сповіщення: " + e.getCause().getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Операцію перервано");
        }
    }
}
