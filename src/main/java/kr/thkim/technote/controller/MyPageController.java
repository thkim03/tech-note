package kr.thkim.technote.controller;

import kr.thkim.technote.domain.Comment;
import kr.thkim.technote.domain.Member;
import kr.thkim.technote.domain.Post;
import kr.thkim.technote.dto.PasswordChangeForm;
import kr.thkim.technote.dto.ProfileUpdateForm;
import kr.thkim.technote.security.CustomUserDetails;
import kr.thkim.technote.service.MemberService;
import kr.thkim.technote.service.PostService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mypage")
@RequiredArgsConstructor
public class MyPageController {

    private final PostService postService;
    private final MemberService memberService;
    private final HttpSessionSecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    @GetMapping
    public String myPage(@RequestParam(required = false, defaultValue = "posts") String tab,
                         @RequestParam(required = false, defaultValue = "0") int page,
                         @AuthenticationPrincipal CustomUserDetails userDetails,
                         Model model) {
        String username = userDetails.getUsername();
        Member member = memberService.findByUsername(username);
        String activeTab = switch (tab) {
            case "comments" -> "comments";
            case "profile" -> "profile";
            default -> "posts";
        };

        populateCommonModel(member, activeTab, page, model);

        if ("profile".equals(activeTab)) {
            ProfileUpdateForm profileForm = new ProfileUpdateForm();
            profileForm.setNickname(member.getNickname());
            profileForm.setEmail(member.getEmail());
            model.addAttribute("profileForm", profileForm);
            model.addAttribute("passwordForm", new PasswordChangeForm());
        }
        return "mypage/index";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                HttpServletRequest request,
                                HttpServletResponse response,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        String username = userDetails.getUsername();
        if (bindingResult.hasErrors()) {
            Member member = memberService.findByUsername(username);
            populateCommonModel(member, "profile", 0, model);
            model.addAttribute("passwordForm", new PasswordChangeForm());
            return "mypage/index";
        }
        try {
            Member updated = memberService.updateProfile(username, form);
            refreshAuthentication(updated, request, response);
            redirectAttributes.addFlashAttribute("successMessage", "프로필 정보가 수정되었습니다.");
            return "redirect:/mypage?tab=profile";
        } catch (IllegalArgumentException e) {
            bindingResult.reject("profileError", e.getMessage());
            Member member = memberService.findByUsername(username);
            populateCommonModel(member, "profile", 0, model);
            model.addAttribute("passwordForm", new PasswordChangeForm());
            return "mypage/index";
        }
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeForm form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 HttpServletRequest request,
                                 HttpServletResponse response,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        String username = userDetails.getUsername();
        if (bindingResult.hasErrors()) {
            Member member = memberService.findByUsername(username);
            populateCommonModel(member, "profile", 0, model);
            model.addAttribute("profileForm", createProfileForm(member));
            return "mypage/index";
        }
        try {
            memberService.changeOwnPassword(username, form);
            Member updated = memberService.findByUsername(username);
            refreshAuthentication(updated, request, response);
            redirectAttributes.addFlashAttribute("successMessage", "비밀번호가 변경되었습니다. 다른 기기의 세션은 자동으로 로그아웃됩니다.");
            return "redirect:/mypage?tab=profile";
        } catch (IllegalArgumentException e) {
            bindingResult.reject("passwordError", e.getMessage());
            Member member = memberService.findByUsername(username);
            populateCommonModel(member, "profile", 0, model);
            model.addAttribute("profileForm", createProfileForm(member));
            return "mypage/index";
        }
    }

    @PostMapping("/withdraw")
    public String withdraw(@RequestParam("currentPassword") String currentPassword,
                           @AuthenticationPrincipal CustomUserDetails userDetails,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           RedirectAttributes redirectAttributes) {
        try {
            memberService.withdraw(userDetails.getUsername(), currentPassword);
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            new SecurityContextLogoutHandler().logout(request, response, auth);
            return "redirect:/login?withdrawn=true";
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("withdrawError", e.getMessage());
            return "redirect:/mypage?tab=profile";
        }
    }

    @PostMapping("/comments/{commentId}/delete")
    public String deleteMyComment(@PathVariable Long commentId,
                                  @RequestParam(defaultValue = "0") int page,
                                  @AuthenticationPrincipal CustomUserDetails userDetails) {
        postService.deleteComment(null, commentId, userDetails.getUsername(), userDetails.isAdmin());
        return "redirect:/mypage?tab=comments&page=" + page;
    }

    private void populateCommonModel(Member member, String activeTab, int page, Model model) {
        String username = member.getUsername();

        if ("comments".equals(activeTab)) {
            Page<Comment> commentPage = postService.findMyComments(username, page);
            model.addAttribute("commentPage", commentPage);
            populatePagination(commentPage, model);
        } else if ("posts".equals(activeTab)) {
            Page<Post> postPage = postService.findMyPosts(username, page);
            model.addAttribute("postPage", postPage);
            populatePagination(postPage, model);
        } else {
            model.addAttribute("startPage", 0);
            model.addAttribute("endPage", 0);
        }

        model.addAttribute("member", member);
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("totalPostCount", postService.countMyPosts(username));
        model.addAttribute("totalCommentCount", postService.countMyComments(username));
    }

    private void populatePagination(Page<?> pageObj, Model model) {
        int totalPages = pageObj.getTotalPages();
        int currentPage = pageObj.getNumber();
        int blockSize = 5;
        int startPage = (currentPage / blockSize) * blockSize;
        int endPage = totalPages == 0 ? 0 : Math.min(startPage + blockSize - 1, totalPages - 1);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);
    }

    private ProfileUpdateForm createProfileForm(Member member) {
        ProfileUpdateForm form = new ProfileUpdateForm();
        form.setNickname(member.getNickname());
        form.setEmail(member.getEmail());
        return form;
    }

    private void refreshAuthentication(Member updated,
                                       HttpServletRequest request,
                                       HttpServletResponse response) {
        CustomUserDetails updatedPrincipal = new CustomUserDetails(updated);
        Authentication currentAuth = SecurityContextHolder.getContext().getAuthentication();
        Authentication newAuth = new UsernamePasswordAuthenticationToken(
                updatedPrincipal,
                currentAuth.getCredentials(),
                updatedPrincipal.getAuthorities()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(newAuth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
