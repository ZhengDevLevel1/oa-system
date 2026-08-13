package com.oa.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_company")
public class Company extends BaseEntity {
    private String name;
    private String code;
    private Integer sortOrder;
    private Integer status;
}
