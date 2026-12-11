package com.example.paymentservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaTopicConfigTest {

    @Test
    void createsTheGamePurchasesTopicWithOnePartition() {
        NewTopic topic = new KafkaTopicConfig().gamePurchasesTopic("gamePurchases");

        assertEquals("gamePurchases", topic.name());
        assertEquals(1, topic.numPartitions());
        assertEquals((short) 1, topic.replicationFactor());
    }
}
