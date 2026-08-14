package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu_scheme_item")
public class MenuSchemeItem extends BaseEntity {
    private Long schemeId;
    private String menuCode;
    /** 关联的数据范围方案ID(NULL=未使用范围方案) */
    private Long scopeSchemeId;
}
