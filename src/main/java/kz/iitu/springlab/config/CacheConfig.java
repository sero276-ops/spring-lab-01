package kz.iitu.springlab.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Lab 13, task 1: caching is switched on in its own configuration class, not on the
 * application class. Spring Boot builds a CaffeineCacheManager from spring.cache.caffeine.spec
 * (maximumSize=500, expireAfterWrite=10m) because Caffeine is on the classpath.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
