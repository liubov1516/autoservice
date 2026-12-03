package com.example.autoservice.scheduling;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.sql.DataSource;

// Лаба №10: @Scheduled-методи + ShedLock. Інформація про блокування зберігається в БД (таблиця shedlock),
// тому з двох запущених інстансів кожне спрацювання виконає лише той, хто перший взяв замок.
// (Quartz-завдання з попередніх лаб працюють окремо, через власний JDBC job store.)
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")   // запасне значення; для завдання є своє в application.yml
public class SchedulingConfig {

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                // час береться з БД, а не з годинника інстансу: інстанси не залежать від розсинхрону годинників
                .usingDbTime()
                .build());
    }
}
