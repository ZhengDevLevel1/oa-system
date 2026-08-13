package com.oa.user.controller;

import com.oa.common.result.PageResult;
import com.oa.common.result.Result;
import com.oa.common.utils.DataScope;
import com.oa.common.utils.DataScopeHelper;
import com.oa.common.utils.UserContextHolder;
import com.oa.user.entity.User;
import com.oa.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final DataScopeHelper dataScopeHelper;

    @GetMapping("/list")
    public Result<PageResult<User>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long deptId,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-User-Position", required = false) String position,
            @RequestHeader(value = "X-User-CompanyId", required = false) String companyIdHeader,
            @RequestHeader(value = "X-User-DeptId", required = false) String deptIdHeader) {

        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyIdHeader, deptIdHeader));
        DataScope scope = dataScopeHelper.computeScope(
                UserContextHolder.getUserId(), role, position,
                UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());
        // 超管可通过companyId参数选择查看不同公司
        if (scope.isAll() && companyId != null) {
            scope = com.oa.common.utils.DataScope.company(companyId);
        }

        PageResult<User> result = userService.listUsers(page, size, keyword, deptId, scope);
        UserContextHolder.clear();
        return Result.ok(result);
    }

    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        return Result.ok(userService.getUserById(id));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody User user,
                            @RequestHeader(value = "X-User-Id", required = false) String userId,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Position", required = false) String position,
                            @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                            @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        DataScope scope = dataScopeHelper.computeScope(
                UserContextHolder.getUserId(), role, position,
                UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());
        try {
            if (!scope.isAll() && !scope.isCompany() && !scope.isDeptList()) {
                return Result.fail(403, "无权限管理用户");
            }
            userService.addUser(user);
            return Result.ok();
        } finally {
            UserContextHolder.clear();
        }
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody User user,
                               @RequestHeader(value = "X-User-Id", required = false) String userId,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position,
                               @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                               @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        DataScope scope = dataScopeHelper.computeScope(
                UserContextHolder.getUserId(), role, position,
                UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());
        try {
            if (!userService.isInScope(user.getId(), scope)) {
                return Result.fail(403, "无权限管理该用户(不在您的管理范围内)");
            }
            userService.updateUser(user);
            return Result.ok();
        } finally {
            UserContextHolder.clear();
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Id", required = false) String userId,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position,
                               @RequestHeader(value = "X-User-CompanyId", required = false) String companyId,
                               @RequestHeader(value = "X-User-DeptId", required = false) String deptId) {
        UserContextHolder.set(UserContextHolder.fromHeaders(userId, null, role, position, companyId, deptId));
        DataScope scope = dataScopeHelper.computeScope(
                UserContextHolder.getUserId(), role, position,
                UserContextHolder.getCompanyId(), UserContextHolder.getDeptId());
        try {
            if (!userService.isInScope(id, scope)) {
                return Result.fail(403, "无权限删除该用户(不在您的管理范围内)");
            }
            userService.deleteUser(id);
            return Result.ok();
        } finally {
            UserContextHolder.clear();
        }
    }
}
