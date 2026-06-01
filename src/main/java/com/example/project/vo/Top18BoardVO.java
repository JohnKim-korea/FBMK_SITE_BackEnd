package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.micrometer.common.util.StringUtils;
import lombok.Data;

@Data
@Alias("Top18BoardVO")
public class Top18BoardVO {
	private long id;
	@JsonIgnore
	private long writer_id;
	private String writer_name;
	private String title;
	private String content;
	private String multimedia;
	private String content_search;
	private String firstImg;
	@JsonIgnore
	private String password;

	// password 가지고있는지 확인
	public boolean getHasPassword() {
		return StringUtils.isNotBlank(this.password);
	}
}
