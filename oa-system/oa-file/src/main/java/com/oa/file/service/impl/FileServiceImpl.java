package com.oa.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.oa.common.exception.BusinessException;
import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.common.utils.SnowflakeIdWorker;
import com.oa.file.config.MinioConfig;
import com.oa.file.entity.FileDelivery;
import com.oa.file.entity.FileDocument;
import com.oa.file.mapper.FileDeliveryMapper;
import com.oa.file.mapper.FileDocumentMapper;
import com.oa.file.mapper.UserInfoMapper;
import com.oa.file.service.FileService;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.BucketExistsArgs;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final io.minio.MinioClient minioClient;
    private final MinioConfig minioConfig;
    private final FileDocumentMapper fileDocumentMapper;
    private final FileDeliveryMapper fileDeliveryMapper;
    private final UserInfoMapper userInfoMapper;
    private final DataScopeHelper dataScopeHelper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> upload(MultipartFile file, Long senderId, Long companyId,
                                      String targetType, Long targetId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (!"dept".equals(targetType) && !"company".equals(targetType)) {
            throw new BusinessException("目标类型非法, 仅支持 dept / company");
        }
        if (targetId == null) {
            throw new BusinessException("目标ID不能为空");
        }

        try {
            String originalFilename = file.getOriginalFilename();
            String ext = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            }
            // 存储路径: companyId/yyyyMMdd/snowflake.ext
            String objectName = String.format("%s/%s/%d%s",
                    companyId, LocalDate.now().format(DATE_FMT), SnowflakeIdWorker.nextId(), ext);

            String bucketName = minioConfig.getBucketName();
            boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            }

            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());

            // 保存文件文档记录
            FileDocument doc = new FileDocument();
            doc.setFilename(originalFilename);
            doc.setStoragePath(objectName);
            doc.setSize(file.getSize());
            doc.setType(ext);
            doc.setSenderId(senderId);
            doc.setCompanyId(companyId);
            doc.setTargetType(targetType);
            doc.setTargetId(targetId);
            doc.setIsDeleted(0);
            fileDocumentMapper.insert(doc);

            // 计算目标成员并创建送达记录 (包含发送者本人, 方便其查看发送记录)
            List<Long> receiverIds = resolveTargetUserIds(targetType, targetId, companyId);
            for (Long rid : receiverIds) {
                FileDelivery delivery = new FileDelivery();
                delivery.setFileId(doc.getId());
                delivery.setReceiverId(rid);
                try {
                    fileDeliveryMapper.insert(delivery);
                } catch (org.springframework.dao.DuplicateKeyException dke) {
                    // 唯一键冲突 (同一用户重复送达) 忽略
                }
            }

            log.info("文件上传并广播成功: fileId={}, senderId={}, targetType={}, targetId={}, receiverCount={}",
                    doc.getId(), senderId, targetType, targetId, receiverIds.size());

            String previewUrl = buildPresignedUrl(objectName, 24);

            Map<String, Object> result = new HashMap<>();
            result.put("id", doc.getId());
            result.put("filename", originalFilename);
            result.put("size", file.getSize());
            result.put("type", ext);
            result.put("senderId", senderId);
            result.put("targetType", targetType);
            result.put("targetId", targetId);
            result.put("receiverCount", receiverIds.size());
            result.put("url", previewUrl);
            result.put("createTime", doc.getCreateTime());
            return result;
        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    @Override
    public PageResult<Map<String, Object>> listReceived(Long receiverId, String keyword, int page, int size) {
        Page<Map<String, Object>> p = new Page<>(page, size);
        Page<Map<String, Object>> result = fileDeliveryMapper.selectReceivedFiles(p, receiverId, keyword);
        List<Map<String, Object>> records = result.getRecords();
        fillSenderName(records);
        return PageResult.of(records, result.getTotal(), page, size);
    }

    @Override
    public PageResult<Map<String, Object>> listManage(Long userId, DataScope scope, String keyword, int page, int size) {
        // 根据数据范围解析可见的发送者ID列表
        List<Long> senderIds = resolveManageSenderIds(userId, scope);

        Page<Map<String, Object>> p = new Page<>(page, size);
        Page<Map<String, Object>> result = fileDocumentMapper.selectManageFiles(p, senderIds, keyword);
        List<Map<String, Object>> records = result.getRecords();
        fillSenderName(records);
        return PageResult.of(records, result.getTotal(), page, size);
    }

    @Override
    public String getPreviewUrl(Long fileId, Long userId) {
        FileDocument doc = fileDocumentMapper.selectById(fileId);
        if (doc == null) {
            throw new BusinessException("文件不存在");
        }
        if (doc.getIsDeleted() != null && doc.getIsDeleted() == 1) {
            throw new BusinessException("文件已被删除, 无法预览");
        }
        // 校验: 该用户存在送达记录 (发送者本人也会有送达记录)
        Long count = fileDeliveryMapper.selectCount(new LambdaQueryWrapper<FileDelivery>()
                .eq(FileDelivery::getFileId, fileId)
                .eq(FileDelivery::getReceiverId, userId));
        if (count == null || count == 0) {
            throw new BusinessException("无权预览该文件(未送达给您)");
        }
        return buildPresignedUrl(doc.getStoragePath(), 1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(Long fileId, Long userId, DataScope scope) {
        FileDocument doc = fileDocumentMapper.selectById(fileId);
        if (doc == null) {
            throw new BusinessException("文件不存在");
        }
        // 权限校验: 删除者为发送者本人, 或对发送者有管理权限
        boolean canDelete = Objects.equals(doc.getSenderId(), userId) || isSenderInScope(doc.getSenderId(), scope);
        if (!canDelete) {
            throw new BusinessException("无权限删除该文件(只能删除自己或下级发送的文件)");
        }
        // 软删除, 不删除 MinIO 实际文件
        fileDocumentMapper.update(null, new LambdaUpdateWrapper<FileDocument>()
                .eq(FileDocument::getId, fileId)
                .set(FileDocument::getIsDeleted, 1));
        log.info("文件软删除成功: fileId={}, operatorId={}, senderId={}", fileId, userId, doc.getSenderId());
    }

    // ==================== 辅助方法 ====================

    /**
     * 解析目标成员用户ID列表
     */
    private List<Long> resolveTargetUserIds(String targetType, Long targetId, Long companyId) {
        List<Long> ids;
        if ("dept".equals(targetType)) {
            ids = dataScopeHelper.getUserIdsByDept(companyId, targetId);
        } else {
            // company: targetId 即为公司ID
            ids = dataScopeHelper.getUserIdsByCompany(targetId);
        }
        if (ids == null) {
            ids = Collections.emptyList();
        }
        return ids;
    }

    /**
     * 根据数据范围解析管理视图可见的发送者ID列表
     * - ALL: 返回 null (不过滤, 查看全部)
     * - SELF: 仅本人
     * - COMPANY: 公司内全部用户
     * - DEPT_LIST: 范围部门内全部用户
     */
    private List<Long> resolveManageSenderIds(Long userId, DataScope scope) {
        if (scope.isAll()) {
            return null;
        }
        if (scope.isSelf()) {
            return Collections.singletonList(userId);
        }
        if (scope.isCompany()) {
            List<Long> ids = dataScopeHelper.getUserIdsByCompany(scope.getCompanyId());
            return ids != null ? ids : Collections.emptyList();
        }
        if (scope.isDeptList()) {
            List<Long> ids = dataScopeHelper.getUserIdsInScope(scope);
            return ids != null ? ids : Collections.emptyList();
        }
        return Collections.singletonList(userId);
    }

    /**
     * 判断指定发送者是否在删除者的管理范围内
     */
    private boolean isSenderInScope(Long senderId, DataScope scope) {
        if (scope.isAll()) {
            return true;
        }
        if (scope.isSelf()) {
            return Objects.equals(senderId, scope.getUserId());
        }
        List<Long> ids;
        if (scope.isCompany()) {
            ids = dataScopeHelper.getUserIdsByCompany(scope.getCompanyId());
        } else if (scope.isDeptList()) {
            ids = dataScopeHelper.getUserIdsInScope(scope);
        } else {
            return false;
        }
        return ids != null && ids.contains(senderId);
    }

    /**
     * 批量填充发送者姓名
     */
    private void fillSenderName(List<Map<String, Object>> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Set<Long> senderIds = new HashSet<>();
        for (Map<String, Object> r : records) {
            Object sid = r.get("senderId");
            if (sid != null) {
                senderIds.add(((Number) sid).longValue());
            }
        }
        if (senderIds.isEmpty()) {
            return;
        }
        List<Map<String, Object>> users = userInfoMapper.getUserInfoList(new ArrayList<>(senderIds));
        Map<Long, Map<String, Object>> userMap = new HashMap<>();
        if (users != null) {
            for (Map<String, Object> u : users) {
                Object id = u.get("id");
                if (id != null) {
                    userMap.put(((Number) id).longValue(), u);
                }
            }
        }
        for (Map<String, Object> r : records) {
            Object sid = r.get("senderId");
            if (sid == null) {
                continue;
            }
            Long senderId = ((Number) sid).longValue();
            Map<String, Object> u = userMap.get(senderId);
            if (u != null) {
                Object realName = u.get("realName");
                r.put("senderName", realName != null ? realName : u.get("username"));
            } else {
                r.put("senderName", null);
            }
        }
    }

    /**
     * 生成预签名URL
     */
    private String buildPresignedUrl(String objectName, int expiryHours) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .method(Method.GET)
                            .expiry(expiryHours, TimeUnit.HOURS)
                            .build());
        } catch (Exception e) {
            log.error("获取文件预览URL失败, object={}", objectName, e);
            throw new BusinessException("获取文件预览URL失败");
        }
    }
}
