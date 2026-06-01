package com.example.project.service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.example.project.mapper.LoginMapper;
import com.example.project.mapper.ReactionMapper;
import com.example.project.utills.JWTutills;
import com.example.project.vo.BoardVO;
import com.example.project.vo.GoogleUserVO;
import com.example.project.vo.ReactionVO;
import com.example.project.vo.RefreshTokenVO;

import io.jsonwebtoken.JwtException;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.HttpServletRequest;

@Service
public class loginService {
	
	@Autowired
	LoginMapper loginMapper;
	
	@Autowired
	ReactionMapper reactionMapper;
	
	@Autowired
	JWTutills jwtutill;
	
	@Autowired
	S3Service s3Service;
	
	@Value("${google.address.userInfo}")
	private String userInfoAddress;
	
	public Map<String,Object> refreshApiProcess(String refreshToken,String ip){	
		// 쿠키에 refresh 없음
	    if (refreshToken == null) {
	        throw new JwtException("Not_Refresh_Token");
	    }
	    // 토큰 서명/만료/type 검사
	    String uuid = jwtutill.getUserId(refreshToken, "refresh"); // 고침
	    // DB에 저장된 refresh 조회
	    RefreshTokenVO checkToken = checkToken(uuid);
	    if (checkToken == null) {
	        throw new JwtException("Not_Refresh_Token");
	    }
	    // DB 값과 비교 탈취 방지
	    if (!checkToken.getToken().equals(refreshToken)) {
	        throw new JwtException("Not_Refresh_Token");
	    }
	    loginMapper.updateByUserIp(ip, uuid); // 04/24 추가
	    GoogleUserVO userVO = loginMapper.getUserVoByUserId(checkToken.getUser_pk());
	    if("BAN".equals(userVO.getLoginStatus())) {
	    	throw new DisabledException("suspanded_member");
	    }
	    String newAccessToken = jwtutill.generateAccessToken(uuid,userVO.getWriter_name(),userVO.getEmail(),userVO.getId());
	    return Map.of(
	    	   "accessToken", newAccessToken,
	    	   "userVO",userVO
	    );
	}

	@Transactional
	public Map<String,Object>googleLogin(String accessToken_G,String ip){
		RestTemplate restTemplate = new RestTemplate();
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(accessToken_G);
		HttpEntity<?> entity = new HttpEntity(headers);
		ResponseEntity<Map> response = restTemplate.exchange(
			    userInfoAddress,
                HttpMethod.GET,
                entity,
                Map.class);
		
		Map<String,Object> userInfo = response.getBody(); // 사용자 정보 가져옴
		
		String sub = (String) userInfo.get("sub"); // google 고유 식별자(유저아이디)
	    String email = (String) userInfo.get("email");
	    String name = (String) userInfo.get("name");
	    String picture = (String) userInfo.get("picture"); // 구글 프로필 이미지주소
	    GoogleUserVO userVO = getUserVO(sub);
	    if(userVO != null && "BAN".equals(userVO.getLoginStatus())) {
	    	throw new JwtException("suspanded_member");
	    }
	    
	    boolean register = false; // 회원가입 되어있는지 여부
	    if(userVO == null) { // 회원가입이 안되어있는경우
	    	userVO = new GoogleUserVO();
	    	userVO.setEmail(email);
	    	userVO.setGoogle_sub(sub);
	    	userVO.setPicture(picture);
	    	userVO.setWriter_name(name);	
	    	userVO.setLoginStatus("ACTIVE");
	    	insertUserInfo(userVO); // user_pk 자동세팅
	    	register = true;
	    }
	    // 토큰 공통생성
	    String uuid = UUID.randomUUID().toString(); // google_sub에서 uuid로 고침
	    String refreshToken = jwtutill.generateRefreshToken(uuid); //고침
	    String accessToken = jwtutill.generateAccessToken(uuid,name,email,userVO.getId()); //고침
	    // 혹시 기존 id 삭제
	    deleteTokenByUserId(userVO.getId()); //고침
	    RefreshTokenVO refreshVO = new RefreshTokenVO();
	    
	    refreshVO.setUser_id(uuid); //  google_sub에서 uuid로 고침
	    refreshVO.setUser_pk(userVO.getId());
	    refreshVO.setToken(refreshToken);
	    refreshVO.setExpiry_date(new Timestamp(System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 14)); //14일
	    refreshVO.setIp(ip);// 04/24 추가
	    insertToken(refreshVO);
	    return Map.of(
	            "userVO", userVO,
	            "accessToken", accessToken,
	            "refreshToken", refreshToken,
	            "register", register
	    );
	}
	
	public String getIp(HttpServletRequest req) {
	    String ip = req.getHeader("X-Forwarded-For");
	    // 1. X-Forwarded-For
	    if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
	        return ip.split(",")[0].trim();
	    }
	    // 2. X-Real-IP 
	    ip = req.getHeader("X-Real-IP");
	    if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
	        return ip.trim();
	    }

	    ip = req.getRemoteAddr();

	    if ("127.0.0.1".equals(ip) || ip.startsWith("10.") || ip.startsWith("192.168")) {
	        return null;
	    }
	    return ip;
	}
	
	public GoogleUserVO getRefreshUserVO(String accessToken) {
		String user_id = jwtutill.getUserId(accessToken, "access");
		return getUserVO(user_id);
	}	
	
	public GoogleUserVO getUserVO(String sub) {
		return loginMapper.getUserVO(sub);
	}
	
	@Transactional
	public int insertUserInfo(GoogleUserVO vo) {
		return loginMapper.insertUserInfo(vo); 
	}
	
	public RefreshTokenVO checkToken(String uuid) {
		return loginMapper.checkToken(uuid);
	}
	
	@Transactional
	public void insertToken(RefreshTokenVO vo) {
		 loginMapper.insertToken(vo);
	}
	
	@Transactional
	public int deleteTokenByUserId(long user_pk) { // 고침
		return loginMapper.deleteTokenByUserId(user_pk);
	}
	
	@Transactional
	public void deleteToken(String refreshToken) {
		loginMapper.deleteToken(refreshToken);
	}
	
	@Transactional
	public void withdrawalProcess(String accessToken,boolean keepBoard) {
		long userId = jwtutill.getUserPk(accessToken, "access");
		List<ReactionVO> reactionList = loginMapper.searchReaction(userId);
		List<BoardVO> boardList = loginMapper.getBoardListByUserId(userId);
		
		if(keepBoard) { // 게시글유지할때
			List<String> keyList = new ArrayList<>(); // 삭제할 key들
			loginMapper.WithdrawalBoard(userId);
			for(BoardVO board : boardList) {
				
				if(StringUtils.isNotBlank(board.getFiles())) { // 파일 삭제
					List<String> fileKeys = Arrays.stream(board.getFiles().split(","))
						          .map(fileInfo -> fileInfo.split("\\|"))
						          .filter(array -> array.length == 2)
						          .map(array -> array[0])
						          .toList();
					keyList.addAll(fileKeys);
				}
				loginMapper.removePasswordBykeepBoard(board.getId()); // 게시글 패스워드들 null files null
				
				loginMapper.updateReactionByboardId(board.getId());
			}
			
			if(!keyList.isEmpty()) {
			     boolean deletebool = s3Service.deleteFiles(keyList);
			     if (!deletebool) {
			        throw new RuntimeException("S3 이미지 와 파일 삭제에 실패하였습니다.");
			     }
			 }
			
		}else { // 게시글 삭제할때
			List<String> keyList = new ArrayList<>(); // 삭제할 key들
			if (boardList != null) {
				for (BoardVO board : boardList) {
					List<String> keys = s3Service.extractFileKey(board.getContent(), "postImg"); // 이미지 삭제
					keyList.addAll(keys);
					
					if(StringUtils.isNotBlank(board.getFiles())) { // 파일 삭제
						List<String> fileKeys = Arrays.stream(board.getFiles().split(","))
							          .map(fileInfo -> fileInfo.split("\\|"))
							          .filter(array -> array.length == 2)
							          .map(array -> array[0])
							          .toList();
						keyList.addAll(fileKeys);
					}
					
					reactionMapper.deleteByBoardId(board.getId());
					// 댓글은 cascade로 자동 삭제
				}
			}
			 
			if (!keyList.isEmpty()) {
			     boolean deletebool = s3Service.deleteFiles(keyList);
			     if (!deletebool) {
			        throw new RuntimeException("S3 이미지 와 파일 삭제에 실패하였습니다.");
			     }
			 }
			loginMapper.WithdrawalBoardDelete(userId);
		}
		
		if(reactionList != null && !reactionList.isEmpty()) {
			for(ReactionVO reaction : reactionList) {
				if("LIKE".equals(reaction.getType())) {
					loginMapper.updateReactionLikeCount(reaction.getBoard_id());
				}else {
					loginMapper.updateReactionDisLikeCount(reaction.getBoard_id());
				}
			}
			loginMapper.WithdrawalReaction(userId);
		}
		
		// 댓글 삭제
		loginMapper.WithdrawalCommentSoft(userId);
		loginMapper.WithdrawalCommentHard(userId);
		
		// 알림 삭제
		loginMapper.WithdrawalNotice(userId);
		
		loginMapper.WithdrawalUser(userId); // 해당 테이블 데이터 삭제되면 refresh_token 테이블 자동삭제
	}
	
	public boolean getBoardExist(String accessToken) {
		long userId = jwtutill.getUserPk(accessToken, "access");
		return loginMapper.getBoardExist(userId);
	}
	
	@Transactional
	public void updateName(String accessToken, String updateName) {
	    try {
	    	if(loginMapper.checkName(updateName)) {
	    		 throw new RuntimeException("이름이 같은 사용자가 존재합니다.");
	    	}
	        long userId = jwtutill.getUserPk(accessToken, "access");
	        int x = 0;
	        x = loginMapper.updateNameByUser(updateName, userId);
	        if (x != 1) {
	            throw new RuntimeException("사용자 테이블 이름 변경 실패");
	        }
	        loginMapper.updateNameByComment(updateName, userId);
	        loginMapper.updateNameByBoard(updateName, userId);
	       
	    }
	    catch (RuntimeException ex) {
	        throw ex;
	    }
	    catch (Exception e) {
	        throw new RuntimeException(
	            "이름을 변경하는데 실패하였습니다. 원인: " + e.getMessage()
	        );
	    }
	}
	
	public GoogleUserVO  getUserVoById(String accessToken) {
		long userId = jwtutill.getUserPk(accessToken, "access");
		return loginMapper.getUserVoByUserId(userId);	
	}
	
	public boolean checkSuspended(String refreshToken) {
		String uuid = jwtutill.getSubjectFromToken(refreshToken);
		return loginMapper.checkSuspended(uuid);
	}
	
}
