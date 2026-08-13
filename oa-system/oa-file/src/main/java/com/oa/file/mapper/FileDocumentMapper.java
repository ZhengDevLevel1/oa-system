package com.oa.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.oa.file.entity.FileDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface FileDocumentMapper extends BaseMapper<FileDocument> {

    /**
     * 管理视图: 分页查询指定发送者范围内的文件 (排除已删除)
     * 当 userIds 为 null 或空时不按发送者过滤 (超管查看全部)
     */
    @Select("<script>" +
            "SELECT id, filename, size, type, sender_id AS senderId, company_id AS companyId, " +
            "       target_type AS targetType, target_id AS targetId, create_time AS createTime " +
            "FROM file_document " +
            "WHERE is_deleted = 0 " +
            "<if test='userIds != null and userIds.size() > 0'>" +
            "  AND sender_id IN " +
            "  <foreach item='id' collection='userIds' open='(' separator=',' close=')'>#{id}</foreach> " +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "  AND filename LIKE CONCAT('%', #{keyword}, '%') " +
            "</if>" +
            "ORDER BY create_time DESC" +
            "</script>")
    Page<Map<String, Object>> selectManageFiles(Page<Map<String, Object>> page,
                                                @Param("userIds") List<Long> userIds,
                                                @Param("keyword") String keyword);
}
