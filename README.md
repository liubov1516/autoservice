# Звіт з лабораторних робіт

> Після лабораторної 7 проєкт розділено на модулі. Шляхи з лаб. 1-6 нижче
> наведено відносно пакета `com.example.autoservice` і тепер лежать у `order-service/src/main/java/...`
> (тести - `order-service/src/test/java/...`), крім:
> - `dto/RepairOrderDto`, `OrderStatus`, `validation/*` -> модуль `common` (пакети `common.dto`, `common.validation`);
> - `async/*` і `OrderNotificationController` (лаба 5) -> модуль `notification-service` (пакет `notification`).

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
| Кореневий `pom.xml` з `packaging=pom`, у `<modules>` усі сервіси | `pom.xml` (модулі `common`, `order-service`, `notification-service`) |
| `<parent>` кожного модуля вказує на кореневий POM | `common/pom.xml`, `order-service/pom.xml`, `notification-service/pom.xml` |
| `mvn verify` з кореня | кореневий `pom.xml` (збирає всі модулі й тести) |
| Спільна залежність (`spring-boot-starter-test`) лише в кореневому POM | `pom.xml`, секція `<dependencies>` (у модулях її немає) |
| Власний main-клас сервісу | `order-service/.../OrderServiceApplication.java`, `notification-service/.../NotificationServiceApplication.java` |
| Власний `application.yml` і власний порт | `order-service/src/main/resources/application.yml` (8080), `notification-service/src/main/resources/application.yml` (8081) |
| Плагін Spring Boot у власному POM модуля | `order-service/pom.xml`, `notification-service/pom.xml` |
| Власні тести кожного модуля | `order-service/src/test`, `notification-service/src/test`, `common/src/test` |
| Власний Dockerfile кожного сервісу | `order-service/Dockerfile`, `notification-service/Dockerfile` |
| Жоден сервіс не залежить від іншого; спільний лише `common` (тільки DTO та валідація DTO) | `order-service/pom.xml`, `notification-service/pom.xml` (залежність лише `autoservice-common`), `common/src/main` |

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
| Сценарій 3: без HTTP між сервісами, consumer не залежить від класів producer | `notification-service/pom.xml` (залежність лише `autoservice-common`), обмін тільки через RabbitMQ |
| Сценарій 4: consumer зупинено — дані не втрачаються | `notification-service/.../messaging/MessagingConfig.java` (durable-черги, черга мертвих листів), перевірено в `MessagingConfigTest`; producer відповідає успіхом незалежно від consumer (`RabbitOrderEventSender`) |
| Сценарій 5: повторна подія не змінює результат (unit-тест) | `notification-service/.../service/NotificationEventHandlerTest.java` (`sameOrderCreatedEventDeliveredTwiceIsProcessedOnlyOnce` та аналогічні), UNIQUE по `event_id` у `001-create-notifications.yaml` |
| Сценарій 6: адреса брокера зі змінної середовища | `order-service/.../application.yml`, `notification-service/.../application.yml` (`${RABBITMQ_HOST:localhost}`), `compose.yml` (`RABBITMQ_HOST: rabbitmq`), перевірено в `RabbitSettingsTest` (в обох сервісах) |
