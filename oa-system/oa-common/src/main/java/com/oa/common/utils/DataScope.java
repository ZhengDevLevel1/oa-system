package com.oa.common.utils;

import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * 数据范围 - 用于按职位过滤可见数据
 *
 * 范围层级:
 *   ALL      : 超管, 无过滤
 *   COMPANY  : 董事长, 按公司过滤
 *   DEPT_LIST: 经理(一级部门+其二级子部门) / 部门主管(自己的二级子部门), 按部门ID列表过滤
 *   SELF     : 普通员工, 仅按自身用户ID过滤
 */
@Data
public class DataScope {

    public enum ScopeType {
        ALL, COMPANY, DEPT_LIST, SELF
    }

    private ScopeType scopeType;
    private Long companyId;
    private List<Long> deptIds;
    private Long userId;

    public static DataScope all() {
        DataScope s = new DataScope();
        s.scopeType = ScopeType.ALL;
        return s;
    }

    public static DataScope company(Long companyId) {
        DataScope s = new DataScope();
        s.scopeType = ScopeType.COMPANY;
        s.companyId = companyId;
        return s;
    }

    public static DataScope deptList(Long companyId, List<Long> deptIds) {
        DataScope s = new DataScope();
        s.scopeType = ScopeType.DEPT_LIST;
        s.companyId = companyId;
        s.deptIds = deptIds != null ? deptIds : Collections.emptyList();
        return s;
    }

    public static DataScope self(Long userId) {
        DataScope s = new DataScope();
        s.scopeType = ScopeType.SELF;
        s.userId = userId;
        return s;
    }

    public boolean isAll() {
        return scopeType == ScopeType.ALL;
    }

    public boolean isCompany() {
        return scopeType == ScopeType.COMPANY;
    }

    public boolean isDeptList() {
        return scopeType == ScopeType.DEPT_LIST;
    }

    public boolean isSelf() {
        return scopeType == ScopeType.SELF;
    }
}
