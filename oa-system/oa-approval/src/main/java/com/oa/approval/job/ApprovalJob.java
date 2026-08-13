package com.oa.approval.job;

import com.oa.approval.entity.Approval;
import com.oa.approval.service.ApprovalService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalJob {

    private final ApprovalService approvalService;

    /**
     * 每2小时检查审批超时并提醒
     */
    @XxlJob("approvalTimeoutRemindJob")
    public void timeoutRemind() {
        log.info("开始执行审批超时提醒任务");

        List<Approval> timeouts = approvalService.listTimeoutApprovals(24);

        for (Approval app : timeouts) {
            log.info("审批超时提醒: approvalId={}, title={}, approverId={}",
                    app.getId(), app.getTitle(), app.getCurrentApproverId());
        }

        log.info("审批超时提醒完成，共 {} 个超时审批", timeouts.size());
    }
}