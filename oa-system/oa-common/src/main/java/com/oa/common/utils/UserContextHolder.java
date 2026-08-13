package com.oa.common.utils;

public class UserContextHolder {
    private static final ThreadLocal<UserContext> CONTEXT = new ThreadLocal<>();

    public static void set(UserContext context) {
        CONTEXT.set(context);
    }

    public static UserContext get() {
        return CONTEXT.get();
    }

    public static Long getUserId() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getUserId() : null;
    }

    public static String getUsername() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getUsername() : null;
    }

    public static Long getCompanyId() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getCompanyId() : null;
    }

    public static Long getDeptId() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getDeptId() : null;
    }

    public static String getRole() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getRole() : null;
    }

    public static String getPosition() {
        UserContext ctx = CONTEXT.get();
        return ctx != null ? ctx.getPosition() : null;
    }

    public static void clear() {
        CONTEXT.remove();
    }

    /**
     * 从网关请求头构建上下文
     */
    public static UserContext fromHeaders(String userId, String username, String role,
                                          String position, String companyId, String deptId) {
        UserContext ctx = new UserContext();
        ctx.setUserId(userId != null && !userId.isEmpty() ? Long.parseLong(userId) : null);
        ctx.setUsername(username);
        ctx.setRole(role);
        ctx.setPosition(position);
        ctx.setCompanyId(companyId != null && !companyId.isEmpty() ? Long.parseLong(companyId) : null);
        ctx.setDeptId(deptId != null && !deptId.isEmpty() ? Long.parseLong(deptId) : null);
        return ctx;
    }

    @lombok.Data
    public static class UserContext {
        private Long userId;
        private String username;
        private String realName;
        private Long companyId;
        private Long deptId;
        private String role;
        private String position;
    }
}
