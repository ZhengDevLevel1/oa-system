package com.oa.auth.controller;

import com.oa.auth.entity.LoginDTO;
import com.oa.auth.entity.RegisterDTO;
import com.oa.auth.service.AuthService;
import com.oa.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody LoginDTO dto) {
        return authService.login(dto);
    }

    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        return authService.register(dto);
    }

    @PostMapping("/refresh")
    public Result<String> refreshToken(@RequestHeader("Refresh-Token") String refreshToken) {
        return authService.refreshToken(refreshToken);
    }

    @GetMapping("/user/info")
    public Result<Map<String, Object>> userInfo(@RequestHeader("X-User-Id") String userId) {
        return authService.getUserInfo(Long.valueOf(userId));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader("Authorization") String token) {
        return authService.logout(token);
    }
}