package com.example.project.vo;
import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.micrometer.common.util.StringUtils;
import lombok.Data;

@Data
@Alias("BoardVO")
public class BoardVO extends BaseSearchVO{
	private long id;
	@JsonIgnore
	private long writer_id;
	private String writer_name;
	private String title;
	private String content;
	private Timestamp create_day;
	private Timestamp update_day;
	private int view_count;
	private String files;
	private int like_count;
	private int dislike_count;
	private String ip;
	private String content_search;
	@JsonIgnore
	private String password;
	@JsonIgnore
	private String file_password;
	
	// 좋아요 싫어요 active
	private boolean likeByMe = false;
	private boolean disLikeByMe = false;
	// 수정할때 필요
	private String oldContent;
	private String oldFiles;
	// 댓글 갯수
	private int comment_count;
	
	//password 가지고있는지 확인
	public boolean getHasPassword() {
	    return StringUtils.isNotBlank(this.password);
	}
	// 첨부파일 잠금상태
	public boolean getHasFilePassword() {
	    return StringUtils.isNotBlank(this.file_password);
	}
	// 프론트에서 roleUser  해당 게시물이 관리자가 작성했는지 아니면 사용자가 작성했는지 알수있는것
	public String getRoleUser() { 
		return this.writer_id == 0 ? "" : this.writer_id == -100 ? "Role_Admin" : "Role_user";
	}
}