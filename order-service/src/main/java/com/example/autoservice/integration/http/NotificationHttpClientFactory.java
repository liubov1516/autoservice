package com.example.autoservice.integration.http;

import com.example.autoservice.integration.config.NotificationClientProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

// Збирає RestClient з ЯВНИМИ тайм-аутами (з конфігурації) і створює проксі декларативного інтерфейсу.
public final class NotificationHttpClientFactory {

    private NotificationHttpClientFactory() {
    }

    public static NotificationHttpApi create(NotificationClientProperties.Http http) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) http.getConnectTimeout().toMillis());
        requestFactory.setReadTimeout((int) http.getReadTimeout().toMillis());

        RestClient restClient = RestClient.builder()
                .baseUrl(http.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
        return create(restClient);
    }

    // окремо - щоб у тестах підставити RestClient із MockRestServiceServer
    public static NotificationHttpApi create(RestClient restClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(NotificationHttpApi.class);
    }
}
