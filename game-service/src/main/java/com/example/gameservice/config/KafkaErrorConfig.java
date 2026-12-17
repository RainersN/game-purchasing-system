package com.example.gameservice.config;

import com.example.gameservice.exception.UnprocessableEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.function.BiFunction;

@Configuration
public class KafkaErrorConfig {

    @Bean
    public NewTopic deadLetterTopic(@Value("${app.kafka.dead-letter-topic}") String deadLetterTopic) {
        return TopicBuilder.name(deadLetterTopic).partitions(1).replicas(1).build();
    }

    // A failed event is retried 3 times, one second apart. If it still fails (for example because
    // the database is down), it is sent to the dead-letter topic instead of being dropped.
    // An event that can never be processed is not retried and goes there straight away.
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate,
                                                 @Value("${app.kafka.dead-letter-topic}") String deadLetterTopic) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(kafkaTemplate, deadLetterDestination(deadLetterTopic));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(UnprocessableEventException.class);
        return handler;
    }

    // A negative partition lets Kafka pick the partition.
    static BiFunction<ConsumerRecord<?, ?>, Exception, TopicPartition> deadLetterDestination(String deadLetterTopic) {
        return (record, exception) -> new TopicPartition(deadLetterTopic, -1);
    }
}
