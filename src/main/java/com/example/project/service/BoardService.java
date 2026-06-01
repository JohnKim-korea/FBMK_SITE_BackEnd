package com.example.project.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.project.mapper.BoardMapper;
import com.example.project.mapper.ReactionMapper;
import com.example.project.utills.JWTutills;
import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.GoogleUserVO;
import com.example.project.vo.NotificationVO;
import com.example.project.vo.ReactionVO;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import software.amazon.awssdk.utils.StringUtils;

@Service
public class BoardService {
	@Autowired
	BoardMapper boardMapper;
	
	@Autowired
	ReactionMapper reactionMapper;
	
	@Autowired
	AdminService adminService;
	
	@Autowired
	S3Service s3Service;
	
	@Autowired
	JWTutills jwtUtills;
	
	public static final long ADMIN_ID = -100;
	
	private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
	
	@Value("${lock.secretKey}")
	private String Lock_SECRET_KEY;
	
	public int getTotalComment(CommentVO vo) {
		return boardMapper.getTotalComment(vo);
	}
	
	@Transactional
	public List<CommentVO> getReplyComments(Long board_id, List<CommentVO> parents) {
		List<Long> idList = parents.stream().map((comment) -> comment.getId()).toList();
		if(idList.isEmpty()) {
			return List.of();
		}
		 List<CommentVO> ReplyComments = boardMapper.getReplyComments(board_id,idList);
		 ReplyComments = changeIp(ReplyComments);
		return ReplyComments;
	}
	
	@Transactional
	public List<CommentVO> getCommentList(CommentVO vo) {
		List<CommentVO> list = boardMapper.getCommentList(vo);
		list = changeIp(list);
	    return list;
	}
	
	
	@Transactional
	public List<CommentVO> changeIp(List<CommentVO> list){
		 list.forEach(comment -> {
		        String ip = comment.getIp();
		        if (ip != null) {
		            if (ip.contains(".")) {
		                String[] parts = ip.split("\\.");
		                if (parts.length >= 2) {
		                    comment.setIp(parts[0] + "." + parts[1] + ".**.**");
		                }
		            } else if (ip.contains(":")) {
		                String[] parts = ip.split(":");
		                if (parts.length >= 2) {
		                    comment.setIp(parts[0] + ":" + parts[1] + ":***:***");
		                }
		            }else {
		            	comment.setIp("***.***.***.***");
		            }
		        }
		    });
		
		return list;
	}
	
	@Transactional
	public int insertByFreeBoard(BoardVO vo,String accessToken ,boolean isAdmin) {
		int cnt = 0;	
	    String content = vo.getContent();
	    String folder = "tempImsi";
	    
	    if(isAdmin) {
	    	vo.setWriter_name("관리자");
	    	vo.setWriter_id(ADMIN_ID);
	    }else {
	    	vo.setWriter_name(jwtUtills.getUserName(accessToken, "access"));
	    	vo.setWriter_id(jwtUtills.getUserPk(accessToken, "access"));	    	
	    }
	    
	    if(StringUtils.isNotBlank(vo.getPassword())) {
	    	vo.setPassword(passwordEncoder.encode(vo.getPassword()));
	    }
	    
	    if(StringUtils.isNotBlank(vo.getFile_password())) {
	    	vo.setFile_password(passwordEncoder.encode(vo.getFile_password()));
	    }
	    
	    List<String> tempKeyList = Collections.emptyList(); // 불변리스트 (추가, 수정,삭제) 불가
	    
	    if (content.contains("tempImsi/")) {
	        tempKeyList = s3Service.extractFileKey(content, folder);
	        vo.setContent(content.replace("tempImsi/", "postImg/"));
	    }
	    
	    vo.setContent_search(Jsoup.parse(vo.getContent()).text());
	    List<String> tempFileList = new ArrayList<>();
	    
	    if(vo.getFiles() != null && !vo.getFiles().isEmpty()) { //추가 : 파일 업로드 등록로직
		    String fileNames = vo.getFiles(); 
		    List<String> fileList = Arrays.asList(fileNames.split(","));
		    String fileFolder = "tempFile";
		    List<String> postFileList = new ArrayList<>(); 
		    for(String file : fileList) { 
		    	String[] fileInfo = file.split("\\|");
				if (fileInfo.length != 2) {
					continue;
				}
				String fileKey = fileInfo[0];
			    String originalName = fileInfo[1];
			    
		    	if(fileKey.contains("tempFile/")) {
		    		tempFileList.addAll(s3Service.extractFileKey(fileKey, fileFolder));
		    		postFileList.add(fileKey.replace("tempFile/", "postFile/")+"|"+ originalName);
		    	}
		    }
		    vo.setFiles(String.join(",", postFileList));
	    }
	    
	    cnt = boardMapper.insertByFreeBoard(vo);
	    if (cnt == 0) {
	        throw new RuntimeException("등록실패");
	    }
	    for (String tempkey : tempKeyList) { // 빈 리스트면 그냥 안돔
	        boolean success = s3Service.movePostImg(tempkey,"register");
	        if (!success) {
	            throw new RuntimeException("S3 이미지 저장 실패");
	        }
	    }
	    
	    if(tempFileList.size() > 0) { //추가 : 파일 업로드 등록로직
		    for(String tempFilekey :tempFileList) { 
		    	boolean success2 = s3Service.movePostFile(tempFilekey,"register");
		    	if (!success2) {
		            throw new RuntimeException("S3 파일 저장 실패");
		        }
		    }
	    }
	    return cnt;
	}
	
	@Transactional
	public int deleteBoard(long[] ids,boolean isAdmin) {
	    int cnt = 0;
	    List<String> keyList = new ArrayList<>();
	    List<String> fileKeyList = new ArrayList<>(); //파일 삭제
	    if (isAdmin && ids != null && ids.length > 0) {
	    	adminService.deleteNoticeByAdmin(ids,"board");
	    }
	    for (long id : ids) {
	        BoardVO board = boardMapper.getBoard(id);
	        if (board != null) {
	            List<String> keys = s3Service.extractFileKey(board.getContent(), "postImg");
	            keyList.addAll(keys);
	            
	            if(StringUtils.isNotBlank(board.getFiles())) { // 추가 : 파일 삭제로직
	            	List<String> fileList = Arrays.asList(board.getFiles().split(","));
	            	for(String file : fileList) {
	            		String array [] = file.split("\\|");
	            		if (array.length != 2) {
	            		    continue;
	            		}
	            		String fileKey = array[0];
	            		fileKeyList.addAll(s3Service.extractFileKey(fileKey, "postFile"));
	            	}
	            }
	            
	            cnt += boardMapper.deleteBoard(id);
	            reactionMapper.deleteByBoardId(id);
	            boardMapper.updateNoticeReadByboardId(id); // 게시물이 삭제되면 해당 알림도 읽음 처리되어야한다.
	        }
	    }
	    
	    if (!keyList.isEmpty()) {
	        boolean deletebool = s3Service.deleteFiles(keyList);
	        if (!deletebool) {
	            throw new RuntimeException("S3 이미지 삭제에 실패하였습니다.");
	        }
	    }
	    
		if (!fileKeyList.isEmpty()) { // 추가 : 파일삭제
			boolean deletebool2 = s3Service.deleteFiles(fileKeyList);
			if (!deletebool2) {
				throw new RuntimeException("S3 파일 삭제에 실패하였습니다.");
			}
		}
	    return cnt;
	}
	
	@Transactional
	public int updateBoard(BoardVO vo,String accessToken ,boolean isAdmin,HttpServletRequest req,String removeOption) {
		if(isAdmin) {
			vo.setWriter_name("관리자");
	    	vo.setWriter_id(ADMIN_ID);
		}else {
			vo.setWriter_name(jwtUtills.getUserName(accessToken, "access")); 
			vo.setWriter_id(jwtUtills.getUserPk(accessToken, "access"));
			String ip = getIp(req);
			vo.setIp(ip);
		}
		
		
	    String content = vo.getContent();
	    String oldContent = vo.getOldContent();
	    String tempfolder = "tempImsi";
	    String postfolder = "postImg";
	    //잠금 설정
	    boolean boardPasswordRemove = false;
	    boolean filePasswordRemove = false;
	    Map<String, Boolean> removeMap = new HashMap<>();
	    
	    if (removeOption != null && !removeOption.trim().equals("")) {
	        String[] removeArray = removeOption.split(",");
	        boardPasswordRemove = "1".equals(removeArray[0]);
	        filePasswordRemove = "1".equals(removeArray[1]);
			removeMap.put("boardPasswordRemove", "1".equals(removeArray[0]));
			removeMap.put("filePasswordRemove", "1".equals(removeArray[1]));
	    }
	    
//	    if(boardPasswordRemove) {
//	    	vo.setPassword("not_password");
//	    }
//	    
//	    if(filePasswordRemove) {
//	    	vo.setFile_password("not_file_password");
//	    }
	    
	    if(StringUtils.isNotBlank(vo.getPassword()) && !boardPasswordRemove) {
	    	vo.setPassword(passwordEncoder.encode(vo.getPassword()));
	    }
	    
	    if(StringUtils.isNotBlank(vo.getFile_password()) && !filePasswordRemove) {
	    	vo.setFile_password(passwordEncoder.encode(vo.getFile_password()));
	    }
	    
	    List<String> deleteOldFileList = new ArrayList<>(); // 파일 업로드
	    List<String> movedTempFileList = new ArrayList<>(); // 파일 업로드
	    String newFile = vo.getFiles(); // 파일 업로드
	    // 추가 : 파일 업로드 로직
	    if(StringUtils.isNotBlank(vo.getFiles()) || StringUtils.isNotBlank(vo.getOldFiles())) { 
	    	String fileInfos = vo.getFiles();
		    String oldFileInfos = vo.getOldFiles();
		    List<String> fileInfoList =  Arrays.asList(fileInfos.split(","));
		    List<String> oldFileInfoList =  Arrays.asList(oldFileInfos.split(","));
		    List<String> tempFileKeyList = new ArrayList<>();;
		   // 기존파일 제거대상 찾기
		    for (String oldFileInfo : oldFileInfoList) {
		        if (!fileInfoList.contains(oldFileInfo)) {
		            String[] array = oldFileInfo.split("\\|");
		            if (array.length != 2) {
		                continue;
		            }
		            String oldFilekey = array[0];
		            deleteOldFileList.add(oldFilekey);
		        }
		    }
		    // temp 파일이동 대상 수집
		    for (String fileInfo : fileInfoList) {
		        String[] array = fileInfo.split("\\|");
		        if (array.length != 2) {
		            continue;
		        }
		        String fileKey = array[0];
		        if (fileKey.contains("tempFile/")) {
		            tempFileKeyList.add(fileKey);
		        }
		    }
		    // tempFile 에서 postFile로 이동
			for (String tempFilekey : tempFileKeyList) {
				boolean success = s3Service.movePostFile(tempFilekey, "update");
				if (!success) {
					throw new RuntimeException("S3 파일 저장 실패");
				}
				movedTempFileList.add(tempFilekey);
			}
	    }
	    
	    List<String> oldPostKeyList = s3Service.extractFileKey(oldContent, postfolder);
	    List<String> tempKeyList = s3Service.extractFileKey(content, tempfolder);
	    List<String> postKeyList = s3Service.extractFileKey(content, postfolder);
	    List<String> deleteOldList = new ArrayList<>();
	    List<String> movedTempList = new ArrayList<>();
	    // 기존 post 삭제 대상 계산
	    for (String oldKey : oldPostKeyList) {
	        if (!postKeyList.contains(oldKey)) {
	            deleteOldList.add(oldKey);
	        }
	    }
	    // temp 에서 post 복사
	    for (String tempkey : tempKeyList) {
	        boolean success = s3Service.movePostImg(tempkey, "update");
	        if (!success) {
	            throw new RuntimeException("S3 이미지 저장 실패");
	        }
	        movedTempList.add(tempkey);
	    }
	    // DB update
	    vo.setContent(content.replace("tempImsi/", "postImg/"));
	    vo.setFiles(newFile.replace("tempFile/", "postFile/")); // 파일 업로드
	    vo.setContent_search(Jsoup.parse(vo.getContent()).text()); // 검색용 내용 검색했을때 html코드도 함께 검색해서 따로만듬
	    int cnt = boardMapper.updateBoard(vo,removeMap);
	    if (cnt == 0) {
	        throw new RuntimeException("수정 실패");
	    }
	    if(cnt > 0) {
	    	boardMapper.updateReactionByBoardId(vo.getId(), vo.getTitle()); // 제목 수정시 실시간 제목 업데이트
	    }
	    // 기존 post 삭제
	    if (!deleteOldList.isEmpty()) {
	        if (!s3Service.deleteFiles(deleteOldList)) {
	            throw new RuntimeException("기존 이미지 삭제 실패");
	        }
	    }
	    // temp 삭제
	    if (!movedTempList.isEmpty()) {
	        if (!s3Service.deleteFiles(movedTempList)) {
	            throw new RuntimeException("temp 이미지 삭제 실패");
	        }
	    }
	    
		// 기존 postFile 삭제 추가
		if (!deleteOldFileList.isEmpty()) {
			if (!s3Service.deleteFiles(deleteOldFileList)) {
				throw new RuntimeException("기존 파일 삭제 실패");
			}
		}
		// tempFile 삭제 추가
		if (!movedTempFileList.isEmpty()) {
			if (!s3Service.deleteFiles(movedTempFileList)) {
				throw new RuntimeException("temp 파일 삭제 실패");
			}
		}
	    return cnt;
	}
	
	@Transactional
	public int totalCount(BaseSearchVO vo){
		return boardMapper.totalCount(vo);
	}
	
	@Transactional
	public List<BoardVO> getBoardList(BaseSearchVO vo){
		return boardMapper.boardList(vo);
	}
	
	@Transactional
	public int myTotalCount(BaseSearchVO vo,String accessToken) {
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		return boardMapper.myTotalCount(vo, writer_id);
	}
	
	@Transactional
	public int myCommentTotalCount(CommentVO vo, String accessToken) {
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		vo.setWriter_id(writer_id);
		return boardMapper.myCommentTotalCount(vo);
	}
	
	@Transactional
	public List<CommentVO> myCommentList(CommentVO vo,String accesToken){
		long writer_id = jwtUtills.getUserPk(accesToken, "access");
		vo.setWriter_id(writer_id);
		return boardMapper.myCommentList(vo);
	}
	
	@Transactional
	public List<BoardVO> getMyBoardList(BaseSearchVO vo,String accessToken){
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		return boardMapper.myBoardList(vo, writer_id);
	}
	
	@Transactional
	public int addViewCount(long id) {
		return boardMapper.addViewCount(id);
	}
	
	@Transactional
	public BoardVO getBoard(long id) {
		return boardMapper.getBoard(id);
	}
	
	
	@Transactional
	public BoardVO ReactionProcess(long board_id, String type ,String title, String writer_name, String accessToken,String anonymous_id) {
		long writer_id = 0;
		if(!StringUtils.isBlank(accessToken)) {
			if(jwtUtills.validateToken(accessToken)) {
			 writer_id =jwtUtills.getUserPk(accessToken, "access");
			}else {
				throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); // 401
			}
		}
		ReactionVO reaction = reactionMapper.r_find(board_id, writer_id,anonymous_id);
		if (reaction == null) {
			// 반응테이블에 없을때 -> 타입에 따라 count 증가 및 반응테이블 에 저장
			reactionMapper.r_insert(board_id, writer_id, type,title, writer_name,anonymous_id);
			if ("LIKE".equals(type)) {
				boardMapper.increaseLike(board_id);
			} else {
				boardMapper.increaseDislike(board_id);
			}

		} else if (reaction.getType().equals(type)) {
			// 같은 버튼 또 누를때 삭제
			reactionMapper.r_delete(board_id, writer_id,anonymous_id);
			if ("LIKE".equals(type)) {
				boardMapper.decreaseLike(board_id);
			} else {
				boardMapper.decreaseDislike(board_id);
			}
		} else {
			// 좋아요 <-> 싫어요 전환 ex) => 좋아요를 누른상테에서 다시 싫어요를 눌렀을때 좋아요는 감소하고 싫어요는 증가
			reactionMapper.r_updateType(board_id, writer_id, type, title,anonymous_id); // 타입을 업데이트 함
			if ("LIKE".equals(type)) {
				boardMapper.increaseLike(board_id);
				boardMapper.decreaseDislike(board_id);
			} else {
				boardMapper.increaseDislike(board_id);
				boardMapper.decreaseLike(board_id);
			}
		}
		BoardVO boardVO = boardMapper.findBoardWithReaction(board_id, writer_id,anonymous_id);
		return boardVO;
	}
	/*
	@Transactional
	public int insertComment(CommentVO vo , String accessToken) {
	    int cnt = 0;
		if(accessToken != null && !accessToken.isBlank()) {
	        try {
		    	long writer_id = jwtUtills.getUserPk(accessToken, "access");
		        String writer_name = jwtUtills.getUserName(accessToken, "access");
		        vo.setWriter_id(writer_id);
		        vo.setWriter_name(writer_name);
	        }catch(Exception ex) {
	        	throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); // 401
	        }
	    } else {
	        if(vo.getPassword() == null || vo.getPassword().isBlank()) {
	            throw new RuntimeException("비밀번호가 필요합니다.");
	        }else {
	        	 String encoded = passwordEncoder.encode(vo.getPassword());
	        	 vo.setPassword(encoded);
	        }
	    }
	    cnt = boardMapper.insertComment(vo);
	    if(cnt > 0) {
	    	insertNotice(vo);
	    }
	    return cnt;
	}
	
	@Transactional
	public void insertNotice(CommentVO vo) {
		String writer_name;
		if(vo.getWriter_id() == 0){
		    writer_name = "익명의사용자";
		}else{
		    writer_name = vo.getWriter_name();
		}
		NotificationVO noticeVO = new NotificationVO();
		noticeVO.setBoard_id(vo.getBoard_id());
		HashSet<Long> userIds = new HashSet<>(); // 알림을 받을 사용자들	
		Long sender_id = vo.getWriter_id(); // 알림을 발생시킨 사용자		
		BoardVO boardVO = boardMapper.getBoardByBoardId(vo.getBoard_id());
		Long board_writer_id = boardVO.getWriter_id();// 게시글 작성자
		long comment_writer_id = 0; // 댓글 작성자
		if(vo.getParent_id() != 0) { // 대댓글일때만 부모댓글작성자 조회
			comment_writer_id = boardMapper.getWriterIdByCommentId(vo.getParent_id());
			noticeVO.setType("reply");
		}else {
			noticeVO.setType("comment");
		}
		
		userIds.add(board_writer_id);
		if(comment_writer_id != 0) {
			userIds.add(comment_writer_id);// 익명 사용자 를 제외한 대댓글일 때 부모 댓글 작성자에게도 알림 보내려고 만듬
		}
		userIds.remove(sender_id); // 중복체크
		
		noticeVO.setSender_id(sender_id);
		noticeVO.setMessage("comment".equals(noticeVO.getType())? boardVO.getTitle() + "에 " + writer_name + "님이 댓글을 남겼습니다.":
			 													  boardVO.getTitle() + "에 " + writer_name + "님이 댓글에 답글을 남겼습니다.");
		noticeVO.setComment_id(vo.getId());
		for(Long userId : userIds) {
			noticeVO.setUser_id(userId);
			boardMapper.insertByNotice(noticeVO);
		}
	}
	*/
	
	@Transactional
	public int insertComment(CommentVO vo , String accessToken ,boolean isAdmin) {
	    int cnt = 0;
	    if(!isAdmin) { 
		    if(accessToken != null && !accessToken.isBlank()) { // 로그인
		        try {
			    	long writer_id = jwtUtills.getUserPk(accessToken, "access");
			        String writer_name = jwtUtills.getUserName(accessToken, "access");
			        vo.setWriter_id(writer_id);
			        vo.setWriter_name(writer_name);
		        }catch(Exception ex) {
		        	throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); // 401
		        }
		    } else { // 비로그인
		        if(vo.getPassword() == null || vo.getPassword().isBlank()) {
		            throw new RuntimeException("비밀번호가 필요합니다.");
		        }else {
		        	 String encoded = passwordEncoder.encode(vo.getPassword());
		        	 vo.setPassword(encoded);
		        }
		    }
	    }else { 
	    	vo.setWriter_id(ADMIN_ID);
	    	vo.setWriter_name("관리자");
	    }
	    cnt = boardMapper.insertComment(vo);
	    Boolean bool = boardMapper.checkAdminByBoardId(vo.getBoard_id()); // 04/29
	    if(cnt > 0 && !bool) {
	    	insertNotice(vo,isAdmin);
	    }
	    return cnt;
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
	
	
	@Transactional
	public void insertNotice(CommentVO vo,boolean isAdmin) {
		String writer_name;
		if(!isAdmin) {
			if(vo.getWriter_id() == 0){
			    writer_name = "익명의사용자";
			}else{
			    writer_name = vo.getWriter_name();
			}
		}else {
			writer_name ="관리자";
		}
		NotificationVO noticeVO = new NotificationVO();
		noticeVO.setBoard_id(vo.getBoard_id());
		HashSet<Long> userIds = new HashSet<>(); // 알림을 받을 사용자들	
		Long sender_id = vo.getWriter_id(); // 알림을 발생시킨 사용자		
		BoardVO boardVO = boardMapper.getBoardByBoardId(vo.getBoard_id());
		if(boardVO == null){
		    throw new RuntimeException("게시글이 존재하지 않습니다.");
		}
		Long board_writer_id = boardVO.getWriter_id();// 게시글 작성자
		long comment_writer_id = 0; // 댓글 작성자
		if(vo.getParent_id() != 0) { // 대댓글일때만 부모댓글작성자 조회
			comment_writer_id = boardMapper.getWriterIdByCommentId(vo.getParent_id());
			noticeVO.setType("reply");
		}else {
			noticeVO.setType("comment");
		}
		
		userIds.add(board_writer_id);
		if(comment_writer_id != 0) {
			userIds.add(comment_writer_id);// 익명 사용자 를 제외한 대댓글일 때 부모 댓글 작성자에게도 알림 보내려고 만듬
		}
		userIds.remove(sender_id); // 중복체크
		
		noticeVO.setSender_id(sender_id);
		noticeVO.setMessage("comment".equals(noticeVO.getType())? boardVO.getTitle() + "에 " + writer_name + "님이 댓글을 남겼습니다.":
			 													  boardVO.getTitle() + "에 " + writer_name + "님이 댓글에 답글을 남겼습니다.");
		noticeVO.setComment_id(vo.getId());
		for(Long userId : userIds) {
			noticeVO.setUser_id(userId);
			boardMapper.insertByNotice(noticeVO);
		}
	}
	
	@Transactional
	public int deleteComment(String accessToken,long comment_id,String password,boolean isAdmin){
		int cnt = 0;
		long writer_id = 0;
		CommentVO comment = boardMapper.getCommentWithChild(comment_id); // 이전꺼 getCommentById
		if(comment == null){
		   throw new RuntimeException("댓글이 존재하지 않습니다.");
		}
		if(!isAdmin) { // 중간에 이거추가
			String dbPassword = comment.getPassword();
			if(comment.getWriter_id() == 0) { // 비로그인
				if(password == null || password.isBlank() || !passwordEncoder.matches(password, dbPassword)) {
					if(password == null || password.isBlank()) {
						 throw new RuntimeException(
							 accessToken != null && !accessToken.isBlank()
							            ? "로그아웃 후 비밀번호를 입력해야 삭제할 수 있습니다."
							            : "비회원 댓글은 비밀번호 확인 후 삭제할 수 있습니다.");
				    }
					if(!passwordEncoder.matches(password, dbPassword)) {
				    	throw new RuntimeException("비밀번호가 일치하지 않습니다.");			    	
				    }    
				}
		    }else { // 로그인 
				if (accessToken == null || accessToken.isBlank()) {
					throw new RuntimeException("로그인이 필요합니다.");
				}
				try {
					 writer_id = jwtUtills.getUserPk(accessToken, "access");
					if (comment.getWriter_id() != writer_id) {
						throw new RuntimeException("작성자와 같지 않습니다.");
					}
				}catch(JwtException e) {
					throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); // 401
				}
		    }
		}
		//cnt = boardMapper.deleteComment(comment_id);
		cnt = checkComment(comment); // 대댓글 부모댓글 자식댓글에 따라 softDelete를 할건지 바로삭제할건지 결정함
		return cnt;
	}
	
	public int checkComment(CommentVO vo) {
		// 대댓글
	    if (vo.getParent_id() != 0) {
	        return boardMapper.deleteCommentList(vo.getId());
	    }
	    // 부모 댓글
	    if (vo.isChild()) {
	        // 자식 있음: soft delete
	        return boardMapper.commentUpdateDelete(vo.getId());
	    } else {
	        // 자식 없음 : 바로 삭제
	        return boardMapper.deleteCommentList(vo.getId());
	    }
	}
	
	
	@Transactional
	public int deleteCommentList(long[] ids,boolean isAdmin) {
		int cnt = 0;
		if (isAdmin && ids != null && ids.length > 0) {
			adminService.deleteNoticeByAdmin(ids,"comment");
		}
		for (long id : ids) {
			CommentVO commentVO = boardMapper.getCommentWithChild(id);
			if (commentVO == null || commentVO.isDeleted()) continue;
			
			cnt += checkComment(commentVO);
		}
		return cnt;
	}
	
	
	@Transactional
	public int deleteReactionList(long[] ids) {
		int cnt = 0;
		for (long id : ids) {
			ReactionVO reactionVO = boardMapper.getReactionData(id);
			 if (reactionVO == null) continue;
			int result = boardMapper.deleteReactionList(id);
			if(result > 0) {
				cnt += result;
				if("LIKE".equals(reactionVO.getType())) {
					boardMapper.decreaseLike(reactionVO.getBoard_id());
				}else {
					boardMapper.decreaseDislike(reactionVO.getBoard_id());
				}
			}
		}
		return cnt;
	}
	
	@Transactional
	public GoogleUserVO getMyPage(String accessToken) {
		long user_id = jwtUtills.getUserPk(accessToken, "access");
		GoogleUserVO user = boardMapper.getMyPage(user_id);
		if(user == null) {
			throw new RuntimeException("해당 사용자가 존재하지않습니다.");
		}
		return user;
	}
	
	@Transactional
	public List<NotificationVO> getNoticeList(String accessToken){
		long user_id = jwtUtills.getUserPk(accessToken, "access");
		List<NotificationVO> noticeList = boardMapper.getNoticeList(user_id);
		if (noticeList != null && noticeList.size() >= 100) {
			boardMapper.max100Notification(user_id); // 100개 제한			
		}
		return noticeList;
	}
	
	@Transactional
	public boolean searchBoard(NotificationVO noticeVO){
		if(noticeVO.getIs_read() == 0) {
			boardMapper.updateIsRead(noticeVO.getId());
		}
		return boardMapper.searchBoard(noticeVO.getBoard_id());
	}
	
	@Transactional
	public Map<String,Object> searchPage(NotificationVO noticeVO) {
		if(noticeVO.getIs_read() == 0) {
			boardMapper.updateIsRead(noticeVO.getId());
		}
		long comment_id = noticeVO.getComment_id(); // 그냥 댓글일땐 comment_id 들어감
		long parent_id = 0;
		if("reply".equals(noticeVO.getType())) {
			comment_id = boardMapper.getParentIdComment(noticeVO.getComment_id()); // 대댓글일때 부모 comment_id 들어감
			parent_id = comment_id;
		}
		int page = boardMapper.searchPage(noticeVO.getBoard_id(), comment_id);
		return Map.of("page",page,
					  "parent_id",parent_id);
	}
	
	public Map<String,Object> commentSearchPage(CommentVO vo){
	    long comment_id = vo.getId();
	    long parent_id = vo.getParent_id();
	    if(parent_id != 0) {
	        parent_id = boardMapper.getParentIdComment(comment_id);
	        comment_id = parent_id;
	    }
	    int page = boardMapper.searchPage(vo.getBoard_id(), comment_id);
	    return Map.of(
	        "page", page,
	        "parent_id", parent_id
	    );
	}
	
	@Transactional
	public void allReadNotice(String accessToken) {
		long user_id = jwtUtills.getUserPk(accessToken, "access");
		boardMapper.updateNoticeByUserId(user_id);
	}
	
	@Transactional
	public void allDeleteNotice(String accessToken) {
		long user_id = jwtUtills.getUserPk(accessToken, "access");
		boardMapper.allDeleteNoticeByUserId(user_id);
	}
	
	@Transactional
	public int myReactionTotalCount(ReactionVO vo,String accessToken) {
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		vo.setWriter_id(writer_id);
		return boardMapper.myReactionTotalCount(vo);
	}
	
	@Transactional
	public List<ReactionVO> myReactionList(ReactionVO vo,String accessToken) {
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		vo.setWriter_id(writer_id);
		return boardMapper.myReactionList(vo);
	}
	
	public boolean checkWriter (long board_id,String accessToken) {
		long writer_id = jwtUtills.getUserPk(accessToken, "access");
		long board_writer_id = boardMapper.checkWriter(board_id);
		return writer_id == board_writer_id;
	}
	
	public Map<String, Object> checkPassword(long board_id, String inputPassword) {
		String dbPassword = boardMapper.getBoardPassword(board_id);
		if (StringUtils.isBlank(dbPassword)) {
			return Map.of("check", false, "dbPassword", "");
		}
		boolean check = passwordEncoder.matches(inputPassword, dbPassword);
		return Map.of("check", check, "dbPassword", dbPassword);
	}
	
	public boolean checkFilePassword(long board_id, String inputPassword) {
		String dbpassword = boardMapper.getBoardFilePassword(board_id);
		if (StringUtils.isBlank(dbpassword)) {
			return false;
		}
		return passwordEncoder.matches(inputPassword, dbpassword);
	}
	
	public String createBoardAuthToken(long boardId, String dbPassword) {
		String encodeValue = null;
		try {
			String value = boardId + Lock_SECRET_KEY + dbPassword;
			String hashedValue = DigestUtils.sha256Hex(value);
			encodeValue= passwordEncoder.encode(hashedValue);
		}catch(Exception e) {
			e.printStackTrace();
		}
		return encodeValue;
	}

	public boolean checkBoardAuthToken(String expectedValue, String cookieValue) {
		String hashValue = DigestUtils.sha256Hex(expectedValue);
		return passwordEncoder.matches(hashValue, cookieValue);
	}
	
	public String getBoardPassword(long board_id) {
		return boardMapper.getBoardPassword(board_id);
	}
	
	
//	public String createBoardAuthToken(long boardId) {
//		String value = boardId + Lock_SECRET_KEY;
//		return passwordEncoder.encode(value);
//	}
	
//	public boolean checkBoardAuthToken(String expectedValue, String CookieValue) {
//		return  passwordEncoder.matches( expectedValue, CookieValue);
//	}
		
//	@Transactional
//	public void deleteScheduler() {
//		System.out.println("스케줄러 작동");
//		boardMapper.initVistCount(); // 10일마다 방문자수 카운트 삭제
//		boardMapper.softDeleteAnjelOldParentComments30days(); // 익명사용자 30일이 지나면 soft delete 하게됨
//		boardMapper.softDeleteUserOldParentComments180days(); // 로그인 사용자 180일이 지나면 soft delete 하게됨
//		boardMapper.deleteReplyComment7day(); // 7일이 지나면 해당 답글 soft_delete 삭제처리(회원탈퇴 용도)
//		boardMapper.deleteOldChildComments7day(); // 7일 soft delete 일때 영구보존상태를 막기위해 자식댓글 (먼저!!) 삭제
//		boardMapper.deleteOldParentComments1day(); // 1일 해당 자식 존재여부에따라서 자식이 없고 soft delete면 삭제
//		boardMapper.deleteOldParentComments7day(); // 7일 soft delete 일때 영구보존상태를 막기위해 부모댓글 삭제	
//	}
	
	
	
	@Transactional
	public void deleteScheduler() {
	    System.out.println("스케줄러 시작");

	    try {
	        System.out.println("1. visit 삭제");
	        boardMapper.initVistCount();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("2. 익명 soft delete");
	        boardMapper.softDeleteAnjelOldParentComments30days();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("3. 유저 soft delete");
	        boardMapper.softDeleteUserOldParentComments180days();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("4. 답글 삭제");
	        boardMapper.deleteReplyComment7day();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("5. 자식 삭제");
	        boardMapper.deleteOldChildComments7day();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("6. 부모 1일 삭제");
	        boardMapper.deleteOldParentComments1day();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    try {
	        System.out.println("7. 부모 7일 삭제");
	        boardMapper.deleteOldParentComments7day();
	    } catch (Exception e) {
	        e.printStackTrace();
	    }

	    System.out.println("스케줄러 끝");
	}
	
	
	
}
