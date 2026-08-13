package com.oa.attendance.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("att_record")
public class AttendanceRecord extends BaseEntity {
    private Long userId;
    private Long companyId;
    private Long deptId;
    private LocalDate checkDate;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private Integer status; // 0=正常 1=迟到 2=早退 3=缺卡

    /** 显示字段: 用户真实姓名(不映射数据库) */
    @TableField(exist = false)
    private String userName;
}