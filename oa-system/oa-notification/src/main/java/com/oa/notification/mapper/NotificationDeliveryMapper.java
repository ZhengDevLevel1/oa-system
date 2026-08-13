package com.oa.notification.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.oa.notification.entity.NotificationDelivery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 通知送达 Mapper
 */
@Mapper
public interface NotificationDeliveryMapper extends BaseMapper<NotificationDelivery> {

    /**
     * 分页查询发送给某用户的通知(关联notification, 过滤已删除)
     *
     * @param page       分页参数
     * @param receiverId 接收者ID
     * @param unreadOnly 是否仅未读
     */
    @Select("<script>" +
            "SELECT d.id AS deliveryId, d.notification_id AS notificationId, d.is_read AS isRead, d.create_time AS createTime, " +
            "n.sender_id AS senderId, n.company_id AS companyId, n.target_type AS targetType, n.target_id AS targetId, " +
            "n.title, n.content, n.type " +
            "FROM msg_notification_delivery d " +
            "INNER JOIN msg_notification n ON d.notification_id = n.id " +
            "WHERE d.receiver_id = #{receiverId} AND n.is_deleted = 0 " +
            "<if test='unreadOnly'>AND d.is_read = 0 </if>" +
            "ORDER BY d.create_time DESC" +
            "</script>")
    IPage<Map<String, Object>> selectReceivedPage(IPage<Map<String, Object>> page,
                                                   @Param("receiverId") Long receiverId,
                                                   @Param("unreadOnly") boolean unreadOnly);

    /**
     * 统计未读通知数(关联notification, 过滤已删除)
     */
    @Select("SELECT COUNT(1) FROM msg_notification_delivery d " +
            "INNER JOIN msg_notification n ON d.notification_id = n.id " +
            "WHERE d.receiver_id = #{receiverId} AND d.is_read = 0 AND n.is_deleted = 0")
    long countUnread(@Param("receiverId") Long receiverId);
}
