package com.oa.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知送达表 (每个接收者一条记录, 含已读状态)
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("msg_notification_delivery")
public class NotificationDelivery extends BaseEntity {
    /** 通知ID */
    private Long notificationId;
    /** 接收者ID */
    private Long receiverId;
    /** 0=未读 1=已读 */
    private Integer isRead;
}
