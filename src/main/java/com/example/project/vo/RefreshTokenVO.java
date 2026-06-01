package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import lombok.Data;

@Data
@Alias("RefreshTokenVO")
public class RefreshTokenVO {
	private String id;
	private String user_id; // uuid
	private String token; //refresh_token
	private Timestamp expiry_date;
	private long user_pk; // 유저테이블 pk
	private String ip;
	private Timestamp create_at; // 로그인 한 시간
}
