package com.example.project.utills;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;


@Component
public class JWTutills {

	@Value("${google.secretKey}")
	private String secret;
	
	private SecretKey key;
	
	@PostConstruct
	public void createKey() {
	    key = Keys.hmacShaKeyFor(secret.getBytes());
	}

	// 접근토큰 생성
	public String generateAccessToken(String uuid, String name, String email,long user_pk) {
		return Jwts.builder().setSubject(uuid) // 사용자 식별자
				.claim("user_pk", user_pk)
				.claim("type", "access").claim("name", name) // 사용자 이름
				.claim("email", email) // 이메일
				.claim("role", "ROLE_USER").setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60)) // 1시간
				.signWith(key, SignatureAlgorithm.HS256).compact();
	}

	// 리프레쉬토큰 생성
	public String generateRefreshToken(String uuid) {	//고침
		return Jwts.builder().setSubject(uuid).claim("type", "refresh").setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 14)) // 14일
				.signWith(key, SignatureAlgorithm.HS256).compact();
	}
	
	public String getSubjectFromToken(String token) {
	    return Jwts.parserBuilder()
	            .setSigningKey(key)   // 생성할 때 쓴 key
	            .build()
	            .parseClaimsJws(token)
	            .getBody()
	            .getSubject();
	}

	// 토큰에있는 claim들 식별
	public Claims parseToken(String token) {
		return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
	}

	// 접근토큰에서 userId추출
	public  String getUserId(String token, String checkType) {
		Claims claims = parseToken(token);

		String type = claims.get("type", String.class);

		if (!checkType.equals(type)) {
			throw new JwtException("잘못된 토큰 타입");
		}
		return claims.getSubject();
	}
	// 이름 추출
	public String getUserName(String token, String checkType) {
		Claims claims = parseToken(token);
		String type = claims.get("type", String.class);

		if (!checkType.equals(type)) {
			throw new JwtException("잘못된 토큰 타입");
		}
		return claims.get("name", String.class);
	}
	// 이메일 추출
	public String getUserEmail(String token, String checkType) {
		Claims claims = parseToken(token);
		String type = claims.get("type", String.class);

		if (!checkType.equals(type)) {
			throw new JwtException("잘못된 토큰 타입");
		}
		return claims.get("email", String.class);
	}
	// 권한추출
	public String getUserRole(String token, String checkType) {
		Claims claims = parseToken(token);
		String type = claims.get("type", String.class);

		if (!checkType.equals(type)) {
			throw new JwtException("잘못된 토큰 타입");
		}
		return claims.get("role", String.class);
	}
	// 유저테이블 pk 추출
	public long getUserPk(String token, String checkType) {
		Claims claims = parseToken(token);
		String type = claims.get("type", String.class);

		if (!checkType.equals(type)) {
			throw new JwtException("잘못된 토큰 타입");
		}
		return claims.get("user_pk", Long.class);
	}

	// 해당 토큰 유효성검사
	public boolean validateToken(String token) {
		try {
			Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
			return true;
		} catch (ExpiredJwtException e) {
			System.out.println("토큰 만료");
		} catch (JwtException | IllegalArgumentException  e) {
			System.out.println("유효하지 않은 토큰");
		}
		return false;
	}

}
