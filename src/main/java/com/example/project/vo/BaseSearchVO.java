package com.example.project.vo;

import org.apache.ibatis.type.Alias;

import lombok.Data;

@Data
@Alias("BaseSearchVO")
public class BaseSearchVO {
	private int page = 1; // 현재 페이지의 값
	private int pageSize = 10; // 페이지당 보여줄갯수
	private int totalCount = 0; // 전체 데이터갯수
	private String q = ""; // 검색 텍스트
	private String qw = ""; // 검색 구분
	private String order = ""; // 댓글순 , 좋아요순, 최신순
	
	private String filter = ""; // 좋아요 & 싫어요 
	private boolean notice = false; // 공지사항글 제외 여부
	
	public int getStartIndex() { // 잘라낼 페이지의 수
		int safedPage = page <=0 ? 1 : page; // 사용자가 주소창에 page=0 으로 만들수도있으니까
		return (safedPage-1) * pageSize;
	}
	
	public int getTotalPage() { // 전체 페이지
		if(totalCount == 0) return 0;
		return (int) Math.ceil((double) totalCount / pageSize); 
	}
	
	public void checkPage() { //page가 totalPage를 안넘기게 막아줌
	    int totalPage = getTotalPage();
	    if (this.page > totalPage && totalPage > 0) {
	    	this.page = totalPage;
	    }
	}
	
}
