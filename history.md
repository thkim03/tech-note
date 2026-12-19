# 변경 이력 (History)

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
