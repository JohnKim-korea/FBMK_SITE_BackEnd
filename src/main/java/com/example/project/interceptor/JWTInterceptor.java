package com.example.project.interceptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.project.utills.JWTutills;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JWTInterceptor implements HandlerInterceptor { // 접근토큰과 리프레쉬 토큰을 검사한다.

    @Autowired
    private JWTutills jwtutills;

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        	System.out.println("혹시 니가 범인이냐?");
        	System.out.println("URI: " + request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        String accessToken = authHeader.substring(7);

        if (!jwtutills.validateToken(accessToken)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // code : 401
            return false;
        }
        
        // refresh token 확인
        String refreshToken = null;
        Cookie[] cookies = request.getCookies();

        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("refreshToken".equals(cookie.getName())) {
                    refreshToken = cookie.getValue();
                    break;
                }
            }
        }

        // refresh token 없으면 차단
        if (refreshToken == null || !jwtutills.validateToken(refreshToken)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Not_Refresh_Token\"}");
            return false;
        }

        return true;
    }
}
