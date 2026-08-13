package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.common.exception.BusinessException;
import com.oa.user.entity.Dept;
import com.oa.user.mapper.DeptMapper;
import com.oa.user.service.DeptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeptServiceImpl implements DeptService {

    private final DeptMapper deptMapper;

    @Override
    public List<Dept> getDeptTree(Long companyId) {
        LambdaQueryWrapper<Dept> wrapper = new LambdaQueryWrapper<>();
        if (companyId != null) {
            wrapper.eq(Dept::getCompanyId, companyId);
        }
        wrapper.orderByAsc(Dept::getSortOrder);
        List<Dept> all = deptMapper.selectList(wrapper);
        // 一级部门 parentId=0 作为根
        return buildTree(all, 0L);
    }

    @Override
    public List<Dept> listDepts(Long companyId) {
        LambdaQueryWrapper<Dept> wrapper = new LambdaQueryWrapper<>();
        if (companyId != null) {
            wrapper.eq(Dept::getCompanyId, companyId);
        }
        wrapper.orderByAsc(Dept::getSortOrder);
        return deptMapper.selectList(wrapper);
    }

    @Override
    public void addDept(Dept dept) {
        if (dept.getCompanyId() == null) {
            throw new BusinessException("所属公司不能为空");
        }
        if (dept.getParentId() == null) {
            dept.setParentId(0L);
        }
        // 层级约束: 若指定上级部门，上级必须是一级部门(parentId=0)，禁止三级及以上
        if (dept.getParentId() != 0L) {
            Dept parent = deptMapper.selectById(dept.getParentId());
            if (parent == null) {
                throw new BusinessException("上级部门不存在");
            }
            if (parent.getParentId() != null && parent.getParentId() != 0L) {
                throw new BusinessException("部门下最多只有一级子部门，无法继续创建子部门");
            }
            // 子部门继承上级的公司
            dept.setCompanyId(parent.getCompanyId());
        }
        deptMapper.insert(dept);
        log.info("新增部门: deptId={}, companyId={}, name={}", dept.getId(), dept.getCompanyId(), dept.getName());
    }

    @Override
    public void updateDept(Dept dept) {
        deptMapper.updateById(dept);
        log.info("更新部门: deptId={}", dept.getId());
    }

    @Override
    public void deleteDept(Long id) {
        Dept dept = deptMapper.selectById(id);
        if (dept == null) {
            throw new BusinessException("部门不存在");
        }
        // 二级子部门可删；一级部门需无子部门
        Long childCount = deptMapper.selectCount(
                new LambdaQueryWrapper<Dept>().eq(Dept::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("该部门下存在子部门，无法删除");
        }
        deptMapper.deleteById(id);
        log.info("删除部门: deptId={}", id);
    }

    @Override
    public Dept getDeptById(Long id) {
        return deptMapper.selectById(id);
    }

    private List<Dept> buildTree(List<Dept> allDepts, Long parentId) {
        List<Dept> children = allDepts.stream()
                .filter(dept -> parentId.equals(dept.getParentId() == null ? 0L : dept.getParentId()))
                .collect(Collectors.toList());
        for (Dept dept : children) {
            dept.setChildren(buildTree(allDepts, dept.getId()));
        }
        return children;
    }
}
