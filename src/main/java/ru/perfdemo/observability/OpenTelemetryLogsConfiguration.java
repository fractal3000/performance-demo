package ru.perfdemo.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Передаёт приёмнику журнала OpenTelemetry (logback-spring.xml) экземпляр OpenTelemetry,
 * который настроил Spring Boot: записи журнала уходят в Loki по OTLP.
 */
@Configuration(proxyBeanMethods = false)
@Profile("observability")
public class OpenTelemetryLogsConfiguration {

    @Bean
    InitializingBean openTelemetryAppenderInstaller(OpenTelemetry openTelemetry) {
        return () -> OpenTelemetryAppender.install(openTelemetry);
    }
}
