package kr.thkim.technote.config;

import kr.thkim.technote.security.AccountStatusInterceptor;
import kr.thkim.technote.security.DirectUrlGuardInterceptor;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AccountStatusInterceptor accountStatusInterceptor;
    private final DirectUrlGuardInterceptor directUrlGuardInterceptor;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @PostConstruct
    public void initUploadDirectory() throws IOException {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath.toUri().toString());

        // 폰트는 변경되지 않으므로 페이지 이동마다 다시 받지 않도록 장기 캐시
        registry.addResourceHandler("/css/fonts/**")
                .addResourceLocations("classpath:/static/css/fonts/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(accountStatusInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/login",
                        "/signup",
                        "/logout",
                        "/error",
                        "/uploads/**",
                        "/css/**",
                        "/js/**",
                        "/favicon.ico",
                        "/.well-known/**"
                );

        registry.addInterceptor(directUrlGuardInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/login",
                        "/signup",
                        "/logout",
                        "/error",
                        "/uploads/**",
                        "/css/**",
                        "/js/**",
                        "/favicon.ico",
                        "/.well-known/**",
                        "/myip",
                        "/myip/raw",
                        "/tools"
                );
    }
}
