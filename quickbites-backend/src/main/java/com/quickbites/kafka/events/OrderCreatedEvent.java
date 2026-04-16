package com.quickbites.kafka.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEvent {
    private String eventType = "OrderCreated";
    private Long orderId;
    private Long userId;
    private String customerName;
    private String itemName;
    private Integer quantity;
    private Double totalPrice;
    private LocalDateTime timestamp;
}
