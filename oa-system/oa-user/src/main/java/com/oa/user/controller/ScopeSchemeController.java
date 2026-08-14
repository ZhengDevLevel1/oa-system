package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.ScopeScheme;
import com.oa.user.service.ScopeSchemeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/scope-scheme")
@RequiredArgsConstructor
public class ScopeSchemeController {

    private final ScopeSchemeService scopeSchemeService;

    @GetMapping("/list")
    public Result<List<ScopeScheme>> list(@RequestParam(required = false) Long companyId) {
        return Result.ok(scopeSchemeService.listSchemes(companyId));
    }

    @GetMapping("/{id}")
    public Result<ScopeScheme> detail(@PathVariable Long id) {
        return Result.ok(scopeSchemeService.getSchemeDetail(id));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody ScopeScheme scheme,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理数据范围方案");
        }
        scopeSchemeService.addScheme(scheme);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody ScopeScheme scheme,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理数据范围方案");
        }
        scopeSchemeService.updateScheme(scheme);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理数据范围方案");
        }
        scopeSchemeService.deleteScheme(id);
        return Result.ok();
    }
}
