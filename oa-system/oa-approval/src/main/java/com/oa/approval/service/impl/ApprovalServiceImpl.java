package com.oa.approval.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.approval.entity.Approval;
import com.oa.approval.mapper.ApprovalMapper;
import com.oa.approval.mapper.UserInfoMapper;
import com.oa.approval.service.ApprovalService;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalMapper approvalMapper;
    private final UserInfoMapper userInfoMapper;
    private final RabbitTemplate rabbitTemplate;

    @Override
    public Result<Void> createApproval(Approval approval) {
        approval.setStatus(0); // 待审批
        approval.setCreateTime(LocalDateTime.now());
        approvalMapper.insert(approval);
        log.info("提交审批申请: approvalId={}, type={}, applicantId={}",
                approval.getId(), approval.getType(), approval.getApplicantId());

        // 发送消息通知审批人
        sendNotification(approval.getCurrentApproverId(),
                "新的审批申请",
                "您有一个新的【" + approval.getTitle() + "】审批申请待处理");
        return Result.ok();
    }

    @Override
    public List<Approval> getMyApprovals(Long userId) {
        return approvalMapper.selectList(
                new LambdaQueryWrapper<Approval>()
                        .eq(Approval::getApplicantId, userId)
                        .orderByDesc(Approval::getCreateTime));
    }

    @Override
    public List<Approval> getPendingApprovals(Long approverId) {
        return approvalMapper.selectList(
                new LambdaQueryWrapper<Approval>()
                        .eq(Approval::getCurrentApproverId, approverId)
                        .eq(Approval::getStatus, 0)
                        .orderByDesc(Approval::getCreateTime));
    }

    @Override
    public PageResult<Approval> getManageApprovals(int page, int size, Integer status, DataScope scope) {
        LambdaQueryWrapper<Approval> wrapper = new LambdaQueryWrapper<>();

        // 数据范围过滤
        if (scope != null) {
            switch (scope.getScopeType()) {
                case ALL:
                    // 超管: 无过滤
                    break;
                case COMPANY:
                    // 董事长: 本公司全部
                    wrapper.eq(Approval::getCompanyId, scope.getCompanyId());
                    break;
                case DEPT_LIST:
                    // 经理/部门主管: 指定部门列表
                    if (scope.getDeptIds() != null && !scope.getDeptIds().isEmpty()) {
                        wrapper.in(Approval::getDeptId, scope.getDeptIds());
                    } else {
                        // 无可见部门, 返回空
                        wrapper.eq(Approval::getId, -1L);
                    }
                    break;
                case SELF:
                    // 普通员工不能管理下级审批, 返回空
                    wrapper.eq(Approval::getId, -1L);
                    break;
            }
        }

        // 状态过滤
        if (status != null) {
            wrapper.eq(Approval::getStatus, status);
        }

        // 查询总数 (此时 wrapper 不含 orderBy/limit, COUNT 语句干净)
        long total = approvalMapper.selectCount(wrapper);

        // 手动分页: 本模块未注册 MyBatis-Plus 分页拦截器, 故用 last() 拼接 LIMIT
        // page/size 为 int 类型, 不存在 SQL 注入风险
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        long offset = (long) (safePage - 1) * safeSize;
        wrapper.orderByDesc(Approval::getCreateTime);
        wrapper.last("LIMIT " + safeSize + " OFFSET " + offset);

        List<Approval> records = approvalMapper.selectList(wrapper);

        // 填充申请人姓名
        if (records != null && !records.isEmpty()) {
            List<Long> applicantIds = records.stream()
                    .map(Approval::getApplicantId)
                    .distinct()
                    .collect(Collectors.toList());
            List<Map<String, Object>> userInfoList = userInfoMapper.getUserInfoList(applicantIds);
            if (userInfoList != null && !userInfoList.isEmpty()) {
                Map<Long, String> nameMap = userInfoList.stream()
                        .collect(Collectors.toMap(
                                m -> ((Number) m.get("id")).longValue(),
                                m -> (String) m.get("realName")));
                records.forEach(a -> a.setApplicantName(nameMap.get(a.getApplicantId())));
            }
        }

        return PageResult.of(records, total, safePage, safeSize);
    }

    @Override
    public Result<Void> approve(Long approvalId, Long approverId, String opinion) {
        Approval approval = approvalMapper.selectById(approvalId);
        if (approval == null) {
            return Result.fail("审批申请不存在");
        }
        if (!approval.getCurrentApproverId().equals(approverId)) {
            return Result.fail("您不是当前审批人");
        }
        if (approval.getStatus() != 0) {
            return Result.fail("该审批已处理");
        }

        approval.setStatus(1); // 通过
        approval.setOpinion(opinion);
        approval.setUpdateTime(LocalDateTime.now());
        approvalMapper.updateById(approval);

        log.info("审批通过: approvalId={}, approverId={}", approvalId, approverId);

        // 发送通知给申请人
        sendNotification(approval.getApplicantId(),
                "审批通过通知",
                "您的【" + approval.getTitle() + "】审批已通过");
        return Result.ok();
    }

    @Override
    public Result<Void> reject(Long approvalId, Long approverId, String opinion) {
        Approval approval = approvalMapper.selectById(approvalId);
        if (approval == null) {
            return Result.fail("审批申请不存在");
        }
        if (!approval.getCurrentApproverId().equals(approverId)) {
            return Result.fail("您不是当前审批人");
        }
        if (approval.getStatus() != 0) {
            return Result.fail("该审批已处理");
        }

        approval.setStatus(2); // 驳回
        approval.setOpinion(opinion);
        approval.setUpdateTime(LocalDateTime.now());
        approvalMapper.updateById(approval);

        log.info("审批驳回: approvalId={}, approverId={}, opinion={}", approvalId, approverId, opinion);

        // 发送通知给申请人
        sendNotification(approval.getApplicantId(),
                "审批驳回通知",
                "您的【" + approval.getTitle() + "】审批被驳回，原因：" + opinion);
        return Result.ok();
    }

    @Override
    public Approval getApprovalById(Long id) {
        return approvalMapper.selectById(id);
    }

    @Override
    public List<Approval> listTimeoutApprovals(int hours) {
        LocalDateTime deadline = LocalDateTime.now().minusHours(hours);
        return approvalMapper.selectList(
                new LambdaQueryWrapper<Approval>()
                        .eq(Approval::getStatus, 0)
                        .lt(Approval::getCreateTime, deadline));
    }

    private void sendNotification(Long userId, String title, String content) {
        try {
            var msg = new java.util.HashMap<String, Object>();
            msg.put("userId", userId);
            msg.put("title", title);
            msg.put("content", content);
            msg.put("type", "approval");
            rabbitTemplate.convertAndSend("oa.notification.exchange",
                    "notification.approval." + userId, msg);
        } catch (Exception e) {
            log.error("发送通知消息失败: {}", e.getMessage());
        }
    }
}
