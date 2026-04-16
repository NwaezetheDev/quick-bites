package com.quickbites.kafka;

import com.quickbites.kafka.events.OrderCreatedEvent;
import com.quickbites.kafka.events.OrderStatusUpdatedEvent;
import com.quickbites.service.SSEService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final SSEService sseService;

    @KafkaListener(
            topics = "order-events",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(@Payload String message) {
        log.info("Received Kafka event: {}", message);
        sseService.broadcastRawEvent(message);
    }
}
