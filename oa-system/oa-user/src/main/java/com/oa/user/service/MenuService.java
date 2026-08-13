package com.oa.user.service;

import com.oa.user.entity.Menu;
import java.util.List;

public interface MenuService {
    List<Menu> listAllMenus();
    List<String> getMenuCodesByDept(Long deptId);
    void assignMenusToDept(Long deptId, List<String> menuCodes);
}
