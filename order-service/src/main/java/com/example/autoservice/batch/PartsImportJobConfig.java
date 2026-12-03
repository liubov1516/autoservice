package com.example.autoservice.batch;

import com.example.autoservice.entity.SparePart;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.database.builder.JpaItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

// Chunk-oriented job імпорту CSV: reader -> processor -> writer. Розмір chunk і ліміт skip - з конфігурації.
// Метадані Spring Batch (BATCH_*) створює Liquibase (009-spring-batch-schema), а не Spring Boot.
@Configuration
@EnableConfigurationProperties(PartsImportProperties.class)
public class PartsImportJobConfig {

    public static final String JOB_NAME = "importPartsJob";
    public static final String STEP_NAME = "importPartsStep";
    public static final String PARAM_FILE_NAME = "fileName";

    // Reader: CSV з заголовком (перший рядок пропускається). Файл береться з параметра job за ІМЕНЕМ
    // і ще раз перевіряється ImportFileResolver (другий рівень захисту від path traversal).
    @Bean
    @StepScope
    public FlatFileItemReader<PartCsvRow> partsReader(
            @Value("#{jobParameters['" + PARAM_FILE_NAME + "']}") String fileName,
            ImportFileResolver resolver) {
        return new FlatFileItemReaderBuilder<PartCsvRow>()
                .name("partsCsvReader")
                .resource(new FileSystemResource(resolver.resolve(fileName)))
                .encoding("UTF-8")
                .linesToSkip(1)
                .lineMapper(new PartCsvLineMapper())
                .build();
    }

    // Writer: JPA, тож спрацьовують Spring Data auditing (хто/коли) і Envers (ревізії).
    @Bean
    public JpaItemWriter<SparePart> partsWriter(EntityManagerFactory entityManagerFactory) {
        return new JpaItemWriterBuilder<SparePart>()
                .entityManagerFactory(entityManagerFactory)
                .build();
    }

    @Bean(name = STEP_NAME)
    public Step importPartsStep(JobRepository jobRepository,
                                PlatformTransactionManager transactionManager,
                                FlatFileItemReader<PartCsvRow> partsReader,
                                PartImportProcessor processor,
                                JpaItemWriter<SparePart> partsWriter,
                                PartsImportSkipListener skipListener,
                                PartsImportProperties properties) {
        return new StepBuilder(STEP_NAME, jobRepository)
                .<PartCsvRow, SparePart>chunk(properties.getChunkSize(), transactionManager)
                .reader(partsReader)
                .processor(processor)
                .writer(partsWriter)
                .faultTolerant()
                // некоректні рядки пропускаємо (з лімітом): і помилки розбору, і порушення правил
                .skip(FlatFileParseException.class)
                .skip(InvalidPartRowException.class)
                .skipLimit(properties.getSkipLimit())
                .listener(skipListener)
                .build();
    }

    @Bean(name = JOB_NAME)
    public Job importPartsJob(JobRepository jobRepository,
                              @Qualifier(STEP_NAME) Step importPartsStep,
                              ImportIdentityJobListener identityListener) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(identityListener)
                .start(importPartsStep)
                .build();
    }
}
