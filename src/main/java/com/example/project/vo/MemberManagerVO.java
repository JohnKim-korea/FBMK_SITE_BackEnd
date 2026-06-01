package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import lombok.ToString;

@Data
@ToString
@Alias("MemberManagerVO")
public class MemberManagerVO {
	private Long id;
	private String email;
	private String writer_name;
	private String picture;
	private String role;
	private Timestamp create_day;
	private Timestamp update_day;
	private int is_read_count;
	private String loginStatus; //ACTIVE , BAN
	private String ip;
	private boolean loginState;
	private Timestamp create_at; // 로그인한 시간
}
