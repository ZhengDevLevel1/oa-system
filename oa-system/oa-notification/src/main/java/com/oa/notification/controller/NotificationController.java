package com.oa.notification.controller;

import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 通知控制器 - 广播模型
 *
 * 权限:
 *   notification_self:   发送通知、查看自己收到的通知、标记已读
 *   notification_manage: 管理自己和下级发送的通知、软删除
 */
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 发送通知 (广播给部门或公司)
     */
    @PostMapping("/send")
    public Result<Void> send(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestBody Map<String, Object> body) {
        Long senderId = parseLongSafe(userId);
        Long companyIdd = parseLongSafe(companyId);
        if (senderId == null) {
            return Result.fail("缺少用户信息");
        }
        String title = body.get("title") == null ? null : body.get("title").toString();
        String content = body.get("content") == null ? null : body.get("content").toString();
        String type = body.get("type") == null ? "user" : body.get("type").toString();
        String targetType = body.get("targetType") == null ? null : body.get("targetType").toString();
        Long targetId = parseLongSafe(body.get("targetId") == null ? null : body.get("targetId").toString());

        if (title == null || title.isEmpty()) {
            return Result.fail("标题不能为空");
        }
        if (targetType == null || (!"dept".equals(targetType) && !"company".equals(targetType))) {
            return Result.fail("目标类型无效");
        }
        if (targetId == null) {
            return Result.fail("目标ID不能为空");
        }

        notificationService.send(senderId, companyIdd, targetType, targetId, title, content, type);
        return Result.ok();
    }

    /**
     * 查看发送给自己的通知列表
     */
    @GetMapping("/received")
    public Result<PageResult<Map<String, Object>>> received(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "false") boolean unread) {
        Long receiverId = parseLongSafe(userId);
        if (receiverId == null) {
            return Result.fail("缺少用户信息");
        }
        return Result.ok(notificationService.listReceived(receiverId, unread, page, size));
    }

    /**
     * 获取未读通知数
     */
    @GetMapping("/unread")
    public Result<Long> unread(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        Long receiverId = parseLongSafe(userId);
        if (receiverId == null) {
            return Result.ok(0L);
        }
        return Result.ok(notificationService.getUnreadCount(receiverId));
    }

    /**
     * 标记单条通知为已读
     */
    @PutMapping("/read/{id}")
    public Result<Void> read(@PathVariable Long id,
                             @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Long receiverId = parseLongSafe(userId);
        if (receiverId == null) {
            return Result.fail("缺少用户信息");
        }
        notificationService.markAsRead(id, receiverId);
        return Result.ok();
    }

    /**
     * 标记所有未读通知为已读
     */
    @PutMapping("/read-all")
    public Result<Void> readAll(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        Long receiverId = parseLongSafe(userId);
        if (receiverId == null) {
            return Result.fail("缺少用户信息");
        }
        notificationService.markAllAsRead(receiverId);
        return Result.ok();
    }

    /**
     * 管理列表: 查看自己和下级发送的通知
     */
    @GetMapping("/manage/list")
    public Result<PageResult<Map<String, Object>>> manageList(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        Long uid = parseLongSafe(userId);
        Long companyIdd = parseLongSafe(companyId);
        Long deptIdd = parseLongSafe(deptId);
        if (uid == null) {
            return Result.fail("缺少用户信息");
        }

        DataScope scope = dataScopeHelper.computeScopeByMenu(uid, role, deptIdd, "notification_manage");
        return Result.ok(notificationService.listManage(uid, scope, keyword, page, size));
    }

    /**
     * 软删除通知 (仅发送者本人或上级可删除)
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        Long uid = parseLongSafe(userId);
        Long companyIdd = parseLongSafe(companyId);
        Long deptIdd = parseLongSafe(deptId);
        if (uid == null) {
            return Result.fail("缺少用户信息");
        }

        DataScope scope = dataScopeHelper.computeScopeByMenu(uid, role, deptIdd, "notification_manage");
        try {
            notificationService.deleteNotification(id, uid, scope);
            return Result.ok();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 安全解析Long, 空字符串/null返回null
     */
    private Long parseLongSafe(String str) {
        if (str == null || str.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
