package com.architecture.capstone.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables the asynchronous domain-event side-channel. The bounded executor is configured through
 * {@code spring.task.execution.*} (thread prefix "domain-events-").
 */
@Configuration
@EnableAsync
public class AsyncConfiguration {
}
