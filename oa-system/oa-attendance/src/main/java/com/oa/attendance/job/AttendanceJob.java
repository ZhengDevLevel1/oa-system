package com.oa.attendance.job;

import com.oa.attendance.service.AttendanceService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceJob {

    private final AttendanceService attendanceService;

    /**
     * 每日23:30 自动统计考勤
     */
    @XxlJob("attendanceAutoStatJob")
    public void autoStat() {
        log.info("开始执行考勤自动统计任务");
        attendanceService.autoStatAttendance();
        log.info("考勤自动统计任务完成");
    }

    /**
     * 每日9:00 提醒未打卡
     */
    @XxlJob("attendanceRemindJob")
    public void remind() {
        log.info("开始执行考勤提醒任务");
        // 提醒逻辑由消息服务处理
        log.info("考勤提醒任务完成");
    }
}