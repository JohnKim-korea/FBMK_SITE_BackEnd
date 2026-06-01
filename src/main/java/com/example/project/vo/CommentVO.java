package com.example.project.vo;
import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import lombok.Data;

@Data
@Alias("CommentVO")
public class CommentVO extends BaseSearchVO{
	private long id;
	private long board_id;
	private long writer_id;
	private long parent_id; // 댓글의 댓글
	private String writer_name;
	private String ip;
	private String content;
	private Timestamp create_day;
	private String password;
	private boolean deleted;
	private Timestamp delete_at;
	
	private boolean child;
}
