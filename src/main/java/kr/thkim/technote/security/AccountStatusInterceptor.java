package kr.thkim.technote.security;

import kr.thkim.technote.domain.Member;
import kr.thkim.technote.repository.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Objects;

@Component
@RequiredArgsConstructor
public class AccountStatusInterceptor implements HandlerInterceptor {

    private final MemberRepository memberRepository;
    private final HttpSessionSecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails userDetails)) {
            return true;
        }

        Member latest = memberRepository.findById(userDetails.getMemberId()).orElse(null);
        if (latest == null) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
            response.sendRedirect(request.getContextPath() + "/login?error=deleted");
            return false;
        }

        if (latest.isSuspended()) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
            response.sendRedirect(request.getContextPath() + "/login?error=suspended");
            return false;
        }

        if (latest.getPasswordVersion() != userDetails.getPasswordVersion()) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
            response.sendRedirect(request.getContextPath() + "/login?error=password_changed");
            return false;
        }

        Member current = userDetails.getMember();
        boolean changed = !Objects.equals(current.getRole(), latest.getRole())
                || !Objects.equals(current.getNickname(), latest.getNickname())
                || !Objects.equals(current.getEmail(), latest.getEmail());

        if (changed) {
            CustomUserDetails refreshed = new CustomUserDetails(latest);
            Authentication newAuth = new UsernamePasswordAuthenticationToken(
                    refreshed,
                    auth.getCredentials(),
                    refreshed.getAuthorities()
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(newAuth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);
        }

        return true;
    }
}
