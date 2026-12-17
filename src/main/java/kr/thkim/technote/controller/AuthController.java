package kr.thkim.technote.controller;

import kr.thkim.technote.dto.SignupForm;
import kr.thkim.technote.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final MemberService memberService;

    @GetMapping("/login")
    public String loginForm(@RequestParam(required = false) String error, Model model) {
        if (error != null) {
            String message = switch (error) {
                case "suspended" -> "이용이 정지된 계정입니다. 관리자에게 문의해주세요.";
                case "deleted" -> "탈퇴하거나 삭제된 계정입니다.";
                case "password_changed" -> "비밀번호가 변경되었습니다. 새 비밀번호로 다시 로그인해주세요.";
                case "too_many_attempts" -> "로그인 시도가 너무 많습니다. 5분 후 다시 시도해주세요.";
                case "expired" -> "다른 기기에서 로그인하여 세션이 만료되었습니다. 다시 로그인해주세요.";
                default -> "아이디 또는 비밀번호가 올바르지 않거나 이용이 제한된 계정입니다.";
            };
            model.addAttribute("loginError", message);
        }
        return "auth/login";
    }

    @GetMapping("/signup")
    public String signupForm(Model model) {
        model.addAttribute("signupForm", new SignupForm());
        return "auth/signup";
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute("signupForm") SignupForm form,
                         BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "auth/signup";
        }
        try {
            memberService.register(form);
        } catch (IllegalArgumentException e) {
            bindingResult.reject("signupError", e.getMessage());
            return "auth/signup";
        }
        return "redirect:/login?signupSuccess=true";
    }
}
