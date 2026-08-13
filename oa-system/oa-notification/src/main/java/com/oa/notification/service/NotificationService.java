package com.oa.notification.service;

import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;

import java.util.Map;

public interface NotificationService {

    /**
     * 广播发送通知 (发送给部门或公司下所有成员)
     *
     * @param senderId   发送者ID
     * @param companyId   所属公司ID
     * @param targetType  目标类型: dept/company
     * @param targetId    目标ID(部门ID或公司ID)
     * @param title       标题
     * @param content     内容
     * @param type        类型: system/approval/attendance/user
     */
    void send(Long senderId, Long companyId, String targetType, Long targetId, String title, String content, String type);

    /**
     * 内部系统通知发送 (单用户, 由RabbitMQ消费者调用)
     *
     * @param userId   接收用户ID
     * @param title    标题
     * @param content  内容
     * @param type     类型: system/approval/attendance
     */
    void send(Long userId, String title, String content, String type);

    /**
     * 查询发送给自己的通知列表
     *
     * @param receiverId  接收者ID
     * @param unreadOnly  是否仅未读
     * @param page        页码
     * @param size        每页条数
     */
    PageResult<Map<String, Object>> listReceived(Long receiverId, boolean unreadOnly, int page, int size);

    /**
     * 获取未读通知数
     */
    long getUnreadCount(Long receiverId);

    /**
     * 标记单条通知为已读
     */
    void markAsRead(Long notificationId, Long receiverId);

    /**
     * 标记所有未读通知为已读
     */
    void markAllAsRead(Long receiverId);

    /**
     * 管理列表: 查询自己和下级发送的通知
     *
     * @param userId  操作者ID
     * @param scope   数据范围
     * @param keyword 关键词
     * @param page    页码
     * @param size    每页条数
     */
    PageResult<Map<String, Object>> listManage(Long userId, DataScope scope, String keyword, int page, int size);

    /**
     * 软删除通知 (仅发送者本人或上级可删除)
     *
     * @param notificationId 通知ID
     * @param userId         操作者ID
     * @param scope          数据范围
     */
    void deleteNotification(Long notificationId, Long userId, DataScope scope);
}
