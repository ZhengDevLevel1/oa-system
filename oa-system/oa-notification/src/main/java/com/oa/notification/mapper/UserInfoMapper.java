package com.oa.notification.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 用户信息查询 Mapper (查询共享数据库 sys_user 表)
 */
@Mapper
public interface UserInfoMapper {

    /**
     * 根据用户ID列表查询用户基本信息
     */
    @Select("<script>SELECT id, real_name AS realName, username, position FROM sys_user WHERE id IN " +
            "<foreach item='id' collection='userIds' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> getUserInfoList(@Param("userIds") List<Long> userIds);
}
