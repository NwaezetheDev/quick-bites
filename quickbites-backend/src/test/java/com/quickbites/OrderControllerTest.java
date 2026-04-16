package com.quickbites;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbites.controller.OrderController;
import com.quickbites.dto.OrderRequest;
import com.quickbites.dto.OrderResponse;
import com.quickbites.dto.StatusUpdateRequest;
import com.quickbites.model.OrderStatus;
import com.quickbites.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private OrderService orderService;

    private OrderResponse sampleOrder() {
        return OrderResponse.builder()
                .id(1L).userId(1L).customerName("John")
                .itemName("Cheeseburger").category("Burgers")
                .quantity(2).totalPrice(11.98)
                .status(OrderStatus.CREATED)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("CUSTOMER can place an order")
    void placeOrder_asCustomer() throws Exception {
        OrderRequest req = new OrderRequest();
        req.setMenuItemId(1L);
        req.setQuantity(2);

        when(orderService.placeOrder(any())).thenReturn(sampleOrder());

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalPrice").value(11.98));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN cannot place orders")
    void placeOrder_asAdmin_forbidden() throws Exception {
        OrderRequest req = new OrderRequest();
        req.setMenuItemId(1L);
        req.setQuantity(1);

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN can get all orders")
    void getAllOrders_asAdmin() throws Exception {
        when(orderService.getAllOrders()).thenReturn(List.of(sampleOrder()));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("CUSTOMER cannot access admin order list")
    void getAllOrders_asCustomer_forbidden() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN can update order status")
    void updateStatus_asAdmin() throws Exception {
        StatusUpdateRequest req = new StatusUpdateRequest();
        req.setStatus(OrderStatus.ACCEPTED);

        OrderResponse updated = sampleOrder();
        updated.setStatus(OrderStatus.ACCEPTED);

        when(orderService.updateStatus(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/orders/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    @DisplayName("Unauthenticated request returns 401")
    void unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/orders/my"))
                .andExpect(status().isUnauthorized());
    }
}
