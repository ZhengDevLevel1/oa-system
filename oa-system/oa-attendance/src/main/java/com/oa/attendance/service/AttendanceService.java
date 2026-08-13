package com.oa.attendance.service;

import com.oa.attendance.entity.AttendanceRecord;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface AttendanceService {
    Result<Void> checkIn(Long userId, Long companyId, Long deptId);
    Result<Void> checkOut(Long userId, Long companyId, Long deptId);
    AttendanceRecord getTodayRecord(Long userId);
    Map<String, Object> getMonthStat(Long userId, int year, int month);
    List<AttendanceRecord> getRecords(Long userId, LocalDate start, LocalDate end);
    void autoStatAttendance();
    void markAbsent(Long userId);
    void markAbnormal(Long recordId);

    /** 管理端: 分页查询下属考勤记录(按数据范围过滤) */
    PageResult<AttendanceRecord> listManageRecords(int page, int size, LocalDate start, LocalDate end, String keyword, DataScope scope);

    /** 管理端: 查询指定下属的考勤记录 */
    List<AttendanceRecord> getRecordsByUser(Long userId, LocalDate start, LocalDate end);

    /** 校验目标用户是否在当前用户的数据范围内 */
    boolean isUserInScope(Long targetUserId, DataScope scope);
}
