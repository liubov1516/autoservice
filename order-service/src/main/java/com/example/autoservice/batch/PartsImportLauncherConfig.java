package com.example.autoservice.batch;

import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

// Асинхронний launcher: job запускається в окремому потоці, а REST-запит одразу отримує 202 та id виконання.
@Configuration
public class PartsImportLauncherConfig {

    @Bean
    @Primary
    public JobLauncher importJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        launcher.setTaskExecutor(new SimpleAsyncTaskExecutor("parts-import-"));
        launcher.afterPropertiesSet();
        return launcher;
    }
}
