package com.example.project.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.project.service.loginService;
import com.example.project.vo.GoogleUserVO;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
public class LoginController {

	@Autowired
	loginService loginService;
	
	@Value("${server.servlet.session.cookie.secure}")
	boolean secure;
	
	@PostMapping("/google")
	public ResponseEntity<?> googleLogin(@RequestBody Map<String,Object> requset,HttpServletRequest req){
		String accessToken_G = (String) requset.get("accessToken");
		String ip = loginService.getIp(req);
		Map<String,Object> result = loginService.googleLogin(accessToken_G,ip);
		Boolean register = (Boolean) result.get("register");
		GoogleUserVO userVO = (GoogleUserVO) result.get("userVO");
		String refreshToken = (String) result.get("refreshToken");
		ResponseCookie cookie = ResponseCookie.from("refreshToken",refreshToken)
								.httpOnly(true)
								.secure(secure) // 배포할때 true
								.path("/")
								.maxAge(60 * 60 * 24 * 14)
								.sameSite("Strict") // 다른 사이트에서 오는 요청에는 쿠키를 절대 보내지않는다.
								.build();
		
		  return ResponseEntity.ok()
		            .header(HttpHeaders.SET_COOKIE, cookie.toString())
		            .body(Map.of("userVO", result.get("userVO"),
		                    	 "accessToken", result.get("accessToken"),
		                    	 "register", register ));
	}
	
	@PostMapping("/refresh") // 새로고침 및 데이터변환API 체크 
	public  ResponseEntity<?> refreshAPI(@CookieValue(value="refreshToken",required=false) String refreshToken, HttpServletRequest req){
		String ip = loginService.getIp(req);
		Map<String,Object> result = loginService.refreshApiProcess(refreshToken,ip);
		return ResponseEntity.ok(Map.of("accessToken",result.get("accessToken"),
										"userVO",result.get("userVO")));
	}
	
	@PostMapping("/logout")
	public ResponseEntity<?> logoutApi(@CookieValue(value = "refreshToken", required = false) String refreshToken,
			HttpServletResponse response) {
		if (refreshToken != null) {
			loginService.deleteToken(refreshToken);
		}
		ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
		        .httpOnly(true)
		        .secure(secure)       // 배포일땐 true
		        .path("/")           
		        .sameSite("Strict")  
		        .maxAge(0)           
		        .build();
		
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
		return ResponseEntity.ok().build();
	}
	
	@PostMapping("/withdrawal") // 회원탈퇴
	public ResponseEntity<?> withdrawalUser(@CookieValue(value = "refreshToken", required = false) String refreshToken,
			@RequestHeader(value = "Authorization", required = false) String authHeader, HttpServletResponse response,
			@RequestBody Map<String,Object> map) {
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		boolean keepBoard = Boolean.TRUE.equals(map.get("keepBoard"));
		loginService.withdrawalProcess(accessToken, keepBoard);
		ResponseCookie cookie = ResponseCookie.from("refreshToken", "").httpOnly(true).secure(secure) // 배포일땐 true
				.path("/").sameSite("Strict").maxAge(0).build();
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
		return ResponseEntity.ok().build();
	}
	
	@GetMapping("/getBoardExist")
	public ResponseEntity<?> getBoardExist(@RequestHeader(value = "Authorization", required = false) String authHeader){
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		boolean exists = loginService.getBoardExist(accessToken); 
		return ResponseEntity.ok(exists);
	}
	
	@PostMapping("/updateName")
	public ResponseEntity<?> updateName(@RequestHeader(value ="Authorization",required = false) String authHeader, @RequestBody Map<String, String> map){
		String accessToken = "";
		if(authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		String updateName = map.get("updateName");
		loginService.updateName(accessToken,updateName);
		return ResponseEntity.ok().build();
	}
	
	@GetMapping("/checkSuspended")
	public ResponseEntity<?> checkSuspended(
			@CookieValue(value = "refreshToken", required = false) String refreshToken) {
		if (refreshToken == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		boolean active = loginService.checkSuspended(refreshToken);

		if (!active) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "suspanded_member"));
		}

		return ResponseEntity.ok(true);
	}

}
