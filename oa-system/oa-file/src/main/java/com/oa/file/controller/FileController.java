package com.oa.file.controller;

import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.common.utils.UserContextHolder;
import com.oa.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 上传文件并广播给目标范围内的所有成员
     * 选择部门或公司提交, 会发送到该范围下的每一个人身上
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("targetType") String targetType,
            @RequestParam("targetId") Long targetId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId) {
        Long uid = parseLongSafe(userId);
        Long cid = parseLongSafe(companyId);
        if (uid == null) {
            return Result.fail("缺少用户信息(X-User-Id)");
        }
        if (cid == null) {
            return Result.fail("缺少公司信息(X-User-CompanyId)");
        }
        return Result.ok(fileService.upload(file, uid, cid, targetType, targetId));
    }

    /**
     * 查看发送给自己的文件 (文件删除后不可查看)
     */
    @GetMapping("/received")
    public Result<PageResult<Map<String, Object>>> received(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Long uid = parseLongSafe(userId);
        if (uid == null) {
            return Result.fail("缺少用户信息(X-User-Id)");
        }
        return Result.ok(fileService.listReceived(uid, keyword, page, size));
    }

    /**
     * 管理视图: 查看自己及下级发送的文件
     */
    @GetMapping("/manage/list")
    public Result<PageResult<Map<String, Object>>> manageList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        Long uid = parseLongSafe(userId);
        Long cid = parseLongSafe(companyId);
        Long did = parseLongSafe(deptId);
        if (uid == null) {
            return Result.fail("缺少用户信息(X-User-Id)");
        }
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        try {
            DataScope scope = dataScopeHelper.computeScopeByMenu(uid, role, did, "file_manage");
            return Result.ok(fileService.listManage(uid, scope, keyword, page, size));
        } finally {
            UserContextHolder.clear();
        }
    }

    /**
     * 获取文件预览URL (校验: 该文件已送达给当前用户, 且未被删除)
     */
    @GetMapping("/preview/{id}")
    public Result<String> preview(@PathVariable Long id,
                                  @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Long uid = parseLongSafe(userId);
        if (uid == null) {
            return Result.fail("缺少用户信息(X-User-Id)");
        }
        return Result.ok(fileService.getPreviewUrl(id, uid));
    }

    /**
     * 软删除文件 (发送者本人或对发送者有管理权限者可删除)
     * 删除后接收者不可查看
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Id", required = false) String userId,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position,
                               @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                               @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        Long uid = parseLongSafe(userId);
        Long cid = parseLongSafe(companyId);
        Long did = parseLongSafe(deptId);
        if (uid == null) {
            return Result.fail("缺少用户信息(X-User-Id)");
        }
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        try {
            DataScope scope = dataScopeHelper.computeScopeByMenu(uid, role, did, "file_manage");
            fileService.deleteFile(id, uid, scope);
            return Result.ok();
        } finally {
            UserContextHolder.clear();
        }
    }

    /**
     * 安全解析 Long, 空/null 返回 null
     */
    private Long parseLongSafe(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
