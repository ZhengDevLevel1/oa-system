package com.oa.notification.mq;

import com.oa.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 通知消息消费者 - 接收来自审批/考勤等模块的RabbitMQ消息
 *
 * 消息体包含: userId, title, content, type
 * 调用内部send方法创建单用户系统通知(senderId=0, targetType=self)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationService notificationService;

    @RabbitListener(queues = "${rabbit.queue.system:oa.notification.system}")
    public void handleSystemNotification(Map<String, Object> msg) {
        processMessage(msg, "system");
    }

    @RabbitListener(queues = "${rabbit.queue.approval:oa.notification.approval}")
    public void handleApprovalNotification(Map<String, Object> msg) {
        processMessage(msg, "approval");
    }

    @RabbitListener(queues = "${rabbit.queue.attendance:oa.notification.attendance}")
    public void handleAttendanceNotification(Map<String, Object> msg) {
        processMessage(msg, "attendance");
    }

    /**
     * 处理消息: 调用内部send方法, 由service创建通知+送达记录+WebSocket推送
     */
    private void processMessage(Map<String, Object> msg, String defaultType) {
        try {
            Long userId = Long.valueOf(msg.get("userId").toString());
            String title = msg.get("title").toString();
            String content = msg.get("content").toString();
            String type = msg.getOrDefault("type", defaultType).toString();

            notificationService.send(userId, title, content, type);

            log.info("消息处理成功: userId={}, title={}, type={}", userId, title, type);
        } catch (Exception e) {
            log.error("消息处理失败: {}", e.getMessage(), e);
        }
    }
}
