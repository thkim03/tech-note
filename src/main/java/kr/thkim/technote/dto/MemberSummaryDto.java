package kr.thkim.technote.dto;

import kr.thkim.technote.domain.Member;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MemberSummaryDto {
    private final Member member;
    private final long postCount;
    private final long commentCount;
    private final long likeCount;
}
