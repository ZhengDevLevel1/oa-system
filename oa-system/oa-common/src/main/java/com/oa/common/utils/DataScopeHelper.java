package com.oa.common.utils;

import com.oa.common.mapper.ScopeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据范围计算工具
 *
 * 两种模式:
 * 1. computeScope          - 基于职位的数据范围 (旧模式, 向后兼容)
 * 2. computeScopeByMenu    - 基于部门菜单配置的数据范围 (新模式, 从 sys_dept_menu_scope 读取)
 *
 * 新模式规则:
 *   super_admin → ALL
 *   有配置目标 → 将目标部门/公司转换为 deptIds 列表, 返回 DEPT_LIST
 *   无配置目标 → SELF (仅自己)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataScopeHelper {

    private final ScopeMapper scopeMapper;

    // ==================== 旧模式 (基于职位) ====================

    /**
     * 基于职位计算数据范围 (旧模式, 向后兼容)
     */
    public DataScope computeScope(Long userId, String role, String position, Long companyId, Long deptId) {
        if ("super_admin".equals(role)) {
            return DataScope.all();
        }
        if ("chairman".equals(position)) {
            return DataScope.company(companyId);
        }
        if ("manager".equals(position) && deptId != null) {
            List<Long> deptIds = scopeMapper.getDeptIdsWithChildren(companyId, deptId);
            return DataScope.deptList(companyId, deptIds);
        }
        if ("dept_leader".equals(position) && deptId != null) {
            return DataScope.deptList(companyId, Collections.singletonList(deptId));
        }
        return DataScope.self(userId);
    }

    // ==================== 新模式 (基于菜单配置) ====================

    /**
     * 基于部门菜单配置计算数据范围
     *
     * @param userId   用户ID
     * @param role     用户角色
     * @param deptId   用户所属部门ID
     * @param menuCode 当前访问的菜单编码
     * @return 数据范围
     */
    public DataScope computeScopeByMenu(Long userId, String role, Long deptId, String menuCode) {
        // 超管: 全部
        if ("super_admin".equals(role)) {
            return DataScope.all();
        }
        if (deptId == null || menuCode == null) {
            return DataScope.self(userId);
        }

        // 查询部门菜单数据范围配置
        List<Map<String, Object>> targets = scopeMapper.getScopeTargets(deptId, menuCode);
        if (targets == null || targets.isEmpty()) {
            log.debug("部门 {} 菜单 {} 无数据范围配置, 默认SELF", deptId, menuCode);
            return DataScope.self(userId);
        }

        // 收集目标部门ID
        Set<Long> deptIdSet = new HashSet<>();
        for (Map<String, Object> t : targets) {
            String targetType = String.valueOf(t.get("targetType"));
            Long targetId = ((Number) t.get("targetId")).longValue();
            if ("company".equals(targetType)) {
                // 公司目标 → 展开为该公司下所有部门ID
                List<Long> companyDeptIds = scopeMapper.getDeptIdsByCompany(targetId);
                deptIdSet.addAll(companyDeptIds);
            } else if ("dept".equals(targetType)) {
                deptIdSet.add(targetId);
            }
        }

        if (deptIdSet.isEmpty()) {
            return DataScope.self(userId);
        }

        return DataScope.deptList(null, new ArrayList<>(deptIdSet));
    }

    /**
     * 基于菜单配置计算数据范围 (带fallback)
     * 先尝试主菜单码, 无配置则尝试fallback菜单码
     */
    public DataScope computeScopeByMenu(Long userId, String role, Long deptId, String menuCode, String fallbackMenuCode) {
        DataScope scope = computeScopeByMenu(userId, role, deptId, menuCode);
        if (scope.isSelf() && fallbackMenuCode != null && !fallbackMenuCode.equals(menuCode)) {
            DataScope fallback = computeScopeByMenu(userId, role, deptId, fallbackMenuCode);
            if (!fallback.isSelf()) {
                return fallback;
            }
        }
        return scope;
    }

    // ==================== 共用方法 ====================

    /**
     * 获取范围内的所有用户ID (用于文件/通知广播)
     */
    public List<Long> getUserIdsInScope(DataScope scope) {
        if (scope.isAll()) {
            return Collections.emptyList();
        }
        if (scope.isCompany()) {
            return scopeMapper.getUserIdsByCompany(scope.getCompanyId());
        }
        if (scope.isDeptList()) {
            return scopeMapper.getUserIdsByDeptIds(scope.getDeptIds());
        }
        return Collections.emptyList();
    }

    /**
     * 获取部门下所有用户ID (含子部门)
     */
    public List<Long> getUserIdsByDept(Long companyId, Long deptId) {
        return scopeMapper.getUserIdsByDept(companyId, deptId);
    }

    /**
     * 获取公司下所有用户ID
     */
    public List<Long> getUserIdsByCompany(Long companyId) {
        return scopeMapper.getUserIdsByCompany(companyId);
    }

    /**
     * 获取部门及其子部门ID列表
     */
    public List<Long> getDeptIdsWithChildren(Long companyId, Long l1DeptId) {
        return scopeMapper.getDeptIdsWithChildren(companyId, l1DeptId);
    }
}
