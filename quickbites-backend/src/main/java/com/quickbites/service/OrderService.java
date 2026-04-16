package com.quickbites.service;

import com.quickbites.dto.OrderRequest;
import com.quickbites.dto.OrderResponse;
import com.quickbites.dto.StatusUpdateRequest;
import com.quickbites.kafka.OrderEventProducer;
import com.quickbites.kafka.events.OrderCreatedEvent;
import com.quickbites.kafka.events.OrderStatusUpdatedEvent;
import com.quickbites.model.MenuItem;
import com.quickbites.model.Order;
import com.quickbites.model.OrderStatus;
import com.quickbites.model.User;
import com.quickbites.repository.MenuItemRepository;
import com.quickbites.repository.OrderRepository;
import com.quickbites.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderEventProducer eventProducer;
    private final SSEService sseService;

    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        MenuItem item = menuItemRepository.findById(request.getMenuItemId())
                .orElseThrow(() -> new RuntimeException("Menu item not found"));

        if (item.getStock() < request.getQuantity()) {
            throw new RuntimeException("Not enough stock for: " + item.getName());
        }

        item.setStock(item.getStock() - request.getQuantity());
        menuItemRepository.save(item);

        double totalPrice = item.getPrice() * request.getQuantity();

        Order order = Order.builder()
                .user(user)
                .menuItem(item)
                .quantity(request.getQuantity())
                .totalPrice(totalPrice)
                .status(OrderStatus.CREATED)
                .build();

        order = orderRepository.save(order);

        OrderResponse response = mapToResponse(order);

        // Publish Kafka event
        eventProducer.publishOrderCreated(OrderCreatedEvent.builder()
                .orderId(order.getId())
                .userId(user.getId())
                .customerName(user.getName())
                .itemName(item.getName())
                .quantity(request.getQuantity())
                .totalPrice(totalPrice)
                .timestamp(LocalDateTime.now())
                .build());

        // Push SSE update
        sseService.sendOrderUpdate(order.getId(), response);

        return response;
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, StatusUpdateRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        validateStatusTransition(order.getStatus(), request.getStatus());

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(request.getStatus());
        order = orderRepository.save(order);

        OrderResponse response = mapToResponse(order);

        // Publish Kafka event
        eventProducer.publishOrderStatusUpdated(OrderStatusUpdatedEvent.builder()
                .orderId(order.getId())
                .userId(order.getUser().getId())
                .previousStatus(previousStatus)
                .newStatus(request.getStatus())
                .timestamp(LocalDateTime.now())
                .build());

        // Push SSE update to subscribers of this order
        sseService.sendOrderUpdate(orderId, response);

        return response;
    }

    public OrderResponse getOrder(Long orderId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Customers can only see their own orders
        User requester = userRepository.findByEmail(email).orElseThrow();
        if (requester.getRole().name().equals("CUSTOMER") &&
                !order.getUser().getId().equals(requester.getId())) {
            throw new RuntimeException("Access denied");
        }

        return mapToResponse(order);
    }

    public List<OrderResponse> getMyOrders() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        return orderRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        // Legal transitions: CREATED->ACCEPTED->PREPARING->READY->COMPLETED, any->CANCELLED
        if (next == OrderStatus.CANCELLED) return;

        boolean valid = switch (current) {
            case CREATED -> next == OrderStatus.ACCEPTED;
            case ACCEPTED -> next == OrderStatus.PREPARING;
            case PREPARING -> next == OrderStatus.READY;
            case READY -> next == OrderStatus.COMPLETED;
            default -> false;
        };

        if (!valid) {
            throw new RuntimeException("Invalid status transition: " + current + " -> " + next);
        }
    }

    private OrderResponse mapToResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUser().getId())
                .customerName(order.getUser().getName())
                .itemName(order.getMenuItem().getName())
                .category(order.getMenuItem().getCategory())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
