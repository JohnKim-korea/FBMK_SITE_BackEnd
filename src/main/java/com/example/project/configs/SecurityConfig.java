package com.example.project.configs;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http,
	       @Qualifier("CorsConfigSource") CorsConfigurationSource corsConfigurationSource) throws Exception {
		System.out.println("SecurityFilterChain 진입");

	    http
	        .cors(cors -> cors.configurationSource(corsConfigurationSource))
	        .csrf(csrf -> csrf.disable())

	        .authorizeHttpRequests(auth -> auth
	            // 로그인/로그아웃은 먼저 풀어줘야 함
	            .requestMatchers("/admin/loginProc", "/admin/logout").permitAll()	         
	            .requestMatchers("/admin/**").hasRole("시스템관리자")
	            .anyRequest().permitAll()
	        )
	        .formLogin(form -> form
	            .loginProcessingUrl("/admin/loginProc")
	            .usernameParameter("adminId")
	            .passwordParameter("password")

	            .successHandler((req, res, auth) -> {
	                res.setStatus(200);
	            })

	            .failureHandler((req, res, ex) -> {
	                res.setStatus(401);
	                res.setContentType("application/json;charset=UTF-8");
	                res.getWriter().write("{\"message\": \"" + ex.getMessage() + "\"}");
	            })
	        )
	        .exceptionHandling(ex -> ex
	                .authenticationEntryPoint((req, res, ex2) -> { // 만료되었을때
	                    res.setStatus(401);
	                    res.setContentType("application/json;charset=UTF-8");
	                    res.getWriter().write("{\"message\": \"인증 필요\"}");
	                })
	            )

	        .logout(logout -> logout
	            .logoutUrl("/admin/logout")
	            .logoutSuccessHandler((req, res, auth) -> {
	                res.setStatus(200);
	            })
	            .deleteCookies("JSESSIONID")
	        );
	    
	    

	    return http.build();
	}
	
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}



//@Bean
//public WebSecurityCustomizer webSecurityCustomizer() {
//	System.out.println("웹시큐리티 커스터마이저");
//    return (web) -> web.ignoring()
//        .requestMatchers(
//            "/",
//            "/index.html",
//            "/assets/**",
//            "/images/**",
//            "/vite.svg"
//        );
//}
//
//@Bean
//public SecurityFilterChain filterChain(HttpSecurity http,
//        @Qualifier("CorsConfigSource") CorsConfigurationSource corsConfigurationSource) throws Exception {
//	System.out.println("스프링 시큐리티 완전 비활성화");
//    http
//        .cors(cors -> cors.configurationSource(corsConfigurationSource))
//        .csrf(csrf -> csrf.disable())
//        .formLogin(form -> form.disable())
//        .httpBasic(basic -> basic.disable())
//        .logout(logout -> logout.disable())
//
//        .authorizeHttpRequests(auth -> auth
//            .anyRequest().permitAll()
//        );
//
//    return http.build();
//}
//
//@Bean
//public UserDetailsService userDetailsService() {
//	return new InMemoryUserDetailsManager();
//}