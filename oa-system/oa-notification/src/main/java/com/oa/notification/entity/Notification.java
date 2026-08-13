package com.oa.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 消息通知表 (广播主表)
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("msg_notification")
public class Notification extends BaseEntity {
    /** 发送者ID(0=系统) */
    private Long senderId;
    /** 所属公司ID */
    private Long companyId;
    /** 目标类型: dept=部门 company=全公司 self=单人 */
    private String targetType;
    /** 目标ID(部门ID或公司ID) */
    private Long targetId;
    private String title;
    private String content;
    /** system/approval/attendance/user */
    private String type;
    /** 0=正常 1=已删除(删除后接收者不可见) */
    private Integer isDeleted;
}
