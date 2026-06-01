package com.example.project.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.project.mapper.AdminMapper;
import com.example.project.mapper.BoardMapper;
import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.IpVO;
import com.example.project.vo.MemberManagerVO;
import com.example.project.vo.NotificationVO;

@Service
public class AdminService {
	
	@Autowired
	AdminMapper adminMapper;
	
	@Autowired
	BoardMapper boardMapper;

	public static final long ADMIN_ID = -100;
	
	public List<BoardVO> allBoardList(BaseSearchVO vo){
		return adminMapper.AllBoardList(vo);
	}
	
	
	public int allBoardListCount(BaseSearchVO vo) {
		return adminMapper.allBoardListCount(vo);
	}
	
	public int allCommentListCount(BaseSearchVO vo) {
		return adminMapper.allCommentListCount(vo);
	}
	
	public List<CommentVO> allCommentList(BaseSearchVO vo){
		return adminMapper.allCommentList(vo);
	}
	
	
	public int IpListCount(BaseSearchVO vo) {
		return adminMapper.IpListCount(vo);
	}
	
	public List<IpVO> getIpList(BaseSearchVO vo){
		return adminMapper.getIpList(vo);
	}
	
	public IpVO getIpData(long id) {
		return adminMapper.getIpData(id);
	}
	
	@Transactional
	public int insertIp(IpVO vo) {
		return adminMapper.insertIp(vo);
	}
	
	@Transactional
	public int updateIp(IpVO vo) {
		return adminMapper.updateIp(vo);
	}
	
	@Transactional
	public int suspendedAccount(long[] ids) {
		return adminMapper.suspendedAccount(ids);
	}
	
	
	@Transactional
	public void updateNoticeByAdmin(BoardVO vo) {
		BoardVO boardVO = boardMapper.getBoard(vo.getId()); // writer_id 와 writer_name은 프론트에서 못가져옴
		NotificationVO noticeVO = new NotificationVO();
		String message = boardVO.getWriter_name() + "님의 게시글이 관리자에 의해 수정되었습니다.";
		noticeVO.setBoard_id(boardVO.getId());
		noticeVO.setType("admin");
		noticeVO.setUser_id(boardVO.getWriter_id());
		noticeVO.setSender_id(ADMIN_ID);
		noticeVO.setMessage(message);
		adminMapper.insertNoticeByAdmin(noticeVO);
	}
	
	@Transactional
	public void deleteNoticeByAdmin(long[] ids,String type) {
		
		if("comment".equals(type)) {
			List<CommentVO> commentList = adminMapper.commentListByAdmin(ids);
			for(CommentVO vo : commentList) {
				if(vo.getWriter_id() == -100 || vo.getWriter_id() == -1) {
					continue;
				}
				NotificationVO noticeVO = new NotificationVO();
				String message = vo.getWriter_name() + "님의 댓글이 관리자에 의해 삭제처리 되었습니다.";
				noticeVO.setBoard_id(null);
				noticeVO.setType("admin");
				noticeVO.setUser_id(vo.getWriter_id());
				noticeVO.setSender_id(ADMIN_ID);
				noticeVO.setMessage(message);
				adminMapper.insertNoticeByAdmin(noticeVO);
			}
		}
		
		if("board".equals(type)) {
			List<BoardVO> boardList = adminMapper.boardListByAdmin(ids);
			for(BoardVO vo : boardList) {
				if(vo.getWriter_id() == -100 || vo.getWriter_id() == -1) {
					continue;
				}
				NotificationVO noticeVO = new NotificationVO();
				String message = vo.getWriter_name() + "님의 게시글 \"" + vo.getTitle() + "\" 이 관리자에 의해 삭제되었습니다.";
				noticeVO.setBoard_id(null);
				noticeVO.setType("admin");
				noticeVO.setUser_id(vo.getWriter_id());
				noticeVO.setSender_id(ADMIN_ID);
				noticeVO.setMessage(message);
				adminMapper.insertNoticeByAdmin(noticeVO);
			}
		}
	}
	
	public List<MemberManagerVO> getMembersData(BaseSearchVO vo){
		return adminMapper.getMembersData(vo);
	}
	
	public int getMembersCount(BaseSearchVO vo) {
		return adminMapper.getMembersCount(vo);
	}
	
	
	@Transactional
	public int deleteIpByIds(long[] ids) {
	    return adminMapper.deleteIpByIds(ids);
	}
	
	public boolean isBlockedIp(String ip) {
		return adminMapper.isBlockedIp(ip);
	}
	
	@Transactional
	public void sendNotification(Map<String,Object> formData) {
		long user_id = Long.parseLong(formData.get("userId").toString());
		 String content = (String) formData.get("content");
		 NotificationVO vo = new NotificationVO();
		 vo.setUser_id(user_id);
		 String message = "관리자 알림: " + content;
		 vo.setMessage(message);
		 adminMapper.insertNoticeByAdmin(vo);
	}
}
