package com.example.autoservice.scheduling;

import com.example.autoservice.service.RepairOrderService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

// Лаба №10: періодичний звіт про кількість замовлень за статусами.
// @Scheduled запускає метод на КОЖНОМУ інстансі, а @SchedulerLock пропускає лише одного:
//  - lockAtMostFor  - скільки максимум тримати замок (якщо інстанс "помер" посеред роботи);
//  - lockAtLeastFor - мінімальний час тримання замка: інстанс, що спрацював із запізненням,
//                     не виконає завдання вдруге одразу після першого.
// Усі часові параметри - в application.yml (scheduled.order-report.*).
@Component
public class OrderReportJob {

    public static final String LOCK_NAME = "orderReportJob";

    private static final Logger log = LoggerFactory.getLogger(OrderReportJob.class);

    private final RepairOrderService orders;
    private final String port;

    public OrderReportJob(RepairOrderService orders, @Value("${server.port:8080}") String port) {
        this.orders = orders;
        this.port = port;
    }

    @Scheduled(fixedRateString = "${scheduled.order-report.fixed-rate}",
            initialDelayString = "${scheduled.order-report.initial-delay}")
    @SchedulerLock(name = LOCK_NAME,
            lockAtMostFor = "${scheduled.order-report.lock-at-most-for}",
            lockAtLeastFor = "${scheduled.order-report.lock-at-least-for}")
    public void run() {
        Map<String, Long> stats = orders.stats();
        // за цим рядком у логах видно, який саме інстанс (pid, порт) виконав завдання
        log.info("[ShedLock] Звіт про замовлення виконано на інстансі pid={}, port={}: {}",
                ProcessHandle.current().pid(), port, stats);
    }
}
