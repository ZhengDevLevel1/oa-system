package com.oa.auth.service;

import com.oa.auth.entity.LoginDTO;
import com.oa.auth.entity.RegisterDTO;
import com.oa.common.result.Result;

import java.util.Map;

public interface AuthService {
    Result<String> login(LoginDTO dto);
    Result<Void> register(RegisterDTO dto);
    Result<String> refreshToken(String refreshToken);
    Result<Map<String, Object>> getUserInfo(Long userId);
    Result<Void> logout(String token);
}