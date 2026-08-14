package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单方案中每个菜单的直接数据范围目标（部门/公司）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu_scheme_item_scope_target")
public class MenuSchemeItemScopeTarget extends BaseEntity {
    private Long schemeId;
    private String menuCode;
    /** 目标类型: dept=部门 company=公司 */
    private String targetType;
    /** 目标ID（部门ID或公司ID） */
    private Long targetId;
}
