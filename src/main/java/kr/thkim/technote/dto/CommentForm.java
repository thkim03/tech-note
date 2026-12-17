package kr.thkim.technote.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommentForm {

    @NotBlank(message = "댓글 내용을 입력해주세요.")
    @Size(max = 1000)
    private String content;
}
