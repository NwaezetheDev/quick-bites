package com.quickbites;

import com.quickbites.dto.OrderRequest;
import com.quickbites.dto.OrderResponse;
import com.quickbites.dto.StatusUpdateRequest;
import com.quickbites.kafka.OrderEventProducer;
import com.quickbites.model.*;
import com.quickbites.repository.MenuItemRepository;
import com.quickbites.repository.OrderRepository;
import com.quickbites.repository.UserRepository;
import com.quickbites.service.OrderService;
import com.quickbites.service.SSEService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private MenuItemRepository menuItemRepository;
    @Mock private OrderEventProducer eventProducer;
    @Mock private SSEService sseService;
    @Mock private SecurityContext securityContext;
    @Mock private Authentication authentication;

    @InjectMocks
    private OrderService orderService;

    private User testUser;
    private MenuItem testItem;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L).name("John").email("john@test.com")
                .password("pass").role(Role.CUSTOMER).build();

        testItem = MenuItem.builder()
                .id(1L).name("Cheeseburger").category("Burgers")
                .price(5.99).stock(10).build();

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn("john@test.com");
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Place order successfully reduces stock and sets status CREATED")
    void placeOrder_success() {
        OrderRequest request = new OrderRequest();
        request.setMenuItemId(1L);
        request.setQuantity(2);

        Order savedOrder = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(2).totalPrice(11.98).status(OrderStatus.CREATED).build();

        when(userRepository.findByEmail("john@test.com")).thenReturn(Optional.of(testUser));
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(testItem));
        when(menuItemRepository.save(any())).thenReturn(testItem);
        when(orderRepository.save(any())).thenReturn(savedOrder);

        OrderResponse response = orderService.placeOrder(request);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(response.getTotalPrice()).isEqualTo(11.98);
        verify(eventProducer).publishOrderCreated(any());
        verify(sseService).sendOrderUpdate(eq(1L), any());
    }

    @Test
    @DisplayName("Place order fails when stock is insufficient")
    void placeOrder_insufficientStock() {
        testItem.setStock(1);
        OrderRequest request = new OrderRequest();
        request.setMenuItemId(1L);
        request.setQuantity(5);

        when(userRepository.findByEmail("john@test.com")).thenReturn(Optional.of(testUser));
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(testItem));

        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Not enough stock");
    }

    @Test
    @DisplayName("Status transition CREATED -> ACCEPTED is valid")
    void updateStatus_validTransition() {
        Order order = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(1).totalPrice(5.99).status(OrderStatus.CREATED).build();

        StatusUpdateRequest request = new StatusUpdateRequest();
        request.setStatus(OrderStatus.ACCEPTED);

        Order updated = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(1).totalPrice(5.99).status(OrderStatus.ACCEPTED).build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenReturn(updated);

        OrderResponse response = orderService.updateStatus(1L, request);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        verify(eventProducer).publishOrderStatusUpdated(any());
    }

    @Test
    @DisplayName("Status transition CREATED -> COMPLETED is invalid")
    void updateStatus_invalidTransition() {
        Order order = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(1).totalPrice(5.99).status(OrderStatus.CREATED).build();

        StatusUpdateRequest request = new StatusUpdateRequest();
        request.setStatus(OrderStatus.COMPLETED);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid status transition");
    }

    @Test
    @DisplayName("Any order can be CANCELLED from any state")
    void updateStatus_cancelFromAnyState() {
        Order order = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(1).totalPrice(5.99).status(OrderStatus.PREPARING).build();

        StatusUpdateRequest request = new StatusUpdateRequest();
        request.setStatus(OrderStatus.CANCELLED);

        Order cancelled = Order.builder()
                .id(1L).user(testUser).menuItem(testItem)
                .quantity(1).totalPrice(5.99).status(OrderStatus.CANCELLED).build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenReturn(cancelled);

        OrderResponse response = orderService.updateStatus(1L, request);
        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }
}
