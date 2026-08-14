package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.common.exception.BusinessException;
import com.oa.user.entity.MenuScheme;
import com.oa.user.entity.MenuSchemeItem;
import com.oa.user.entity.MenuSchemeItemScopeTarget;
import com.oa.user.mapper.MenuSchemeItemMapper;
import com.oa.user.mapper.MenuSchemeItemScopeTargetMapper;
import com.oa.user.mapper.MenuSchemeMapper;
import com.oa.user.service.MenuSchemeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MenuSchemeServiceImpl implements MenuSchemeService {

    private final MenuSchemeMapper menuSchemeMapper;
    private final MenuSchemeItemMapper menuSchemeItemMapper;
    private final MenuSchemeItemScopeTargetMapper scopeTargetMapper;

    @Override
    public List<MenuScheme> listSchemes(Long companyId) {
        LambdaQueryWrapper<MenuScheme> wrapper = new LambdaQueryWrapper<>();
        if (companyId != null) {
            wrapper.and(w -> w.isNull(MenuScheme::getCompanyId).or().eq(MenuScheme::getCompanyId, companyId));
        }
        wrapper.orderByDesc(MenuScheme::getCreateTime);
        List<MenuScheme> schemes = menuSchemeMapper.selectList(wrapper);
        for (MenuScheme s : schemes) {
            fillSchemeDetails(s);
        }
        return schemes;
    }

    @Override
    public MenuScheme getSchemeDetail(Long id) {
        MenuScheme scheme = menuSchemeMapper.selectById(id);
        if (scheme == null) throw new BusinessException("方案不存在");
        fillSchemeDetails(scheme);
        return scheme;
    }

    /** 填充方案的菜单codes、数据范围方案关联、直接目标选择 */
    private void fillSchemeDetails(MenuScheme scheme) {
        Long schemeId = scheme.getId();
        // 1. 菜单明细
        List<MenuSchemeItem> items = menuSchemeItemMapper.selectList(
                new LambdaQueryWrapper<MenuSchemeItem>().eq(MenuSchemeItem::getSchemeId, schemeId));
        scheme.setMenuCodes(items.stream().map(MenuSchemeItem::getMenuCode).collect(Collectors.toList()));
        // 2. 每个菜单的数据范围方案关联
        Map<String, Long> scopeSchemeIdsMap = new HashMap<>();
        for (MenuSchemeItem item : items) {
            if (item.getScopeSchemeId() != null) {
                scopeSchemeIdsMap.put(item.getMenuCode(), item.getScopeSchemeId());
            }
        }
        scheme.setMenuScopeSchemeIds(scopeSchemeIdsMap.isEmpty() ? null : scopeSchemeIdsMap);
        // 3. 直接目标选择
        List<MenuSchemeItemScopeTarget> targets = scopeTargetMapper.selectList(
                new LambdaQueryWrapper<MenuSchemeItemScopeTarget>()
                        .eq(MenuSchemeItemScopeTarget::getSchemeId, schemeId));
        if (targets != null && !targets.isEmpty()) {
            Map<String, List<Long>> deptIdsMap = new HashMap<>();
            Map<String, List<Long>> companyIdsMap = new HashMap<>();
            for (MenuSchemeItemScopeTarget t : targets) {
                if ("dept".equals(t.getTargetType())) {
                    deptIdsMap.computeIfAbsent(t.getMenuCode(), k -> new ArrayList<>()).add(t.getTargetId());
                } else if ("company".equals(t.getTargetType())) {
                    companyIdsMap.computeIfAbsent(t.getMenuCode(), k -> new ArrayList<>()).add(t.getTargetId());
                }
            }
            scheme.setMenuScopeDeptIds(deptIdsMap.isEmpty() ? null : deptIdsMap);
            scheme.setMenuScopeCompanyIds(companyIdsMap.isEmpty() ? null : companyIdsMap);
        }
    }

    @Override
    @Transactional
    public void addScheme(MenuScheme scheme) {
        if (scheme.getName() == null || scheme.getName().isEmpty()) {
            throw new BusinessException("方案名称不能为空");
        }
        menuSchemeMapper.insert(scheme);
        saveSchemeItems(scheme);
        log.info("新增菜单方案: id={}, name={}", scheme.getId(), scheme.getName());
    }

    @Override
    @Transactional
    public void updateScheme(MenuScheme scheme) {
        menuSchemeMapper.updateById(scheme);
        Long schemeId = scheme.getId();
        // 全量覆盖明细
        menuSchemeItemMapper.delete(
                new LambdaQueryWrapper<MenuSchemeItem>().eq(MenuSchemeItem::getSchemeId, schemeId));
        scopeTargetMapper.delete(
                new LambdaQueryWrapper<MenuSchemeItemScopeTarget>()
                        .eq(MenuSchemeItemScopeTarget::getSchemeId, schemeId));
        saveSchemeItems(scheme);
        log.info("更新菜单方案: id={}", scheme.getId());
    }

    private void saveSchemeItems(MenuScheme scheme) {
        Long schemeId = scheme.getId();
        if (scheme.getMenuCodes() != null) {
            Map<String, Long> scopeSchemeIdsMap = scheme.getMenuScopeSchemeIds();
            Map<String, List<Long>> deptIdsMap = scheme.getMenuScopeDeptIds();
            Map<String, List<Long>> companyIdsMap = scheme.getMenuScopeCompanyIds();
            for (String code : scheme.getMenuCodes()) {
                MenuSchemeItem item = new MenuSchemeItem();
                item.setSchemeId(schemeId);
                item.setMenuCode(code);
                if (scopeSchemeIdsMap != null && scopeSchemeIdsMap.containsKey(code)) {
                    item.setScopeSchemeId(scopeSchemeIdsMap.get(code));
                }
                menuSchemeItemMapper.insert(item);
                // 直接目标 - 部门
                if (deptIdsMap != null && deptIdsMap.containsKey(code)) {
                    for (Long deptId : deptIdsMap.get(code)) {
                        MenuSchemeItemScopeTarget t = new MenuSchemeItemScopeTarget();
                        t.setSchemeId(schemeId);
                        t.setMenuCode(code);
                        t.setTargetType("dept");
                        t.setTargetId(deptId);
                        scopeTargetMapper.insert(t);
                    }
                }
                // 直接目标 - 公司
                if (companyIdsMap != null && companyIdsMap.containsKey(code)) {
                    for (Long companyId : companyIdsMap.get(code)) {
                        MenuSchemeItemScopeTarget t = new MenuSchemeItemScopeTarget();
                        t.setSchemeId(schemeId);
                        t.setMenuCode(code);
                        t.setTargetType("company");
                        t.setTargetId(companyId);
                        scopeTargetMapper.insert(t);
                    }
                }
            }
        }
    }

    @Override
    @Transactional
    public void deleteScheme(Long id) {
        menuSchemeItemMapper.delete(
                new LambdaQueryWrapper<MenuSchemeItem>().eq(MenuSchemeItem::getSchemeId, id));
        scopeTargetMapper.delete(
                new LambdaQueryWrapper<MenuSchemeItemScopeTarget>()
                        .eq(MenuSchemeItemScopeTarget::getSchemeId, id));
        menuSchemeMapper.deleteById(id);
        log.info("删除菜单方案: id={}", id);
    }
}
