package com.oa.approval.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_approval")
public class Approval extends BaseEntity {
    private Long applicantId;
    private Long companyId;    // 申请人公司ID
    private Long deptId;       // 申请人部门ID
    private String type;       // LEAVE/REIMBURSEMENT/BUSINESS_TRIP/OVERTIME/OTHER
    private String title;
    private String content;
    private Integer status;    // 0=待审批 1=通过 2=驳回
    private Long currentApproverId;
    private String opinion;    // 审批意见

    @TableField(exist = false)
    private String applicantName; // 申请人姓名(非持久化, 用于管理列表展示)
}
