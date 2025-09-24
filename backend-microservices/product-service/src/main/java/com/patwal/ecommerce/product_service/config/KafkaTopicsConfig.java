package com.patwal.ecommerce.product_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {
    @Bean
    public NewTopic orderCreatedDlt() {
        return TopicBuilder.name("order.created.v1.DLT").partitions(3).replicas(1).build();
    }
}
