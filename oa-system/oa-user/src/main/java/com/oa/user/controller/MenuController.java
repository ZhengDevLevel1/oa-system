package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.DeptMenuScope;
import com.oa.user.entity.Menu;
import com.oa.user.service.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    /** 全部菜单定义 */
    @GetMapping("/list")
    public Result<List<Menu>> list() {
        return Result.ok(menuService.listAllMenus());
    }

    /** 查询指定部门已授权的菜单编码 */
    @GetMapping("/dept/{deptId}")
    public Result<List<String>> menusByDept(@PathVariable Long deptId) {
        return Result.ok(menuService.getMenuCodesByDept(deptId));
    }

    /** 给部门授权菜单(全量覆盖) */
    @PostMapping("/assign")
    public Result<Void> assign(@RequestBody Map<String, Object> body,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限分配菜单权限");
        }
        Long deptId = Long.valueOf(body.get("deptId").toString());
        @SuppressWarnings("unchecked")
        List<String> codes = (List<String>) body.get("menuCodes");
        Long schemeId = body.get("schemeId") != null ? Long.valueOf(body.get("schemeId").toString()) : null;
        menuService.assignMenusToDept(deptId, codes, schemeId);
        return Result.ok();
    }

    /** 查询部门某菜单的数据范围目标 */
    @GetMapping("/scope/{deptId}/{menuCode}")
    public Result<List<DeptMenuScope>> getScope(@PathVariable Long deptId, @PathVariable String menuCode) {
        return Result.ok(menuService.getScopesByDeptMenu(deptId, menuCode));
    }

    /** 查询部门所有菜单的数据范围目标 */
    @GetMapping("/scope/all/{deptId}")
    public Result<List<DeptMenuScope>> getAllScopes(@PathVariable Long deptId) {
        return Result.ok(menuService.getAllScopesByDept(deptId));
    }

    /** 保存部门某菜单的数据范围目标 */
    @PostMapping("/scope/save")
    public Result<Void> saveScope(@RequestBody Map<String, Object> body,
                                  @RequestHeader(value = "X-User-Role", required = false) String role,
                                  @RequestHeader(value = "X-User-Position", required = false) String position) {
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限分配数据范围");
        }
        Long deptId = Long.valueOf(body.get("deptId").toString());
        String menuCode = body.get("menuCode").toString();
        Long schemeId = body.get("schemeId") != null ? Long.valueOf(body.get("schemeId").toString()) : null;
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rawScopes = (List<Map<String, Object>>) body.get("scopes");
        List<DeptMenuScope> scopes = rawScopes != null ? rawScopes.stream().map(m -> {
            DeptMenuScope s = new DeptMenuScope();
            s.setTargetType(m.get("targetType").toString());
            s.setTargetId(Long.valueOf(m.get("targetId").toString()));
            return s;
        }).toList() : null;
        menuService.saveScopesForDeptMenu(deptId, menuCode, scopes, schemeId);
        return Result.ok();
    }
}
