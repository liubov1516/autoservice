package com.example.autoservice.messaging;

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
        assertThat(resolver(Map.of()).getProperty("spring.rabbitmq.port")).isEqualTo("5672");
    }

    @Test
    void brokerHostIsTakenFromEnvironmentVariable() throws IOException {
        // у Docker compose це ім'я сервісу брокера, а не localhost
        PropertySourcesPropertyResolver resolver = resolver(Map.of("RABBITMQ_HOST", "rabbitmq"));

        assertThat(resolver.getProperty("spring.rabbitmq.host")).isEqualTo("rabbitmq");
    }
}
