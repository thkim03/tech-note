package kr.thkim.technote.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BoardForm {

    @NotBlank(message = "게시판 슬러그(URL 경로)를 입력해주세요.")
    @Size(min = 2, max = 40, message = "슬러그는 2~40자 사이로 입력해주세요.")
    @Pattern(regexp = "^[a-zA-Z0-9-]+$", message = "슬러그는 영문, 숫자, 하이픈(-)만 사용할 수 있습니다.")
    private String slug;

    @NotBlank(message = "게시판 이름을 입력해주세요.")
    @Size(min = 1, max = 40, message = "게시판 이름은 40자 이하로 입력해주세요.")
    private String name;

    @Size(max = 200, message = "설명은 200자 이하로 입력해주세요.")
    private String description;

    @Size(max = 16, message = "아이콘은 16자 이하로 입력해주세요.")
    private String icon = "📋";

    @Min(value = 0, message = "정렬 순서는 0 이상이어야 합니다.")
    @Max(value = 999, message = "정렬 순서는 999 이하이어야 합니다.")
    private int sortOrder = 10;

    private boolean adminOnly = false;
}
