package com.oa.file.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 用户信息查询 Mapper (跨服务查询 sys_user, 仅用于读取发送者姓名等展示信息)
 */
@Mapper
public interface UserInfoMapper {

    /**
     * 批量查询用户基本信息 (id, realName, username, position)
     */
    @Select("<script>SELECT id, real_name AS realName, username, position FROM sys_user WHERE id IN " +
            "<foreach item='id' collection='userIds' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> getUserInfoList(@Param("userIds") List<Long> userIds);

    /**
     * 查询单个用户的基本信息
     */
    @Select("SELECT id, real_name AS realName, username, position FROM sys_user WHERE id = #{userId}")
    Map<String, Object> getUserInfo(@Param("userId") Long userId);
}
