# 🍃 TECH-NOTE

Java 17 · Spring Boot 3 · Spring Security 6 · Spring Data JPA · Thymeleaf · PostgreSQL 기반 개발자 노트 및 커뮤니티 웹 애플리케이션입니다.

## 주요 기능
- **다중 게시판 관리**: 게시판 디렉터리(`/boards`), 게시판별 목록(`/boards/{slug}`), 관리자 동적 게시판 관리(`/admin/boards`)
- **회원 및 계정 관리**: 회원가입/로그인(BCrypt), 마이페이지(`/mypage`), 관리자 회원 관리(`/admin/members`, 권한·정지·비밀번호 초기화·삭제)
- **게시글 및 댓글**: CRUD, 검색·정렬·해시태그 필터, `Pageable` 페이지네이션, 1인 1추천 토글
- **코드 블록 및 이미지**: Shiki(VS Code TextMate 엔진) 기반 Code Block Pro 스타일 코드 블록(macOS 헤더·파일명·라인 번호·특정 줄 강조·포커스/블러·Diff 표시·VS Code 테마 스위처/다크모드 자동 연동·줄바꿈/접기·원클릭 복사·SSR Fallback), 이미지 업로드(Magic Bytes/디코딩 검증·트랜잭션 안전 삭제)
- **보안 적용**:
  - Spring Security 6 폼 로그인, CSRF 보호, 로그인 브루트포스 제한(5회 실패/5분 잠금), 동시 세션 3개 제한
  - 비밀번호 정책(8~30자 영문+숫자) 및 변경 시 타 기기 세션 즉시 만료(`passwordVersion`)
  - 보안 헤더(`Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`, `X-XSS-Protection`)
  - 브라우저 주소창 직접 입력(임의 경로/외부 Referer) 차단 인터셉터(`DirectUrlGuardInterceptor`)

## 실행 및 배포
1. **PostgreSQL 초기화**
   `db/init-postgres.sql`의 비밀번호를 변경한 뒤 슈퍼유저로 실행해 `board_user` 계정과 `board_db` 데이터베이스를 생성합니다.
2. **환경 변수 설정**
   - `DB_URL` (기본: `jdbc:postgresql://localhost:5432/board_db`)
   - `DB_USERNAME` (기본: `board_user`)
   - `DB_PASSWORD` (필수)
   - `APP_SEED_ENABLED` (최초 기동 시 `true`, 이후 `false` 권장)
   - `APP_ADMIN_PASSWORD` (최초 관리자 생성 시 필수, 8~30자 영문+숫자)
   - `JPA_DDL_AUTO` (최초 기동 시 `update`, 운영 시 `validate`)
   - `SESSION_COOKIE_SECURE` (HTTPS 적용 시 `true`, HTTP 테스트 시 `false`)
3. **초기 데이터 구성**
   최초 기동 시 `DataInitializer`는 **기본 관리자 계정(`admin`) 1개**와 **기본 게시판(`공지사항`) 1개**만 생성합니다. (샘플 회원·샘플 게시글 없음)
4. **빌드 및 실행**
   ```bash
   ./gradlew clean bootJar
   java -jar build/libs/tech-note-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
   ```
5. **주소창 숨김(전체 화면 앱 프레임) 운영 방법**
   웹 브라우저의 보안 정책상 서버 코드만으로는 주소창 UI 자체를 완전히 숨길 수 없습니다. 내부 경로 노출 없이 단일 도메인만 보이게 하려면 앞단 Nginx/Apache에서 SPA/iframe 래퍼를 구성하거나 리버스 프록시를 적용해 운영하세요.
