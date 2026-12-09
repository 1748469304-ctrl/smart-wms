package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.entity.SysNotification;
import com.smartwms.wms.mapper.SysNotificationMapper;
import com.smartwms.wms.util.WmsUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 站内通知：物联网告警、系统消息统一走这里。
 * 链路：notify() → 实时 SSE 推送 + 投递 RabbitMQ(wms.topic / notify.*) → 消费者落库；
 * Broker 不可用时降级为同步落库，保证通知不丢。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final RabbitTemplate rabbitTemplate;
    private final SysNotificationMapper notificationMapper;
    private final SseEventPublisher sseEventPublisher;
    private final ObjectMapper objectMapper;
    private final WmsUtil wmsUtil;

    /** Broker 最近一次不可达的时间戳；60 秒内不再尝试投递，避免每条通知都等待连接超时 */
    private volatile long brokerDownSince = 0;

    public void notify(String type, int level, String title, String content, String bizKey) {
        Map<String, Object> payload = Map.of("type", type, "level", level, "title", title,
                "content", content, "bizKey", bizKey == null ? "" : bizKey);
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            json = "{\"type\":\"" + type + "\",\"title\":\"" + title + "\",\"content\":\"" + content + "\"}";
        }
        sseEventPublisher.publish("notification", json);
        if (System.currentTimeMillis() - brokerDownSince < 60_000) {
            save(json);
            return;
        }
        try {
            rabbitTemplate.convertAndSend("wms.topic", "notify." + type, json);
        } catch (AmqpException | IllegalStateException e) {
            log.warn("RabbitMQ 不可达，通知改为同步落库：{}", String.valueOf(e.getMessage()));
            brokerDownSince = System.currentTimeMillis();
            save(json);
        }
    }

    /** 消费通知消息并落库 */
    @RabbitListener(queues = "wms.notification")
    public void onMessage(String json) {
        save(json);
    }

    void save(String json) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = objectMapper.readValue(json, Map.class);
            SysNotification n = new SysNotification();
            n.setType(String.valueOf(m.getOrDefault("type", "system")));
            n.setLevel(m.get("level") instanceof Number num ? num.intValue() : 2);
            n.setTitle(String.valueOf(m.getOrDefault("title", "系统通知")));
            n.setContent(String.valueOf(m.getOrDefault("content", "")));
            n.setBizKey(m.get("bizKey") == null ? null : String.valueOf(m.get("bizKey")));
            n.setIsRead(0);
            n.setCreateBy("system");
            notificationMapper.insert(n);
        } catch (Exception e) {
            log.error("通知落库失败：{}", json, e);
        }
    }

    public IPage<SysNotification> page(PageQuery page, Integer isRead) {
        return notificationMapper.selectPage(new Page<>(page.getPageNum(), page.getPageSize()),
                new LambdaQueryWrapper<SysNotification>()
                        .eq(isRead != null, SysNotification::getIsRead, isRead)
                        .orderByDesc(SysNotification::getCreateTime));
    }

    public Map<String, Object> unreadCount() {
        Long unread = notificationMapper.selectCount(new LambdaQueryWrapper<SysNotification>()
                .eq(SysNotification::getIsRead, 0));
        return Map.of("unread", unread == null ? 0 : unread);
    }

    public void markRead(java.util.List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请选择要标记的通知");
        }
        SysNotification upd = new SysNotification();
        upd.setIsRead(1);
        upd.setUpdateTime(LocalDateTime.now());
        notificationMapper.update(upd, new LambdaQueryWrapper<SysNotification>()
                .in(SysNotification::getId, ids).eq(SysNotification::getIsRead, 0));
    }

    public void markAllRead() {
        SysNotification upd = new SysNotification();
        upd.setIsRead(1);
        upd.setUpdateTime(LocalDateTime.now());
        notificationMapper.update(upd, new LambdaQueryWrapper<SysNotification>().eq(SysNotification::getIsRead, 0));
    }

    /** 消息队列拓扑：主题交换机 wms.topic，通知队列 wms.notification，路由键 notify.* */
    @Configuration
    public static class MqTopology {
        @Bean
        public TopicExchange wmsTopicExchange() {
            return new TopicExchange("wms.topic", true, false);
        }

        @Bean
        public org.springframework.amqp.core.Queue wmsNotificationQueue() {
            return QueueBuilder.durable("wms.notification").build();
        }

        @Bean
        public Binding wmsNotificationBinding() {
            return BindingBuilder.bind(wmsNotificationQueue()).to(wmsTopicExchange()).with("notify.*");
        }
    }
}
