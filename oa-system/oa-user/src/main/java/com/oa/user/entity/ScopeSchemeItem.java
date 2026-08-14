package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_scope_scheme_item")
public class ScopeSchemeItem extends BaseEntity {
    private Long schemeId;
    private String targetType;
    private Long targetId;
}
