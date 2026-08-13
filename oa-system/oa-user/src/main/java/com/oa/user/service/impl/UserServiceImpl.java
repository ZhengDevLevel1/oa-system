package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.oa.common.exception.BusinessException;
import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;
import com.oa.user.entity.Dept;
import com.oa.user.entity.User;
import com.oa.user.mapper.DeptMapper;
import com.oa.user.mapper.UserMapper;
import com.oa.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final DeptMapper deptMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public PageResult<User> listUsers(int page, int size, String keyword, Long deptId, DataScope scope) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        // 关键词搜索
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(User::getRealName, keyword)
                    .or().like(User::getUsername, keyword));
        }

        // 数据范围过滤
        if (scope != null) {
            switch (scope.getScopeType()) {
                case ALL:
                    // 超管: 无过滤
                    break;
                case COMPANY:
                    // 董事长: 本公司全部
                    wrapper.eq(User::getCompanyId, scope.getCompanyId());
                    break;
                case DEPT_LIST:
                    // 经理/部门主管: 指定部门列表
                    if (scope.getDeptIds() != null && !scope.getDeptIds().isEmpty()) {
                        wrapper.in(User::getDeptId, scope.getDeptIds());
                    } else {
                        // 无可见部门, 返回空
                        wrapper.eq(User::getId, -1L);
                    }
                    break;
                case SELF:
                    // 普通员工: 仅自己
                    wrapper.eq(User::getId, scope.getUserId());
                    break;
            }
        }

        // 额外的部门筛选(在范围内进一步筛选)
        if (deptId != null) {
            wrapper.eq(User::getDeptId, deptId);
        }

        // 不显示密码
        wrapper.select(User::getId, User::getUsername, User::getRealName, User::getEmail,
                User::getPhone, User::getAvatar, User::getCompanyId, User::getDeptId,
                User::getRole, User::getPosition, User::getStatus, User::getCreateTime);
        wrapper.orderByDesc(User::getCreateTime);

        Page<User> p = new Page<>(page, size);
        userMapper.selectPage(p, wrapper);
        p.getRecords().forEach(u -> u.setPassword(null));
        return PageResult.of(p.getRecords(), p.getTotal(), (int) p.getCurrent(), (int) p.getSize());
    }

    @Override
    public boolean isInScope(Long targetUserId, DataScope scope) {
        if (scope == null || scope.isAll()) return true;
        User target = userMapper.selectById(targetUserId);
        if (target == null) return false;
        if (scope.isCompany()) {
            return scope.getCompanyId().equals(target.getCompanyId());
        }
        if (scope.isDeptList()) {
            return scope.getDeptIds().contains(target.getDeptId());
        }
        if (scope.isSelf()) {
            return scope.getUserId().equals(targetUserId);
        }
        return false;
    }

    @Override
    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user != null) {
            user.setPassword(null);
        }
        return user;
    }

    @Override
    public void addUser(User user) {
        validatePosition(user, null);
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            throw new BusinessException("密码不能为空");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        if (user.getRole() == null) {
            user.setRole("user");
        }
        userMapper.insert(user);
        log.info("新增用户: userId={}, username={}, position={}", user.getId(), user.getUsername(), user.getPosition());
    }

    @Override
    public void updateUser(User user) {
        User existing = userMapper.selectById(user.getId());
        if (existing == null) {
            throw new BusinessException("用户不存在");
        }
        validatePosition(user, user.getId());
        // 密码为空则保留原密码
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            user.setPassword(existing.getPassword());
        } else {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        userMapper.updateById(user);
        log.info("更新用户: userId={}", user.getId());
    }

    @Override
    public void deleteUser(Long id) {
        userMapper.deleteById(id);
        log.info("删除用户: userId={}", id);
    }

    @Override
    public Long getUserDept(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null ? user.getDeptId() : null;
    }

    /**
     * 校验职位与组织节点对应关系:
     *   chairman  -> 公司级(dept_id 为空), company_id 必填
     *   manager   -> 一级部门(dept 的 parent_id=0)
     *   dept_leader -> 二级子部门(dept 的 parent_id!=0)，且每个子部门仅一个主管
     *   employee  -> 二级子部门(dept 的 parent_id!=0)
     */
    private void validatePosition(User user, Long excludeUserId) {
        String pos = user.getPosition();
        if (pos == null || pos.isEmpty()) {
            throw new BusinessException("职位不能为空");
        }
        switch (pos) {
            case "chairman":
                if (user.getCompanyId() == null) {
                    throw new BusinessException("董事长必须属于某个公司");
                }
                user.setDeptId(null);
                break;
            case "manager":
            case "dept_leader":
            case "employee":
                if (user.getDeptId() == null) {
                    throw new BusinessException("请选择所属部门");
                }
                Dept dept = deptMapper.selectById(user.getDeptId());
                if (dept == null) {
                    throw new BusinessException("所选部门不存在");
                }
                user.setCompanyId(dept.getCompanyId());
                boolean isL1 = dept.getParentId() == null || dept.getParentId() == 0L;
                if ("manager".equals(pos) && !isL1) {
                    throw new BusinessException("经理必须属于一级部门");
                }
                if (("dept_leader".equals(pos) || "employee".equals(pos)) && isL1) {
                    throw new BusinessException("部门主管/员工必须属于二级子部门");
                }
                // 部门主管唯一性
                if ("dept_leader".equals(pos)) {
                    LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<User>()
                            .eq(User::getDeptId, user.getDeptId())
                            .eq(User::getPosition, "dept_leader");
                    if (excludeUserId != null) {
                        qw.ne(User::getId, excludeUserId);
                    }
                    Long count = userMapper.selectCount(qw);
                    if (count > 0) {
                        throw new BusinessException("该子部门已存在部门主管(仅可有一个)");
                    }
                }
                break;
            default:
                throw new BusinessException("未知职位: " + pos);
        }
    }
}
