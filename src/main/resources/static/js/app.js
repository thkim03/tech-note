/**
 * TECH-NOTE Shared UI Behaviors (Theme Toggle & Mobile Navigation)
 */
(function () {
    function updateThemeButtons() {
        const isDark = document.documentElement.classList.contains('dark');
        document.querySelectorAll('[data-theme-toggle]').forEach(function (btn) {
            btn.textContent = isDark ? '☀️' : '🌙';
            btn.setAttribute('title', isDark ? '라이트 모드로 전환' : '다크 모드로 전환');
            btn.setAttribute('aria-label', isDark ? '라이트 모드로 전환' : '다크 모드로 전환');
        });
        document.querySelectorAll('[data-theme-toggle-text]').forEach(function (el) {
            el.textContent = isDark ? '☀️ 라이트 모드' : '🌙 다크 모드';
        });
    }

    window.toggleTechNoteTheme = function () {
        const isDark = document.documentElement.classList.toggle('dark');
        try {
            localStorage.setItem('tech-note-theme', isDark ? 'dark' : 'light');
        } catch (e) {}
        updateThemeButtons();
    };

    document.addEventListener('DOMContentLoaded', function () {
        updateThemeButtons();

        const btn = document.getElementById('mobileMenuBtn');
        const menu = document.getElementById('mobileMenu');
        if (btn && menu) {
            btn.addEventListener('click', function () {
                const isHidden = menu.classList.toggle('hidden');
                btn.setAttribute('aria-expanded', String(!isHidden));
            });
        }
    });
})();
