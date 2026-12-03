package com.example.autoservice.batch;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.autoservice.audit.AuditHistoryService;
import com.example.autoservice.audit.AuditingConfig;
import com.example.autoservice.audit.RevisionView;
import com.example.autoservice.entity.SparePart;
import com.example.autoservice.repository.SparePartRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Справжній job на H2: reader -> processor -> writer, chunk=2, skip-limit=3, JPA-writer, auditing і Envers.
// Launcher тут синхронний (автоконфігурація Spring Boot); асинхронний - у PartsImportLauncherConfig (не імпортується).
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.batch.job.enabled=false",
        "spring.batch.jdbc.initialize-schema=always",
        "parts-import.chunk-size=2",
        "parts-import.skip-limit=3",
        "parts-import.identity=test-import"
})
@ImportAutoConfiguration(BatchAutoConfiguration.class)
@Import({PartsImportJobConfig.class, PartImportProcessor.class, PartsImportSkipListener.class,
        ImportIdentityJobListener.class, ImportFileResolver.class, AuditingConfig.class, AuditHistoryService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PartsImportJobIntegrationTest {

    private static final Path DIR = createImportDir();

    private static Path createImportDir() {
        try {
            return Files.createTempDirectory("parts-import-test");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void importDirectory(DynamicPropertyRegistry registry) {
        registry.add("parts-import.directory", DIR::toString);
    }

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    @Qualifier(PartsImportJobConfig.JOB_NAME)
    private Job job;

    @Autowired
    private SparePartRepository parts;

    @Autowired
    private AuditHistoryService history;

    private ListAppender<ILoggingEvent> logs;
    private Logger skipLogger;

    @BeforeEach
    void setUp() {
        parts.deleteAll();
        skipLogger = (Logger) LoggerFactory.getLogger(PartsImportSkipListener.class);
        logs = new ListAppender<>();
        logs.start();
        skipLogger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        skipLogger.detachAppender(logs);
        SecurityContextHolder.clearContext();
    }

    private static String uniqueName() {
        return "parts-" + UUID.randomUUID() + ".csv";
    }

    private static String write(String fileName, String... lines) throws IOException {
        Files.writeString(DIR.resolve(fileName), String.join("\n", lines) + "\n");
        return fileName;
    }

    private JobExecution run(String fileName) throws Exception {
        return jobLauncher.run(job, new JobParametersBuilder().addString("fileName", fileName).toJobParameters());
    }

    private void seed(String sku, String name, String price, int quantity) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "seed", "n/a", AuthorityUtils.createAuthorityList("ROLE_USER")));
        parts.save(new SparePart(sku, name, new BigDecimal(price), quantity));
        SecurityContextHolder.clearContext();
    }

    @Test
    void importCreatesUpdatesFiltersAndSkipsAndRecordsImportAsAuthor() throws Exception {
        seed("FIL-001", "Фільтр масляний", "8.00", 100);
        seed("BRK-100", "Гальмівні колодки", "40.00", 10);
        String file = write(uniqueName(),
                "sku,name,price,quantity",
                "OIL-5W30,Моторна олива,25.50,40",        // рядок 2: новий
                "FIL-001,Фільтр масляний,8.00,100",       // рядок 3: без змін -> filter
                "BRK-100,Гальмівні колодки,45.00,10",     // рядок 4: змінена ціна -> update
                "BAD-PRICE,Щось,abc,5",                   // рядок 5: правило порушено -> skip (processor)
                "SHORT,Лише два поля",                    // рядок 6: помилка розбору -> skip (reader)
                "NEW-002,Свічки запалювання,12.30,60");   // рядок 7: новий

        JobExecution execution = run(file);

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        StepExecution step = execution.getStepExecutions().iterator().next();
        assertThat(step.getReadCount()).isEqualTo(5);
        assertThat(step.getWriteCount()).isEqualTo(3);
        assertThat(step.getFilterCount()).isEqualTo(1);
        assertThat(step.getSkipCount()).isEqualTo(2);
        assertThat(step.getReadSkipCount()).isEqualTo(1);
        assertThat(step.getProcessSkipCount()).isEqualTo(1);

        // дані
        assertThat(parts.findBySku("OIL-5W30")).isPresent();
        assertThat(parts.findBySku("NEW-002")).isPresent();
        assertThat(parts.findBySku("BAD-PRICE")).isEmpty();
        assertThat(parts.findBySku("BRK-100").orElseThrow().getPrice()).isEqualByComparingTo("45.00");

        // identity: зміни зробив імпорт, а не людина
        SparePart created = parts.findBySku("OIL-5W30").orElseThrow();
        assertThat(created.getCreatedBy()).isEqualTo("test-import");
        assertThat(created.getUpdatedBy()).isEqualTo("test-import");
        SparePart updated = parts.findBySku("BRK-100").orElseThrow();
        assertThat(updated.getCreatedBy()).isEqualTo("seed");
        assertThat(updated.getUpdatedBy()).isEqualTo("test-import");
        SparePart untouched = parts.findBySku("FIL-001").orElseThrow();
        assertThat(untouched.getUpdatedBy()).isEqualTo("seed");   // відфільтрований - не змінювався

        // історія: автор ревізії - імпорт; для незміненого запису нових ревізій немає
        List<RevisionView> brakeHistory = history.history("parts", updated.getId());
        assertThat(brakeHistory).extracting(RevisionView::author).containsExactly("seed", "test-import");
        assertThat(brakeHistory).extracting(RevisionView::type).containsExactly("ADD", "MOD");
        assertThat(history.history("parts", untouched.getId())).hasSize(1);
        assertThat(history.history("parts", created.getId()).get(0).author()).isEqualTo("test-import");

        // кожен skip залогований з номером рядка та причиною
        List<String> messages = logs.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        assertThat(messages).anyMatch(m -> m.contains("рядок 5") && m.contains("не є числом"));
        assertThat(messages).anyMatch(m -> m.contains("рядок 6"));
        assertThat(messages).hasSize(2);

        // після завершення identity імпорту не лишається в потоці
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void sameFileCannotBeImportedTwiceButDeliberateRerunIsAllowed() throws Exception {
        String file = write(uniqueName(), "sku,name,price,quantity", "ONCE-1,Деталь,1.00,1");
        JobParameters sameParameters = new JobParametersBuilder().addString("fileName", file).toJobParameters();

        assertThat(jobLauncher.run(job, sameParameters).getStatus()).isEqualTo(BatchStatus.COMPLETED);

        // той самий екземпляр job (ті самі ідентифікуючі параметри) повторно не запускається
        assertThatThrownBy(() -> jobLauncher.run(job, sameParameters))
                .isInstanceOf(JobInstanceAlreadyCompleteException.class);

        // свідомий повтор: додатковий унікальний параметр -> новий екземпляр; дані не змінилися -> усе відфільтровано
        JobExecution rerun = jobLauncher.run(job, new JobParametersBuilder()
                .addString("fileName", file).addString("rerunId", UUID.randomUUID().toString()).toJobParameters());
        assertThat(rerun.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        StepExecution step = rerun.getStepExecutions().iterator().next();
        assertThat(step.getWriteCount()).isZero();
        assertThat(step.getFilterCount()).isEqualTo(1);
    }

    @Test
    void jobFailsWhenSkipLimitIsExceeded() throws Exception {
        String file = write(uniqueName(),
                "sku,name,price,quantity",
                "B-1,Деталь,abc,1",
                "B-2,Деталь,abc,1",
                "B-3,Деталь,abc,1",
                "B-4,Деталь,abc,1",     // 4-й skip перевищує ліміт (3)
                "B-5,Деталь,abc,1");

        JobExecution execution = run(file);

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.FAILED);
    }

    // другий рівень захисту: навіть якщо небезпечне ім'я потрапило в параметри job, reader його відхилить
    @Test
    void fileNameFromJobParametersIsRevalidatedByReader() throws Exception {
        JobExecution execution = run("../outside.csv");

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(execution.getAllFailureExceptions())
                .anyMatch(t -> NestedExceptionUtils.getMostSpecificCause(t) instanceof InvalidImportFileException);
    }
}
