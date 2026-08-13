package com.oa.auth.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用于在认证服务中查询用户有效菜单权限(跨表查询 sys_menu / sys_dept_menu)
 */
@Mapper
public interface AuthMenuMapper {

    @Select("SELECT code FROM sys_menu ORDER BY sort_order")
    List<String> allMenuCodes();

    @Select("SELECT menu_code FROM sys_dept_menu WHERE dept_id = #{deptId}")
    List<String> menusByDept(@Param("deptId") Long deptId);
}
