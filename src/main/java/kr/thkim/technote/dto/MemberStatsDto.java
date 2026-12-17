package kr.thkim.technote.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MemberStatsDto {
    private final long totalCount;
    private final long activeCount;
    private final long suspendedCount;
    private final long adminCount;
}
