package com.oa.user.service;

import com.oa.user.entity.Menu;
import com.oa.user.entity.DeptMenuScope;
import java.util.List;

public interface MenuService {
    List<Menu> listAllMenus();
    List<String> getMenuCodesByDept(Long deptId);
    void assignMenusToDept(Long deptId, List<String> menuCodes, Long schemeId);

    /** 查询部门某菜单的数据范围目标 */
    List<DeptMenuScope> getScopesByDeptMenu(Long deptId, String menuCode);

    /** 保存部门某菜单的数据范围目标(全量覆盖) */
    void saveScopesForDeptMenu(Long deptId, String menuCode, List<DeptMenuScope> scopes, Long schemeId);

    /** 查询部门所有菜单的数据范围目标 */
    List<DeptMenuScope> getAllScopesByDept(Long deptId);
}
