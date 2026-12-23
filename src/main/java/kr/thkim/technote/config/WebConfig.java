package kr.thkim.technote.config;

import kr.thkim.technote.security.AccountStatusInterceptor;
import kr.thkim.technote.security.DirectUrlGuardInterceptor;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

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
