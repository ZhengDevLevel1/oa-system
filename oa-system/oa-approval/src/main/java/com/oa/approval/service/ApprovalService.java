package com.oa.approval.service;

import com.oa.approval.entity.Approval;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import java.util.List;

public interface ApprovalService {
    Result<Void> createApproval(Approval approval);
    List<Approval> getMyApprovals(Long userId);
    List<Approval> getPendingApprovals(Long approverId);
    Result<Void> approve(Long approvalId, Long approverId, String opinion);
    Result<Void> reject(Long approvalId, Long approverId, String opinion);
    Approval getApprovalById(Long id);
    List<Approval> listTimeoutApprovals(int hours);

    /**
     * 管理审批: 按数据范围查询下级审批申请(分页), 并填充申请人姓名
     */
    PageResult<Approval> getManageApprovals(int page, int size, Integer status, DataScope scope);
}
