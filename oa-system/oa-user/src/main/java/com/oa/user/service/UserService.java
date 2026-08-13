package com.oa.user.service;

import com.oa.common.result.PageResult;
import com.oa.common.utils.DataScope;
import com.oa.user.entity.User;

public interface UserService {
    PageResult<User> listUsers(int page, int size, String keyword, Long deptId, DataScope scope);
    User getUserById(Long id);
    void addUser(User user);
    void updateUser(User user);
    void deleteUser(Long id);
    Long getUserDept(Long userId);
    boolean isInScope(Long targetUserId, DataScope scope);
}
