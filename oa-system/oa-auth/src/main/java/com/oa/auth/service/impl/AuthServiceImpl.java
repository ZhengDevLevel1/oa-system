package com.oa.auth.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.oa.auth.entity.LoginDTO;
import com.oa.auth.entity.LoginUser;
import com.oa.auth.entity.RegisterDTO;
import com.oa.auth.mapper.AuthMenuMapper;
import com.oa.auth.mapper.AuthUserMapper;
import com.oa.auth.service.AuthService;
import com.oa.common.result.Result;
import com.oa.common.utils.JwtUtils;
import com.oa.common.utils.RedisUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthUserMapper userMapper;
    private final AuthMenuMapper authMenuMapper;
    private final RedisUtils redisUtils;
    private final RedissonClient redissonClient;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private static final long TOKEN_EXPIRE = 8;
    private static final TimeUnit TOKEN_EXPIRE_UNIT = TimeUnit.HOURS;

    @Override
    public Result<String> login(LoginDTO dto) {
        String lockKey = "lock:login:" + dto.getUsername();
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                LoginUser user = userMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<LoginUser>()
                                .eq(LoginUser::getUsername, dto.getUsername()));

                if (user == null) {
                    return Result.fail("用户名或密码错误");
                }
                if (user.getStatus() == 0) {
                    return Result.fail("账户已被禁用");
                }
                if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
                    return Result.fail("用户名或密码错误");
                }

                String token = JwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole(),
                        user.getPosition(), user.getCompanyId(), user.getDeptId());
                String refreshToken = JwtUtils.generateRefreshToken(user.getId());

                // Redis存储登录状态
                redisUtils.set("login:token:" + user.getId(), token, TOKEN_EXPIRE, TOKEN_EXPIRE_UNIT);
                redisUtils.set("login:refresh:" + user.getId(), refreshToken, 7, TimeUnit.DAYS);

                log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());
                return Result.ok(token);
            }
            return Result.fail("系统繁忙，请稍后再试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.fail("系统繁忙");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public Result<Void> register(RegisterDTO dto) {
        // 检查用户名是否已存在
        Long count = userMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<LoginUser>()
                        .eq(LoginUser::getUsername, dto.getUsername()));
        if (count > 0) {
            return Result.fail("用户名已存在");
        }

        LoginUser user = BeanUtil.copyProperties(dto, LoginUser.class);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);

        log.info("用户注册成功: userId={}, username={}", user.getId(), user.getUsername());
        return Result.ok();
    }

    @Override
    public Result<String> refreshToken(String refreshToken) {
        try {
            var claims = JwtUtils.parseToken(refreshToken);
            Long userId = claims.get("userId", Long.class);
            String storedRefresh = redisUtils.get("login:refresh:" + userId, String.class);

            if (storedRefresh == null || !storedRefresh.equals(refreshToken)) {
                return Result.fail(401, "刷新Token无效");
            }

            // 重新查询用户，获取最新的角色信息
            LoginUser user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == 0) {
                return Result.fail(401, "用户不存在或已被禁用");
            }

            String newToken = JwtUtils.generateToken(userId, user.getUsername(), user.getRole(),
                    user.getPosition(), user.getCompanyId(), user.getDeptId());
            redisUtils.set("login:token:" + userId, newToken, TOKEN_EXPIRE, TOKEN_EXPIRE_UNIT);
            return Result.ok(newToken);
        } catch (Exception e) {
            return Result.fail(401, "刷新Token无效或已过期");
        }
    }

    @Override
    public Result<java.util.Map<String, Object>> getUserInfo(Long userId) {
        LoginUser user = userMapper.selectById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        // 计算有效菜单:
        //   super_admin / chairman -> 全部菜单
        //   其他 -> 其所属部门已授权的菜单
        java.util.List<String> menus;
        boolean isSuperAdmin = "super_admin".equals(user.getRole());
        boolean isChairman = "chairman".equals(user.getPosition());
        if (isSuperAdmin || isChairman) {
            menus = authMenuMapper.allMenuCodes();
        } else if (user.getDeptId() != null) {
            menus = authMenuMapper.menusByDept(user.getDeptId());
        } else {
            menus = java.util.Collections.emptyList();
        }

        java.util.Map<String, Object> info = new java.util.LinkedHashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("email", user.getEmail());
        info.put("phone", user.getPhone());
        info.put("avatar", user.getAvatar());
        info.put("companyId", user.getCompanyId());
        info.put("deptId", user.getDeptId());
        info.put("role", user.getRole() != null ? user.getRole() : "user");
        info.put("position", user.getPosition() != null ? user.getPosition() : "");
        info.put("menus", menus);
        return Result.ok(info);
    }

    @Override
    public Result<Void> logout(String token) {
        try {
            var claims = JwtUtils.parseToken(token.replace("Bearer ", ""));
            Long userId = claims.get("userId", Long.class);
            redisUtils.delete("login:token:" + userId);
            redisUtils.delete("login:refresh:" + userId);
            log.info("用户登出: userId={}", userId);
        } catch (Exception e) {
            log.warn("登出时Token解析失败: {}", e.getMessage());
        }
        return Result.ok();
    }
}