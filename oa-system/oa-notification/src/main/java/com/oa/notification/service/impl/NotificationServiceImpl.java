package com.oa.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.notification.entity.Notification;
import com.oa.notification.entity.NotificationDelivery;
import com.oa.notification.mapper.NotificationDeliveryMapper;
import com.oa.notification.mapper.NotificationMapper;
import com.oa.notification.mapper.UserInfoMapper;
import com.oa.notification.service.NotificationService;
import com.oa.notification.websocket.WebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 通知服务实现 - 广播模型
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;
    private final NotificationDeliveryMapper deliveryMapper;
    private final UserInfoMapper userInfoMapper;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 广播发送通知 (发送给部门或公司下所有成员)
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void send(Long senderId, Long companyId, String targetType, Long targetId,
                     String title, String content, String type) {
        // 创建通知主记录
        Notification notification = new Notification();
        notification.setSenderId(senderId);
        notification.setCompanyId(companyId);
        notification.setTargetType(targetType);
        notification.setTargetId(targetId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setIsDeleted(0);
        notificationMapper.insert(notification);

        // 获取目标成员列表
        List<Long> receiverIds;
        if ("company".equals(targetType)) {
            receiverIds = dataScopeHelper.getUserIdsByCompany(targetId);
        } else if ("dept".equals(targetType)) {
            receiverIds = dataScopeHelper.getUserIdsByDept(companyId, targetId);
        } else {
            receiverIds = Collections.emptyList();
        }

        // 为每个成员创建送达记录
        for (Long receiverId : receiverIds) {
            NotificationDelivery delivery = new NotificationDelivery();
            delivery.setNotificationId(notification.getId());
            delivery.setReceiverId(receiverId);
            delivery.setIsRead(0);
            deliveryMapper.insert(delivery);

            // WebSocket实时推送
            WebSocketHandler.sendToUser(receiverId, notification);
        }

        log.info("广播通知: senderId={}, targetType={}, targetId={}, receivers={}",
                senderId, targetType, targetId, receiverIds.size());
    }

    /**
     * 内部系统通知发送 (单用户, 由RabbitMQ消费者调用)
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void send(Long userId, String title, String content, String type) {
        Notification notification = new Notification();
        notification.setSenderId(0L); // 系统
        notification.setCompanyId(0L);
        notification.setTargetType("self");
        notification.setTargetId(userId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setIsDeleted(0);
        notificationMapper.insert(notification);

        // 创建单条送达记录
        NotificationDelivery delivery = new NotificationDelivery();
        delivery.setNotificationId(notification.getId());
        delivery.setReceiverId(userId);
        delivery.setIsRead(0);
        deliveryMapper.insert(delivery);

        // WebSocket实时推送
        WebSocketHandler.sendToUser(userId, notification);

        log.info("系统通知: userId={}, title={}, type={}", userId, title, type);
    }

    /**
     * 查询发送给自己的通知列表
     */
    @Override
    public PageResult<Map<String, Object>> listReceived(Long receiverId, boolean unreadOnly, int page, int size) {
        Page<Map<String, Object>> p = new Page<>(page, size);
        deliveryMapper.selectReceivedPage(p, receiverId, unreadOnly);

        List<Map<String, Object>> records = p.getRecords();
        enrichSenderNames(records);

        return PageResult.of(records, p.getTotal(), page, size);
    }

    /**
     * 获取未读通知数
     */
    @Override
    public long getUnreadCount(Long receiverId) {
        return deliveryMapper.countUnread(receiverId);
    }

    /**
     * 标记单条通知为已读
     */
    @Override
    public void markAsRead(Long notificationId, Long receiverId) {
        NotificationDelivery update = new NotificationDelivery();
        update.setIsRead(1);
        deliveryMapper.update(update, new LambdaUpdateWrapper<NotificationDelivery>()
                .eq(NotificationDelivery::getNotificationId, notificationId)
                .eq(NotificationDelivery::getReceiverId, receiverId));
    }

    /**
     * 标记所有未读通知为已读
     */
    @Override
    public void markAllAsRead(Long receiverId) {
        NotificationDelivery update = new NotificationDelivery();
        update.setIsRead(1);
        deliveryMapper.update(update, new LambdaUpdateWrapper<NotificationDelivery>()
                .eq(NotificationDelivery::getReceiverId, receiverId)
                .eq(NotificationDelivery::getIsRead, 0));
    }

    /**
     * 管理列表: 查询自己和下级发送的通知
     */
    @Override
    public PageResult<Map<String, Object>> listManage(Long userId, DataScope scope, String keyword, int page, int size) {
        Page<Notification> p = new Page<>(page, size);

        // 计算发送者范围: 超管查全部, 其他人查自己+下级
        List<Long> senderIds = null;
        if (!scope.isAll()) {
            senderIds = new ArrayList<>();
            senderIds.add(userId);
            if (!scope.isSelf()) {
                List<Long> scopeUserIds = dataScopeHelper.getUserIdsInScope(scope);
                for (Long id : scopeUserIds) {
                    if (!senderIds.contains(id)) {
                        senderIds.add(id);
                    }
                }
            }
        }

        notificationMapper.selectManagePage(p, senderIds, keyword);

        // 构建结果, 注入发送者名称
        List<Map<String, Object>> records = new ArrayList<>();
        Set<Long> senderIdSet = new HashSet<>();
        for (Notification n : p.getRecords()) {
            if (n.getSenderId() != null && n.getSenderId() != 0L) {
                senderIdSet.add(n.getSenderId());
            }
        }

        Map<Long, String> senderNameMap = loadSenderNames(senderIdSet);

        for (Notification n : p.getRecords()) {
            Map<String, Object> record = new HashMap<>();
            record.put("id", n.getId());
            record.put("senderId", n.getSenderId());
            record.put("senderName", n.getSenderId() != null && n.getSenderId() == 0L
                    ? "系统" : senderNameMap.get(n.getSenderId()));
            record.put("companyId", n.getCompanyId());
            record.put("targetType", n.getTargetType());
            record.put("targetId", n.getTargetId());
            record.put("title", n.getTitle());
            record.put("content", n.getContent());
            record.put("type", n.getType());
            record.put("createTime", n.getCreateTime());
            records.add(record);
        }

        return PageResult.of(records, p.getTotal(), page, size);
    }

    /**
     * 软删除通知 (仅发送者本人或上级可删除)
     */
    @Override
    public void deleteNotification(Long notificationId, Long userId, DataScope scope) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new RuntimeException("通知不存在");
        }

        // 权限校验: 删除者是发送者本人 或 发送者在删除者的数据范围内
        boolean canDelete;
        if (scope.isAll()) {
            // 超管可删除任意通知
            canDelete = true;
        } else if (notification.getSenderId() != null && notification.getSenderId().equals(userId)) {
            // 自己发送的通知
            canDelete = true;
        } else if (notification.getSenderId() != null && notification.getSenderId() == 0L) {
            // 系统通知, 非超管不可删除
            canDelete = false;
        } else {
            // 检查发送者是否在删除者的范围内
            List<Long> scopeUserIds = new ArrayList<>();
            scopeUserIds.add(userId);
            if (!scope.isSelf()) {
                List<Long> subordinates = dataScopeHelper.getUserIdsInScope(scope);
                for (Long id : subordinates) {
                    if (!scopeUserIds.contains(id)) {
                        scopeUserIds.add(id);
                    }
                }
            }
            canDelete = scopeUserIds.contains(notification.getSenderId());
        }

        if (!canDelete) {
            throw new RuntimeException("无权删除此通知");
        }

        notification.setIsDeleted(1);
        notificationMapper.updateById(notification);
        log.info("删除通知: id={}, operator={}", notificationId, userId);
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 为通知列表注入发送者名称
     */
    private void enrichSenderNames(List<Map<String, Object>> records) {
        Set<Long> senderIdSet = new HashSet<>();
        for (Map<String, Object> r : records) {
            Object sid = r.get("senderId");
            if (sid != null) {
                Long senderId = toLong(sid);
                if (senderId != null && senderId != 0L) {
                    senderIdSet.add(senderId);
                }
            }
        }

        Map<Long, String> senderNameMap = loadSenderNames(senderIdSet);

        for (Map<String, Object> r : records) {
            Object sid = r.get("senderId");
            if (sid != null) {
                Long senderId = toLong(sid);
                if (senderId != null && senderId == 0L) {
                    r.put("senderName", "系统");
                } else {
                    r.put("senderName", senderNameMap.get(senderId));
                }
            }
        }
    }

    /**
     * 批量加载发送者名称
     */
    private Map<Long, String> loadSenderNames(Set<Long> senderIds) {
        Map<Long, String> result = new HashMap<>();
        if (senderIds == null || senderIds.isEmpty()) {
            return result;
        }
        List<Map<String, Object>> userInfoList = userInfoMapper.getUserInfoList(new ArrayList<>(senderIds));
        for (Map<String, Object> info : userInfoList) {
            Long id = toLong(info.get("id"));
            String realName = (String) info.get("realName");
            if (id != null) {
                result.put(id, realName);
            }
        }
        return result;
    }

    /**
     * 安全将Object转Long
     */
    private Long toLong(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof Long) {
            return (Long) obj;
        }
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        try {
            return Long.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
