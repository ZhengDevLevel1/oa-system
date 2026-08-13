package com.oa.notification.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.oa.notification.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 通知主表 Mapper
 */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {

    /**
     * 管理列表分页查询: 查询指定发送者范围内的通知(未删除)
     *
     * @param page      分页参数
     * @param senderIds 发送者ID列表(null=不限, 即超管查全部)
     * @param keyword   标题/内容关键词
     */
    @Select("<script>" +
            "SELECT * FROM msg_notification WHERE is_deleted = 0 " +
            "<if test='senderIds != null'>AND sender_id IN " +
            "<foreach item='id' collection='senderIds' open='(' separator=',' close=')'>#{id}</foreach> </if>" +
            "<if test='keyword != null and keyword != \"\"'>AND (title LIKE CONCAT('%',#{keyword},'%') OR content LIKE CONCAT('%',#{keyword},'%')) </if>" +
            "ORDER BY create_time DESC" +
            "</script>")
    IPage<Notification> selectManagePage(IPage<Notification> page,
                                        @Param("senderIds") List<Long> senderIds,
                                        @Param("keyword") String keyword);
}
