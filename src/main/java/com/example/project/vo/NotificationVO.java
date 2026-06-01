package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@Alias("NotificationVO")
public class NotificationVO {
	
	private Long id;
	private Long user_id;
	private String type;
	private Long board_id;
	private Long comment_id;
	private Long sender_id;
	private String message;
	private int is_read;
	private Timestamp create_day;

}
