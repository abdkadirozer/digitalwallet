package org.example.digitalwallet.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.enums.Role;
import org.example.digitalwallet.exception.RateLimitExceededException;
import org.example.digitalwallet.service.RateLimitingService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimitingService rateLimitService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        var clientId = getClientId(request);
        var userRole = getUserRole();
        var endpoint = request.getRequestURI();

        if (!rateLimitService.isAllowed(clientId, userRole, endpoint)) {
            var resetTime = rateLimitService.getResetTime(clientId, endpoint);
            throw new RateLimitExceededException(
                "Rate limit exceeded. Please try again later.",
                resetTime
            );
        }

        // Add rate limit headers to response
        var remaining = rateLimitService.getRemainingRequests(clientId, userRole, endpoint);
        var resetTime = rateLimitService.getResetTime(clientId, endpoint);

        response.addHeader("X-RateLimit-Limit", String.valueOf(getLimitForRole(userRole)));
        response.addHeader("X-RateLimit-Remaining", String.valueOf(remaining));
        response.addHeader("X-RateLimit-Reset", String.valueOf(System.currentTimeMillis() / 1000 + resetTime));

        return true;
    }

    private String getClientId(HttpServletRequest request) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated() &&
            !authentication.getName().equals("anonymousUser")) {
            return authentication.getName();
        }

        // For anonymous users, use IP address
        var xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        var xRealIP = request.getHeader("X-Real-IP");
        if (xRealIP != null && !xRealIP.isEmpty()) {
            return xRealIP;
        }

        return request.getRemoteAddr();
    }

    private Role getUserRole() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() ||
            authentication.getName().equals("anonymousUser")) {
            return null; // Anonymous user
        }

        var authorities = authentication.getAuthorities();
        for (var authority : authorities) {
            var role = authority.getAuthority();
            if (role.equals("ROLE_EMPLOYEE")) {
                return Role.EMPLOYEE;
            } else if (role.equals("ROLE_CUSTOMER")) {
                return Role.CUSTOMER;
            }
        }

        return Role.CUSTOMER; // Default to customer if role not found
    }

    private int getLimitForRole(Role role) {
        return switch (role != null ? role : Role.CUSTOMER) {
            case EMPLOYEE -> 500;
            case CUSTOMER -> 100;
        };
    }

}
