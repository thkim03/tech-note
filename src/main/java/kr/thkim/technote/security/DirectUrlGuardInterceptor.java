package kr.thkim.technote.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URI;

@Slf4j
@Component
public class DirectUrlGuardInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        String method = request.getMethod();
        String uri = request.getRequestURI();

        // 루트(/), 메인 목록(/posts), 로그인/회원가입, 에러, 정적 리소스는 직접 접속 허용
        if ("/".equals(uri)
                || "/posts".equals(uri)
                || "/login".equals(uri)
                || "/signup".equals(uri)
                || "/error".equals(uri)
                || uri.startsWith("/uploads/")
                || uri.startsWith("/css/")
                || uri.startsWith("/js/")
                || uri.startsWith("/.well-known/")
                || "/favicon.ico".equals(uri)) {
            return true;
        }

        // POST 등 상태 변경 요청은 CSRF 토큰이 보호하므로 통과
        if (!"GET".equalsIgnoreCase(method)) {
            return true;
        }

        // 브라우저 주소창에 임의 경로를 직접 입력한 경우(Referer 헤더 없음) 또는 외부 도메인 접근 차단
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank()) {
            log.debug("직접 URL 접근 차단(Referer 없음) -> 메인으로 이동: {}", uri);
            response.sendRedirect(request.getContextPath() + "/posts");
            return false;
        }

        try {
            URI refererUri = URI.create(referer);
            String serverName = request.getServerName();
            if (refererUri.getHost() == null || !refererUri.getHost().equalsIgnoreCase(serverName)) {
                log.warn("외부 Referer 직접 접근 차단: referer={}, uri={}", referer, uri);
                response.sendRedirect(request.getContextPath() + "/posts");
                return false;
            }
        } catch (IllegalArgumentException e) {
            response.sendRedirect(request.getContextPath() + "/posts");
            return false;
        }

        return true;
    }
}
