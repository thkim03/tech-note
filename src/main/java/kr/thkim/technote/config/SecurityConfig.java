package kr.thkim.technote.config;

import kr.thkim.technote.security.LoginAttemptService;
import kr.thkim.technote.security.LoginRateLimitFilter;
import kr.thkim.technote.service.MemberService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public AuthenticationSuccessHandler customSuccessHandler(LoginAttemptService loginAttemptService,
                                                             MemberService memberService) {
        return (request, response, authentication) -> {
            String ip = request.getRemoteAddr();
            String username = authentication.getName();
            loginAttemptService.recordSuccess(ip, username);
            memberService.recordLastLogin(username);
            response.sendRedirect(request.getContextPath() + "/posts");
        };
    }

    @Bean
    public AuthenticationFailureHandler customFailureHandler(LoginAttemptService loginAttemptService) {
        return (request, response, exception) -> {
            String ip = request.getRemoteAddr();
            String username = request.getParameter("username");
            loginAttemptService.recordFailure(ip, username);

            // 미인증 로그인 시도 시 계정 존재/정지 여부가 노출되지 않도록 통합 오류 코드 사용
            String errorParam = loginAttemptService.isBlocked(ip, username) ? "too_many_attempts" : "invalid";
            response.sendRedirect(request.getContextPath() + "/login?error=" + errorParam);
        };
    }

    @Bean
    public AccessDeniedHandler customAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/error").forward(request, response);
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           LoginAttemptService loginAttemptService,
                                           AuthenticationSuccessHandler customSuccessHandler,
                                           AuthenticationFailureHandler customFailureHandler,
                                           AccessDeniedHandler customAccessDeniedHandler) throws Exception {
        http
            .addFilterBefore(new LoginRateLimitFilter(loginAttemptService), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/posts",
                    "/posts/{id:[0-9]+}",
                    "/boards",
                    "/boards/{slug:[a-zA-Z0-9-]+}",
                    "/login",
                    "/signup",
                    "/error",
                    "/uploads/**",
                    "/css/**",
                    "/js/**",
                    "/myip",
                    "/myip/raw",
                    "/tools"
                ).permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(login -> login
                .loginPage("/login")
                .successHandler(customSuccessHandler)
                .failureHandler(customFailureHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/posts")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
            )
            .sessionManagement(session -> session
                .sessionFixation(sf -> sf.changeSessionId())
                .maximumSessions(3)
                .maxSessionsPreventsLogin(false)
                .expiredUrl("/login?error=expired")
            )
            .exceptionHandling(ex -> ex
                .accessDeniedHandler(customAccessDeniedHandler)
            )
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(Customizer.withDefaults())
                .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentSecurityPolicy(csp -> csp
                    .policyDirectives(
                        "default-src 'self'; " +
                        "script-src 'self' 'unsafe-inline' 'wasm-unsafe-eval' https://cdn.tailwindcss.com https://esm.sh; " +
                        "style-src 'self' 'unsafe-inline'; " +
                        "connect-src 'self' https://esm.sh; " +
                        "img-src 'self' data: blob:; " +
                        "font-src 'self' data:; " +
                        "frame-ancestors 'none'; " +
                        "base-uri 'self'; " +
                        "form-action 'self';"
                    )
                )
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                .addHeaderWriter(new StaticHeadersWriter("X-XSS-Protection", "1; mode=block"))
            );

        return http.build();
    }
}
