package com.example.project.vo;

import java.util.Collection;

import org.apache.ibatis.type.Alias;
import org.springframework.security.core.GrantedAuthority;

import lombok.Data;

@Data
@Alias("AdminUserVO")
public class AdminUserVO {
	  String admin_id;
	  String password;
	  String  role; 
	  int enabled;
}
