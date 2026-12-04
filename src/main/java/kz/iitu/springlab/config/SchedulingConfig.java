package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Lab 13, task 3: @Scheduled methods run on the scheduler that Spring Boot builds from
 * spring.task.scheduling.* (one thread, named sched-1).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
