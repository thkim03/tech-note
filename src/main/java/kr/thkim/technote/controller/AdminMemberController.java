package kr.thkim.technote.controller;

import kr.thkim.technote.domain.MemberStatus;
import kr.thkim.technote.dto.AdminMemberCreateForm;
import kr.thkim.technote.dto.MemberSummaryDto;
import kr.thkim.technote.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import kr.thkim.technote.security.CustomUserDetails;
import kr.thkim.technote.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequestMapping("/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;

    @GetMapping
    public String list(@RequestParam(required = false, defaultValue = "") String keyword,
                       @RequestParam(required = false, defaultValue = "") String role,
                       @RequestParam(required = false, defaultValue = "") String status,
                       @RequestParam(required = false, defaultValue = "0") int page,
                       Model model) {
        populateListModel(keyword, role, status, page, new AdminMemberCreateForm(), false, model);
        return "admin/members";
    }

    @PostMapping
    public String createMember(@Valid @ModelAttribute("createForm") AdminMemberCreateForm form,
                               BindingResult bindingResult,
                               @AuthenticationPrincipal CustomUserDetails adminUser,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateListModel("", "", "", 0, form, true, model);
            return "admin/members";
        }
        try {
            Long createdId = memberService.createByAdmin(form);
            log.info("[AUDIT] action=MEMBER_CREATE actor={} targetId={} username={} role={}",
                    adminUser.getUsername(), createdId, form.getUsername(), form.getRole());
            redirectAttributes.addFlashAttribute("successMessage",
                    "'" + form.getNickname() + "(@" + form.getUsername() + ")' 회원이 등록되었습니다.");
            return "redirect:/admin/members";
        } catch (IllegalArgumentException e) {
            bindingResult.reject("createError", e.getMessage());
            populateListModel("", "", "", 0, form, true, model);
            return "admin/members";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id,
                         @RequestParam(required = false, defaultValue = "0") int postPage,
                         @RequestParam(required = false, defaultValue = "0") int commentPage,
                         @AuthenticationPrincipal CustomUserDetails adminUser,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        try {
            MemberSummaryDto summary = memberService.getMemberSummary(id);
            model.addAttribute("summary", summary);
            model.addAttribute("member", summary.getMember());
            model.addAttribute("posts", memberService.findMemberPosts(id, postPage));
            model.addAttribute("comments", memberService.findMemberComments(id, commentPage));
            model.addAttribute("currentAdminUsername", adminUser.getUsername());
            return "admin/member-detail";
        } catch (ResourceNotFoundException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/members";
        }
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam("role") String role,
                             @RequestParam(value = "redirectTo", defaultValue = "detail") String redirectTo,
                             @AuthenticationPrincipal CustomUserDetails adminUser,
                             RedirectAttributes redirectAttributes) {
        try {
            memberService.changeRole(id, role, adminUser.getUsername());
            log.info("[AUDIT] action=MEMBER_ROLE_CHANGE actor={} targetId={} newRole={}",
                    adminUser.getUsername(), id, role);
            String roleLabel = "ROLE_ADMIN".equals(role) ? "관리자" : "일반 회원";
            redirectAttributes.addFlashAttribute("successMessage", "회원 권한이 '" + roleLabel + "'(으)로 변경되었습니다.");
        } catch (ResourceNotFoundException | IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "list".equals(redirectTo) ? "redirect:/admin/members" : "redirect:/admin/members/" + id;
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @RequestParam("status") String statusParam,
                               @RequestParam(value = "reason", required = false, defaultValue = "") String reason,
                               @RequestParam(value = "redirectTo", defaultValue = "detail") String redirectTo,
                               @AuthenticationPrincipal CustomUserDetails adminUser,
                               RedirectAttributes redirectAttributes) {
        MemberStatus newStatus = parseStatus(statusParam);
        if (newStatus == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "올바르지 않은 상태 값입니다.");
            return "list".equals(redirectTo) ? "redirect:/admin/members" : "redirect:/admin/members/" + id;
        }
        try {
            memberService.changeStatus(id, newStatus, reason, adminUser.getUsername());
            log.info("[AUDIT] action=MEMBER_STATUS_CHANGE actor={} targetId={} status={} reason={}",
                    adminUser.getUsername(), id, newStatus, reason);
            String msg = newStatus == MemberStatus.SUSPENDED
                    ? "계정이 정지되었습니다. 해당 회원의 로그인과 진행 중 세션이 차단됩니다."
                    : "계정 정지가 해제되어 정상 상태로 복구되었습니다.";
            redirectAttributes.addFlashAttribute("successMessage", msg);
        } catch (ResourceNotFoundException | IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "list".equals(redirectTo) ? "redirect:/admin/members" : "redirect:/admin/members/" + id;
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id,
                                @RequestParam("newPassword") String newPassword,
                                @AuthenticationPrincipal CustomUserDetails adminUser,
                                RedirectAttributes redirectAttributes) {
        try {
            memberService.resetPasswordByAdmin(id, newPassword);
            log.info("[AUDIT] action=MEMBER_PASSWORD_RESET actor={} targetId={}",
                    adminUser.getUsername(), id);
            redirectAttributes.addFlashAttribute("successMessage", "비밀번호가 성공적으로 초기화되었습니다. (기존 세션 만료)");
        } catch (ResourceNotFoundException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/members/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteMember(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails adminUser,
                               RedirectAttributes redirectAttributes) {
        try {
            memberService.deleteByAdmin(id, adminUser.getUsername());
            log.info("[AUDIT] action=MEMBER_DELETE actor={} targetId={}",
                    adminUser.getUsername(), id);
            redirectAttributes.addFlashAttribute("successMessage", "회원 계정 및 관련 게시글·댓글·추천 데이터가 삭제되었습니다.");
            return "redirect:/admin/members";
        } catch (ResourceNotFoundException | IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/members/" + id;
        }
    }

    private void populateListModel(String keyword,
                                   String role,
                                   String statusParam,
                                   int page,
                                   AdminMemberCreateForm createForm,
                                   boolean showCreateForm,
                                   Model model) {
        MemberStatus status = parseStatus(statusParam);
        Page<MemberSummaryDto> memberPage = memberService.findMemberSummaries(keyword, role, status, page);

        int totalPages = memberPage.getTotalPages();
        int currentPage = memberPage.getNumber();
        int blockSize = 5;
        int startPage = (currentPage / blockSize) * blockSize;
        int endPage = totalPages == 0 ? 0 : Math.min(startPage + blockSize - 1, totalPages - 1);

        model.addAttribute("stats", memberService.getMemberStats());
        model.addAttribute("memberPage", memberPage);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedStatus", status != null ? status.name() : "");
        model.addAttribute("createForm", createForm);
        model.addAttribute("showCreateForm", showCreateForm);
    }

    private MemberStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return MemberStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
