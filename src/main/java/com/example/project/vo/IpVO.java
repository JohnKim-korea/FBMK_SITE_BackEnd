package com.example.project.vo;

import java.sql.Timestamp;

import org.apache.ibatis.type.Alias;

import lombok.Data;

@Data
@Alias("IpVO")
public class IpVO {
	  private Long id;              // PK
	  private String title;         // 제목
	  private String name;          // 차단할 이름
	  private String content;       // 차단 사유
	  private String ip;            // 차단 IP
	  private Timestamp create_day; // 등록일
}
