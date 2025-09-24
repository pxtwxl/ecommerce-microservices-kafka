package com.patwal.ecommerce.product_service.config;

import com.patwal.ecommerce.product_service.model.OrderCreatedEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    public ConcurrentKafkaListenerContainerFactory<String, OrderCreatedEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String,OrderCreatedEvent> consumerFactory,
            KafkaTemplate<Object,Object> template
    ) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, OrderCreatedEvent>();
        factory.setConsumerFactory(consumerFactory);

        var recoverer = new DeadLetterPublishingRecoverer(template);

        var errorhandler = new DefaultErrorHandler(recoverer,new FixedBackOff(1000L,3));

        factory.setCommonErrorHandler(errorhandler);
        factory.setConcurrency(3);

        return factory;
    }
}
