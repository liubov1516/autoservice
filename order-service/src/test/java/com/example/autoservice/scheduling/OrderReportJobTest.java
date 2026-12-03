package com.example.autoservice.scheduling;

import com.example.autoservice.service.RepairOrderService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderReportJobTest {

    @Test
    void runAsksServiceForStatistics() {
        RepairOrderService orders = mock(RepairOrderService.class);
        when(orders.stats()).thenReturn(Map.of("NEW", 2L));

        new OrderReportJob(orders, "8080").run();

        verify(orders).stats();
    }

    @Test
    void scheduledMethodIsProtectedByShedLockWithConfigurablePlaceholders() throws Exception {
        var method = OrderReportJob.class.getMethod("run");

        Scheduled scheduled = method.getAnnotation(Scheduled.class);
        SchedulerLock lock = method.getAnnotation(SchedulerLock.class);

        assertThat(scheduled).isNotNull();
        assertThat(lock).isNotNull();
        assertThat(lock.name()).isEqualTo(OrderReportJob.LOCK_NAME);
        // жодних числових констант у коді - лише посилання на application.yml
        assertThat(scheduled.fixedRateString()).startsWith("${");
        assertThat(lock.lockAtMostFor()).startsWith("${");
        assertThat(lock.lockAtLeastFor()).startsWith("${");
    }
}
