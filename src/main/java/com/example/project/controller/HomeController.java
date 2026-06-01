package com.example.project.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.project.service.HomeService;
import com.example.project.vo.BoardVO;
import com.example.project.vo.Top18BoardVO;

@RestController
@RequestMapping("/api/home")
public class HomeController {
	
	@Autowired
	HomeService homeService;
	
	@GetMapping("/getHomeAllData")
	public Map<String,Object> getHomeAllData(){
		List<BoardVO> top5List = homeService.getTop5PopularBoard();
		List<Top18BoardVO> top18List = homeService.getTop18LatestBoard();
		return Map.of("top5List",top5List,
					  "top18List",top18List);
	}
	
	@PostMapping("/increaseVistCount")
	public void increaseVistCount () {
		homeService.increaseVisitCount();
	}
	
	@GetMapping("/getAllCount")
	public Map<String,Object> getAllCount(){
		int userCount = homeService.getUserCount();
		int visitCount = homeService.getVisitCount();
		int boardCount = homeService.getBoardCount();
		
		return Map.of(
				  "userCount",userCount,
				  "visitCount",visitCount,
				  "boardCount",boardCount
				  );
	}

}
