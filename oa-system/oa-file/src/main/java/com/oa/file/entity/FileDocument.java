package com.oa.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.oa.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件文档表 (广播模型)
 * 选择部门/公司提交, 会发送到目标范围内的每一个人 (file_delivery)
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("file_document")
public class FileDocument extends BaseEntity {
    private String filename;
    private String storagePath;
    private Long size;
    private String type;
    /** 发送者ID */
    private Long senderId;
    /** 所属公司ID */
    private Long companyId;
    /** 目标类型: dept=部门 company=全公司 */
    private String targetType;
    /** 目标ID(部门ID或公司ID) */
    private Long targetId;
    /** 0=正常 1=已删除(删除后接收者不可见) */
    private Integer isDeleted;
}
