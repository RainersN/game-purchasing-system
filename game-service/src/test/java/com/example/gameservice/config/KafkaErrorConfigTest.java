package com.example.gameservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class KafkaErrorConfigTest {

    private final KafkaErrorConfig config = new KafkaErrorConfig();

    @Test
    void createsTheDeadLetterTopic() {
        NewTopic topic = config.deadLetterTopic("gamePurchases.DLT");

        assertEquals("gamePurchases.DLT", topic.name());
        assertEquals(1, topic.numPartitions());
        assertEquals((short) 1, topic.replicationFactor());
    }

    @Test
    void failedRecordsGoToTheDeadLetterTopicWithAnyPartition() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("gamePurchases", 0, 5L, "12", "{}");

        TopicPartition destination = KafkaErrorConfig.deadLetterDestination("gamePurchases.DLT")
                .apply(record, new RuntimeException("db down"));

        assertEquals("gamePurchases.DLT", destination.topic());
        assertEquals(-1, destination.partition());
    }

    @SuppressWarnings("unchecked")
    @Test
    void createsTheErrorHandler() {
        DefaultErrorHandler handler = config.kafkaErrorHandler(mock(KafkaTemplate.class), "gamePurchases.DLT");

        assertNotNull(handler);
    }
}
