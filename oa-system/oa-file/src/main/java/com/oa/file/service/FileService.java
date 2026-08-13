package com.oa.file.service;

import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface FileService {

    /**
     * 上传文件并广播给目标范围的所有成员
     *
     * @param file       文件
     * @param senderId   发送者ID
     * @param companyId  所属公司ID
     * @param targetType 目标类型: dept=部门 company=全公司
     * @param targetId   目标ID(部门ID或公司ID)
     * @return 文件信息
     */
    Map<String, Object> upload(MultipartFile file, Long senderId, Long companyId, String targetType, Long targetId);

    /**
     * 查询发送给指定用户的文件列表 (查看发送给自己的文件, 排除已删除)
     */
    PageResult<Map<String, Object>> listReceived(Long receiverId, String keyword, int page, int size);

    /**
     * 管理视图: 查询指定用户范围内可管理的文件 (自己和下级文件)
     */
    PageResult<Map<String, Object>> listManage(Long userId, DataScope scope, String keyword, int page, int size);

    /**
     * 获取文件预览URL (校验: 接收者存在送达记录, 且文件未删除)
     */
    String getPreviewUrl(Long fileId, Long userId);

    /**
     * 软删除文件 (校验: 删除者为发送者, 或对发送者有管理权限)
     */
    void deleteFile(Long fileId, Long userId, DataScope scope);
}
