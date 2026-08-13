package com.oa.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件送达表 (每个接收者一条记录)
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("file_delivery")
public class FileDelivery extends BaseEntity {
    /** 文件ID */
    private Long fileId;
    /** 接收者ID */
    private Long receiverId;
}
