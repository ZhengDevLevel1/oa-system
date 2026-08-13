package com.oa.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.attendance.entity.AttendanceRecord;
import com.oa.attendance.mapper.AttendanceMapper;
import com.oa.attendance.mapper.UserInfoMapper;
import com.oa.attendance.service.AttendanceService;
import com.oa.common.mapper.ScopeMapper;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final UserInfoMapper userInfoMapper;
    private final ScopeMapper scopeMapper;
    private final RedissonClient redissonClient;

    // 上班时间 09:00，迟到判定
    private static final LocalTime WORK_START = LocalTime.of(9, 0);
    // 下班时间 18:00，早退判定
    private static final LocalTime WORK_END = LocalTime.of(18, 0);

    @Override
    public Result<Void> checkIn(Long userId, Long companyId, Long deptId) {
        String lockKey = "lock:attendance:checkin:" + userId + ":" + LocalDate.now();
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(3, 5, TimeUnit.SECONDS)) {
                // 检查是否已打卡
                AttendanceRecord existing = getTodayRecord(userId);
                if (existing != null && existing.getCheckInTime() != null) {
                    return Result.fail("今日已打卡，无需重复打卡");
                }

                LocalDateTime now = LocalDateTime.now();
                int status = now.toLocalTime().isAfter(WORK_START.plusMinutes(30)) ? 1 : 0; // 迟到30分钟以上标记为迟到

                if (existing != null) {
                    existing.setCompanyId(companyId);
                    existing.setDeptId(deptId);
                    existing.setCheckInTime(now);
                    existing.setStatus(status);
                    attendanceMapper.updateById(existing);
                } else {
                    AttendanceRecord record = new AttendanceRecord();
                    record.setUserId(userId);
                    record.setCompanyId(companyId);
                    record.setDeptId(deptId);
                    record.setCheckDate(LocalDate.now());
                    record.setCheckInTime(now);
                    record.setStatus(status);
                    attendanceMapper.insert(record);
                }

                log.info("上班打卡成功: userId={}, time={}", userId, now);
                return Result.ok();
            }
            return Result.fail("系统繁忙，请稍后再试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统繁忙");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public Result<Void> checkOut(Long userId, Long companyId, Long deptId) {
        String lockKey = "lock:attendance:checkout:" + userId + ":" + LocalDate.now();
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(3, 5, TimeUnit.SECONDS)) {
                AttendanceRecord record = getTodayRecord(userId);
                if (record == null || record.getCheckInTime() == null) {
                    return Result.fail("请先进行上班打卡");
                }
                if (record.getCheckOutTime() != null) {
                    return Result.fail("今日已下班打卡，无需重复打卡");
                }

                LocalDateTime now = LocalDateTime.now();
                record.setCompanyId(companyId);
                record.setDeptId(deptId);
                record.setCheckOutTime(now);
                // 早退判定（18:00之前）
                if (now.toLocalTime().isBefore(WORK_END)) {
                    record.setStatus(2); // 早退
                }
                attendanceMapper.updateById(record);

                log.info("下班打卡成功: userId={}, time={}", userId, now);
                return Result.ok();
            }
            return Result.fail("系统繁忙，请稍后再试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统繁忙");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public AttendanceRecord getTodayRecord(Long userId) {
        return attendanceMapper.selectOne(
                new LambdaQueryWrapper<AttendanceRecord>()
                        .eq(AttendanceRecord::getUserId, userId)
                        .eq(AttendanceRecord::getCheckDate, LocalDate.now()));
    }

    @Override
    public Map<String, Object> getMonthStat(Long userId, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<AttendanceRecord> records = getRecords(userId, start, end);

        Map<String, Object> stat = new HashMap<>();
        stat.put("total", records.size());
        stat.put("normal", records.stream().filter(r -> r.getStatus() == 0).count());
        stat.put("late", records.stream().filter(r -> r.getStatus() == 1).count());
        stat.put("earlyLeave", records.stream().filter(r -> r.getStatus() == 2).count());
        stat.put("absent", records.stream().filter(r -> r.getStatus() == 3).count());
        stat.put("records", records);
        return stat;
    }

    @Override
    public List<AttendanceRecord> getRecords(Long userId, LocalDate start, LocalDate end) {
        return attendanceMapper.selectList(
                new LambdaQueryWrapper<AttendanceRecord>()
                        .eq(AttendanceRecord::getUserId, userId)
                        .between(AttendanceRecord::getCheckDate, start, end)
                        .orderByDesc(AttendanceRecord::getCheckDate));
    }

    @Override
    public void autoStatAttendance() {
        log.info("开始执行考勤自动统计任务");
        // 此方法由XXL-JOB调用，具体实现在job包中
    }

    @Override
    public void markAbsent(Long userId) {
        AttendanceRecord record = new AttendanceRecord();
        record.setUserId(userId);
        record.setCheckDate(LocalDate.now().minusDays(1));
        record.setStatus(3); // 缺卡
        attendanceMapper.insert(record);
        log.info("标记缺卡: userId={}", userId);
    }

    @Override
    public void markAbnormal(Long recordId) {
        AttendanceRecord record = attendanceMapper.selectById(recordId);
        if (record != null && record.getStatus() == 0) {
            record.setStatus(1); // 标记异常
            attendanceMapper.updateById(record);
        }
    }

    @Override
    public PageResult<AttendanceRecord> listManageRecords(int page, int size, LocalDate start, LocalDate end, String keyword, DataScope scope) {
        LambdaQueryWrapper<AttendanceRecord> wrapper = new LambdaQueryWrapper<>();

        // 数据范围过滤
        if (scope != null) {
            switch (scope.getScopeType()) {
                case ALL:
                    // 超管: 无过滤
                    break;
                case COMPANY:
                    // 董事长: 本公司全部
                    wrapper.eq(AttendanceRecord::getCompanyId, scope.getCompanyId());
                    break;
                case DEPT_LIST:
                    // 经理/部门主管: 指定部门列表
                    if (scope.getDeptIds() != null && !scope.getDeptIds().isEmpty()) {
                        wrapper.in(AttendanceRecord::getDeptId, scope.getDeptIds());
                    } else {
                        // 无可见部门, 返回空
                        wrapper.eq(AttendanceRecord::getUserId, -1L);
                    }
                    break;
                case SELF:
                    // 普通员工: 仅自己
                    wrapper.eq(AttendanceRecord::getUserId, scope.getUserId());
                    break;
            }
        }

        // 日期范围过滤
        if (start != null) {
            wrapper.ge(AttendanceRecord::getCheckDate, start);
        }
        if (end != null) {
            wrapper.le(AttendanceRecord::getCheckDate, end);
        }

        // 关键词过滤(匹配用户真实姓名/用户名)
        if (keyword != null && !keyword.isEmpty()) {
            List<Long> matchedUserIds = userInfoMapper.findUserIdsByKeyword(keyword);
            if (matchedUserIds == null || matchedUserIds.isEmpty()) {
                // 关键词未匹配到任何用户, 返回空结果
                return PageResult.of(Collections.emptyList(), 0, page, size);
            }
            wrapper.in(AttendanceRecord::getUserId, matchedUserIds);
        }

        // 查询总数
        long total = attendanceMapper.selectCount(wrapper);

        // 分页查询 (使用 LIMIT offset, size)
        int offset = Math.max(0, (page - 1) * size);
        wrapper.orderByDesc(AttendanceRecord::getCheckDate);
        wrapper.last("LIMIT " + offset + ", " + size);
        List<AttendanceRecord> records = attendanceMapper.selectList(wrapper);

        // 批量填充用户真实姓名
        fillUserNames(records);

        return PageResult.of(records, total, page, size);
    }

    @Override
    public List<AttendanceRecord> getRecordsByUser(Long userId, LocalDate start, LocalDate end) {
        LambdaQueryWrapper<AttendanceRecord> wrapper = new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getUserId, userId);
        if (start != null) {
            wrapper.ge(AttendanceRecord::getCheckDate, start);
        }
        if (end != null) {
            wrapper.le(AttendanceRecord::getCheckDate, end);
        }
        wrapper.orderByDesc(AttendanceRecord::getCheckDate);
        List<AttendanceRecord> records = attendanceMapper.selectList(wrapper);
        fillUserNames(records);
        return records;
    }

    @Override
    public boolean isUserInScope(Long targetUserId, DataScope scope) {
        if (scope == null || scope.isAll()) return true;
        if (targetUserId == null) return false;
        if (scope.isSelf()) {
            return targetUserId.equals(scope.getUserId());
        }
        if (scope.isCompany()) {
            Long targetCompanyId = scopeMapper.getCompanyIdByUser(targetUserId);
            return scope.getCompanyId() != null && scope.getCompanyId().equals(targetCompanyId);
        }
        if (scope.isDeptList()) {
            Long targetDeptId = scopeMapper.getDeptIdByUser(targetUserId);
            return scope.getDeptIds() != null && scope.getDeptIds().contains(targetDeptId);
        }
        return false;
    }

    /**
     * 批量填充考勤记录中的用户真实姓名
     */
    private void fillUserNames(List<AttendanceRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Set<Long> userIds = records.stream()
                .map(AttendanceRecord::getUserId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return;
        }
        List<Map<String, Object>> userInfos = userInfoMapper.findUserInfoByIds(userIds);
        Map<Long, String> userNameMap = new HashMap<>();
        for (Map<String, Object> info : userInfos) {
            Object idObj = info.get("id");
            Object nameObj = info.get("realName");
            if (idObj != null && nameObj != null) {
                userNameMap.put(((Number) idObj).longValue(), (String) nameObj);
            }
        }
        records.forEach(r -> r.setUserName(userNameMap.get(r.getUserId())));
    }
}
