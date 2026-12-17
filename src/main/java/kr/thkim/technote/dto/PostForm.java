package kr.thkim.technote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PostForm {

    @NotBlank(message = "게시판을 선택해주세요.")
    private String boardSlug;

    @NotBlank(message = "제목을 입력해주세요.")
    @Size(max = 150, message = "제목은 150자 이하로 입력해주세요.")
    private String title;

    @NotBlank(message = "내용을 입력해주세요.")
    @Size(max = 50000, message = "내용은 50,000자 이하로 입력해주세요.")
    private String content;

    @Size(max = 200, message = "해시태그는 전체 200자 이하로 입력해주세요.")
    private String tagsInput;
}
