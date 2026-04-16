package com.quickbites.kafka;

import com.quickbites.config.KafkaConfig;
import com.quickbites.kafka.events.OrderCreatedEvent;
import com.quickbites.kafka.events.OrderStatusUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOrderCreated(OrderCreatedEvent event) {
        log.info("Publishing OrderCreated event for orderId={}", event.getOrderId());
        kafkaTemplate.send(KafkaConfig.ORDER_EVENTS_TOPIC, String.valueOf(event.getOrderId()), event);
    }

    public void publishOrderStatusUpdated(OrderStatusUpdatedEvent event) {
        log.info("Publishing OrderStatusUpdated event for orderId={}, status={}",
                event.getOrderId(), event.getNewStatus());
        kafkaTemplate.send(KafkaConfig.ORDER_EVENTS_TOPIC, String.valueOf(event.getOrderId()), event);
    }
}
