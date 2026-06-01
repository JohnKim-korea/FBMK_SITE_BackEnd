package com.example.project.exception;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import io.jsonwebtoken.JwtException;
import software.amazon.awssdk.utils.StringUtils;

@RestControllerAdvice // ==> @ControllerAdvice(전역처리) + @ResponseBody(JSON 또는 body로 반환)
//모든 REST 컨트롤러의 예외를 한 곳에서 처리해 JSON 형태로 응답해주는 전역 예외 처리이다.

/* 중요 !! 
 * ResponseEntity를 사용하면 상태코드와 body를 직접 제어할 수 있다.
 * ResponseEntity.ok("success")는 200 상태코드 + 문자열 body이므로 JS에서 res.text()로 읽는다.
 * Map, List, DTO 등을 반환하면 Spring의 HttpMessageConverter(Jackson)가 자동으로 JSON으로 직렬화한다. 그래서 res.json() 으로 꺼내야함
 * 문자열이든, 객체(Map/DTO)든, 리스트든 전부 HTTP 응답의 body에 들어간다. 그래서 꺼낼때 .text() 로 할지 아니면 .json()으로 할지 정해야함
 * */

public class AllExceptionHandler {

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<?> handleBadRequest(Exception ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("잘못된 요청입니다.");
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ResponseEntity<?> handleNotFound(Exception ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body("데이터를 찾을 수 없습니다.");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<?> handleException(Exception ex) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
							 .body(Map.of("message",StringUtils.isBlank(ex.getMessage())?"서버 오류가 발생했습니다." : ex.getMessage()));
	}
	
	@ExceptionHandler(RuntimeException.class)
	public ResponseEntity<?> handleRuntime(RuntimeException ex) {
	    return ResponseEntity
	            .status(HttpStatus.BAD_REQUEST)
	            .body(Map.of("message", ex.getMessage()));
	}
	
	@ExceptionHandler(IOException.class)
	public ResponseEntity<?> handleIO(IOException ex) {
	    return ResponseEntity
	            .status(HttpStatus.INTERNAL_SERVER_ERROR)
	            .body(Map.of("message", ex.getMessage()));
	}
	
	
	@ExceptionHandler(JwtException.class)
	public ResponseEntity<?> handleJWT(JwtException ex){
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
							.body(Map.of("message",ex.getMessage()));
	}
	
	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<?> handleDisabled(DisabledException ex) {
	    return ResponseEntity.status(HttpStatus.FORBIDDEN)
	            .body(Map.of("message", ex.getMessage()));
	}
	
	
	
	
}
