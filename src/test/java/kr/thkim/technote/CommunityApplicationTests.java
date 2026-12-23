package kr.thkim.technote;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.domain.Member;
import kr.thkim.technote.domain.Post;
import kr.thkim.technote.repository.BoardRepository;
import kr.thkim.technote.repository.MemberRepository;
import kr.thkim.technote.repository.PostRepository;
import kr.thkim.technote.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommunityApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private PostRepository postRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void codeBlockProStaticAssetsAreAccessibleAndCspAllowsShiki() throws Exception {
        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".tn-header")));

        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("toggleTechNoteTheme")));

        mockMvc.perform(get("/css/code-block-pro.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".cbp-wrapper")));

        mockMvc.perform(get("/js/code-block-pro.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://esm.sh/shiki@3")));

        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/css/app.css")))
                .andExpect(header().string("Content-Security-Policy", containsString("https://esm.sh")))
                .andExpect(header().string("Content-Security-Policy", containsString("wasm-unsafe-eval")));
    }

    @Test
    @Transactional
    void postListDetailAndFormPagesRenderWithoutTemplateErrors() throws Exception {
        Member admin = memberRepository.findByUsername("admin").orElseThrow();
        Board board = boardRepository.findAll().stream().findFirst().orElseThrow();
        Post post = postRepository.save(Post.builder()
                .board(board)
                .member(admin)
                .title("Shiki 테스트 게시글")
                .content("```java title=\"Demo.java\" {1}\nSystem.out.println(\"hi\");\n```")
                .build());

        CustomUserDetails adminDetails = new CustomUserDetails(admin);

        mockMvc.perform(get("/posts").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Shiki 테스트 게시글")));

        mockMvc.perform(get("/posts/" + post.getId())
                        .header("Referer", "http://localhost/posts")
                        .with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("code-block-pro.js")))
                .andExpect(content().string(containsString("Shiki 테스트 게시글")));

        mockMvc.perform(get("/posts/new")
                        .header("Referer", "http://localhost/posts")
                        .with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("codeBlockOptionsPanel")))
                .andExpect(content().string(containsString("charCounter")));
    }
}
