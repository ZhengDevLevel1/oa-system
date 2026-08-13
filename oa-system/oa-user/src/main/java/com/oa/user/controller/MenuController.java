package com.oa.user.controller;

import com.oa.common.result.Result;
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
        // 全局超管 或 公司董事长 可分配菜单
        if (!"super_admin".equals(role) && !"chairman".equals(position)) {
            return Result.fail(403, "无权限分配菜单权限");
        }
        Long deptId = Long.valueOf(body.get("deptId").toString());
        @SuppressWarnings("unchecked")
        List<String> codes = (List<String>) body.get("menuCodes");
        menuService.assignMenusToDept(deptId, codes);
        return Result.ok();
    }
}
