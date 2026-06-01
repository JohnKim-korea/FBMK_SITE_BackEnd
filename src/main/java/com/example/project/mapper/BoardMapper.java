package com.example.project.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.project.vo.BaseSearchVO;
import com.example.project.vo.BoardVO;
import com.example.project.vo.CommentVO;
import com.example.project.vo.GoogleUserVO;
import com.example.project.vo.NotificationVO;
import com.example.project.vo.ReactionVO;

@Mapper // abstract 생략 가능
public interface BoardMapper {
	public int insertByFreeBoard(BoardVO vo);

	public List<BoardVO> boardList(BaseSearchVO vo);

	public List<BoardVO> myBoardList(@Param("vo") BaseSearchVO vo,@Param("writer_id") long writer_id);
	
	public int myTotalCount(@Param("vo") BaseSearchVO vo, @Param("writer_id") long writer_id);
	
	public int totalCount(BaseSearchVO vo);

	public int addViewCount(long id);

	public BoardVO getBoard(long id);
	
	public int updateBoard (@Param("vo") BoardVO vo,  @Param("removeMap") Map<String, Boolean> removeMap);
	
	public int deleteBoard (@Param("id") long id);
	
	// @param 은 마이바티스에 #{변수명}을 따라감
	void increaseLike(@Param("board_id") long board_id);

	void decreaseLike(@Param("board_id") long board_id);

	void increaseDislike(@Param("board_id") long board_id);

	void decreaseDislike(@Param("board_id") long board_id);

	public BoardVO findBoardWithReaction(@Param("board_id") long board_id, @Param("writer_id") long writer_id ,@Param("anonymous_id") String anonymous_id);
	
	//댓글
	public int insertComment(@Param("vo") CommentVO vo);
	
	public int deleteComment(@Param("comment_id") long comment_id);
	
	public String getPassword(@Param("comment_id") long comment_id);
	
	public List<CommentVO> getCommentList(@Param("vo") CommentVO vo);
	
	public int getTotalComment(@Param("vo") CommentVO vo);
	
	public List<CommentVO> getReplyComments(@Param("board_id") Long board_id , @Param("idList") List<Long> idList);
	
	public CommentVO getCommentById(@Param("comment_id") Long comment_id);
	
//	public int plusCommentCount(@Param("board_id") Long board_id);	
//	public int minusCommentCount(@Param("board_id") Long board_id);
	
	public int searchCommentPage(@Param("board_id")Long board_id , @Param("comment_id") Long comment_id );
	
	//마이페이지
	public GoogleUserVO getMyPage(@Param("user_id") Long user_id);
	
	//알림창
	public void max100Notification(@Param("user_id") Long user_id); // 자동삭제
	
	public int insertByNotice(@Param("vo") NotificationVO vo);
	
	public BoardVO getBoardByBoardId(@Param("board_id") Long board_id);
	
	public Long getWriterIdByCommentId(@Param("comment_id") Long comment_id);
	
	public List<NotificationVO> getNoticeList(@Param("user_id") Long user_id);
	
	public int searchPage(@Param("board_id") Long board_id, @Param("comment_id") Long comment_id);
	
	public boolean searchBoard(@Param("board_id") Long board_id);
	
	public void updateIsRead(@Param("id")Long id);
	
	public long getParentIdComment(@Param("id")long id);
	
	public int updateNoticeByUserId(@Param("user_id") long user_id);
	public void allDeleteNoticeByUserId(@Param("user_id") long user_id);
	
	public List<NotificationVO> getNoticeListByUserId(@Param("user_id") long user_id);
	
	public int myCommentTotalCount(@Param("vo") CommentVO vo);
	
	public List<CommentVO> myCommentList(@Param("vo") CommentVO vo);
	
	public CommentVO getCommentWithChild(@Param("id") long id);
	
	public int commentUpdateDelete(@Param("id")long id);
	
	public int deleteCommentList(@Param("id")long id);
	public int allDeleteComment(@Param("id")long id);
	
	public int deleteReactionList(@Param("reaction_id")long reaction_id);
	public ReactionVO getReactionData(@Param("reaction_id")long reaction_id);
	public int updateReactionByBoardId(@Param("board_id") long id, @Param("title") String title);
	
	//public boolean hasOtherUser(@Param("comment_id") long comment_id);
	
	public int myReactionTotalCount(@Param("vo")ReactionVO vo);
	public List<ReactionVO> myReactionList(@Param("vo")ReactionVO vo);
	
	public void updateNoticeReadByboardId(@Param("board_id") long board_id);
	
	public String getBoardFilePassword(@Param("board_id")long board_id);
	public Boolean checkAdminByBoardId(@Param("board_id")long board_id);
	public long checkWriter(@Param("board_id")long board_id);
	public String getBoardPassword(@Param("board_id")long board_id);
	
	//스케줄러
	public void deleteReplyComment7day();
	public int softDeleteAnjelOldParentComments30days();
	public int softDeleteUserOldParentComments180days();
	public int deleteOldParentComments1day();
	public int deleteOldChildComments7day();
	public int deleteOldParentComments7day();
	public void initVistCount();
	
	
}
