package com.oa.attendance.controller;

import com.oa.attendance.entity.AttendanceRecord;
import com.oa.attendance.service.AttendanceService;
import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.common.utils.UserContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final DataScopeHelper dataScopeHelper;

    @PostMapping("/check-in")
    public Result<Void> checkIn(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        return attendanceService.checkIn(Long.parseLong(userId), parseLongSafe(companyId), parseLongSafe(deptId));
    }

    @PostMapping("/check-out")
    public Result<Void> checkOut(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        return attendanceService.checkOut(Long.parseLong(userId), parseLongSafe(companyId), parseLongSafe(deptId));
    }

    @GetMapping("/today")
    public Result<AttendanceRecord> today(@RequestHeader("X-User-Id") String userId) {
        return Result.ok(attendanceService.getTodayRecord(Long.parseLong(userId)));
    }

    @GetMapping("/month")
    public Result<Map<String, Object>> month(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        if (year == null) year = LocalDate.now().getYear();
        if (month == null) month = LocalDate.now().getMonthValue();
        return Result.ok(attendanceService.getMonthStat(Long.parseLong(userId), year, month));
    }

    @GetMapping("/record")
    public Result<List<AttendanceRecord>> record(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(required = false) String startMonth,
            @RequestParam(required = false) String endMonth) {
        LocalDate start;
        LocalDate end;
        if (startMonth != null && endMonth != null) {
            start = parseMonth(startMonth);
            end = parseMonth(endMonth).withDayOfMonth(parseMonth(endMonth).lengthOfMonth());
        } else {
            start = LocalDate.now().withDayOfMonth(1);
            end = LocalDate.now();
        }
        return Result.ok(attendanceService.getRecords(Long.parseLong(userId), start, end));
    }

    /**
     * 管理端: 分页查询下属考勤记录(按数据范围过滤)
     */
    @GetMapping("/manage/list")
    public Result<PageResult<AttendanceRecord>> manageList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {

        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        DataScope scope = dataScopeHelper.computeScopeByMenu(
                UserContextHolder.getUserId(), role, UserContextHolder.getDeptId(),
                "attendance_manage", "attendance_self");
        try {
            LocalDate start = startDate != null ? LocalDate.parse(startDate) : null;
            LocalDate end = endDate != null ? LocalDate.parse(endDate) : null;
            PageResult<AttendanceRecord> result = attendanceService.listManageRecords(page, size, start, end, keyword, scope);
            return Result.ok(result);
        } finally {
            UserContextHolder.clear();
        }
    }

    /**
     * 管理端: 查询指定下属的考勤记录(校验是否在数据范围内)
     */
    @GetMapping("/manage/user/{userId}")
    public Result<List<AttendanceRecord>> manageUserRecords(
            @PathVariable Long userId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestHeader(value = "X-User-Id", required = false) String currentUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {

        UserContextHolder.set(UserContextHolder.fromHeaders(currentUserId, null, role, position, companyId, deptId));
        DataScope scope = dataScopeHelper.computeScopeByMenu(
                UserContextHolder.getUserId(), role, UserContextHolder.getDeptId(),
                "attendance_manage", "attendance_self");
        try {
            if (!attendanceService.isUserInScope(userId, scope)) {
                return Result.fail(403, "无权限查看该用户考勤(不在您的管理范围内)");
            }
            LocalDate start = startDate != null ? LocalDate.parse(startDate) : null;
            LocalDate end = endDate != null ? LocalDate.parse(endDate) : null;
            List<AttendanceRecord> records = attendanceService.getRecordsByUser(userId, start, end);
            return Result.ok(records);
        } finally {
            UserContextHolder.clear();
        }
    }

    private LocalDate parseMonth(String month) {
        if (month.length() == 7) {
            return LocalDate.parse(month + "-01");
        }
        return LocalDate.parse(month).withDayOfMonth(1);
    }

    /**
     * 安全解析 Long, 空/null 返回 null
     */
    private Long parseLongSafe(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
