package com.example.autoservice.notification.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Адреса брокера береться зі змінної середовища; без неї (запуск з IDE) діє localhost.
// Перевіряємо справжній application.yml, не залежачи від змінних середовища цього комп'ютера.
class RabbitSettingsTest {

    private PropertySourcesPropertyResolver resolver(Map<String, Object> environment) throws IOException {
        MutablePropertySources sources = new MutablePropertySources();
        if (!environment.isEmpty()) {
            sources.addFirst(new MapPropertySource("environment", environment));
        }
        List<PropertySource<?>> yaml = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));
        yaml.forEach(sources::addLast);
        return new PropertySourcesPropertyResolver(sources);
    }

    @Test
    void brokerHostDefaultsToLocalhostWhenEnvironmentVariableIsAbsent() throws IOException {
        assertThat(resolver(Map.of()).getProperty("spring.rabbitmq.host")).isEqualTo("localhost");
        assertThat(resolver(Map.of()).getProperty("spring.datasource.url")).contains("localhost");
    }

    @Test
    void brokerHostIsTakenFromEnvironmentVariable() throws IOException {
        // у Docker compose це ім'я сервісу брокера, а не localhost
        PropertySourcesPropertyResolver resolver = resolver(Map.of("RABBITMQ_HOST", "rabbitmq", "DB_HOST", "postgres"));

        assertThat(resolver.getProperty("spring.rabbitmq.host")).isEqualTo("rabbitmq");
        assertThat(resolver.getProperty("spring.datasource.url")).contains("postgres").doesNotContain("localhost");
    }

    @Test
    void failedMessagesAreNotRequeuedForeverButRetriedLimitedTimes() throws IOException {
        PropertySourcesPropertyResolver resolver = resolver(Map.of());

        assertThat(resolver.getProperty("spring.rabbitmq.listener.simple.default-requeue-rejected")).isEqualTo("false");
        assertThat(resolver.getProperty("spring.rabbitmq.listener.simple.retry.max-attempts")).isEqualTo("3");
    }
}
