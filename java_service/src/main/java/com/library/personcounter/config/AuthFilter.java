package com.library.personcounter.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 自定义 Session 认证过滤器
 * 替代 Spring Security，检查 /api/admin/** 的登录状态
 *
 * 原理：
 *   - 登录时将用户名存入 Session（admin_user）
 *   - 此过滤器拦截所有 /api/admin/ 请求（排除 login），检查 Session
 *   - 未登录则返回 401，已登录则放行
 */
@Component
@Order(1)
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        // 设置 CORS 头（所有响应都带上，方便前端跨域）
        response.setHeader("Access-Control-Allow-Origin", request.getHeader("Origin") != null
                ? request.getHeader("Origin") : "*");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "*");

        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        String path = request.getRequestURI();

        // /api/public/** 和 /api/admin/login 不需要登录
        if (path.startsWith("/api/public/") || path.equals("/api/admin/login")) {
            chain.doFilter(request, response);
            return;
        }

        // /api/admin/** 需要检查登录状态
        if (path.startsWith("/api/admin/")) {
            HttpSession session = request.getSession(false);
            if (session == null || session.getAttribute("admin_user") == null) {
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("{\"error\":\"未登录，请先登录\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
