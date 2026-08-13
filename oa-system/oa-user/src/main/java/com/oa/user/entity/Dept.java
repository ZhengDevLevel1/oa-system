package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept")
public class Dept extends BaseEntity {
    private Long companyId;
    private Long parentId;
    private String name;
    private Integer sortOrder;

    // 非数据库字段 - 子部门列表
    private transient List<Dept> children;
}