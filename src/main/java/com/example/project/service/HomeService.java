package com.example.project.service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.project.mapper.HomeMapper;
import com.example.project.vo.BoardVO;
import com.example.project.vo.Top18BoardVO;

@Service
public class HomeService {

	@Autowired 
	private  HomeMapper homeMapper;

	// 인기 게시글 TOP 5
	public List<BoardVO> getTop5PopularBoard() {
	  return homeMapper.top5PopularBoard();
	}

	// 최신 게시글 TOP 18
	public List<Top18BoardVO> getTop18LatestBoard() {
	   List<Top18BoardVO> boardList =  homeMapper.top18LatestBoard();
	   boardList.forEach((top18Board) -> {
		   Matcher matcher = Pattern.compile("<img[^>]*src=[\"']([^\"']+)[\"']").matcher(top18Board.getContent());
		   if(matcher.find()) {
			   top18Board.setFirstImg(matcher.group(1));
		   }
	   });
	   return boardList;
	}

	// 전체 회원 수
	public int getUserCount() {
	   return homeMapper.getUserCount();
	}

	 // 전체 게시글 수
	 public int getBoardCount() {
	    return homeMapper.getBoardCount();
	 }

	 // 방문자 수 증가
	 @Transactional
	 public void increaseVisitCount() {
	     homeMapper.increaseVisitCount();
	 }

	 // 오늘 방문자 수 조회
	 public int getVisitCount() {
	    return homeMapper.getCountVistUser();
	 }
}
