package com.oa.approval.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 用户信息查询 Mapper - 查询 sys_user 表用于展示申请人姓名等信息
 * (所有服务共享同一数据库, 审批服务可直接读取 sys_user)
 */
@Mapper
public interface UserInfoMapper {

    @Select("SELECT id, real_name as realName, username, position FROM sys_user WHERE id = #{userId}")
    Map<String, Object> getUserInfo(@Param("userId") Long userId);

    @Select("<script>SELECT id, real_name as realName, username, position FROM sys_user WHERE id IN " +
            "<foreach item='id' collection='userIds' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> getUserInfoList(@Param("userIds") List<Long> userIds);
}
