package com.example.project.configs;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.example.project.interceptor.IpBlockInterceptor;
import com.example.project.interceptor.JWTInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {
	
	@Autowired
	private JWTInterceptor jwtInterceptor;
	 
	@Autowired
	private IpBlockInterceptor ipBlockInterceptor;

	@Override
    public void addInterceptors(InterceptorRegistry registry) {
	    registry.addInterceptor(ipBlockInterceptor)
	            .addPathPatterns("/**")
	            .excludePathPatterns(
	                "/assets/**",
	                "/images/**",
	                "/**/*.js",
	                "/**/*.css",
	                "/**/*.png",
	                "/**/*.jpg",
	                "/**/*.svg",
	                "/**/*.ico"
	            );
		
		
		registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                	   "/",
                	   "/index.html",
                	   "/assets/**",
                	   "/images/**",
                	   "/**/*.js",
                	   "/**/*.css",
                	   "/vite.svg",
                	   "/**/*.js",
                	   "/**/*.css",
                	   "/**/*.png",
                	   "/**/*.jpg",
                	   "/**/*.svg",
                	   "/**/*.ico",
                	    
                	   "/test",
                       "/api/auth/google",
                       "/api/auth/refresh",
                       "/api/auth/logout",
                       "/api/auth/checkSuspended",
                       "/api/board/getBoardData",
                       "/api/board/addViewCount",
                       "/api/board/getBoard/**",
                       "/api/board/upload",                       
                       "/api/board/getCommentList",
                       "/api/board/insertComment",
                       "/api/board/deleteComment",
                       "/api/board/deleteCommentList",
                       "/api/board/deleteReactionList",
                       "/api/board/searchPage",
                       "/api/board/commentSearchPage",
                       "/api/home/**",
                       "/api/board/searchBoard",
                       "/api/board/reaction",
                       "/api/board/uploadFile",
                       "/api/board/uploadDelete",
                       "/api/board/checkPassword",
                       "/api/board/checkAuthCookie/**",
                       "/api/board/checkFilePassword"
                	   );
    }
}
