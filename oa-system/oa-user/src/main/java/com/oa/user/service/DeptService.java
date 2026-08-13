package com.oa.user.service;

import com.oa.user.entity.Dept;
import java.util.List;

public interface DeptService {
    /** 按公司获取部门树(一级部门为根) */
    List<Dept> getDeptTree(Long companyId);
    /** 按公司获取全部部门(扁平) */
    List<Dept> listDepts(Long companyId);
    void addDept(Dept dept);
    void updateDept(Dept dept);
    void deleteDept(Long id);
    Dept getDeptById(Long id);
}
