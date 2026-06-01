package com.example.project.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.project.service.AdminService;
import com.example.project.service.BoardService;
import com.example.project.vo.AdminUserVO;
import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.IpVO;
import com.example.project.vo.MemberManagerVO;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/admin")
public class AdminController {
	
	@Autowired
	private AdminService adminService;
	
	@Autowired
	private BoardService boardService;

	@GetMapping("/check")
    public ResponseEntity<AdminUserVO> check(Authentication authentication) {

        if (authentication == null) {
        	 return ResponseEntity.status(401).build();
        }
        
        AdminUserVO admin = new AdminUserVO();
        admin.setAdmin_id(authentication.getName());
        String role = authentication.getAuthorities()
                .stream()
                .findFirst()
                .get()
                .getAuthority();

        admin.setRole(role);
       
        return ResponseEntity.ok(admin);
    }
	
	
	@GetMapping("/boardManager")
	public Map<String,Object> AllBoardList(BaseSearchVO vo,Authentication auth){
		System.out.println("게시물 관리 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		int totalCount = adminService.allBoardListCount(vo);
		vo.setTotalCount(totalCount);
		vo.checkPage(); // 페이지 보정 
		List<BoardVO> boardList = adminService.allBoardList(vo);
		
		   return Map.of("boardList",boardList,
     			  "totalCount",totalCount,
     			  "totalPage",vo.getTotalPage(),
     			  "page",vo.getPage(),
     			  "pageSize",vo.getPageSize()); 
	}
	
	@GetMapping("/adminCheck")
	public Map<String, Object> adminCheck(Authentication auth) {
		if (auth == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인 필요");
		}
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		return Map.of("check", true);
	}
	
	@GetMapping("/getIpListData")
	public Map<String, Object> getIpListData(BaseSearchVO vo, Authentication auth) {
		System.out.println("IP 관리 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		int totalCount = adminService.IpListCount(vo);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<IpVO> IpList = adminService.getIpList(vo);
		 return Map.of("IpList",IpList,
    			  "totalCount",totalCount,
    			  "totalPage",vo.getTotalPage(),
    			  "page",vo.getPage(),
    			  "pageSize",vo.getPageSize()); 
	}
	
	
	@GetMapping("/getMembersData") // 회원관리
	public Map<String,Object> getMembersData(BaseSearchVO vo,Authentication auth){
		System.out.println("구글 회원 리스트 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		int totalCount = adminService.getMembersCount(vo);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<MemberManagerVO> memberList = adminService.getMembersData(vo);
		 return Map.of("memberList",memberList,
   			  "totalCount",totalCount,
   			  "totalPage",vo.getTotalPage(),
   			  "page",vo.getPage(),
   			  "pageSize",vo.getPageSize()); 
	}
	
	@PostMapping("/suspanded")
	public Map<String,Object> suspendedAccount(@RequestBody Map<String,long[]> data,Authentication auth)throws RuntimeException{
		System.out.println("어드민 계정 정지 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		long ids [] = data.get("ids");
		int cnt = adminService.suspendedAccount(ids);
	    return Map.of("count", cnt);
	}
	
	@GetMapping("/getIpData")
	public IpVO getIpData(long id,Authentication auth) {
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
		 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		return adminService.getIpData(id);
	}
	
	@PostMapping("/ipWrite")
	public ResponseEntity<?> ipWrite(IpVO vo, Boolean isUpdate,Authentication auth){
		System.out.println((isUpdate) ? "IP수정":"IP등록");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		if(isUpdate) {
		   adminService.updateIp(vo);
		}else {
		   adminService.insertIp(vo);
		}
		return ResponseEntity.ok(true);
	}
	
	@PostMapping("/board/register")
	@ResponseBody
	public Map<String, Object> boardRegister(BoardVO vo,Authentication auth,HttpServletRequest req)throws RuntimeException {
		System.out.println("어드민 등록 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		String ip = boardService.getIp(req);
		vo.setIp(ip);
		int cnt = boardService.insertByFreeBoard(vo ,null,isAdmin);	    
	    return Map.of("count", cnt);
	}
	
	@PutMapping("/board/update")
	@ResponseBody
	public Map<String, Object> updateBoard(BoardVO vo,Authentication auth,HttpServletRequest req,
			@RequestParam(value = "removeOption", defaultValue = "") String removeOption) throws RuntimeException{
		System.out.println("어드민 업데이트 보드에 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		int cnt = boardService.updateBoard(vo,null,isAdmin,req,removeOption);
		adminService.updateNoticeByAdmin(vo);
		return Map.of("count",cnt);
	}
	
	@DeleteMapping("/deleteBoard")
	@ResponseBody
	public Map<String, Object> deleteBoard ( @RequestBody Map<String,long[]> data,Authentication auth)throws RuntimeException {
		System.out.println("어드민 게시글 삭제 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));
		if (!isAdmin) {
			 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		long ids [] = data.get("ids");
		//adminService.deleteNoticeByAdmin(ids);
		int cnt = boardService.deleteBoard(ids,isAdmin);
	    return Map.of("count", cnt);
	}
	
	@PostMapping("/insertComment")
	@ResponseBody
	public Map<String, Object> insertComment( @RequestBody CommentVO vo, Authentication auth) {
	    boolean isAdmin = auth.getAuthorities()
	            .stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

	    if (!isAdmin) {
	    	 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
	    }

	    int cnt = boardService.insertComment(vo, null, isAdmin);
	    return Map.of("count", cnt);
	}
	
	@DeleteMapping("/deleteComment")
	@ResponseBody
	public Map<String, Object> deleteComment( @RequestBody Map<String, Object> map,Authentication auth) {
	    boolean isAdmin = auth.getAuthorities()
	            .stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

	    if (!isAdmin) {
	    	 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
	    }
	    Long commentId = Long.valueOf(map.get("comment_id").toString());
	    int cnt = boardService.deleteComment(null, commentId, null, isAdmin);
	    return Map.of("count", cnt);
	}
	
	@DeleteMapping("/deleteCommentList") // 어드민
	@ResponseBody
	public Map<String, Object> deleteCommentList( @RequestBody Map<String,long[]> data,Authentication auth) {
	    boolean isAdmin = auth.getAuthorities()
	            .stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

	    if (!isAdmin) {
	    	 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
	    }
		long ids [] = data.get("ids");
	    int cnt = boardService.deleteCommentList(ids,true);
	    return Map.of("count", cnt);
	}
	
	@GetMapping("/getAllCommentData")
	public Map<String, Object> getMyCommentList(CommentVO vo, Authentication auth) {
		System.out.println("댓글 관리에 들어옴");
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

		if (!isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		int totalCount = adminService.allCommentListCount(vo);
		vo.setTotalCount(totalCount);
		vo.checkPage();
		List<CommentVO> allCommentList = adminService.allCommentList(vo);
		return Map.of("allCommentList", allCommentList, "totalCount", totalCount, "totalPage", vo.getTotalPage(), "page",
				vo.getPage(), "pageSize", vo.getPageSize());
	}
	
	@PostMapping("/commentSearchPage")
	public Map<String,Object> commentSearchPage(@RequestBody CommentVO commentVO, Authentication auth) {
		boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

		if (!isAdmin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		}
		Map<String,Object> map =  boardService.commentSearchPage(commentVO);
		return Map.of("page",map.get("page"),
					  "parent_id",map.get("parent_id"));
	}
	
	@DeleteMapping("/deleteIp")
	@ResponseBody
	public Map<String, Object> deleteIp( @RequestBody Map<String,long[]> data,Authentication auth) {
	    boolean isAdmin = auth.getAuthorities()
	            .stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

	    if (!isAdmin) {
	    	 throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
	    }	    
	    long ids [] = data.get("ids");
	    int cnt = adminService.deleteIpByIds(ids);
	    return Map.of("count", cnt);
	}
	
	@PostMapping("/sendNotification")
	public ResponseEntity<?> sendNotification( @RequestParam Map<String,Object> formData, Authentication auth){
		 boolean isAdmin = auth.getAuthorities()
		            .stream()
		            .anyMatch(a -> a.getAuthority().equals("ROLE_시스템관리자"));

		  if (!isAdmin) {
			  throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한 없음");
		  }
		  
		adminService.sendNotification(formData);
		return ResponseEntity.ok(true);
	}
	
	
}
