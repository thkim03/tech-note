package kr.thkim.technote.dto;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.domain.Post;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BoardSummaryDto {
    private final Board board;
    private final long postCount;
    private final Post latestPost;
}
