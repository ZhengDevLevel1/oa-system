package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.Dept;
import com.oa.user.service.DeptService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dept")
@RequiredArgsConstructor
public class DeptController {

    private final DeptService deptService;

    @GetMapping("/tree")
    public Result<List<Dept>> tree(@RequestParam(required = false) Long companyId) {
        return Result.ok(deptService.getDeptTree(companyId));
    }

    @GetMapping("/list")
    public Result<List<Dept>> list(@RequestParam(required = false) Long companyId) {
        return Result.ok(deptService.listDepts(companyId));
    }

    @GetMapping("/{id}")
    public Result<Dept> getById(@PathVariable Long id) {
        return Result.ok(deptService.getDeptById(id));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Dept dept,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理部门");
        }
        deptService.addDept(dept);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody Dept dept,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理部门");
        }
        deptService.updateDept(dept);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理部门");
        }
        deptService.deleteDept(id);
        return Result.ok();
    }
}
