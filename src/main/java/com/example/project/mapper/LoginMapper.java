package com.example.project.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.project.vo.BoardVO;
import com.example.project.vo.GoogleUserVO;
import com.example.project.vo.ReactionVO;
import com.example.project.vo.RefreshTokenVO;

@Mapper
public interface LoginMapper {
	
	public GoogleUserVO getUserVO(@Param("sub")String sub);
	
	public int insertUserInfo(@Param("userVO") GoogleUserVO vo);
	
	public RefreshTokenVO checkToken(@Param("user_id")String uuid);
	
	public void insertToken(@Param("vo") RefreshTokenVO vo);
	
	public int deleteTokenByUserId(@Param("user_pk")long user_pk);
	
	public void deleteToken (@Param("token")String refreshToken);
	
	public GoogleUserVO getUserVoByUserId(@Param("user_id") long userId);
	
	public void updateByUserIp(@Param("ip")String ip,@Param("user_id")String user_id);
	
	
	// 리액션 조회
    public List<ReactionVO> searchReaction(@Param("user_id") long userId);
    // 게시글 조회
    public List<BoardVO> getBoardListByUserId(@Param("user_id") long userId);
    // 게시글 유지 (작성자 변경)
    public void WithdrawalBoard(@Param("user_id") long userId);
    // 게시글 password들 null , files null
	public void removePasswordBykeepBoard(@Param("board_id") long board_id);
    // 리액션 작성자이름 탈퇴한 사용자
    public void updateReactionByboardId(@Param("board_id") long board_id);
    // 게시글 삭제
    public void WithdrawalBoardDelete(@Param("user_id") long userId);
    // 댓글 soft delete (자식 있음)
    public void WithdrawalCommentSoft(@Param("user_id") long userId);
    // 댓글 hard delete (자식 없음)
    public void WithdrawalCommentHard(@Param("user_id") long userId);
    // 좋아요 감소
    public void updateReactionLikeCount(@Param("board_id") long boardId);
    // 싫어요 감소
    public void updateReactionDisLikeCount(@Param("board_id") long boardId);
    // 리액션 삭제
    public void WithdrawalReaction(@Param("user_id") long userId);
    // 알림 삭제
    public void WithdrawalNotice(@Param("user_id") long userId);
    // 유저 삭제
    public void WithdrawalUser(@Param("user_id") long userId);
    // 게시판 존재여부
 	public boolean getBoardExist(@Param("user_id") long user_id);
 	// 계정 체크
 	public boolean checkSuspended(@Param("uuid")String uuid);
 	
 	
 	
 	// 이름 변경
 	public boolean checkName(@Param("name")String name);
 	public int updateNameByUser(@Param("update_name")String update_name, @Param("user_id")long user_id);
 	public int updateNameByComment(@Param("update_name")String update_name, @Param("user_id")long user_id);
 	public int updateNameByBoard(@Param("update_name")String update_name, @Param("user_id")long user_id);
	

}
