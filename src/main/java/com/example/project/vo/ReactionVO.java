package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;

@Data
@Alias("ReactionVO")
public class ReactionVO extends BaseSearchVO{
	private long id;
	private long board_id;
	@JsonIgnore
	private long writer_id;
	private String type;
	private Timestamp create_day; 
	private String title;
	private String writer_name;
	private String anonymous_id;
}
