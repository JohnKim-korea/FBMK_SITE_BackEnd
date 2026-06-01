package com.example.project.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.project.vo.ReactionVO;

@Mapper
public interface ReactionMapper {
	public ReactionVO r_find(@Param("board_id") long board_id, @Param("writer_id") long writer_id ,@Param("anonymous_id")String anonymous_id);

	public void r_insert(@Param("board_id") long board_id, @Param("writer_id") long writer_id, @Param("type") String type, @Param("title")String title , @Param("writer_name") String writer_name,@Param("anonymous_id")String anonymous_id);

	public void r_delete(@Param("board_id") long board_id, @Param("writer_id") long writer_id,@Param("anonymous_id")String anonymous_id);

	public void r_updateType(@Param("board_id") long board_id, @Param("writer_id") long writer_id, @Param("type") String type, @Param("title")String title,@Param("anonymous_id")String anonymous_id);
	
	public void deleteByBoardId(@Param("board_id") long board_id);
	
}
