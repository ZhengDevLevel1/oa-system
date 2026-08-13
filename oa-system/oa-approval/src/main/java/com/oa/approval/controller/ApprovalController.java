package com.oa.approval.controller;

import com.oa.approval.entity.Approval;
import com.oa.approval.service.ApprovalService;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.common.utils.UserContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 提交审批申请 (approval_self: 提交和查看审批)
     * 申请人通过请求体指定 currentApproverId(发给谁审批)
     * 公司/部门信息从网关请求头读取并写入审批记录, 便于后续按数据范围管理
     */
    @PostMapping("/create")
    public Result<Void> create(@RequestBody Approval approval,
                               @RequestHeader(value = "X-User-Id", required = false) String userId,
                               @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                               @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        if (userId == null || userId.isEmpty()) {
            return Result.fail(401, "未登录");
        }
        approval.setApplicantId(Long.parseLong(userId));
        if (companyId != null && !companyId.isEmpty()) {
            approval.setCompanyId(Long.parseLong(companyId));
        }
        if (deptId != null && !deptId.isEmpty()) {
            approval.setDeptId(Long.parseLong(deptId));
        }
        return approvalService.createApproval(approval);
    }

    /**
     * 我的审批 (approval_self: 只能查看自己的审批)
     */
    @GetMapping("/list/my")
    public Result<List<Approval>> myList(@RequestHeader("X-User-Id") String userId) {
        return Result.ok(approvalService.getMyApprovals(Long.parseLong(userId)));
    }

    /**
     * 待我审批 (当前审批人为自己)
     */
    @GetMapping("/list/pending")
    public Result<List<Approval>> pendingList(@RequestHeader("X-User-Id") String userId) {
        return Result.ok(approvalService.getPendingApprovals(Long.parseLong(userId)));
    }

    /**
     * 管理审批 (approval_manage: 管理下级审批)
     * 按数据范围过滤下级提交的审批申请, 分页返回并包含申请人姓名
     */
    @GetMapping("/list/manage")
    public Result<PageResult<Approval>> manageList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {

        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        try {
            DataScope scope = dataScopeHelper.computeScope(
                    UserContextHolder.getUserId(), role, position,
                    UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());
            return Result.ok(approvalService.getManageApprovals(page, size, status, scope));
        } finally {
            UserContextHolder.clear();
        }
    }

    /**
     * 管理审批详情 (approval_manage): 复用 getById, 但增加数据范围校验
     * 仅当申请人处于当前用户的管理范围内时才允许查看
     */
    @GetMapping("/manage/{id}")
    public Result<Approval> manageDetail(@PathVariable Long id,
                                         @RequestHeader(value = "X-User-Id", required = false) String userId,
                                         @RequestHeader(value = "X-User-Role", required = false) String role,
                                         @RequestHeader(value = "X-User-Position", required = false) String position,
                                         @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                                         @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        try {
            DataScope scope = dataScopeHelper.computeScope(
                    UserContextHolder.getUserId(), role, position,
                    UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());

            Approval approval = approvalService.getApprovalById(id);
            if (approval == null) {
                return Result.fail("审批申请不存在");
            }
            if (!isInManageScope(approval, scope)) {
                return Result.fail(403, "无权限查看该审批(不在您的管理范围内)");
            }
            return Result.ok(approval);
        } finally {
            UserContextHolder.clear();
        }
    }

    /**
     * 审批通过: 请求体携带 opinion(审批意见)
     */
    @PostMapping("/approve/{id}")
    public Result<Void> approve(@PathVariable Long id,
                                @RequestHeader("X-User-Id") String userId,
                                @RequestBody Map<String, String> body) {
        String opinion = body.get("opinion");
        return approvalService.approve(id, Long.parseLong(userId), opinion);
    }

    /**
     * 审批驳回: 请求体携带 opinion(审批意见/驳回原因)
     */
    @PostMapping("/reject/{id}")
    public Result<Void> reject(@PathVariable Long id,
                               @RequestHeader("X-User-Id") String userId,
                               @RequestBody Map<String, String> body) {
        String opinion = body.get("opinion");
        return approvalService.reject(id, Long.parseLong(userId), opinion);
    }

    /**
     * 审批详情(通用): 用于申请人查看自己的审批
     */
    @GetMapping("/{id}")
    public Result<Approval> getById(@PathVariable Long id) {
        return Result.ok(approvalService.getApprovalById(id));
    }

    /**
     * 校验审批申请是否在当前用户的管理数据范围内
     */
    private boolean isInManageScope(Approval approval, DataScope scope) {
        if (scope == null || scope.isAll()) {
            return true;
        }
        if (scope.isCompany()) {
            return scope.getCompanyId() != null && scope.getCompanyId().equals(approval.getCompanyId());
        }
        if (scope.isDeptList()) {
            return scope.getDeptIds() != null && scope.getDeptIds().contains(approval.getDeptId());
        }
        // SELF 范围不能管理下级审批
        return false;
    }
}
