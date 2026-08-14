package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept_menu_scope")
public class DeptMenuScope extends BaseEntity {
    private Long deptId;
    private String menuCode;
    private String targetType;
    private Long targetId;
    private Long schemeId;
}
