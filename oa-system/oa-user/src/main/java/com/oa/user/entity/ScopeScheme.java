package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_scope_scheme")
public class ScopeScheme extends BaseEntity {
    private String name;
    private String description;
    private Long companyId;
    // 非数据库字段 - 方案明细
    private transient List<ScopeSchemeItem> items;
}
