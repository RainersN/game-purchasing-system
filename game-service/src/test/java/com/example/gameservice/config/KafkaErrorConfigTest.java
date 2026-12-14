package com.example.gameservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.listener.DefaultErrorHandler;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class KafkaErrorConfigTest {

    @Test
    void createsTheErrorHandler() {
        DefaultErrorHandler handler = new KafkaErrorConfig().kafkaErrorHandler();

        assertNotNull(handler);
    }
}
