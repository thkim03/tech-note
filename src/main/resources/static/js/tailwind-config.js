/* 전 페이지 공통 Tailwind 설정: Tailwind CDN 스크립트 바로 다음에 로드합니다. */
tailwind.config = {
    darkMode: 'class',
    theme: {
        extend: {
            fontFamily: {
                sans: ['"Pretendard Variable"', 'Pretendard', '-apple-system', 'BlinkMacSystemFont',
                    '"Apple SD Gothic Neo"', '"Noto Sans KR"', '"Malgun Gothic"', '"Segoe UI"', 'sans-serif',
                    '"Apple Color Emoji"', '"Segoe UI Emoji"', '"Noto Color Emoji"']
            },
            // 한글은 같은 크기의 영문보다 빽빽해 보여 작은 글자를 한 단계 키웁니다.
            fontSize: {
                xs: ['13px', '19px'],
                sm: ['15px', '23px']
            }
        }
    }
};
