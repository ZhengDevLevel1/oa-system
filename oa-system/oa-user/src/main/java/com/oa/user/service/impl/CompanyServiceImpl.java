package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.common.exception.BusinessException;
import com.oa.user.entity.Company;
import com.oa.user.entity.Dept;
import com.oa.user.mapper.CompanyMapper;
import com.oa.user.mapper.DeptMapper;
import com.oa.user.service.CompanyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompanyServiceImpl implements CompanyService {

    private final CompanyMapper companyMapper;
    private final DeptMapper deptMapper;

    @Override
    public List<Company> listCompanies() {
        return companyMapper.selectList(
                new LambdaQueryWrapper<Company>().orderByAsc(Company::getSortOrder));
    }

    @Override
    public void addCompany(Company company) {
        if (company.getStatus() == null) {
            company.setStatus(1);
        }
        companyMapper.insert(company);
        log.info("新增公司: companyId={}, name={}", company.getId(), company.getName());
    }

    @Override
    public void updateCompany(Company company) {
        companyMapper.updateById(company);
        log.info("更新公司: companyId={}", company.getId());
    }

    @Override
    public void deleteCompany(Long id) {
        // 检查是否存在部门
        Long deptCount = deptMapper.selectCount(
                new LambdaQueryWrapper<Dept>().eq(Dept::getCompanyId, id));
        if (deptCount > 0) {
            throw new BusinessException("该公司下存在部门，无法删除");
        }
        companyMapper.deleteById(id);
        log.info("删除公司: companyId={}", id);
    }
}
