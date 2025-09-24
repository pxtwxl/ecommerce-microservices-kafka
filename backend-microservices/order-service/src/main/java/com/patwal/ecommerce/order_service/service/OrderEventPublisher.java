package com.patwal.ecommerce.order_service.service;

import com.patwal.ecommerce.order_service.config.KafkaTopicsConfig;
import com.patwal.ecommerce.order_service.model.orderDTO.OrderCreatedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class OrderEventPublisher {
    private final KafkaTemplate<String, OrderCreatedEvent> template;

    public OrderEventPublisher(KafkaTemplate<String, OrderCreatedEvent> template) {
        this.template = template;
    }

    public void publish(OrderCreatedEvent event) {
        template.send(KafkaTopicsConfig.ORDER_CREATED_TOPIC, String.valueOf(event.getOrderId()),event);
    }
}
