package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import lombok.ToString;

@Data
@ToString
@Alias("GoogleUserVO")
public class GoogleUserVO {
	@JsonIgnore
	private Long id;
	@JsonIgnore //JSON 응답에서는 제외(프론트) , 자바내에선 존재함
	private String google_sub; // 구글 고유 식별자
	
	private String email;
	private String writer_name;
	private String picture;
	private String role;
	private Timestamp create_day;
	private Timestamp update_day;
	private int is_read_count;
	private String loginStatus; //ACTIVE , BAN
}
