package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.Position;
import com.oa.user.service.PositionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/position")
@RequiredArgsConstructor
public class PositionController {

    private final PositionService positionService;

    @GetMapping("/list")
    public Result<List<Position>> list(@RequestParam(required = false) Long companyId) {
        return Result.ok(positionService.listPositions(companyId));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Position position,
                            @RequestHeader(value = "X-User-Role", required = false) String role,
                            @RequestHeader(value = "X-User-Position", required = false) String positionHeader) {
        if (!"super_admin".equals(role) && !"chairman".equals(positionHeader)) {
            return Result.fail(403, "无权限管理职位");
        }
        positionService.addPosition(position);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody Position position,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String positionHeader) {
        if (!"super_admin".equals(role) && !"chairman".equals(positionHeader)) {
            return Result.fail(403, "无权限管理职位");
        }
        positionService.updatePosition(position);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @RequestHeader(value = "X-User-Position", required = false) String positionHeader) {
        if (!"super_admin".equals(role) && !"chairman".equals(positionHeader)) {
            return Result.fail(403, "无权限管理职位");
        }
        positionService.deletePosition(id);
        return Result.ok();
    }
}
