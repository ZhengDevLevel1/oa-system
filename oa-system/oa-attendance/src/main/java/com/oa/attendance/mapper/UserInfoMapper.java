package com.oa.attendance.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 用户信息查询 Mapper (考勤服务跨模块查询 sys_user 表)
 * 用于管理端考勤列表展示用户真实姓名
 */
@Mapper
public interface UserInfoMapper {

    /**
     * 根据用户ID列表批量查询用户信息 (id, real_name, username, position)
     */
    @Select("<script>SELECT id, real_name AS realName, username, position FROM sys_user WHERE id IN " +
            "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> findUserInfoByIds(@Param("ids") Collection<Long> ids);

    /**
     * 根据关键词搜索用户ID (匹配真实姓名或用户名)
     */
    @Select("SELECT id FROM sys_user WHERE real_name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR username LIKE CONCAT('%', #{keyword}, '%')")
    List<Long> findUserIdsByKeyword(@Param("keyword") String keyword);
}
