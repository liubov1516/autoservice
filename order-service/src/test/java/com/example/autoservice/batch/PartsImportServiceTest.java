package com.example.autoservice.batch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PartsImportServiceTest {

    @TempDir
    Path dir;

    private JobLauncher launcher;
    private JobExplorer explorer;
    private Job job;
    private PartsImportService service;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(dir.resolve("parts.csv"), "sku,name,price,quantity\nA-1,Назва,1.00,1\n");
        launcher = mock(JobLauncher.class);
        explorer = mock(JobExplorer.class);
        job = mock(Job.class);
        service = new PartsImportService(launcher, job, explorer, new ImportFileResolver(dir));
    }

    @Test
    void startLaunchesJobWithFileNameAndContentHashAndReturnsExecutionId() throws Exception {
        when(launcher.run(any(), any())).thenReturn(new JobExecution(42L));

        long id = service.start("parts.csv", false);

        assertThat(id).isEqualTo(42L);
        ArgumentCaptor<JobParameters> captor = ArgumentCaptor.forClass(JobParameters.class);
        verify(launcher).run(any(), captor.capture());
        JobParameters parameters = captor.getValue();
        assertThat(parameters.getString("fileName")).isEqualTo("parts.csv");
        assertThat(parameters.getString("sha256")).hasSize(64);
        assertThat(parameters.getString("rerunId")).isNull();
        assertThat(parameters.getParameters().values()).allMatch(p -> p.isIdentifying());
    }

    @Test
    void allowRerunAddsUniqueIdentifyingParameter() throws Exception {
        when(launcher.run(any(), any())).thenReturn(new JobExecution(1L));

        service.start("parts.csv", true);
        service.start("parts.csv", true);

        ArgumentCaptor<JobParameters> captor = ArgumentCaptor.forClass(JobParameters.class);
        verify(launcher, org.mockito.Mockito.times(2)).run(any(), captor.capture());
        String first = captor.getAllValues().get(0).getString("rerunId");
        String second = captor.getAllValues().get(1).getString("rerunId");
        assertThat(first).isNotBlank().isNotEqualTo(second);
    }

    @Test
    void alreadyCompletedImportIsRejectedAsConflict() throws Exception {
        when(launcher.run(any(), any())).thenThrow(new JobInstanceAlreadyCompleteException("done"));

        assertThatThrownBy(() -> service.start("parts.csv", false))
                .isInstanceOf(ImportConflictException.class)
                .hasMessageContaining("allowRerun=true");
    }

    @Test
    void importThatIsStillRunningIsRejectedAsConflict() throws Exception {
        when(launcher.run(any(), any())).thenThrow(new JobExecutionAlreadyRunningException("running"));

        assertThatThrownBy(() -> service.start("parts.csv", false)).isInstanceOf(ImportConflictException.class);
    }

    @Test
    void dangerousFileNameNeverReachesTheLauncher() throws Exception {
        assertThatThrownBy(() -> service.start("../parts.csv", false)).isInstanceOf(InvalidImportFileException.class);
        assertThatThrownBy(() -> service.start("missing.csv", false)).isInstanceOf(ImportFileNotFoundException.class);

        verify(launcher, never()).run(any(), any());
        verifyNoInteractions(explorer);
    }

    @Test
    void statusReportsCountersOfTheStep() {
        JobExecution execution = new JobExecution(new JobInstance(1L, PartsImportJobConfig.JOB_NAME), 5L,
                new JobParametersBuilder().addString("fileName", "parts.csv").toJobParameters());
        execution.setStatus(BatchStatus.COMPLETED);
        execution.setExitStatus(ExitStatus.COMPLETED);
        execution.setStartTime(LocalDateTime.of(2026, 12, 3, 10, 0));
        execution.setEndTime(LocalDateTime.of(2026, 12, 3, 10, 1));
        StepExecution step = execution.createStepExecution(PartsImportJobConfig.STEP_NAME);
        step.setReadCount(5);
        step.setWriteCount(3);
        step.setFilterCount(1);
        step.setReadSkipCount(1);
        step.setProcessSkipCount(1);
        when(explorer.getJobExecution(5L)).thenReturn(execution);

        ImportStatus status = service.status(5L);

        assertThat(status.executionId()).isEqualTo(5L);
        assertThat(status.fileName()).isEqualTo("parts.csv");
        assertThat(status.status()).isEqualTo("COMPLETED");
        assertThat(status.read()).isEqualTo(5);
        assertThat(status.write()).isEqualTo(3);
        assertThat(status.filter()).isEqualTo(1);
        assertThat(status.skip()).isEqualTo(2);
        assertThat(status.readSkip()).isEqualTo(1);
        assertThat(status.processSkip()).isEqualTo(1);
    }

    @Test
    void statusOfUnknownExecutionOrOfAnotherJobIsNotFound() {
        when(explorer.getJobExecution(9L)).thenReturn(null);
        JobExecution other = new JobExecution(new JobInstance(2L, "someOtherJob"), 8L, new JobParameters());
        when(explorer.getJobExecution(8L)).thenReturn(other);

        assertThatThrownBy(() -> service.status(9L)).isInstanceOf(ImportExecutionNotFoundException.class);
        assertThatThrownBy(() -> service.status(8L)).isInstanceOf(ImportExecutionNotFoundException.class);
    }
}
