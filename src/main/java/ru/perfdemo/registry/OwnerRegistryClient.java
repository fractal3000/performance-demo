package ru.perfdemo.registry;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Клиент внешней системы «Реестр собственников»: сообщает собственнику вагона о закрытом ремонте.
 */
@Component
public class OwnerRegistryClient {

    public record RepairClosedNotice(String actNumber, String wagonNumber, String ownerInn,
                                     LocalDate endDate, BigDecimal cost) {
    }

    private final RestClient restClient;

    public OwnerRegistryClient(RestClient.Builder restClientBuilder,
                               @Value("${depot.owner-registry.url}") String url,
                               @Value("${depot.owner-registry.connect-timeout}") Duration connectTimeout,
                               @Value("${depot.owner-registry.read-timeout}") Duration readTimeout) {
        // Правильное решение: явные таймауты соединения и ответа. Без них поток ждёт зависший
        // реестр сколько угодно долго, а вместе с ним ждёт пользователь.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        // Клиент собирается из RestClient.Builder Spring Boot: вызов попадает в метрики
        // http.client.requests, а трасса продолжается в заголовке traceparent
        this.restClient = restClientBuilder.clone()
                .baseUrl(url)
                .requestFactory(requestFactory)
                .build();
    }

    public void repairClosed(RepairClosedNotice notice) {
        restClient.post()
                .uri("/api/repairs/closed")
                .contentType(MediaType.APPLICATION_JSON)
                .body(notice)
                .retrieve()
                .toBodilessEntity();
    }
}
