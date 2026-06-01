package com.example.project.configs;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.project.service.BoardService;

@Component
public class CommentScheduler {

	private final BoardService boardService;
	
	public CommentScheduler (BoardService boardService) {
		this.boardService = boardService;
	}
	
	
	@Scheduled(cron = "0 0 3 * * *")
	public void deleteSchedulers() {
		boardService.deleteScheduler();
	}
}
