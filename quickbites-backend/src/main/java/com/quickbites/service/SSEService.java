package com.quickbites.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
public class SSEService {

    // Map of orderId -> list of emitters subscribed to that order
    private final Map<Long, List<SseEmitter>> orderEmitters = new ConcurrentHashMap<>();

    // Emitters for admin broadcast (all order events)
    private final List<SseEmitter> adminEmitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribeToOrder(Long orderId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        orderEmitters.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeOrderEmitter(orderId, emitter));
        emitter.onTimeout(() -> removeOrderEmitter(orderId, emitter));
        emitter.onError(e -> removeOrderEmitter(orderId, emitter));

        return emitter;
    }

    public SseEmitter subscribeAdmin() {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        adminEmitters.add(emitter);

        emitter.onCompletion(() -> adminEmitters.remove(emitter));
        emitter.onTimeout(() -> adminEmitters.remove(emitter));
        emitter.onError(e -> adminEmitters.remove(emitter));

        return emitter;
    }

    public void sendOrderUpdate(Long orderId, Object data) {
        List<SseEmitter> emitters = orderEmitters.getOrDefault(orderId, new ArrayList<>());
        sendToEmitters(emitters, "order-update", data);

        // Also notify all admins
        sendToEmitters(adminEmitters, "order-update", data);
    }

    public void broadcastRawEvent(String rawJson) {
        sendToEmitters(adminEmitters, "order-event", rawJson);
    }

    private void sendToEmitters(List<SseEmitter> emitters, String eventName, Object data) {
        List<SseEmitter> dead = new ArrayList<>();

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (IOException e) {
                dead.add(emitter);
                log.debug("SSE emitter dead, removing");
            }
        }
        emitters.removeAll(dead);
    }

    private void removeOrderEmitter(Long orderId, SseEmitter emitter) {
        List<SseEmitter> emitters = orderEmitters.get(orderId);
        if (emitters != null) {
            emitters.remove(emitter);
        }
    }
}
