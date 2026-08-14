package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept_menu")
public class DeptMenu extends BaseEntity {
    private Long deptId;
    private String menuCode;
    private Long schemeId;
}
