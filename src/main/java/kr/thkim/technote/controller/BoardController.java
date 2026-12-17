package kr.thkim.technote.controller;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.exception.ResourceNotFoundException;
import kr.thkim.technote.service.BoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;
    private final PostController postController;

    @GetMapping
    public String boardDirectory(Model model) {
        model.addAttribute("boardSummaries", boardService.findBoardSummaries());
        return "boards/index";
    }

    @GetMapping("/{slug}")
    public String boardPosts(@PathVariable String slug,
                             @RequestParam(required = false, defaultValue = "") String tag,
                             @RequestParam(required = false, defaultValue = "") String keyword,
                             @RequestParam(required = false, defaultValue = "latest") String sort,
                             @RequestParam(required = false, defaultValue = "0") int page,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        Board board;
        try {
            board = boardService.findBySlug(slug);
        } catch (ResourceNotFoundException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/boards";
        }
        postController.populatePostListModel(board, tag, keyword, sort, page, model);
        return "posts/list";
    }
}
