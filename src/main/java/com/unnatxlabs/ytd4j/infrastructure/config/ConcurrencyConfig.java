package com.unnatxlabs.ytd4j.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Configures background executors for non-blocking I/O, media probing, and download workers.
 */
@Configuration
public class ConcurrencyConfig {

    @Bean(name = "ioExecutor", destroyMethod = "close")
    public ExecutorService ioExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
