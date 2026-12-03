package com.example.autoservice.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

// Імпорт виконується з ВЛАСНИМ identity: на час роботи job у SecurityContext потоку кладемо користувача
// parts-import.identity (напр. "parts-import-job"). Тому AuditorAware і Envers бачать автором імпорт,
// а не адміністратора, який його запустив (його контекст у фоновий потік не передається).
@Component
public class ImportIdentityJobListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(ImportIdentityJobListener.class);

    private final PartsImportProperties properties;

    public ImportIdentityJobListener(PartsImportProperties properties) {
        this.properties = properties;
    }

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                properties.getIdentity(), null, List.of(new SimpleGrantedAuthority("ROLE_IMPORT"))));
        SecurityContextHolder.setContext(context);
        log.info("Імпорт #{} розпочато від імені '{}'", jobExecution.getId(), properties.getIdentity());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        try {
            for (StepExecution step : jobExecution.getStepExecutions()) {
                log.info("Імпорт #{} завершено зі статусом {}: прочитано={}, записано={}, відфільтровано={}, пропущено={}",
                        jobExecution.getId(), jobExecution.getStatus(), step.getReadCount(), step.getWriteCount(),
                        step.getFilterCount(), step.getSkipCount());
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
