package com.example.project.configs;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
//import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.web.SecurityFilterChain;
//import com.example.project.interceptor.JWTInterceptor;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration
public class AllConfigs {
	
	@Value("${cors.address-origins}")
	String allowedOrigins;

	// 브라우저의 cors 정책을 어떻게 처리할지 정의하는 설정 객체를 만드는 것 =>
	// 이 서버는 localhost:5173에서 오는 요청을 이렇게 허용하겠다” 라는 규칙을 만든다.
	@Bean
	public CorsConfigurationSource CorsConfigSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		//configuration.setAllowedOrigins(List.of(allowedOrigins));
		configuration.setAllowedOrigins(List.of(allowedOrigins.split(",")));
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("*"));
		configuration.setAllowCredentials(true);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	// Spring security 의 보안동작 방식을 결정하는 것 => 보안은 지금은 다 열어두고, CORS만 제대로 적용하겠다
//	@Bean
//	public SecurityFilterChain filterChain(HttpSecurity http,
//			@Qualifier("CorsConfigSource") CorsConfigurationSource corsConfigurationSource) throws Exception {
//
//		http.cors(cors -> cors.configurationSource(corsConfigurationSource)).csrf(csrf -> csrf.disable())
//				 .headers(headers -> headers
//				            .addHeaderWriter((request, response) -> {
//				                response.setHeader(
//				                    "Cross-Origin-Opener-Policy",
//				                    "same-origin-allow-popups"
//				                );
//				            })
//				        )
//				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
//
//		return http.build();
//	}
	
	@Bean
	public S3Client s3Client(
			@Value("${cloud.aws.credentials.access-key}") String accessKey,
			@Value("${cloud.aws.credentials.secret-key}") String secretKey,
			@Value("${cloud.aws.region.static}") String region) {
		return S3Client.builder().region(Region.of(region)) // 버킷에서 설정한 지역 //Region.AP_SOUTHEAST_2(시드니)
				.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey))) // AWS
																															// 인증
																															// 정보
																															// 설정
				.build(); // S3 통신객체 생성
	}

}
