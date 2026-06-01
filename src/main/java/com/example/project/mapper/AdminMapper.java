package com.example.project.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.project.vo.AdminUserVO;
import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.IpVO;
import com.example.project.vo.MemberManagerVO;
import com.example.project.vo.NotificationVO;

@Mapper
public interface AdminMapper {

	public AdminUserVO findByAdminId(@Param("admin_id") String admin_id);
	
	public List<BoardVO> AllBoardList(@Param("vo") BaseSearchVO vo);
	
	public int allBoardListCount(@Param("vo") BaseSearchVO vo);
	
	public void insertNoticeByAdmin(@Param("vo") NotificationVO vo);
	
	public List<BoardVO> boardListByAdmin(@Param("ids") long[] ids);
	
	public List<CommentVO> commentListByAdmin(@Param("ids") long[] ids);
	
	public int IpListCount(@Param("vo") BaseSearchVO vo);
	
	public List<IpVO> getIpList(@Param("vo") BaseSearchVO vo);
	
	public int insertIp(@Param("vo") IpVO vo);
	
	public int updateIp(@Param("vo") IpVO vo);
	
	public int deleteIpByIds(@Param("ids") long[] ids);
	
	public IpVO getIpData(@Param("id") long id);
	
	public boolean isBlockedIp(@Param("ip") String ip);
	
	public List<MemberManagerVO> getMembersData(@Param("vo") BaseSearchVO vo);
	
	public int getMembersCount(@Param("vo") BaseSearchVO vo);
	
	public int suspendedAccount(@Param("ids")long[] ids);
	
	public int allCommentListCount(@Param("vo") BaseSearchVO vo);
	
	public List<CommentVO>  allCommentList(@Param("vo") BaseSearchVO vo);
	
}
