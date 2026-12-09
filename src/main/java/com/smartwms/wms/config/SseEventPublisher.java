package com.smartwms.wms.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SSE 事件发布器：工作台实时刷新。
 * 入库收货、出库发货、盘点审核等库存变动后 publish，前端 EventSource 收到事件即重新拉取看板。
 */
@Slf4j
@Component
public class SseEventPublisher {

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        // 立即回一帧 connected：浏览器 EventSource 收到首帧才进入 open 状态，
        // 否则要等到 20s 心跳或下一次业务事件，期间连接状态无法确认
        try {
            emitter.send(SseEmitter.event().name("connected").data("{\"type\":\"connected\"}"));
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void publish(String event, String data) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(event).data(data));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }

    /** 心跳保活：本地演示环境无代理，主要为兜底清理失效连接 */
    @Scheduled(fixedRate = 20000)
    public void heartbeat() {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().comment("hb"));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }
}
