package com.oa.user.controller;

import com.oa.common.result.Result;
import com.oa.user.entity.Company;
import com.oa.user.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/company")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @GetMapping("/list")
    public Result<List<Company>> list() {
        return Result.ok(companyService.listCompanies());
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Company company,
                            @RequestHeader(value = "X-User-Role", required = false) String role) {
        if (!"super_admin".equals(role)) {
            return Result.fail(403, "仅全局超级管理员可管理公司");
        }
        companyService.addCompany(company);
        return Result.ok();
    }

    @PutMapping("/update")
    public Result<Void> update(@RequestBody Company company,
                               @RequestHeader(value = "X-User-Role", required = false) String role) {
        if (!"super_admin".equals(role)) {
            return Result.fail(403, "仅全局超级管理员可管理公司");
        }
        companyService.updateCompany(company);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestHeader(value = "X-User-Role", required = false) String role) {
        if (!"super_admin".equals(role)) {
            return Result.fail(403, "仅全局超级管理员可管理公司");
        }
        companyService.deleteCompany(id);
        return Result.ok();
    }
}
