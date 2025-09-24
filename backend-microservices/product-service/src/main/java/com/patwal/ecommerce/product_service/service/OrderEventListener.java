package com.patwal.ecommerce.product_service.service;

import com.patwal.ecommerce.product_service.model.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    @Autowired
    private ProductService service;

    @KafkaListener(topics = "order.created.v1")
    public void onOrderCreated(OrderCreatedEvent event) {
        var reservations = event.getItems().stream()
            .map(i -> new ProductService.StockReservationRequest(i.getProductId(),i.getQuantity(),String.valueOf(event.getOrderId())))
            .toList();

        service.reserveStockForOrder(reservations);
        log.info("Decremented stock for orderId={} items={}", event.getOrderId(), reservations.size());
    }
}
