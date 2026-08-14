package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu_scheme")
public class MenuScheme extends BaseEntity {
    private String name;
    private String description;
    private Long companyId;
    // 非数据库字段 - 方案包含的菜单编码列表
    private transient List<String> menuCodes;
    // 非数据库字段 - 每个菜单关联的数据范围方案ID (menuCode -> scopeSchemeId, 未设置则为null)
    private transient Map<String, Long> menuScopeSchemeIds;
    // 非数据库字段 - 每个菜单直接选择的部门ID列表 (menuCode -> [deptId,...])
    private transient Map<String, List<Long>> menuScopeDeptIds;
    // 非数据库字段 - 每个菜单直接选择的公司ID列表 (menuCode -> [companyId,...])
    private transient Map<String, List<Long>> menuScopeCompanyIds;
}
