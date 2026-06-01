package com.example.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.project.mapper.AdminMapper;
import com.example.project.vo.AdminUserVO;

@Service
public class userCustomDetailService implements UserDetailsService {
	
	@Autowired
	AdminMapper adminMapper;
	
	//@Autowired
	//private PasswordEncoder passwordEncoder;

	@Override
	public UserDetails loadUserByUsername(String username) {
		AdminUserVO user = adminMapper.findByAdminId(username);
		
		if(user == null) {
			throw new UsernameNotFoundException("아이디가 일치하지않습니다.");
		}
		 
		return User.builder().username(user.getAdmin_id()).password(user.getPassword()).authorities(user.getRole()).build();
	}
}
