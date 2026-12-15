package com.agriorder.interceptor;

import com.agriorder.annotation.RequireRole;
import com.agriorder.common.ResultCode;
import com.agriorder.common.UserContext;
import com.agriorder.exception.BusinessException;
import com.agriorder.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * JWT 认证 + 角色授权拦截器
 */
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    @Value("${order.jwt.header:Authorization}")
    private String header;

    @Value("${order.jwt.prefix:Bearer }")
    private String prefix;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String token = resolveToken(request);
        if (token == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        Claims claims = jwtUtils.parse(token);
        if (claims == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }

        String role = jwtUtils.getRole(claims);
        UserContext.set(new UserContext.LoginUser(jwtUtils.getUserId(claims),
                jwtUtils.getUsername(claims), role));

        if (handler instanceof HandlerMethod method) {
            RequireRole required = method.getMethodAnnotation(RequireRole.class);
            if (required == null) {
                required = method.getBeanType().getAnnotation(RequireRole.class);
            }
            if (required != null && !Arrays.asList(required.value()).contains(role)) {
                throw new BusinessException(ResultCode.FORBIDDEN,
                        "当前角色无权执行该操作，需要：" + String.join("/", required.value()));
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String value = request.getHeader(header);
        if (value == null || value.isBlank()) {
            return null;
        }
        String p = prefix == null ? "" : prefix.trim();
        if (!p.isEmpty() && value.startsWith(p)) {
            value = value.substring(p.length()).trim();
        }
        return value.isBlank() ? null : value;
    }
}
