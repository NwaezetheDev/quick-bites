package com.quickbites.controller;

import com.quickbites.service.SSEService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders/stream")
@RequiredArgsConstructor
public class SSEController {

    private final SSEService sseService;

    @GetMapping("/{orderId}")
    public SseEmitter streamOrder(@PathVariable Long orderId) {
        return sseService.subscribeToOrder(orderId);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public SseEmitter streamAdmin() {
        return sseService.subscribeAdmin();
    }
}
