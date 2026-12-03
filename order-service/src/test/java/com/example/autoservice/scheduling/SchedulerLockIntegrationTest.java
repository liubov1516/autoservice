package com.example.autoservice.scheduling;

import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

// Два "інстанси" = два незалежні провайдери замків, що працюють з ОДНІЄЮ таблицею shedlock в БД.
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SchedulerLockIntegrationTest {

    private static final String LOCK = OrderReportJob.LOCK_NAME;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepareTable() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS shedlock (name VARCHAR(64) NOT NULL, "
                + "lock_until TIMESTAMP(3) NOT NULL, locked_at TIMESTAMP(3) NOT NULL, "
                + "locked_by VARCHAR(255) NOT NULL, PRIMARY KEY (name))");
        jdbc.execute("DELETE FROM shedlock");
    }

    private LockingTaskExecutor instance() {
        LockProvider provider = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .build()
        );

        return new DefaultLockingTaskExecutor(provider);
    }

    private static LockConfiguration config(Duration atLeast) {
        return new LockConfiguration(Instant.now(), LOCK, Duration.ofSeconds(30), atLeast);
    }

    @Test
    void secondInstanceDoesNotRunWhileFirstHoldsTheLock() {
        LockProvider providerA = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .build()
        );

        LockProvider providerB = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .build()
        );

        var firstLock = providerA.lock(config(Duration.ZERO));
        var secondLock = providerB.lock(config(Duration.ZERO));

        assertThat(firstLock).isPresent();
        assertThat(secondLock).isEmpty();

        firstLock.get().unlock();
    }

    @Test
    void lockAtLeastForKeepsSecondInstanceOutRightAfterFirstFinished() {
        LockingTaskExecutor instanceA = instance();
        LockingTaskExecutor instanceB = instance();
        AtomicInteger runs = new AtomicInteger();

        instanceA.executeWithLock((Runnable) runs::incrementAndGet, config(Duration.ofSeconds(5)));
        // A уже завершив, але замок тримається ще lockAtLeastFor - B не виконує
        instanceB.executeWithLock((Runnable) runs::incrementAndGet, config(Duration.ofSeconds(5)));

        assertThat(runs).hasValue(1);
    }

    @Test
    void lockIsReleasedAfterwardsSoNextRunCanHappenOnAnyInstance() {
        LockingTaskExecutor instanceA = instance();
        LockingTaskExecutor instanceB = instance();
        AtomicInteger runs = new AtomicInteger();

        instanceA.executeWithLock((Runnable) runs::incrementAndGet, config(Duration.ZERO));
        instanceB.executeWithLock((Runnable) runs::incrementAndGet, config(Duration.ZERO));

        assertThat(runs).hasValue(2);
    }
}
