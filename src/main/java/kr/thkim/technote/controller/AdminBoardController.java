package kr.thkim.technote.controller;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.dto.BoardForm;
import kr.thkim.technote.exception.ResourceNotFoundException;
import kr.thkim.technote.security.CustomUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import kr.thkim.technote.service.BoardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequestMapping("/admin/boards")
@RequiredArgsConstructor
public class AdminBoardController {

    private final BoardService boardService;

    @GetMapping
    public String manage(Model model) {
        populateModel(model, new BoardForm(), null);
        return "admin/boards";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("boardForm") BoardForm form,
                         BindingResult bindingResult,
                         @AuthenticationPrincipal CustomUserDetails adminUser,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateModel(model, form, null);
            return "admin/boards";
        }
        try {
            Long boardId = boardService.createBoard(form);
            log.info("[AUDIT] action=BOARD_CREATE actor={} boardId={} slug={} name={} adminOnly={}",
                    adminUser.getUsername(), boardId, form.getSlug(), form.getName(), form.isAdminOnly());
            redirectAttributes.addFlashAttribute("successMessage", "'" + form.getName() + "' 게시판이 추가되었습니다.");
            return "redirect:/admin/boards";
        } catch (IllegalArgumentException e) {
            bindingResult.reject("boardError", e.getMessage());
            populateModel(model, form, null);
            return "admin/boards";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Board board;
        try {
            board = boardService.findById(id);
        } catch (ResourceNotFoundException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/boards";
        }

        BoardForm form = new BoardForm();
        form.setSlug(board.getSlug());
        form.setName(board.getName());
        form.setDescription(board.getDescription());
        form.setIcon(board.getIcon());
        form.setSortOrder(board.getSortOrder());
        form.setAdminOnly(board.isAdminOnly());

        populateModel(model, form, board);
        return "admin/boards";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Long id,
                       @Valid @ModelAttribute("boardForm") BoardForm form,
                       BindingResult bindingResult,
                       @AuthenticationPrincipal CustomUserDetails adminUser,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        Board board;
        try {
            board = boardService.findById(id);
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/boards";
        }
        if (bindingResult.hasErrors()) {
            populateModel(model, form, board);
            return "admin/boards";
        }
        try {
            boardService.updateBoard(id, form);
            log.info("[AUDIT] action=BOARD_UPDATE actor={} boardId={} slug={} name={} adminOnly={}",
                    adminUser.getUsername(), id, form.getSlug(), form.getName(), form.isAdminOnly());
            redirectAttributes.addFlashAttribute("successMessage", "'" + form.getName() + "' 게시판이 수정되었습니다.");
            return "redirect:/admin/boards";
        } catch (IllegalArgumentException e) {
            bindingResult.reject("boardError", e.getMessage());
            populateModel(model, form, board);
            return "admin/boards";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails adminUser,
                         RedirectAttributes redirectAttributes) {
        try {
            boardService.deleteBoard(id);
            log.info("[AUDIT] action=BOARD_DELETE actor={} boardId={}", adminUser.getUsername(), id);
            redirectAttributes.addFlashAttribute("successMessage", "게시판이 삭제되었습니다.");
        } catch (ResourceNotFoundException | IllegalStateException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/boards";
    }

    private void populateModel(Model model, BoardForm form, Board editingBoard) {
        model.addAttribute("boardSummaries", boardService.findBoardSummaries());
        model.addAttribute("boardForm", form);
        model.addAttribute("editingBoard", editingBoard);
    }
}
