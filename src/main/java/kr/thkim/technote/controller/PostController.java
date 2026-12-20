package kr.thkim.technote.controller;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.domain.Post;
import kr.thkim.technote.dto.CommentForm;
import kr.thkim.technote.dto.PostForm;
import kr.thkim.technote.security.CustomUserDetails;
import kr.thkim.technote.service.BoardService;
import kr.thkim.technote.service.PostService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final BoardService boardService;

    @GetMapping("/")
    public String home() {
        return "redirect:/posts";
    }

    @GetMapping("/posts")
    public String list(@RequestParam(required = false, defaultValue = "") String board,
                       @RequestParam(required = false, defaultValue = "") String category,
                       @RequestParam(required = false, defaultValue = "") String tag,
                       @RequestParam(required = false, defaultValue = "") String keyword,
                       @RequestParam(required = false, defaultValue = "latest") String sort,
                       @RequestParam(required = false, defaultValue = "0") int page,
                       Model model) {
        Board selectedBoard = resolveSelectedBoard(board, category);
        populatePostListModel(selectedBoard, tag, keyword, sort, page, model);
        return "posts/list";
    }

    public void populatePostListModel(Board selectedBoard,
                                      String tag,
                                      String keyword,
                                      String sort,
                                      int page,
                                      Model model) {
        String selectedBoardSlug = selectedBoard != null ? selectedBoard.getSlug() : "";
        String cleanTag = tag == null ? "" : tag.trim().replaceAll("^#+", "");

        Page<Post> postPage = postService.findPosts(selectedBoardSlug, "", cleanTag, keyword, sort, page);

        int totalPages = postPage.getTotalPages();
        int currentPage = postPage.getNumber();
        int blockSize = 5;
        int startPage = (currentPage / blockSize) * blockSize;
        int endPage = totalPages == 0 ? 0 : Math.min(startPage + blockSize - 1, totalPages - 1);

        model.addAttribute("postPage", postPage);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);
        model.addAttribute("boards", boardService.findAllBoards());
        model.addAttribute("selectedBoard", selectedBoard);
        model.addAttribute("selectedBoardSlug", selectedBoardSlug);
        model.addAttribute("popularTags", postService.findPopularTags(10));
        model.addAttribute("selectedTag", cleanTag);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sort", sort);
    }

    private Board resolveSelectedBoard(String boardSlug, String categoryName) {
        Optional<Board> bySlug = boardService.findOptionalBySlug(boardSlug);
        if (bySlug.isPresent()) {
            return bySlug.get();
        }
        return boardService.findOptionalByName(categoryName).orElse(null);
    }

    @GetMapping("/posts/{id}")
    public String detail(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails userDetails,
                         HttpServletRequest request,
                         Model model) {
        // 비로그인 상태에서 하단 CSRF 토큰 폼 렌더링 전 세션을 미리 생성하여 IllegalStateException 방지
        request.getSession(true);
        Post post = postService.getPostAndIncreaseView(id);
        boolean isLiked = userDetails != null && postService.hasLikedPost(id, userDetails.getUsername());

        model.addAttribute("post", post);
        model.addAttribute("isLiked", isLiked);
        model.addAttribute("commentForm", new CommentForm());
        return "posts/detail";
    }

    @GetMapping("/posts/new")
    public String createForm(@RequestParam(required = false, defaultValue = "") String board,
                             @AuthenticationPrincipal CustomUserDetails userDetails,
                             Model model) {
        boolean isAdmin = isAdmin(userDetails);
        List<Board> writableBoards = boardService.findWritableBoards(isAdmin);

        PostForm form = new PostForm();
        Optional<Board> requested = boardService.findOptionalBySlug(board);
        if (requested.isPresent() && (!requested.get().isAdminOnly() || isAdmin)) {
            form.setBoardSlug(requested.get().getSlug());
        } else if (!writableBoards.isEmpty()) {
            form.setBoardSlug(writableBoards.get(0).getSlug());
        }

        model.addAttribute("postForm", form);
        model.addAttribute("boards", writableBoards);
        model.addAttribute("pageTitle", "새 게시글 작성");
        model.addAttribute("actionUrl", "/posts");
        return "posts/form";
    }

    @PostMapping("/posts")
    public String create(@Valid @ModelAttribute("postForm") PostForm form,
                         BindingResult bindingResult,
                         @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                         @AuthenticationPrincipal CustomUserDetails userDetails,
                         Model model) {
        boolean isAdmin = isAdmin(userDetails);
        if (bindingResult.hasErrors()) {
            model.addAttribute("boards", boardService.findWritableBoards(isAdmin));
            model.addAttribute("pageTitle", "새 게시글 작성");
            model.addAttribute("actionUrl", "/posts");
            return "posts/form";
        }
        try {
            Long postId = postService.createPost(form, imageFile, userDetails.getUsername(), isAdmin);
            return "redirect:/posts/" + postId;
        } catch (IllegalArgumentException e) {
            model.addAttribute("uploadError", e.getMessage());
            model.addAttribute("boards", boardService.findWritableBoards(isAdmin));
            model.addAttribute("pageTitle", "새 게시글 작성");
            model.addAttribute("actionUrl", "/posts");
            return "posts/form";
        }
    }

    @GetMapping("/posts/{id}/edit")
    public String editForm(@PathVariable Long id,
                           @AuthenticationPrincipal CustomUserDetails userDetails,
                           Model model) {
        Post post = postService.findById(id);
        postService.validatePostOwner(post, userDetails.getUsername());
        boolean isAdmin = isAdmin(userDetails);

        PostForm form = new PostForm();
        form.setBoardSlug(post.getBoard().getSlug());
        form.setTitle(post.getTitle());
        form.setContent(post.getContent());
        form.setTagsInput(post.getPostTags().stream()
                .map(pt -> "#" + pt.getTag().getName())
                .collect(Collectors.joining(" ")));

        model.addAttribute("postForm", form);
        model.addAttribute("existingImageUrl", post.getImageUrl());
        model.addAttribute("existingFileName", post.getOriginalFileName());
        model.addAttribute("boards", boardService.findWritableBoards(isAdmin));
        model.addAttribute("pageTitle", "게시글 수정");
        model.addAttribute("actionUrl", "/posts/" + id + "/edit");
        return "posts/form";
    }

    @PostMapping("/posts/{id}/edit")
    public String edit(@PathVariable Long id,
                       @Valid @ModelAttribute("postForm") PostForm form,
                       BindingResult bindingResult,
                       @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                       @RequestParam(value = "removeImage", defaultValue = "false") boolean removeImage,
                       @AuthenticationPrincipal CustomUserDetails userDetails,
                       Model model) {
        boolean isAdmin = isAdmin(userDetails);
        if (bindingResult.hasErrors()) {
            Post post = postService.findById(id);
            model.addAttribute("existingImageUrl", post.getImageUrl());
            model.addAttribute("existingFileName", post.getOriginalFileName());
            model.addAttribute("boards", boardService.findWritableBoards(isAdmin));
            model.addAttribute("pageTitle", "게시글 수정");
            model.addAttribute("actionUrl", "/posts/" + id + "/edit");
            return "posts/form";
        }
        try {
            postService.updatePost(id, form, imageFile, removeImage, userDetails.getUsername(), isAdmin);
            return "redirect:/posts/" + id;
        } catch (IllegalArgumentException e) {
            Post post = postService.findById(id);
            model.addAttribute("uploadError", e.getMessage());
            model.addAttribute("existingImageUrl", post.getImageUrl());
            model.addAttribute("existingFileName", post.getOriginalFileName());
            model.addAttribute("boards", boardService.findWritableBoards(isAdmin));
            model.addAttribute("pageTitle", "게시글 수정");
            model.addAttribute("actionUrl", "/posts/" + id + "/edit");
            return "posts/form";
        }
    }

    @PostMapping("/posts/{id}/delete")
    public String delete(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails userDetails) {
        postService.deletePost(id, userDetails.getUsername(), isAdmin(userDetails));
        return "redirect:/posts";
    }

    @PostMapping("/posts/{id}/like")
    public String like(@PathVariable Long id,
                       @AuthenticationPrincipal CustomUserDetails userDetails) {
        postService.toggleLike(id, userDetails.getUsername());
        return "redirect:/posts/" + id;
    }

    @PostMapping("/posts/{postId}/comments")
    public String addComment(@PathVariable Long postId,
                             @Valid @ModelAttribute("commentForm") CommentForm form,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (!bindingResult.hasErrors()) {
            postService.addComment(postId, form, userDetails.getUsername());
        }
        return "redirect:/posts/" + postId;
    }

    @PostMapping("/posts/{postId}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable Long postId,
                                @PathVariable Long commentId,
                                @AuthenticationPrincipal CustomUserDetails userDetails) {
        postService.deleteComment(postId, commentId, userDetails.getUsername(), isAdmin(userDetails));
        return "redirect:/posts/" + postId;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(AccessDeniedException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/posts";
    }

    private boolean isAdmin(CustomUserDetails userDetails) {
        return userDetails != null && userDetails.isAdmin();
    }
}
