# 변경 이력 (History)

## v21 (2026-12-20)
- **대상 파일:** `deploy.sh`, `.gitignore`, `.env.example`(신규), `.github/workflows/deploy.yml`(신규), `history.md`
- **변경 내용:**
  - `deploy.sh`: 실행 시 `/data/deploy/tech-note/.env` 파일을 우선 로드하도록 변경 (`env` 파일만 있을 경우 안내 메시지와 함께 폴백 로드)
  - `.gitignore`: `.env`, `.env.*` 제외 규칙 추가 (`!.env.example` 예외)
  - `.env.example`: 서버 환경 변수 템플릿 추가
  - `.github/workflows/deploy.yml`: `main` 브랜치 푸시 시 자동 빌드 및 `/data/deploy/tech-note` 배포 워크플로우 추가

## v20 (2026-12-20)
- **대상 파일:** `deploy.sh`(신규), `src/main/resources/templates/posts/list.html`, `history.md`
- **변경 내용:**
  - Rocky Linux WAS 환경용 배포 자동화 스크립트 `deploy.sh` 추가 (자동 빌드, 최근 5개 JAR 백업, Graceful 종료, `prod` 프로파일 기동, `/myip/raw` 헬스체크 및 실패 시 롤백 안내)
  - `posts/list.html` 모바일 검색/정렬 셀렉트 박스 줄바꿈 방지(`shrink-0 whitespace-nowrap`) 보완

## v19 (2026-12-20)
- **대상 파일:** `src/main/resources/templates/tools/index.html`, `history.md`
- **변경 내용:**
  - `/tools` 개발 도구 페이지에 **🔑 SSH 키 생성기(RSA 2048 / 4096-bit)** 탭 추가
  - 브라우저 내장 Web Crypto API만으로 동작(서버 전송 없음)
  - OpenSSH 공개키(`ssh-rsa` / `id_rsa.pub`) 및 PKCS#8 PEM 개인키(`id_rsa`) 복사·파일 다운로드 지원

## v18 (2026-12-20)
- **대상 파일:** `posts/list.html`, `boards/index.html`, `mypage/index.html`, `admin/boards.html`, `admin/members.html`, `admin/member-detail.html`, `history.md`
- **변경 내용:**
  - `v17`에서 태그 줄바꿈 차이로 `posts/detail.html`에만 반영되었던 PC 상단 네비게이션(`<nav>`)의 **`🛠️ 도구`**(`/tools`) 링크를 전체 주요 페이지(목록, 게시판, 마이페이지, 관리자 화면) 상단 네비게이션에 일괄 추가

## v17 (2026-12-20)
- **대상 파일:** `SecurityConfig.java`, `WebConfig.java`, `templates/ip/index.html`, 주요 템플릿 상단 메뉴, `history.md`
- **변경 내용:**
  - `v16`에서 줄바꿈 형식으로 인해 누락되었던 `/tools` 경로를 `SecurityConfig`(`permitAll()`)와 `WebConfig`(`DirectUrlGuardInterceptor` 제외 경로)에 정상 등록
  - PC 상단 네비게이션(`<nav>`)에 `🛠️ 도구` 링크 추가 및 `ip/index.html` 모바일 메뉴에 `🛠️ 개발 도구` 링크 누락 보완

## v16 (2026-12-20)
- **대상 파일:** `ToolsController.java`(신규), `templates/tools/index.html`(신규), `SecurityConfig.java`, `WebConfig.java`, 기존 템플릿 `#mobileMenu`, `history.md`
- **변경 내용:**
  - 인프라/운영자용 미니 개발 도구 페이지(`/tools`) 추가 (DB 변경 없음, 브라우저 로컬 JS 처리)
  - 제공 도구: **JSON 포맷터/압축/검증**, **Base64 인코딩·디코딩(UTF-8)**, **URL 인코딩·디코딩**, **UUID v4 생성기**, **Unix 타임스탬프 변환기**
  - `SecurityConfig` `permitAll()` 및 `WebConfig` `DirectUrlGuardInterceptor` 제외 경로에 `/tools` 추가
  - 모바일 햄버거(`≡`) 메뉴에 `🛠️ 개발 도구` 링크 추가

## v15 (2026-12-20)
- **대상 파일:** `src/main/resources/templates/posts/detail.html`, `history.md`
- **변경 내용:**
  - `v12`에서 `.md 내보내기` 버튼 영역을 삽입할 때 `<div id="post-content"` 태그가 깨져 코드 스니펫(하이라이팅·복사 버튼) 렌더링이 동작하지 않던 HTML 구조 오류 수정
  - `.md 내보내기` 시 원본 마크다운(`window.__rawPostContent`)을 그대로 추출하도록 개선

## v14 (2026-12-20)
- **대상 파일:** `src/main/java/kr/thkim/technote/controller/PostController.java`, `history.md`
- **변경 내용:**
  - 비로그인 상태로 게시글 상세(`/posts/{id}`) 진입 시 하단 추천 폼(`th:action`)의 CSRF 토큰 저장 과정에서 발생하던 `Cannot create a session after the response has been committed` 500 에러 해결
  - `PostController.detail()`에서 뷰 렌더링 전에 `request.getSession(true);`로 세션을 미리 초기화하도록 수정

## v13 (2026-12-20)
- **대상 파일:** `src/main/resources/templates/error.html`(신규), `history.md`
- **변경 내용:**
  - Spring Boot 기본 `/error` 매핑(`BasicErrorController`)에서 `Error resolving template [error]` 예외가 발생하던 문제 해결
  - `templates/error/error.html`을 `templates/error.html` 경로에도 추가해 기본 에러 페이지 정상 렌더링 지원

## v12 (2026-12-20)
- **대상 파일:** `src/main/resources/templates/posts/detail.html`, `src/main/resources/templates/posts/form.html`, `history.md`
- **변경 내용:**
  - `posts/detail.html`: 게시글 **`.md` 파일 내보내기(다운로드)** 버튼 추가
  - `posts/detail.html`: **`인쇄 / PDF`** 버튼 및 `@media print` 전용 스타일 추가 (헤더·댓글·버튼 숨김, 코드 블록 줄바꿈 최적화)
  - `posts/form.html`: 자주 쓰는 개발·인프라 **추천 태그 칩**(클릭 시 태그 입력창에 자동 추가) 기능 추가

## v11 (2026-12-20)
- **대상 파일:** `src/main/resources/templates/posts/detail.html`, `src/main/resources/templates/posts/form.html`, `history.md`
- **변경 내용:**
  - `posts/detail.html`: 코드 블록 하단 여백을 인라인 스타일(`marginTop: 12px`, `marginBottom: 40px`)로 고정해 Tailwind 동적 클래스 누락과 무관하게 항상 적용되도록 개선
  - `posts/form.html`: 글 작성 화면에 **[작성] / [미리보기]** 탭 추가 (코드 블록 렌더링 지원)
  - `posts/form.html`: `localStorage` 기반 **임시저장(Auto-Save)**, 복구/삭제 배너, 제출 시 자동 삭제 기능 추가

## v10 (2026-12-19)
- **대상 파일:** `src/main/resources/templates/posts/detail.html`, `history.md`
- **변경 내용:**
  - 게시글 상세 화면에서 코드 블록 여백을 `my-4`에서 `mt-3 mb-9`로 변경해, 코드 블록 뒤(하단) 여백을 충분히 확보하여 다음 텍스트·소제목과의 구분감 개선

## v9 (2026-12-19)
- **대상 파일:** `src/main/resources/templates/**/*.html` (전체 템플릿), `history.md`(신규)
- **변경 내용:**
  - 전체 페이지에 다크모드(Light / Dark) 토글 기능 추가
  - `localStorage`(`tech-note-theme`) 저장 및 시스템 설정(`prefers-color-scheme: dark`) 자동 감지 적용
  - `<head>` 초기 스크립트로 페이지 로딩 시 화면 깜빡임(FOUC) 방지
  - 9개 주요 페이지 헤더(햄버거 메뉴 좌측)에 🌙 / ☀️ 전환 버튼 추가
  - `history.md` 파일 추가 (v4 ~ v9 변경 이력 정리)

## v8
- **대상 파일:** `src/main/resources/templates/ip/index.html`
- **변경 내용:**
  - 모바일 `/myip` 카드 여백 조정 (`p-5 sm:p-8`)
  - IPv4 주소 한 줄 표시 (`text-[26px] sm:text-4xl whitespace-nowrap`), IPv6만 줄바꿈 허용 (`text-xl sm:text-3xl break-all`)
  - `IP 복사`, `새로고침`, `TXT` 버튼 줄바꿈 방지 (`whitespace-nowrap shrink-0`) 및 `flex-wrap gap-2` 정렬

## v7
- **대상 파일:** `posts/list.html`, `boards/index.html`, `posts/detail.html`, `mypage/index.html`, `admin/boards.html`, `admin/members.html`
- **변경 내용:**
  - 모바일에서 로그인 시 상단 헤더의 로고(`TECH-NOTE`)와 `내 정보`가 겹치던 문제 해결
  - 모바일(`sm` 미만)에서 상단 `내 정보`, `로그아웃` 버튼 숨김 처리(`hidden sm:inline-flex`, `hidden sm:block`)
  - 숨긴 ** 내 정보 (마이페이지)** 및 **로그아웃** 버튼을 각 페이지 모바일 햄버거(`≡`) 드롭다운 메뉴 하단으로 이동

## v6
- **대상 파일:** 전체 9개 템플릿 헤더 (`posts/list.html`, `boards/index.html`, `posts/detail.html`, `posts/form.html`, `mypage/index.html`, `admin/boards.html`, `admin/members.html`, `admin/member-detail.html`, `ip/index.html`)
- **변경 내용:**
  - 모바일용 햄버거(`≡`) 버튼(`md:hidden`) 및 드롭다운 메뉴(`#mobileMenu`) 추가
  - 메뉴 항목: 전체 글, 게시판, 게시판 관리(관리자), 회원 관리(관리자), 내 IP 확인
  - 현재 페이지 활성 색상 표시 및 바닐라 JS 토글 스크립트 적용

## v5
- **대상 파일:** 전체 9개 템플릿 헤더
- **변경 내용:**
  - 로고, 메뉴, 버튼에 `whitespace-nowrap shrink-0` 적용으로 헤더 줄바꿈 방지
  - 모바일 헤더 높이/여백/글자 크기 축소(`h-14 sm:h-16`, `px-3 sm:px-4`, `text-xs sm:text-sm`) 및 긴 버튼 문구 간소화
  - 중간 네비게이션 `<nav>` 브레이크포인트 조정 (`hidden md:flex`)

## v4
- **대상 파일:** `IpController.java`(신규), `templates/ip/index.html`(신규), `SecurityConfig.java`, `WebConfig.java`
- **변경 내용:**
  - 내 IP 확인 페이지(`/myip`) 및 텍스트 전용 엔드포인트(`/myip/raw`) 추가
  - `CF-Connecting-IP` → `X-Forwarded-For` → `X-Real-IP` → `getRemoteAddr()` 순서로 클라이언트 IP 추출
  - `SecurityConfig` `permitAll()` 및 `WebConfig` `DirectUrlGuardInterceptor` 제외 경로에 `/myip`, `/myip/raw` 등록
