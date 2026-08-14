package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.user.entity.DeptMenu;
import com.oa.user.entity.DeptMenuScope;
import com.oa.user.entity.Menu;
import com.oa.user.mapper.DeptMenuMapper;
import com.oa.user.mapper.DeptMenuScopeMapper;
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
    private final DeptMenuScopeMapper deptMenuScopeMapper;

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
    public void assignMenusToDept(Long deptId, List<String> menuCodes, Long schemeId) {
        // 先清除旧授权
        deptMenuMapper.delete(
                new LambdaQueryWrapper<DeptMenu>().eq(DeptMenu::getDeptId, deptId));
        // 再写入新授权
        if (menuCodes != null) {
            for (String code : menuCodes) {
                DeptMenu dm = new DeptMenu();
                dm.setDeptId(deptId);
                dm.setMenuCode(code);
                dm.setSchemeId(schemeId);
                deptMenuMapper.insert(dm);
            }
        }
        log.info("部门菜单授权更新: deptId={}, menus={}, schemeId={}", deptId, menuCodes, schemeId);
    }

    @Override
    public List<DeptMenuScope> getScopesByDeptMenu(Long deptId, String menuCode) {
        return deptMenuScopeMapper.selectList(
                new LambdaQueryWrapper<DeptMenuScope>()
                        .eq(DeptMenuScope::getDeptId, deptId)
                        .eq(DeptMenuScope::getMenuCode, menuCode));
    }

    @Override
    @Transactional
    public void saveScopesForDeptMenu(Long deptId, String menuCode, List<DeptMenuScope> scopes, Long schemeId) {
        // 先清除旧范围
        deptMenuScopeMapper.delete(
                new LambdaQueryWrapper<DeptMenuScope>()
                        .eq(DeptMenuScope::getDeptId, deptId)
                        .eq(DeptMenuScope::getMenuCode, menuCode));
        // 写入新范围
        if (scopes != null) {
            for (DeptMenuScope s : scopes) {
                s.setDeptId(deptId);
                s.setMenuCode(menuCode);
                s.setSchemeId(schemeId);
                deptMenuScopeMapper.insert(s);
            }
        }
        log.info("部门菜单数据范围更新: deptId={}, menuCode={}, scopeCount={}, schemeId={}",
                deptId, menuCode, scopes != null ? scopes.size() : 0, schemeId);
    }

    @Override
    public List<DeptMenuScope> getAllScopesByDept(Long deptId) {
        return deptMenuScopeMapper.selectList(
                new LambdaQueryWrapper<DeptMenuScope>().eq(DeptMenuScope::getDeptId, deptId));
    }
}
