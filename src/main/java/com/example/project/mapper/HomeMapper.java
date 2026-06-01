package com.example.project.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.example.project.vo.BoardVO;
import com.example.project.vo.Top18BoardVO;

@Mapper
public interface HomeMapper {
    // 인기 게시글 TOP 5
    public List<BoardVO> top5PopularBoard();

    // 최신 게시글 TOP 18
    public List<Top18BoardVO> top18LatestBoard();

    // 전체 회원 수
    public int getUserCount();

    // 전체 게시글 수
    public int getBoardCount();

    // 방문자 수 증가
    public void increaseVisitCount();

    // 오늘 방문자 수 조회
    public int getCountVistUser();
}
