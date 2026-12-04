package kz.iitu.springlab.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Lab 13, task 2: @Async methods run on the executor that Spring Boot builds from
 * spring.task.execution.* (threads named async-1, async-2 ..., 4 core, 8 max, queue 50).
 *
 * The switch app.async.enabled exists only for the "before" measurement of task 2:
 *   ./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.async.enabled=false
 * starts the same code without @EnableAsync, so the @Async annotation is ignored and the
 * e-mail is sent on the request thread. By default (no argument) async is on.
 */
@Configuration
@EnableAsync
@ConditionalOnProperty(name = "app.async.enabled", havingValue = "true", matchIfMissing = true)
public class AsyncConfig {
}
