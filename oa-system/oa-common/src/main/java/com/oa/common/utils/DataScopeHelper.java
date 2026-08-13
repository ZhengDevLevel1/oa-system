package com.oa.common.utils;

import com.oa.common.mapper.ScopeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 数据范围计算工具 - 根据用户角色/职位计算可见数据范围
 *
 * 规则:
 *   super_admin           -> ALL (全部)
 *   chairman (董事长)      -> COMPANY (本公司全部)
 *   manager (经理)         -> DEPT_LIST (所属一级部门 + 其二级子部门)
 *   dept_leader (部门主管) -> DEPT_LIST (所属二级子部门)
 *   employee (部门员工)    -> SELF (仅自己)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataScopeHelper {

    private final ScopeMapper scopeMapper;

    /**
     * 计算用户的数据范围
     */
    public DataScope computeScope(Long userId, String role, String position, Long companyId, Long deptId) {
        // 超管: 全部
        if ("super_admin".equals(role)) {
            return DataScope.all();
        }
        // 董事长: 本公司全部
        if ("chairman".equals(position)) {
            return DataScope.company(companyId);
        }
        // 经理: 所属一级部门 + 其二级子部门
        if ("manager".equals(position) && deptId != null) {
            List<Long> deptIds = scopeMapper.getDeptIdsWithChildren(companyId, deptId);
            return DataScope.deptList(companyId, deptIds);
        }
        // 部门主管: 所属二级子部门
        if ("dept_leader".equals(position) && deptId != null) {
            return DataScope.deptList(companyId, Collections.singletonList(deptId));
        }
        // 普通员工: 仅自己
        return DataScope.self(userId);
    }

    /**
     * 获取范围内的所有用户ID (用于文件/通知广播)
     */
    public List<Long> getUserIdsInScope(DataScope scope) {
        if (scope.isAll()) {
            return Collections.emptyList(); // 超管不广播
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
