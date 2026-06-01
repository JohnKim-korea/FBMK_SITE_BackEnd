package com.example.project.interceptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.project.service.AdminService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Component
public class IpBlockInterceptor implements HandlerInterceptor {
	
	@Autowired
	AdminService adminService;
	
	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

	    String ip = getIp(request);
	    System.out.println("IP 검사: " + ip);

	    if (ip.startsWith("127.") || ip.startsWith("10.") || ip.startsWith("192.168")) {
	        return true;
	    }

	    boolean isBlocked = adminService.isBlockedIp(ip);

	    if (isBlocked) {
	        System.out.println("차단된 IP: " + ip);
	        response.setStatus(403);
	        response.setContentType("application/json;charset=UTF-8");
	        response.getWriter().write("차단된 IP 입니다.");
	        return false;
	    }

	    return true;
	}
	
//	private String getIp(HttpServletRequest req) {
//        String ip = req.getHeader("X-Forwarded-For");
//
//        if (ip != null && !ip.trim().isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
//            return ip.split(",")[0].trim();
//        }
//
//        return req.getRemoteAddr();
//    }
	
	
	public String getIp(HttpServletRequest req) {
	    String ip = req.getHeader("X-Forwarded-For");

	    if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
	        return ip.split(",")[0].trim();
	    }

	    ip = req.getHeader("X-Real-IP");
	    if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
	        return ip.trim();
	    }

	    return req.getRemoteAddr();
	}
}
