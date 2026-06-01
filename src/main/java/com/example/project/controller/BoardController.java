package com.example.project.controller;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.project.service.BoardService;
import com.example.project.service.S3Service;
import com.example.project.service.loginService;
import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.GoogleUserVO;
import com.example.project.vo.NotificationVO;
import com.example.project.vo.ReactionVO;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import software.amazon.awssdk.utils.StringUtils;

@RestController // @RestController는 return "board/list"를 뷰가 아니라 문자열 body로 반환해버림.
@RequestMapping("/api/board")
public class BoardController {
	
	@Autowired
	BoardService boardService;
	
	@Autowired
	loginService loginUserService;
	
	@Autowired
	S3Service s3Service;
	
	@GetMapping("/getBoardData")
    @ResponseBody // Controller는 기본적으로 반환값을 뷰이름으로 찾아가기때문에 해당 어노테이션을 사용하면 있는그대로 반환됨
    public Map<String,Object> BoardList(BaseSearchVO baseSearchVO) {
		System.out.println("보드리스트 들어옴");
		int totalCount = boardService.totalCount(baseSearchVO);
		baseSearchVO.setTotalCount(totalCount);
		baseSearchVO.checkPage(); // 페이지 보정 
		List<BoardVO> boardList = boardService.getBoardList(baseSearchVO);
        return Map.of("boardList",boardList,
        			  "totalCount",totalCount,
        			  "totalPage",baseSearchVO.getTotalPage(),
        			  "page",baseSearchVO.getPage(),
        			  "pageSize",baseSearchVO.getPageSize()); // q 제외
    }
	
	@GetMapping("/getMyBoardData")
	@ResponseBody
	public Map<String,Object> MyBoardList(BaseSearchVO vo,@RequestHeader("Authorization")String authHeader) {
		System.out.println("나의 게시글에 들어옴");
		String accessToken = authHeader.substring(7);
		int totalCount = boardService.myTotalCount(vo,accessToken);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<BoardVO> myBoardList = boardService.getMyBoardList(vo,accessToken);
		return Map.of(
				"myBoardList",myBoardList,
				"totalCount",totalCount,
				"totalPage",vo.getTotalPage(),
   			  	"page",vo.getPage(),
   			  	"pageSize",vo.getPageSize());
	}
	
	@GetMapping("/getMyCommentData")
	public Map<String,Object> getMyCommentList(CommentVO vo, @RequestHeader("Authorization") String authHeader){
		System.out.println("나의 댓글리스트에 들어옴");
		String accessToken = authHeader.substring(7);
		int totalCount = boardService.myCommentTotalCount(vo, accessToken);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<CommentVO> myCommentList = boardService.myCommentList(vo, accessToken);
		return Map.of(
				"myCommentList",myCommentList,
				"totalCount",totalCount,
				"totalPage",vo.getTotalPage(),
				"page",vo.getPage(),
				"pageSize",vo.getPageSize());
	}
	
	@GetMapping("/getMyReactionList")
	public Map<String,Object> getMyReactionList(ReactionVO vo,@RequestHeader("Authorization") String authHeader){
		System.out.println("나의 반응기록에 들어옴");
		String accessToken = authHeader.substring(7);
		int totalCount = boardService.myReactionTotalCount(vo,accessToken);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<ReactionVO> myReactionList = boardService.myReactionList(vo , accessToken);
		return Map.of(
				"myReactionList",myReactionList,
				"totalCount",totalCount,
				"totalPage",vo.getTotalPage(),
				"page",vo.getPage(),
				"pageSize",vo.getPageSize()
				);
	}
	
	@PostMapping("/addViewCount")
	@ResponseBody
	public void addViewCount(@RequestParam long id) {
	    boardService.addViewCount(id);
	} //ResponseEntity에 대해서 궁금하면 AllExceptionHandler에 가보거라
	
	
	@PostMapping("/upload")
	@ResponseBody
	public Map<String, Object> upload(@RequestParam("upload") MultipartFile file) throws IOException { // formData로 호출했기 때문에 requsetParam으로 받는다.
	    System.out.println("업로드 들어옴");
	    String imageUrl = s3Service.upload(file);
	    Map<String, Object> result = new HashMap<>();
	    result.put("url", imageUrl);
	    return result;
	}
	
	@PostMapping("/uploadFile")
	@ResponseBody
	public Map<String, Object> uploadFile( @RequestParam("files") List<MultipartFile> files ) throws IOException {
		System.out.println("업로드 파일 들어옴");
	    List<String> fileInfos = s3Service.uploadFile(files);
	    return Map.of("fileInfos",fileInfos);
	}
	
	@PostMapping("/uploadDelete")
	@ResponseBody
	public void uploadDelete(@RequestParam("fileInfo") String fileInfo) throws IOException {
		System.out.println("업로드 파일 삭제 들어옴");
		String[] array = fileInfo.split("\\|");
		if(array.length != 2) {
		    throw new RuntimeException("파일 정보가 올바르지 않습니다.");
		}
		List<String> fileKeyOneList = List.of(array[0]);
	    s3Service.deleteFiles(fileKeyOneList);	  	   
	}
	
	@GetMapping("/checkWriter/{id}") // 사용자 검증 해당 게시글이 사용자가 작성한지 아닌지 확인검증
	public Map<String,Object> checkWriter(@PathVariable("id") long board_id,@RequestHeader(value = "Authorization", required = false)String authHeader) {
		System.out.println("사용자 검증 로직 들어옴");
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		return Map.of("check",boardService.checkWriter(board_id, accessToken));
	}

	@PostMapping("/checkPassword")// 게시글 암호일치 여부
	public Map<String, Object> checkPassword( @RequestBody Map<String, Object> body, 
			@Value("${server.servlet.session.cookie.secure}") boolean secure,
			@Value("${board.auth.cookie}") String cookieName,HttpServletResponse response) {
		System.out.println("암호일치 여부 로직 들어옴");
		long board_id = Long.parseLong(body.get("board_id").toString());
		String password = body.get("password").toString();
		Map<String, Object> result = boardService.checkPassword(board_id, password);
		boolean check = (boolean) result.get("check");
		String dbPassword = result.get("dbPassword").toString();
		String value = boardService.createBoardAuthToken(board_id,dbPassword);
		// 암호 일치 시 쿠키 생성
		if (check) {
			ResponseCookie cookie = ResponseCookie.from(cookieName + board_id, value).httpOnly(true)
					.secure(secure).path("/").sameSite("Strict").maxAge(60 * 60 * 12).build();
			response.addHeader("Set-Cookie", cookie.toString());
		}
		return Map.of("check", check);
	}
	
	@PostMapping("/checkFilePassword")
	public Map<String, Object> checkFilePassword(@RequestBody Map<String, Object> body) {
		System.out.println("파일 암호 일치 여부 로직 들어옴");
		long board_id = Long.parseLong(body.get("board_id").toString());
		String password = body.get("password").toString();
		boolean check = boardService.checkFilePassword(board_id, password);
		return Map.of("check", check);
	}
	
	// 게시글 인증 쿠키확인
	@GetMapping("/checkAuthCookie/{board_id}")	
	public Map<String, Object> checkAuthCookie(@PathVariable("board_id") long board_id, HttpServletRequest request,
			@Value("${lock.secretKey}") String Lock_SECRET_KEY,
			@Value("${board.auth.cookie}") String cookieName) {
		boolean check = false;
		Cookie[] cookies = request.getCookies();
		String dbPassword = boardService.getBoardPassword(board_id);
		String expectedValue = board_id + Lock_SECRET_KEY + dbPassword;
		 if (cookies != null) {
		        for (Cookie cookie : cookies) {
		            if ((cookieName + board_id).equals(cookie.getName()) && boardService.checkBoardAuthToken(expectedValue, cookie.getValue())) {
		                check = true;
		                break;
		            }
		        }
		    }
		return Map.of("check", check);
	}
	
	@PostMapping("/register")
	@ResponseBody
	public Map<String, Object> boardRegister(BoardVO vo,@RequestHeader("Authorization")String authHeader,HttpServletRequest req)throws RuntimeException {
		System.out.println("등록 들어옴");
		//String accessToken = authHeader.substring(7);
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		String ip = boardService.getIp(req);
		vo.setIp(ip);
		int cnt = boardService.insertByFreeBoard(vo,accessToken,false);	    
	    return Map.of("count", cnt);
	}
	
	@PutMapping("/update")
	@ResponseBody
	public Map<String, Object> updateBoard(BoardVO vo,@RequestHeader("Authorization")String authHeader,HttpServletRequest req,
			@RequestParam(value = "removeOption", defaultValue = "") String removeOption) throws RuntimeException{
		System.out.println("업데이트 보드에 들어옴");
		//String accessToken = authHeader.substring(7);
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		int cnt = boardService.updateBoard(vo,accessToken,false,req,removeOption);
		return Map.of("count",cnt);
	}
	
	@DeleteMapping("/deleteBoard")
	@ResponseBody
	public Map<String, Object> deleteBoard ( @RequestBody Map<String,long[]> data,@RequestHeader("Authorization")String authHeader)throws RuntimeException {
		System.out.println("게시글 삭제 들어옴");
		String accessToken = "";
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			accessToken = authHeader.substring(7);
		}
		long ids [] = data.get("ids");
		int cnt = boardService.deleteBoard(ids,false);
		GoogleUserVO userVO = loginUserService.getUserVoById(accessToken);
	    return Map.of("count", cnt,
	    			 "userVO",userVO);
	}
	
	
	@DeleteMapping("/deleteCommentList")
	@ResponseBody
	public Map<String, Object> deleteCommentList ( @RequestBody Map<String,long[]> data)throws RuntimeException {
		System.out.println("댓글리스트 삭제 들어옴");
		long ids [] = data.get("ids");
		int cnt = boardService.deleteCommentList(ids,false);
	    return Map.of("count", cnt);
	}
	
	@DeleteMapping("/deleteReactionList")
	public Map<String,Object> deleteReaction(@RequestBody Map<String,long[]> data) throws RuntimeException{
		System.out.println("반응기록 삭제 들어옴");
		long ids [] = data.get("ids");
		int cnt = boardService.deleteReactionList(ids);
		return Map.of("count",cnt);
	}
	
	@GetMapping("/getBoard/{id}")
	@ResponseBody
	public ResponseEntity<?> getBoard (@PathVariable long id){
		System.out.println("갯 보드 들어옴");
		BoardVO board = boardService.getBoard(id);
		if(board == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("게시글이 존재하지 않습니다.");
		}
		return ResponseEntity.ok(board);
	}
	
	@PostMapping("/reaction")
	@ResponseBody
	public BoardVO reaction (@RequestBody ReactionVO reactionVO , @RequestHeader(value="Authorization",required=false) String authHeader,
			HttpServletRequest req , HttpServletResponse resp,
			@Value("${reaction.anonymous.Cookie}") String cookieName) {
		System.out.println("리액션 들어옴");
		String accessToken = "";
		if(authHeader != null && authHeader.startsWith("Bearer ")) {
		   accessToken = authHeader.substring(7);
		}
		String anonymous_Id = null;
		if(StringUtils.isBlank(accessToken)) {
			Cookie[] cookies = req.getCookies();
			if (cookies != null) {
				for (Cookie c : cookies) {
					if (cookieName.equals(c.getName())) {
						anonymous_Id = c.getValue();
						break;
					}
				}
			}
		}
		return boardService.ReactionProcess(reactionVO.getBoard_id(), reactionVO.getType(),reactionVO.getTitle(),reactionVO.getWriter_name(),accessToken,anonymous_Id);
	}
	
	
	
	@PostMapping("/insertComment")
	@ResponseBody
	public ResponseEntity<?> insertComment(@RequestBody CommentVO vo,@RequestHeader(value = "Authorization", required=false) String authHeader,HttpServletRequest request ) {
		System.out.println("댓글 등록에 들어옴");
		String accessToken = "";
		int cnt = 0;
		if(authHeader != null && authHeader.startsWith("Bearer ")) {
		   accessToken = authHeader.substring(7);
		}
		String ip = boardService.getIp(request);
		vo.setIp(ip);
		cnt = boardService.insertComment(vo, accessToken,false);
		return ResponseEntity.ok(Map.of("cnt",cnt));
	}
	
	@GetMapping("/getCommentList")
	@ResponseBody
	public Map<String,Object> CommentList(CommentVO vo){
		System.out.println("댓글리스트 들어옴");
		int totalCount = boardService.getTotalComment(vo);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<CommentVO> commentList = boardService.getCommentList(vo); // 부모 댓글
		List<CommentVO> replyCommentList = boardService.getReplyComments(vo.getBoard_id(), commentList); // 대댓글		
		return Map.of("commentList",commentList,
					  "totalCount",totalCount,
					  "totalPage",vo.getTotalPage(),
		   			  "page",vo.getPage(),
		   			  "replyCommentList",replyCommentList);
	}
	
	@DeleteMapping("/deleteComment")
	public ResponseEntity<?> deleteComment(@RequestBody Map<String,Object> map,@RequestHeader(value ="Authorization",required=false) String authHeader){
	    String accessToken = "";
	    String password = "";
	    if(authHeader != null && authHeader.startsWith("Bearer ")) {
	        accessToken = authHeader.substring(7);
	    }
	    password = map.get("password") == null ? "" : map.get("password").toString();
	    Long commentId = Long.valueOf(map.get("comment_id").toString());
	    int cnt = boardService.deleteComment(accessToken, commentId, password,false);
	    return ResponseEntity.ok(Map.of("cnt",cnt));
	}
	
	@PostMapping("/searchPage")
	public Map<String,Object> searchPage(@RequestBody NotificationVO noticeVO) {
		Map<String,Object> map =  boardService.searchPage(noticeVO);
		return Map.of("page",map.get("page"),
					  "parent_id",map.get("parent_id"));
	}
	
	@PostMapping("/searchBoard") // 2026-04-15 추가됨
	public Map<String,Object> searchBoard(@RequestBody NotificationVO noticeVO) {
		boolean bool =  boardService.searchBoard(noticeVO);
		return Map.of("bool",bool);
	}
	
	@PostMapping("/commentSearchPage")
	public Map<String,Object> commentSearchPage(@RequestBody CommentVO commentVO) {
		Map<String,Object> map =  boardService.commentSearchPage(commentVO);
		return Map.of("page",map.get("page"),
					  "parent_id",map.get("parent_id"));
	}
	
	
	@GetMapping("/getNoticeList")
	public List<NotificationVO> getNoticeList(@RequestHeader(value ="Authorization",required=false) String authHeader){
		String accessToken = authHeader.substring(7);
		return boardService.getNoticeList(accessToken);
	}
	
	@PostMapping("/readAllNotice")
	public ResponseEntity<?> readAllNotice(@RequestHeader(value= "Authorization", required=false) String authHeader){
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
		    return ResponseEntity.status(401).body("Unauthorized");
		}
		String accessToken = authHeader.substring(7);
		boardService.allReadNotice(accessToken);
		return ResponseEntity.ok("success"); // 더미
	}
	
	@DeleteMapping("/allNoticeDelete")
	public ResponseEntity<?> allNoticeDelete(@RequestHeader(value= "Authorization", required=false) String authHeader){
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
		    return ResponseEntity.status(401).body("Unauthorized");
		}
		String accessToken = authHeader.substring(7);
		boardService.allDeleteNotice(accessToken);
		return ResponseEntity.ok("success"); // 더미
	}
	

}
