package kr.thkim.technote.config;

import kr.thkim.technote.domain.Board;
import kr.thkim.technote.domain.Member;
import kr.thkim.technote.domain.MemberStatus;
import kr.thkim.technote.repository.BoardRepository;
import kr.thkim.technote.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final MemberRepository memberRepository;
    private final BoardRepository boardRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-password:}")
    private String adminInitialPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (memberRepository.count() == 0) {
            if (adminInitialPassword == null || adminInitialPassword.isBlank()) {
                throw new IllegalStateException("초기 관리자 생성을 위해 APP_ADMIN_PASSWORD 환경 변수를 설정해주세요. (8~30자 영문+숫자)");
            }
            if ("Admin1234!".equals(adminInitialPassword)) {
                log.warn("기본 개발용 관리자 비밀번호가 사용 중입니다. 운영 환경에서는 반드시 APP_ADMIN_PASSWORD 환경 변수를 변경하세요.");
            }

            memberRepository.save(Member.builder()
                    .username("admin")
                    .password(passwordEncoder.encode(adminInitialPassword))
                    .nickname("관리자")
                    .email("admin@tech-note.kr")
                    .role("ROLE_ADMIN")
                    .status(MemberStatus.ACTIVE)
                    .build());
            log.info("초기 관리자 계정(admin)을 생성했습니다.");
        }

        if (boardRepository.count() == 0) {
            boardRepository.save(Board.builder()
                    .slug("notice")
                    .name("공지사항")
                    .description("TECH-NOTE 공지사항 및 안내 게시판입니다.")
                    .icon("📢")
                    .sortOrder(1)
                    .adminOnly(true)
                    .build());
            log.info("기본 게시판(공지사항) 1개를 생성했습니다.");
        }
    }
}
