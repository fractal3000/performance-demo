package ru.perfdemo.registry;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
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
                               @Value("${depot.owner-registry.url}") String url) {
        // Клиент собирается из RestClient.Builder Spring Boot: вызов попадает в метрики
        // http.client.requests, трасса продолжается в заголовке traceparent, а настройки
        // соединения задаются общими свойствами spring.http.clients.*
        this.restClient = restClientBuilder.clone()
                .baseUrl(url)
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
