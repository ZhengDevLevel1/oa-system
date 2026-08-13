package com.oa.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.oa.file.entity.FileDelivery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface FileDeliveryMapper extends BaseMapper<FileDelivery> {

    /**
     * 分页查询发送给指定用户的文件列表 (join file_document, 排除已删除文件)
     */
    @Select("<script>" +
            "SELECT fd.id, fd.filename, fd.size, fd.type, fd.sender_id AS senderId, " +
            "       fd.company_id AS companyId, fd.target_type AS targetType, " +
            "       fd.target_id AS targetId, fd.create_time AS createTime " +
            "FROM file_delivery d " +
            "JOIN file_document fd ON d.file_id = fd.id " +
            "WHERE d.receiver_id = #{receiverId} AND fd.is_deleted = 0 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "  AND fd.filename LIKE CONCAT('%', #{keyword}, '%') " +
            "</if>" +
            "ORDER BY fd.create_time DESC" +
            "</script>")
    Page<Map<String, Object>> selectReceivedFiles(Page<Map<String, Object>> page,
                                                  @Param("receiverId") Long receiverId,
                                                  @Param("keyword") String keyword);

    /**
     * 查询某文件的接收者ID列表
     */
    @Select("SELECT receiver_id FROM file_delivery WHERE file_id = #{fileId}")
    List<Long> selectReceiverIdsByFileId(@Param("fileId") Long fileId);
}
