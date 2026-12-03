package com.example.autoservice.batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.JobParametersInvalidException;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRestartException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.UUID;

// Запуск імпорту та читання його статусу.
// Ідентифікуючі параметри job: fileName + sha256 вмісту. Spring Batch не дозволяє знову запустити
// ЗАВЕРШЕНИЙ екземпляр із тими самими параметрами -> 409. Для свідомого повторного запуску
// передається allowRerun=true: додається унікальний rerunId, і це вже новий екземпляр.
@Service
public class PartsImportService {

    static final String PARAM_SHA256 = "sha256";
    static final String PARAM_RERUN_ID = "rerunId";

    private final JobLauncher launcher;
    private final Job job;
    private final JobExplorer explorer;
    private final ImportFileResolver resolver;

    public PartsImportService(@Qualifier("importJobLauncher") JobLauncher launcher,
                              @Qualifier(PartsImportJobConfig.JOB_NAME) Job job,
                              JobExplorer explorer,
                              ImportFileResolver resolver) {
        this.launcher = launcher;
        this.job = job;
        this.explorer = explorer;
        this.resolver = resolver;
    }

    /** Запускає імпорт асинхронно й повертає id виконання. */
    public long start(String fileName, boolean allowRerun) {
        Path file = resolver.resolve(fileName);                       // 400 / 404, якщо ім'я небезпечне чи файлу немає
        JobParametersBuilder builder = new JobParametersBuilder()
                .addString(PartsImportJobConfig.PARAM_FILE_NAME, file.getFileName().toString(), true)
                .addString(PARAM_SHA256, resolver.sha256(file), true);
        if (allowRerun) {
            builder.addString(PARAM_RERUN_ID, UUID.randomUUID().toString(), true);
        }
        JobParameters parameters = builder.toJobParameters();
        try {
            return launcher.run(job, parameters).getId();
        } catch (JobInstanceAlreadyCompleteException e) {
            throw new ImportConflictException("Файл '" + file.getFileName() + "' з таким самим вмістом уже імпортовано. "
                    + "Для свідомого повторного запуску передайте allowRerun=true", e);
        } catch (JobExecutionAlreadyRunningException e) {
            throw new ImportConflictException("Імпорт цього файлу вже виконується", e);
        } catch (JobRestartException e) {
            throw new ImportConflictException("Імпорт цього файлу не можна перезапустити: " + e.getMessage(), e);
        } catch (JobParametersInvalidException e) {
            throw new IllegalStateException("Некоректні параметри імпорту", e);
        }
    }

    public ImportStatus status(long executionId) {
        JobExecution execution = explorer.getJobExecution(executionId);
        if (execution == null || !PartsImportJobConfig.JOB_NAME.equals(execution.getJobInstance().getJobName())) {
            throw new ImportExecutionNotFoundException(executionId);
        }
        StepExecution step = execution.getStepExecutions().stream()
                .filter(s -> PartsImportJobConfig.STEP_NAME.equals(s.getStepName()))
                .findFirst().orElse(null);
        return new ImportStatus(
                execution.getId(),
                execution.getJobParameters().getString(PartsImportJobConfig.PARAM_FILE_NAME),
                execution.getStatus().name(),
                execution.getExitStatus().getExitCode(),
                execution.getStartTime(),
                execution.getEndTime(),
                step == null ? 0 : step.getReadCount(),
                step == null ? 0 : step.getWriteCount(),
                step == null ? 0 : step.getFilterCount(),
                step == null ? 0 : step.getSkipCount(),
                step == null ? 0 : step.getReadSkipCount(),
                step == null ? 0 : step.getProcessSkipCount(),
                step == null ? 0 : step.getWriteSkipCount());
    }
}
