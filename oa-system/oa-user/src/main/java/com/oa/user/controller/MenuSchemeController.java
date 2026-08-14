package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.MenuScheme;
import com.oa.user.service.MenuSchemeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/menu-scheme")
@RequiredArgsConstructor
public class MenuSchemeController {

    private final MenuSchemeService menuSchemeService;

    @GetMapping("/list")
    public Result<List<MenuScheme>> list(@RequestParam(required = false) Long companyId) {
        return Result.ok(menuSchemeService.listSchemes(companyId));
    }

    @GetMapping("/{id}")
    public Result<MenuScheme> detail(@PathVariable Long id) {
        return Result.ok(menuSchemeService.getSchemeDetail(id));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody MenuScheme scheme,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理菜单方案");
        }
        menuSchemeService.addScheme(scheme);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody MenuScheme scheme,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理菜单方案");
        }
        menuSchemeService.updateScheme(scheme);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限管理菜单方案");
        }
        menuSchemeService.deleteScheme(id);
        return Result.ok();
    }
}
