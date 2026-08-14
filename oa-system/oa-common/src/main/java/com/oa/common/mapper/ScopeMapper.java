package com.oa.common.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 数据范围查询 Mapper (所有服务共享, 查询 sys_dept / sys_user / sys_dept_menu_scope 表)
 */
@Mapper
public interface ScopeMapper {

    /**
     * 查询公司下所有部门ID (含一级和二级)
     */
    @Select("SELECT id FROM sys_dept WHERE company_id = #{companyId}")
    List<Long> getDeptIdsByCompany(@Param("companyId") Long companyId);

    /**
     * 查询一级部门及其所有二级子部门ID
     * 传 parentId=0 时查所有一级, 传具体一级部门ID时查该部门及其子部门
     */
    @Select("SELECT id FROM sys_dept WHERE company_id = #{companyId} AND (id = #{l1DeptId} OR parent_id = #{l1DeptId})")
    List<Long> getDeptIdsWithChildren(@Param("companyId") Long companyId, @Param("l1DeptId") Long l1DeptId);

    /**
     * 查询部门下的所有用户ID (含部门本身及其子部门成员)
     */
    @Select("SELECT id FROM sys_user WHERE status = 1 AND company_id = #{companyId} AND " +
            "(dept_id = #{deptId} OR dept_id IN (SELECT id FROM sys_dept WHERE parent_id = #{deptId}))")
    List<Long> getUserIdsByDept(@Param("companyId") Long companyId, @Param("deptId") Long deptId);

    /**
     * 查询公司下所有启用的用户ID
     */
    @Select("SELECT id FROM sys_user WHERE status = 1 AND company_id = #{companyId}")
    List<Long> getUserIdsByCompany(@Param("companyId") Long companyId);

    /**
     * 查询指定部门列表中的所有用户ID
     */
    @Select("<script>SELECT id FROM sys_user WHERE status = 1 AND dept_id IN " +
            "<foreach item='id' collection='deptIds' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Long> getUserIdsByDeptIds(@Param("deptIds") List<Long> deptIds);

    /**
     * 查询用户的基本信息(用于校验目标用户是否在范围内)
     */
    @Select("SELECT company_id FROM sys_user WHERE id = #{userId}")
    Long getCompanyIdByUser(@Param("userId") Long userId);

    /**
     * 查询用户所属部门ID
     */
    @Select("SELECT dept_id FROM sys_user WHERE id = #{userId}")
    Long getDeptIdByUser(@Param("userId") Long userId);

    /**
     * 查询部门某菜单的数据范围目标 (从 sys_dept_menu_scope 表)
     * 返回 targetType(dept/company) 和 targetId
     */
    @Select("SELECT target_type AS targetType, target_id AS targetId " +
            "FROM sys_dept_menu_scope WHERE dept_id = #{deptId} AND menu_code = #{menuCode}")
    List<Map<String, Object>> getScopeTargets(@Param("deptId") Long deptId, @Param("menuCode") String menuCode);

    /**
     * 查询多个部门ID下的所有用户ID (跨公司)
     */
    @Select("<script>SELECT id FROM sys_user WHERE status = 1 AND dept_id IN " +
            "<foreach item='id' collection='deptIds' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Long> getUserIdsByDeptIdsNoCompany(@Param("deptIds") List<Long> deptIds);
}
