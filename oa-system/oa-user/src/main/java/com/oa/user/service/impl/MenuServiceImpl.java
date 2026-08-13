package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.user.entity.DeptMenu;
import com.oa.user.entity.Menu;
import com.oa.user.mapper.DeptMenuMapper;
import com.oa.user.mapper.MenuMapper;
import com.oa.user.service.MenuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MenuServiceImpl implements MenuService {

    private final MenuMapper menuMapper;
    private final DeptMenuMapper deptMenuMapper;

    @Override
    public List<Menu> listAllMenus() {
        return menuMapper.selectList(
                new LambdaQueryWrapper<Menu>().orderByAsc(Menu::getSortOrder));
    }

    @Override
    public List<String> getMenuCodesByDept(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        return deptMenuMapper.selectList(
                        new LambdaQueryWrapper<DeptMenu>().eq(DeptMenu::getDeptId, deptId))
                .stream()
                .map(DeptMenu::getMenuCode)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void assignMenusToDept(Long deptId, List<String> menuCodes) {
        // 先清除旧授权
        deptMenuMapper.delete(
                new LambdaQueryWrapper<DeptMenu>().eq(DeptMenu::getDeptId, deptId));
        // 再写入新授权
        if (menuCodes != null) {
            for (String code : menuCodes) {
                DeptMenu dm = new DeptMenu();
                dm.setDeptId(deptId);
                dm.setMenuCode(code);
                deptMenuMapper.insert(dm);
            }
        }
        log.info("部门菜单授权更新: deptId={}, menus={}", deptId, menuCodes);
    }
}
