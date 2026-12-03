# Звіт з лабораторних робіт


## Лабораторна робота 1

| Завдання | Де виконано |
|---|---|
| Базовий CRUD-додаток | `controller/RepairOrderApiController.java`, `service/RepairOrderService.java`, `repository/RepairOrderRepository.java`, `mapper/RepairOrderMapper.java` |
| Схема БД керується міграціями | `src/main/resources/db/changelog/` |
| Базовий UI | `controller/OrderPageController.java`, `src/main/resources/templates/` |
| OIDC для UI-користувачів | `config/SecurityConfig.java` (uiSecurity) |
| JWT для прямих API-запитів | `config/SecurityConfig.java` (apiSecurity) |
| Обмеження на рівні SecurityFilterChain | `config/SecurityConfig.java` |
| Обмеження через `@PreAuthorize` | `service/RepairOrderService.java` (метод `delete`) |
| Готова колекція запитів | `postman/Autoservice.postman_collection.json` |

## Лабораторна робота 2

| Завдання | Де виконано |
|---|---|
| Тест зі звичайним входом (AC1) | `config/KeycloakRolesTest.java`, `service/RepairOrderServiceTest.java` |
| Тест на невалідний/граничний вхід (AC2) | `service/RepairOrderServiceTest.java` (`createNullDtoThrowsIllegalArgumentException`, `createNegativePriceThrowsIllegalArgumentException` та інші) |
| Залежності замоковано, без Spring-контексту (AC3) | `service/RepairOrderServiceTest.java` (`@Mock`/`@InjectMocks`) |
| Доказ мутаційного тестування (AC4) | `service/RepairOrderService.java` (метод `delete`) — перевіряється вручну перед захистом |
| Тест без БД/мережі/часу (AC5) | обидва тестові класи |
| Назва методу й структура Arrange-Act-Assert (AC6) | усі тестові класи |
| Перевірка через `verify()`/`ArgumentCaptor` (AC7) | `service/RepairOrderServiceTest.java` |
| AC1+AC2 для кожного публічного методу (AC8) | `service/RepairOrderServiceTest.java` |

## Лабораторна робота 3

| Завдання | Де виконано |
|---|---|
| Тип 1: Bean Validation Constraint (`@ValidPlateNumber`) | `validation/ValidPlateNumber.java`, `validation/PlateNumberValidator.java`, застосовано в `dto/RepairOrderDto.java` |
| Тип 2: Композитна анотація (`@PostMappingCreated`) | `web/PostMappingCreated.java`, застосовано в `controller/RepairOrderApiController.java` |
| Тип 3: MVC argument resolver (`@CurrentMechanic`) | `web/CurrentMechanic.java`, `web/CurrentMechanicArgumentResolver.java`, `web/WebConfig.java`, застосовано в `GET /api/orders/whoami` |
| AC1–AC3 (валідатор) | `validation/RepairOrderDtoValidationTest.java` |
| AC4–AC5 (композитна анотація) | `web/RepairOrderApiControllerWebMvcTest.java` |
| AC6–AC8 (argument resolver) | `web/CurrentMechanicArgumentResolverTest.java`, `web/RepairOrderApiControllerWebMvcTest.java` |

## Лабораторна робота 4

| Завдання | Де виконано |
|---|---|
| Аспект 1: Around — вимірювання часу виконання | `aop/TrackExecutionTime.java`, `aop/ExecutionTimeAspect.java`, `aop/ExecutionTimeRecorder.java`, застосовано в `service/RepairOrderService.java` (`findAllTracked()`) |
| Аспект 2: AfterReturning — аудит створення замовлень | `aop/AuditCreation.java`, `aop/AuditCreationAspect.java`, `aop/CreationAuditLog.java`, застосовано в `service/RepairOrderService.java` (`create()`) |
| Аспект 3: Before — блокування редагування завершених замовлень | `aop/PreventEditingCompletedOrder.java`, `aop/LockCompletedOrderAspect.java`, застосовано в `service/RepairOrderService.java` (`update()`) |
| Pointcut через `@annotation(...)`, advice спрацьовує при зовнішньому виклику | усі три аспекти вище |
| Демонстрація self-invocation (зовнішній виклик активує аспект, `this.` — ні) | `service/RepairOrderService.java` (`findAllTracked()` / `findAllViaSelfInvocation()`), перевірено в `aop/SelfInvocationDemoTest.java` |
| Unit-тест аспекту з мок-`ProceedingJoinPoint`, без Spring-контексту | `aop/ExecutionTimeAspectTest.java` |
| Unit-тести інших аспектів без Spring-контексту | `aop/AuditCreationAspectTest.java`, `aop/LockCompletedOrderAspectTest.java` |

## Лабораторна робота 5

| Завдання | Де виконано |
|---|---|
| Явний `ThreadPoolTaskExecutor` (core/max/queue/префікс потоку) | `async/AsyncConfig.java` |
| 3 повільні побічні ефекти (@Async, `CompletableFuture<T>`/void) | `async/OrderNotificationService.java` (`sendOrderCreatedEmail`, `generateInvoicePdf`, `notifyPartsSupplier`) |
| Повільний метод не блокує викликаючий код, виконується в своєму executor'і | `async/AsyncBehaviorTest.java` (`slowAsyncMethodReturnsControlBeforeCompletion`, `asyncMethodRunsOnConfiguredExecutorNotOnDefaultOne`) |
| Запустив-і-забув (fire-and-forget) | `async/OrderNotificationService.java` (`notifyPartsSupplier`), виклик у `async/OrderNotificationOrchestrator.java` |
| Два незалежні виклики + об'єднання через `thenCombine` | `async/OrderNotificationOrchestrator.java` (`notifyAboutNewOrder`), перевірено в `async/AsyncBehaviorTest.java` (`twoIndependentAsyncCallsRunConcurrentlyAndCombineResults`) |
| Збій асинхронного виклику не ламає викликаючий код (`exceptionally`) | `async/OrderNotificationOrchestrator.java`, перевірено в `failedAsyncCallDoesNotBreakCombinedResult` |
| `AsyncUncaughtExceptionHandler` для void @Async | `async/RecordingAsyncUncaughtExceptionHandler.java`, перевірено в `voidAsyncMethodFailureIsCapturedByUncaughtExceptionHandlerNotSwallowed` |
| Очікування обмежене тайм-аутом | `controller/OrderNotificationController.java` (`future.get(3, TimeUnit.SECONDS)`), перевірено в `callerStopsWaitingWhenFutureTakesTooLong` |
| Переповнення виконавця обробляється явно (не 500) | `async/ExecutorOverflowTest.java`, `controller/OrderNotificationController.java` (catch `TaskRejectedException` → 503), перевірено в `OrderNotificationControllerWebMvcTest.java` |

## Лабораторна робота 6

| Завдання | Де виконано |
|---|---|
| Схема таблиць Quartz для PostgreSQL | `db/changelog/changes/quartz_tables_postgres.sql` (офіційна `tables_postgres.sql` з quartz-scheduler, без DROP) |
| Створення схеми через Liquibase | `db/changelog/changes/003-quartz-tables.yaml`, підключено в `db.changelog-master.yaml`; нові колонки замовлень — `002-add-notification-columns.yaml` |
| Quartz JDBC job store, `initialize-schema: never` | `application.yml` (`spring.quartz.job-store-type: jdbc`, `jdbc.initialize-schema: never`, `PostgreSQLDelegate`), `pom.xml` (`spring-boot-starter-quartz`) |
| Два завдання (Job) | `scheduling/OrderConfirmationJob.java`, `scheduling/StaleOrderReminderJob.java` |
| `JobDetail` і `Trigger` в одному `@Configuration`; назви й групи; тригери вказують на завдання через `JobKey` | `scheduling/QuartzConfig.java`, перевірено в `scheduling/QuartzConfigTest.java` |
| Одне завдання має два тригери | `StaleOrderReminderJob`: `dailyReminderTrigger` і `urgentReminderTrigger` у `QuartzConfig.java` |
| `JobDataMap`: значення за замовчуванням у завданні, тригер перевизначає частину | `QuartzConfig.java`, перевірено в `QuartzConfigTest` (`triggerValuesOverrideJobDefaultsAndMissingKeysKeepDefaults`) |
| Завдання "легкі": читають параметри й роблять один виклик сервісу; транзакція на методі сервісу | `OrderConfirmationJob`, `StaleOrderReminderJob`, `scheduling/ScheduledOrderTasksService.java` (`@Transactional`) |
| Явна помилка при невідповідності параметрів | `scheduling/JobParams.java`, перевірено в `OrderConfirmationJobTest`, `StaleOrderReminderJobTest` |
| `@DisallowConcurrentExecution` | обидва Job-класи, перевірено в `QuartzConfigTest` (`bothJobsDisallowConcurrentExecution`) |
| Явна misfire-інструкція в кожного тригера | `QuartzConfig.java`, перевірено в `QuartzConfigTest` |
| Cron-тригери з явним часовим поясом | `QuartzConfig.java` (`TIME_ZONE_ID`), перевірено в `QuartzConfigTest` |
| Повторний запуск безпечний (ідемпотентність) | `ScheduledOrderTasksService.java`, перевірено в `scheduling/ScheduledOrderTasksServiceIntegrationTest.java` (справжні JPA-запити на H2) |
| Стратегія збою без нескінченного циклу | `scheduling/JobFailureHandler.java`: `OrderConfirmationJob` — до 2 повторів, `StaleOrderReminderJob` — фіксація помилки й очікування наступного запуску; перевірено в `OrderConfirmationJobTest`, `StaleOrderReminderJobTest` |

## Лабораторна робота 7 (Multi-module Maven)

| Завдання | Де виконано |
|---|---|
| Кореневий `pom.xml` з `packaging=pom`, у `<modules>` усі сервіси | `pom.xml` (модулі `common`, `contracts`, `order-service`, `notification-service`) |
| `<parent>` кожного модуля вказує на кореневий POM | `common/pom.xml`, `contracts/pom.xml`, `order-service/pom.xml`, `notification-service/pom.xml` |
| `mvn verify` з кореня | кореневий `pom.xml` (збирає всі модулі й тести) |
| Спільна залежність (`spring-boot-starter-test`) лише в кореневому POM | `pom.xml`, секція `<dependencies>` (у модулях її немає) |
| Власний main-клас сервісу | `order-service/.../OrderServiceApplication.java`, `notification-service/.../NotificationServiceApplication.java` |
| Власний `application.yml` і власний порт | `order-service/src/main/resources/application.yml` (8080), `notification-service/src/main/resources/application.yml` (8081) |
| Плагін Spring Boot у власному POM модуля | `order-service/pom.xml`, `notification-service/pom.xml` |
| Власні тести кожного модуля | `order-service/src/test`, `notification-service/src/test`, `common/src/test` |
| Власний Dockerfile кожного сервісу | `order-service/Dockerfile`, `notification-service/Dockerfile` |
| Жоден сервіс не залежить від іншого; спільні лише `common` (DTO та валідація DTO) і `contracts` (gRPC-контракт, лаба 9) | `order-service/pom.xml`, `notification-service/pom.xml` (залежності лише `autoservice-common` і `autoservice-contracts`), `common/src/main`, `contracts/src/main/proto` |

## Лабораторна робота 8 (Message brokers)

| Завдання | Де виконано |
|---|---|
| Брокер описано в compose-файлі | `compose.yml` (сервіс `rabbitmq` з healthcheck, порти 5672 і 15672) |
| Три бізнес-дії, на які реагує інший сервіс | створення, зміна статусу, видалення замовлення: `order-service/.../service/RepairOrderService.java` |
| Публікація подій у брокер (producer) | `order-service/.../messaging/` (`MessagingConfig`, `OrderEventPublisher`, `RabbitOrderEventSender`) |
| Споживання подій і видимий результат (consumer) | `notification-service/.../notification/messaging/OrderEventListener.java`, `.../service/NotificationEventHandler.java`, збережені сповіщення — `GET /api/notifications` |
| Спільні DTO подій (єдине, що спільне між сервісами) | `common/.../common/event/` (`OrderCreatedEvent`, `OrderStatusChangedEvent`, `OrderDeletedEvent`) |
| Сценарій 1: публікація й отримання, результат помітний | `order-service/.../messaging/OrderEventPublishingIntegrationTest`, `notification-service/.../service/NotificationEventHandlerIntegrationTest`, Postman-папка "6. Брокер повідомлень" |
| Сценарій 2: подія лише після commit, при помилці/rollback події немає | `OrderEventPublisher` (`@TransactionalEventListener(AFTER_COMMIT)`), перевірено в `OrderEventPublishingIntegrationTest` (`eventIsPublishedOnlyAfterTransactionCommit`, `rolledBackTransactionPublishesNoEvent`, `failedBusinessActionPublishesNoEvent`) |
| Сценарій 3: без HTTP між сервісами, consumer не залежить від класів producer | `notification-service/pom.xml` (залежності лише `autoservice-common` і `autoservice-contracts`), обмін подіями тільки через RabbitMQ |
| Сценарій 4: consumer зупинено — дані не втрачаються | `notification-service/.../notification/messaging/MessagingConfig.java` (durable-черги, черга мертвих листів), перевірено в `MessagingConfigTest`; producer відповідає успіхом незалежно від consumer (`RabbitOrderEventSender`) |
| Сценарій 5: повторна подія не змінює результат (unit-тест) | `notification-service/.../service/NotificationEventHandlerTest.java` (`sameOrderCreatedEventDeliveredTwiceIsProcessedOnlyOnce` та аналогічні), UNIQUE по `event_id` у `001-create-notifications.yaml` |
| Сценарій 6: адреса брокера зі змінної середовища | `order-service/.../application.yml`, `notification-service/.../application.yml` (`${RABBITMQ_HOST:localhost}`), `compose.yml` (`RABBITMQ_HOST: rabbitmq`), перевірено в `RabbitSettingsTest` (в обох сервісах) |

## Лабораторна робота 9 (Interservice communication)

Сервіс A = `order-service`, сервіс B = `notification-service`. Три бізнес-дії, для яких A потрібні дані B (сповіщення по замовленню):
кількість сповіщень, останнє сповіщення, історія сповіщень. B віддає їх і через REST, і через gRPC.

| Завдання | Де виконано |
|---|---|
| 1. Декларативний HTTP-клієнт у сервісі A | `order-service/.../integration/http/NotificationHttpApi.java` (Spring HTTP Interface, `@HttpExchange`/`@GetExchange`), `NotificationHttpClientFactory.java`, адаптер `HttpNotificationAdapter.java`, DTO `NotificationHttpResponse`, `NotificationCountHttpResponse` |
| 2. Власні інтерфейси ("порти"), які використовують контролери й сервіси | `integration/port/NotificationCountLookup.java`, `LatestNotificationLookup.java`, `NotificationHistoryLookup.java`; збірний `integration/NotificationGateway.java`; модель `integration/NotificationInfo.java`; користувачі портів — `service/OrderNotificationsService.java`, `controller/OrderNotificationsApiController.java` (`GET /api/orders/{id}/notifications/count \| latest \| history`) |
| 3. Контракт gRPC: один `*.proto` у модулі контрактів, класи генеруються під час збірки | `contracts/src/main/proto/notification.proto` (сервіс `NotificationLookup`: `CountForOrder`, `LatestForOrder`, `HistoryForOrder`), `contracts/pom.xml` (`protobuf-maven-plugin` + `os-maven-plugin`; згенеровані класи в `contracts/target/`, у git їх немає); обидва сервіси залежать від `autoservice-contracts` |
| 4. gRPC-сервер у сервісі B: запускається й зупиняється з додатком, за замовчуванням вимкнений, порт із налаштувань, `NOT_FOUND` для відсутнього елемента | `notification-service/.../grpc/NotificationGrpcService.java` (rpc-методи, `Status.NOT_FOUND`), `GrpcServerLifecycle.java` (`SmartLifecycle`), `GrpcServerConfig.java` (`@ConditionalOnProperty notification.grpc.enabled`), `application.yml` (`notification.grpc.enabled: false`, `port: 9090`); REST-варіант тих самих дій — `controller/NotificationLookupController.java`, спільна логіка — `service/NotificationQueryService.java` |
| 5. gRPC-клієнт у сервісі A як другий адаптер того самого інтерфейсу; канал із конфігурації, `deadline` на кожен виклик | `order-service/.../integration/grpc/GrpcNotificationAdapter.java` (`withDeadlineAfter` на кожен виклик, закриття каналу в `destroy()`), канал — `integration/config/NotificationClientConfig.java` |
| 6. Вибір адаптера властивістю; невідоме значення зупиняє запуск | `integration/config/NotificationClientConfig.java` (`notification-client.adapter` = `http` \| `grpc`, інакше `IllegalStateException`), перевірено в `integration/config/NotificationClientConfigTest.java` (`unknownValueStopsApplicationStartup`) |
| 7. REST- і gRPC-адреса B у властивостях зі значеннями за замовчуванням, у Docker — через змінні оточення | `order-service/.../application.yml` (`notification-client.http.base-url`, `grpc.target`), `integration/config/NotificationClientProperties.java`, `compose.yml` (`NOTIFICATION_CLIENT_ADAPTER`, `NOTIFICATION_HTTP_URL`, `NOTIFICATION_GRPC_TARGET`, `GRPC_SERVER_ENABLED`) |
| 8. Явні тайм-аути: HTTP — connect/read, gRPC — deadline; значення з конфігурації | `NotificationHttpClientFactory.java` (`connect-timeout`, `read-timeout`), `GrpcNotificationAdapter.java` (`grpc.deadline`), `NotificationClientProperties.java` (`@Validated`, без значень за замовчуванням у коді), перевірено в `integration/http/HttpTimeoutsTest.java`, `integration/grpc/GrpcNotificationAdapterTest.java` (`exceededDeadlineBecomesUnavailableException`) |
| 9. Уніфікована обробка помилок: "не знайдено" і "недоступно" -> власні винятки -> 404 / 503 | `integration/error/NotificationNotFoundException.java`, `NotificationServiceUnavailableException.java`; перетворення в `HttpNotificationAdapter.java` і `GrpcNotificationAdapter.java`; `web/NotificationExceptionHandler.java` (`@RestControllerAdvice`); решта коду не бачить `RestClientException`/`StatusRuntimeException` |
| Тести сервісу A | `integration/http/HttpNotificationAdapterTest.java`, `HttpTimeoutsTest.java`, `integration/grpc/GrpcNotificationAdapterTest.java`, `integration/config/NotificationClientConfigTest.java`, `service/OrderNotificationsServiceTest.java`, `controller/OrderNotificationsApiControllerWebMvcTest.java` |
| Тести сервісу B | `grpc/NotificationGrpcServiceTest.java`, `grpc/GrpcServerConfigTest.java`, `controller/NotificationLookupControllerWebMvcTest.java`, `service/NotificationQueryServiceIntegrationTest.java` |
| Збірка в Docker з модулем `contracts` | `order-service/Dockerfile`, `notification-service/Dockerfile` (копіюють `contracts/pom.xml` і `contracts/src`) |

## Лабораторна робота 10 (Resilience)

| Завдання | Де виконано |
|---|---|
| 1a. Декоратор порту: реалізує ті самі інтерфейси, огортає клієнт із лаби 9, містить анотації Resilience4j; контролери й сервіси без змін | `order-service/.../integration/resilience/ResilientNotificationGateway.java` (`@Primary`, делегує в `rawNotificationGateway`); "сирий" адаптер — `integration/config/NotificationClientConfig.java` (бін `rawNotificationGateway`); `OrderNotificationsService` і контролер не змінювались |
| 1b. Retry лише для тимчасових помилок | `@Retry(name = "notificationService")` у `ResilientNotificationGateway`; `application.yml` (`resilience4j.retry`: `retry-exceptions` = `NotificationServiceUnavailableException`, `ignore-exceptions` = `NotificationNotFoundException`, `NotificationCircuitOpenException`); перевірено в `integration/resilience/ResilientNotificationGatewayTest.java` (`transientFailureIsRetriedAndEventuallySucceeds`, `notFoundIsNotRetried`) |
| 1c. Circuit Breaker: розмикається після збоїв, виклики відхиляються без звернення до B, пробні запити, замикання; `NotFound` не збій | `@CircuitBreaker` у `ResilientNotificationGateway`; `application.yml` (`resilience4j.circuitbreaker`: `record-exceptions`, `ignore-exceptions`); перевірено в `ResilientNotificationGatewayTest` (`breakerOpensAfterFailuresAndRejectsCallsWithoutReachingServiceB`, `breakerHalfOpensAfterWaitDurationAndClosesAfterSuccessfulTrialCalls`, `notFoundIsNotCountedAsFailure`) |
| 1d. Fallback: "відхилено" -> власний виняток, обробник -> 503 з поясненням; виняток відрізняється від звичайних помилок | `fallbackMethod` (`countRejected`, `latestRejected`, `historyRejected`) у `ResilientNotificationGateway`; `integration/error/NotificationCircuitOpenException.java` (не нащадок `NotificationServiceUnavailableException`); `web/NotificationExceptionHandler.java` (`handleCircuitOpen`); перевірено в `ResilientNotificationGatewayTest` (`fallbackWorksForAllThreePorts`) і `controller/OrderNotificationsApiControllerWebMvcTest.java` (`circuitOpenExceptionBecomes503WithExplanation`) |
| 1e. Усі числові параметри — у YAML | `order-service/src/main/resources/application.yml`: `max-attempts`, `wait-duration`, `sliding-window-size`, `minimum-number-of-calls`, `failure-rate-threshold`, `wait-duration-in-open-state`, `permitted-number-of-calls-in-half-open-state` |
| 1f. Логи ходу виконання: кожна повторна спроба й кожна зміна стану вимикача | `integration/resilience/ResilienceLoggingConfig.java` (`RegistryEventConsumer<Retry>` і `RegistryEventConsumer<CircuitBreaker>`), перевірено в `ResilientNotificationGatewayTest` (`everyRetryAndEveryStateChangeIsLogged`) |
| 2a. POST-ендпоінт приймає `Idempotency-Key` | `controller/RepairOrderApiController.java` (`POST /api/orders`, заголовок `Idempotency-Key`, обмеження довжини ключа) |
| 2b. Перший запит виконується й зберігається, повторний віддає ту саму відповідь без повторного створення | `idempotency/IdempotencyService.java` (дія й запис відповіді в одній транзакції; заголовок `Idempotent-Replayed`), `idempotency/IdempotencyRecord.java`, `IdempotencyRecordRepository.java`, міграція `db/changelog/changes/004-idempotency-keys.yaml`; перевірено в `idempotency/IdempotencyServiceIntegrationTest.java` (`secondRequestWithSameKeyReturnsSameResponseWithoutRunningActionAgain`, `concurrentRequestThatLosesTheRaceReturnsTheWinnersResponse`) |
| 2c. Ключ прив'язаний до користувача; 5xx не зберігаються; без заголовка — звичайний режим | унікальний індекс `(user_name, idempotency_key)` у `004-idempotency-keys.yaml`; користувач — `Principal` у контролері; перевірено в `IdempotencyServiceIntegrationTest` (`sameKeyFromDifferentUsersIsTwoSeparateRequests`, `serverErrorResponsesAreNotStoredSoClientCanRetry`, `exceptionFromActionIsPropagatedAndNothingIsStored`) і `web/RepairOrderApiControllerWebMvcTest.java` (`createWithoutIdempotencyKeyBypassesIdempotencyService`, `createWithIdempotencyKeyGoesThroughIdempotencyService`) |
| 3a. Один `@Scheduled` метод | `scheduling/OrderReportJob.java` (`run()`, періодичний звіт про замовлення за статусами), `scheduling/SchedulingConfig.java` (`@EnableScheduling`) |
| 3b. Захист ShedLock із блокуванням у БД | `@SchedulerLock` у `OrderReportJob`, `SchedulingConfig.java` (`@EnableSchedulerLock`, `JdbcTemplateLockProvider` з часом БД), таблиця `shedlock` — `db/changelog/changes/005-shedlock.yaml`; параметри `scheduled.order-report.*` (`fixed-rate`, `lock-at-most-for`, `lock-at-least-for`) у `application.yml`; перевірено в `scheduling/SchedulerLockIntegrationTest.java`, `scheduling/OrderReportJobTest.java` |
| 3c. Два інстанси, завдання працює лише на одному | `compose.yml` (сервіси `order-service` на 8080 і `order-service-2` на 8082); у логах один рядок `[ShedLock] Звіт про замовлення виконано на інстансі pid=..., port=...` на тік; інструкція перевірки — `README.md` |
| Залежності | `pom.xml` (`resilience4j.version`, `shedlock.version`), `order-service/pom.xml` (`resilience4j-spring-boot3`, `spring-boot-starter-actuator`, `shedlock-spring`, `shedlock-provider-jdbc-template`) |

## Лабораторна робота 11 (Auditing)

Для аудиту взято три сутності в `order-service`: `RepairOrder`, `SparePart` (запчастини; ціль імпорту) і `Mechanic`.

| Завдання | Де виконано |
|---|---|
| 1. Audit fields (`createdAt`, `createdBy`, `updatedAt`, `updatedBy`) для трьох сутностей через Spring Data auditing і `AuditorAware` | `order-service/.../audit/AuditableEntity.java` (`@MappedSuperclass`, `@CreatedDate/@CreatedBy/@LastModifiedDate/@LastModifiedBy`), `audit/AuditingConfig.java` (`@EnableJpaAuditing`, `AuditorAware<String>`); сутності `entity/RepairOrder.java`, `entity/SparePart.java`, `entity/Mechanic.java`; колонки — міграції `006-audit-columns.yaml`, `007-spare-parts-and-mechanics.yaml` |
| 2. Користувач із `SecurityContext` | `audit/AuditorResolver.java` (JWT -> `preferred_username`, інакше ім'я з `Authentication`); перевірено в `audit/AuditorResolverTest.java` |
| 3. Сценарій, коли користувач відсутній | `AuditorResolver.currentUser()` повертає службового користувача `system` (Quartz, слухачі подій, фонові потоки, анонім), а не `null`; перевірено в `AuditorResolverTest` (`missingAuthenticationResolvesToSystemUser`, `anonymousAuthenticationResolvesToSystemUser`) і `audit/AuditingEnversIntegrationTest.java` (`whenThereIsNoUserTheSystemUserIsRecordedInsteadOfNull`) |
| 4. Історія через Hibernate Envers: кожна версія, автор і час ревізії | `@Audited` на `AuditableEntity` і сутностях, `audit/AuditRevisionEntity.java` (таблиця `revinfo`: номер, час, `username`), `audit/AuditRevisionListener.java`; таблиці історії `*_aud` — міграція `008-envers-audit-tables.yaml`; перевірено в `AuditingEnversIntegrationTest` (`historyContainsEveryVersionWithAuthorAndTime`, `deletionIsRecordedInHistoryToo`) |
| 4.1. Одне неважливе поле виключено (`@NotAudited`) з поясненням | `RepairOrder.lastReminderAt` (технічна позначка Quartz, яка створювала б порожні ревізії), пояснення в коментарі до поля; `updatedAt/updatedBy` також `@NotAudited` в `AuditableEntity` (час і автор уже є в ревізії); перевірено в `AuditingEnversIntegrationTest` (`changeOfNotAuditedFieldDoesNotCreateRevision`) |
| 5. Endpoint читання історії для ADMIN | `controller/HistoryApiController.java` (`GET /api/admin/history/{orders\|parts\|mechanics}/{id}`, `@PreAuthorize("hasRole('ADMIN')")` + `/api/admin/**` у `config/SecurityConfig.java`), `audit/AuditHistoryService.java`, `audit/RevisionView.java`; перевірено в `controller/HistoryApiControllerWebMvcTest.java` |
| 6. Chunk-oriented job імпорту CSV: reader, processor, writer, chunk size із конфігурації | `batch/PartsImportJobConfig.java` (`FlatFileItemReader` + `PartCsvLineMapper`, `PartImportProcessor`, `JpaItemWriter`, `.chunk(properties.getChunkSize(), ...)`), `batch/PartsImportProperties.java`, `application.yml` (`parts-import.chunk-size`); приклади файлів — `order-service/import/parts-sample.csv`, `parts-update.csv` |
| 7. Processor: правила, нові створює, наявні оновлює, незмінені відфільтровує (`null`) | `batch/PartImportProcessor.java` (валідація sku/назви/ціни/кількості, дублі sku у файлі, `return null` для незмінених); перевірено в `batch/PartImportProcessorTest.java` |
| 8. Skip з лімітом; кожен skip із номером рядка та причиною | `PartsImportJobConfig.java` (`faultTolerant().skip(FlatFileParseException).skip(InvalidPartRowException).skipLimit(...)`), `batch/InvalidPartRowException.java`, `batch/PartsImportSkipListener.java` (лог `пропущено рядок N - причина`), номер рядка — `PartCsvLineMapper.java`; перевірено в `batch/PartsImportJobIntegrationTest.java` (`importCreatesUpdatesFiltersAndSkipsAndRecordsImportAsAuthor`, `jobFailsWhenSkipLimitIsExceeded`) |
| 9. Імпорт із власним identity (в audit видно імпорт, а не людину) | `batch/ImportIdentityJobListener.java` (кладе в `SecurityContext` користувача `parts-import.identity`), `application.yml` (`parts-import.identity: parts-import-job`); перевірено в `PartsImportJobIntegrationTest` (`createdBy`/`updatedBy` і автор ревізії = `test-import`) |
| 10. Запуск через REST: 202 + id; окремий endpoint статусу з лічильниками read/write/filter/skip | `controller/ImportApiController.java` (`POST /api/admin/imports/parts?fileName=...` -> 202, `GET /api/admin/imports/{executionId}`), `batch/PartsImportService.java`, `batch/ImportStatus.java`, асинхронний launcher — `batch/PartsImportLauncherConfig.java`; перевірено в `controller/ImportApiControllerWebMvcTest.java`, `batch/PartsImportServiceTest.java` |
| 11. Повторний імпорт того самого файлу -> 409; параметр свідомого повтору | `PartsImportService.java` (ідентифікуючі параметри `fileName` + `sha256` вмісту; `allowRerun=true` додає унікальний `rerunId`), `batch/ImportConflictException.java`, `web/ImportExceptionHandler.java` (409); перевірено в `PartsImportServiceTest` (`alreadyCompletedImportIsRejectedAsConflict`, `allowRerunAddsUniqueIdentifyingParameter`), `PartsImportJobIntegrationTest` (`sameFileCannotBeImportedTwiceButDeliberateRerunIsAllowed`) |
| 12. Захист імені файлу від path traversal | `batch/ImportFileResolver.java` (лише ім'я файлу, whitelist символів, `.csv`, нормалізація, `toRealPath` проти символічних посилань, перевірка при запуску й повторно в reader), `batch/InvalidImportFileException.java` (400); перевірено в `batch/ImportFileResolverTest.java`, `PartsImportJobIntegrationTest` (`fileNameFromJobParametersIsRevalidatedByReader`) |
| 13. Схема Spring Batch та audit-таблиць — міграціями | `db/changelog/changes/008-envers-audit-tables.yaml` (`revinfo`, `*_aud`), `009-spring-batch-schema.yaml` + `009-spring-batch-schema-postgresql.sql` (`BATCH_*`), `application.yml` (`spring.batch.jdbc.initialize-schema: never`, `spring.jpa.hibernate.ddl-auto: none`), підключено в `db.changelog-master.yaml` |
| 14*. Версіонування засобами БД (функція та тригер) | `db/changelog/changes/010-spare-parts-versioning-trigger.sql` + `.yaml` (таблиця `spare_parts_versions`, функція `spare_parts_save_version()`, тригер `trg_spare_parts_versioning` перед UPDATE/DELETE у `spare_parts`) |
| Залежності та конфігурація | `order-service/pom.xml` (`spring-boot-starter-batch`, `hibernate-envers`), `compose.yml` (`PARTS_IMPORT_DIR`, том `./order-service/import`) |

Лабораторна робота 12 (Reporting)
Сутність - замовлення на ремонт (`RepairOrder`). Код у `order-service/.../report/`, шаблони в `order-service/src/main/resources/templates/reports/`.
Завдання	Де виконано
1. FreeMarker + openhtmltopdf, версія перевірена перед стартом	`pom.xml` (`freemarker.version` = 2.3.35 від 27.08.2026, `openhtmltopdf.version` = 1.1.108 від 01.11.2026, група `io.github.openhtmltopdf`, PDFBox 3), `order-service/pom.xml`
2. Шаблон документа: шапка, таблиця рядків, підсумок; стилі в окремому файлі через `#include`	`templates/reports/order-document.ftlx` (рахунок-квитанція), `act.ftlx`, `\_styles.ftlx` (підключається `<#include "\_styles.ftlx">`)
3. Шаблон отримує DTO для друку, а не entity; дати, зона, знижка, ПДВ, підсумки - у Java	`report/OrderDocumentView.java`, `OrdersReportView.java`, `DocumentLine.java`, `ReportViewFactory.java` (`report.zone`, `report.discount.\*`, `report.vat-percent` в `application.yml`)
4. Кирилиця в PDF: шрифт вбудовано, наявність перевіряється під час старту	`resources/fonts/DejaVuSans\*.ttf`, `report/ReportFonts.java` (немає шрифту / не TTF / не вантажиться - застосунок не стартує), `ReportFontsTest`
5. Адмін PDF-звіт: номери сторінок, заголовок таблиці на кожній сторінці, ліміт із конфігурації -> зрозуміла помилка	`GET /api/admin/reports/orders.pdf\[?status=]`, `orders-report.ftlx` (`@page` + `counter(page)`/`counter(pages)`, `thead { display: table-header-group }`), `report.max-rows`, `ReportTooLargeException` -> 422
CSV-експорт для адміністратора, не навантажує сервіс	`GET /api/admin/reports/orders.csv\[?status=]`: читання порціями за ключем (`report.csv-page-size`), запис потоком, UTF-8 BOM, роздільник `;`, захист від CSV-ін'єкцій (`CsvFormat`)
6. Помилка шаблону/рендерингу -> помилка, а не напівпорожній файл	`PdfReportRenderer` (PDF збирається в пам'яті, віддається лише після успіху; `RETHROW\_HANDLER`; строгий XHTML), `ReportExceptionHandler` (problem+json, 500/422), `PdfReportRendererTest`
7. Ще один PDF (акт виконаних робіт) зберігається для ідемпотентності	`POST /api/orders/{id}/act` + заголовок `Idempotency-Key`; `ActDocumentService`, `GeneratedDocument`, міграція `004-create-generated-documents.yaml` (UNIQUE по ключу), `ActDocumentServiceTest`
8. Після перезапуску повертається збережений документ	PDF лежить у БД (Postgres), тож переживає перезапуск; відповідь має `Idempotent-Replayed`, `X-Document-Id`, `X-Document-Sha256`, `X-Document-Created-At`
