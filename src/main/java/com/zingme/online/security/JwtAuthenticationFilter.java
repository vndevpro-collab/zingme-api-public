package com.zingme.online.security;

import com.nimbusds.jwt.JWTClaimsSet;
import com.zingme.online.security.dto.UserPrincipal;
import com.zingme.online.security.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();
        String method = request.getMethod();

        // Public auth
        if (path.equals("/auth/login") && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/register") && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/forgot-password") && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/refresh") && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/update-password") && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/confirm-email-verified")
                && method.equals("POST")) {
            return true;
        }

        if (path.equals("/auth/logout") && method.equals("POST")) {
            return true;
        }

        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {
            // 1. CSRF validation
            if (!isSafeMethod(request.getMethod())) {

                String csrfCookie = getCookie(request, "XSRF-TOKEN");

                String csrfHeader = request.getHeader("x-xsrf-token");

                if (csrfHeader == null) {
                    csrfHeader = request.getHeader("x-csrf-token");
                }

                if (csrfCookie == null ||
                        csrfHeader == null ||
                        !csrfCookie.equals(csrfHeader)) {

                    unauthorized(response, "CSRF_DETECTED");
                    return;
                }
            }

            // 2. Get token from cookie or Authorization header
            String token = getCookie(request, "token");

            if (token == null || token.isBlank()) {
                String authorization =
                        request.getHeader("Authorization");

                if (authorization != null &&
                        authorization.startsWith("Bearer ")) {

                    token = authorization.substring(7);
                }
            }

            if (token == null || token.isBlank()) {
                unauthorized(response, "NO_TOKEN");
                return;
            }

            // 3. Verify JWT
            JWTClaimsSet claims = jwtService.verifyToken(token);

            // 4. Get claims
            String userId = claims.getStringClaim("userId");
            String role = claims.getStringClaim("role");
            String email = claims.getStringClaim("email");
            String sessionId = claims.getStringClaim("sessionId");
            String deviceId = claims.getStringClaim("deviceId");

            Boolean verified = claims.getBooleanClaim("verified");
            Boolean activate = claims.getBooleanClaim("activate");

            String accountStatus =
                    claims.getStringClaim("accountStatus");

            if (accountStatus == null) {
                accountStatus = "ACTIVE";
            }

            // 5. Validate required claims
            if (userId == null || role == null ||
                    verified == null || activate == null) {

                unauthorized(response, "INVALID_TOKEN_CLAIMS");
                return;
            }

            // 6. Check account status
            if ("DEACTIVATED".equals(accountStatus) ||
                    "BANNED".equals(accountStatus) ||
                    "DELETED".equals(accountStatus)) {

                forbidden(response, "ACCOUNT_BLOCKED");
                return;
            }

            // 7. Check account activation
            if (!activate) {
                unauthorized(response, "ACCOUNT_NOT_ACTIVATED");
                return;
            }

            if (!verified) {
                unauthorized(response, "ACCOUNT_NOT_VERIFIED");
                return;
            }

            // 8. Create UserPrincipal
            UserPrincipal principal = new UserPrincipal(
                    userId,
                    role,
                    email,
                    sessionId,
                    deviceId
            );

            // 9. Create Spring Authentication
            String authority = role.startsWith("ROLE_")
                    ? role
                    : "ROLE_" + role.toUpperCase();

            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority(authority))
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            // 10. Set authenticated user
            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (SecurityException e) {

            SecurityContextHolder.clearContext();

            unauthorized(response, e.getMessage());
            return;

        } catch (Exception e) {

            SecurityContextHolder.clearContext();

            // Không nên biến lỗi database/Redis thành INVALID_TOKEN.
            // Đây là fallback cho lỗi chưa được phân loại.
            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"AUTHENTICATION_ERROR\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }


    private boolean isSafeMethod(String method) {
        return "GET".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }

    private String getCookie(
            HttpServletRequest request,
            String name
    ) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    private void unauthorized(
            HttpServletResponse response,
            String message
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }

    private void forbidden(
            HttpServletResponse response,
            String message
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"message\":\"" + message + "\"}"
        );
    }
}