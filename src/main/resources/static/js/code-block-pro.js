/**
 * TECH-NOTE Code Block Pro (Shiki VS Code TextMate Engine)
 *
 * Supports:
 * - VS Code-grade syntax highlighting via Shiki v3 (esm.sh) with pure DOM rendering (zero innerHTML / XSS-safe)
 * - macOS window header, filename/tab, language badge
 * - Line numbers, custom start line (start=10), hide lines (nolines)
 * - Line highlighting ({3,5-7} / hl="3,5-7" / inline `// [!code highlight]`)
 * - Line focus & blur (focus="3,5-7" / inline `// [!code focus]`)
 * - Diff markers (inline `// [!code ++]` and `// [!code --]`)
 * - VS Code theme switcher + Auto sync with site Dark/Light mode
 * - Word wrap toggle, line numbers toggle, long-code collapse/expand, clean one-click copy
 */

const SHIKI_CDN_URL = 'https://esm.sh/shiki@3';
const THEME_STORAGE_KEY = 'tech-note-code-theme';
const COLLAPSE_LINE_THRESHOLD = 22;

const THEME_OPTIONS = [
    { id: 'auto', label: '자동 (라이트/다크)' },
    { id: 'one-dark-pro', label: 'One Dark Pro', isLight: false },
    { id: 'github-dark', label: 'GitHub Dark', isLight: false },
    { id: 'github-light', label: 'GitHub Light', isLight: true },
    { id: 'dracula', label: 'Dracula', isLight: false },
    { id: 'tokyo-night', label: 'Tokyo Night', isLight: false },
    { id: 'nord', label: 'Nord', isLight: false },
    { id: 'catppuccin-mocha', label: 'Catppuccin Mocha', isLight: false },
    { id: 'vitesse-dark', label: 'Vitesse Dark', isLight: false },
    { id: 'vitesse-light', label: 'Vitesse Light', isLight: true },
    { id: 'rose-pine', label: 'Rosé Pine', isLight: false },
    { id: 'min-light', label: 'Min Light', isLight: true }
];

const LIGHT_THEME_IDS = new Set(
    THEME_OPTIONS.filter(t => t.isLight).map(t => t.id)
);

const LANG_ALIASES = {
    'c++': 'cpp',
    'c#': 'csharp',
    'cs': 'csharp',
    'sh': 'bash',
    'shell': 'bash',
    'zsh': 'bash',
    'ps': 'powershell',
    'ps1': 'powershell',
    'pwsh': 'powershell',
    'terminal': 'shellsession',
    'console': 'shellsession',
    'cmd': 'bat',
    'batch': 'bat',
    'rb': 'ruby',
    'tf': 'terraform',
    'makefile': 'make',
    'env': 'dotenv',
    'gql': 'graphql',
    'httpd': 'apache',
    'tomcat': 'xml',
    'jeus': 'xml',
    'weblogic': 'xml',
    'jboss': 'xml',
    'wildfly': 'xml',
    'sshconfig': 'ssh-config',
    // No dedicated Shiki grammar: use the closest one
    'haproxy': 'nginx',
    'cisco': 'bash',
    'iptables': 'bash',
    'yml': 'yaml',
    'js': 'javascript',
    'jsx': 'jsx',
    'ts': 'typescript',
    'tsx': 'tsx',
    'py': 'python',
    'kt': 'kotlin',
    'kts': 'kotlin',
    'gradle': 'groovy',
    'dockerfile': 'docker',
    'properties': 'ini',
    'conf': 'nginx',
    'md': 'markdown',
    'plaintext': 'text',
    'plain': 'text',
    'txt': 'text'
};

const LANG_DISPLAY_NAMES = {
    java: 'Java',
    kotlin: 'Kotlin',
    groovy: 'Gradle',
    yaml: 'YAML',
    sql: 'SQL',
    bash: 'Bash',
    powershell: 'PowerShell',
    shellsession: 'Terminal',
    bat: 'CMD / Batch',
    php: 'PHP',
    ruby: 'Ruby',
    swift: 'Swift',
    dart: 'Dart',
    vue: 'Vue',
    graphql: 'GraphQL',
    http: 'HTTP',
    toml: 'TOML',
    dotenv: '.env',
    terraform: 'Terraform',
    make: 'Makefile',
    log: 'Log',
    ini: 'Properties',
    javascript: 'JavaScript',
    typescript: 'TypeScript',
    jsx: 'JSX',
    tsx: 'TSX',
    python: 'Python',
    html: 'HTML',
    xml: 'XML',
    css: 'CSS',
    scss: 'SCSS',
    json: 'JSON',
    docker: 'Dockerfile',
    nginx: 'Nginx',
    apache: 'Apache',
    tomcat: 'Tomcat',
    jeus: 'JEUS',
    weblogic: 'WebLogic',
    jboss: 'JBoss',
    wildfly: 'WildFly',
    haproxy: 'HAProxy',
    systemd: 'systemd',
    cisco: 'Cisco IOS',
    iptables: 'iptables',
    'ssh-config': 'SSH Config',
    go: 'Go',
    rust: 'Rust',
    c: 'C',
    cpp: 'C++',
    csharp: 'C#',
    diff: 'Diff',
    markdown: 'Markdown',
    text: 'Plain Text'
};

let shikiModulePromise = null;
const activeBlockControllers = new Set();
let themeObserverInitialized = false;

function loadShiki() {
    if (!shikiModulePromise) {
        shikiModulePromise = import(SHIKI_CDN_URL).catch(err => {
            console.warn('[CodeBlockPro] Shiki 로드 실패 (기본 렌더링으로 대체):', err);
            shikiModulePromise = null;
            return null;
        });
    }
    return shikiModulePromise;
}

function getSavedThemePreference() {
    try {
        const saved = localStorage.getItem(THEME_STORAGE_KEY);
        if (saved && THEME_OPTIONS.some(t => t.id === saved)) {
            return saved;
        }
    } catch (e) {}
    return 'auto';
}

function setSavedThemePreference(themeId) {
    try {
        localStorage.setItem(THEME_STORAGE_KEY, themeId);
    } catch (e) {}
}

function isSiteDarkMode() {
    return document.documentElement.classList.contains('dark');
}

function resolveActualTheme(preference, explicitBlockTheme) {
    const target = (explicitBlockTheme && THEME_OPTIONS.some(t => t.id === explicitBlockTheme && t.id !== 'auto'))
        ? explicitBlockTheme
        : preference;
    if (target === 'auto') {
        return isSiteDarkMode() ? 'one-dark-pro' : 'github-light';
    }
    return target;
}

/**
 * Parse range expressions like "1,3-5,8" into a Set of 1-based line indices (relative to code lines)
 */
function parseLineSpec(spec, startLine = 1) {
    const set = new Set();
    if (!spec) return set;
    const parts = String(spec).split(',');
    for (const rawPart of parts) {
        const part = rawPart.trim();
        if (!part) continue;
        const rangeMatch = part.match(/^(\d+)\s*-\s*(\d+)$/);
        if (rangeMatch) {
            const a = parseInt(rangeMatch[1], 10);
            const b = parseInt(rangeMatch[2], 10);
            const lo = Math.min(a, b);
            const hi = Math.max(a, b);
            for (let n = lo; n <= hi; n++) {
                const idx = n - startLine + 1;
                if (idx >= 1) set.add(idx);
            }
        } else if (/^\d+$/.test(part)) {
            const n = parseInt(part, 10);
            const idx = n - startLine + 1;
            if (idx >= 1) set.add(idx);
        }
    }
    return set;
}

/**
 * Parse markdown fence header line:
 * Example: java title="PostService.java" {3,5-7} focus="4" start=10 nolines wrap theme="dracula"
 */
function parseFenceMeta(metaRaw) {
    const meta = (metaRaw || '').trim();
    if (!meta) {
        return {
            shikiLang: 'text',
            displayLang: 'Plain Text',
            title: '',
            highlightSpec: '',
            focusSpec: '',
            startLine: 1,
            showLines: true,
            wordWrap: false,
            explicitTheme: ''
        };
    }

    // First token is language unless it starts with '{' or contains '='
    let rest = meta;
    let rawLang = 'plaintext';
    const firstTokenMatch = meta.match(/^([^\s{=]+)(?:\s+([\s\S]*))?$/);
    if (firstTokenMatch) {
        rawLang = firstTokenMatch[1].toLowerCase();
        rest = (firstTokenMatch[2] || '').trim();
    }

    const cleanedLang = rawLang.replace(/[^a-z0-9_#+-]/g, '') || 'plaintext';
    const shikiLang = LANG_ALIASES[cleanedLang] || cleanedLang;
    const displayLang = LANG_DISPLAY_NAMES[cleanedLang] || LANG_DISPLAY_NAMES[shikiLang] || cleanedLang.toUpperCase();

    // Extract title="..." or file="..." or title=...
    let title = '';
    const titleMatch = rest.match(/(?:title|file)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s}]+))/i);
    if (titleMatch) {
        title = (titleMatch[1] ?? titleMatch[2] ?? titleMatch[3] ?? '').trim();
    }

    // Extract highlight lines: {1,3-5} or hl="1,3-5" or highlight="1,3-5"
    let highlightSpec = '';
    const braceMatch = rest.match(/\{([0-9,\s-]+)\}/);
    if (braceMatch) {
        highlightSpec = braceMatch[1];
    }
    const hlAttrMatch = rest.match(/(?:hl|highlight)\s*=\s*(?:"([^"]*)"|'([^']*)'|([0-9,-]+))/i);
    if (hlAttrMatch) {
        const extra = (hlAttrMatch[1] ?? hlAttrMatch[2] ?? hlAttrMatch[3] ?? '').trim();
        highlightSpec = highlightSpec ? `${highlightSpec},${extra}` : extra;
    }

    // Extract focus lines: focus="2,4-6" or focus=3
    let focusSpec = '';
    const focusMatch = rest.match(/focus\s*=\s*(?:"([^"]*)"|'([^']*)'|([0-9,-]+))/i);
    if (focusMatch) {
        focusSpec = (focusMatch[1] ?? focusMatch[2] ?? focusMatch[3] ?? '').trim();
    }

    // Extract start line: start=10
    let startLine = 1;
    const startMatch = rest.match(/start\s*=\s*"?(\d+)"?/i);
    if (startMatch) {
        startLine = Math.max(1, parseInt(startMatch[1], 10));
    }

    // Extract theme="..."
    let explicitTheme = '';
    const themeMatch = rest.match(/theme\s*=\s*(?:"([^"]*)"|'([^']*)'|([a-z0-9-]+))/i);
    if (themeMatch) {
        explicitTheme = (themeMatch[1] ?? themeMatch[2] ?? themeMatch[3] ?? '').trim().toLowerCase();
    }

    // Boolean flags
    const showLines = !/(?:^|\s)(?:nolines|no-lines)(?=\s|$)/i.test(rest);
    const wordWrap = /(?:^|\s)(?:wrap|word-wrap)(?=\s|$)/i.test(rest);

    return {
        shikiLang,
        displayLang,
        title,
        highlightSpec,
        focusSpec,
        startLine,
        showLines,
        wordWrap,
        explicitTheme
    };
}

/**
 * Strip Shiki-style inline comment directives from code lines:
 * // [!code highlight], // [!code focus], // [!code ++], // [!code --]
 * Also supports `#`, `--`, `/* ... *\/`, `<!-- ... -->`
 */
function preprocessCodeDirectives(rawCode) {
    const lines = rawCode.split(/\r?\n/);
    const cleanLines = [];
    const inlineHighlights = new Set();
    const inlineFocus = new Set();
    const diffAdd = new Set();
    const diffRemove = new Set();

    const directiveRegex = /\s*(?:\/\/|#|--|\/\*|<!--)\s*\[!code\s+(highlight|hl|focus|\+\+|--)\]\s*(?:\*\/|-->)?\s*$/i;

    lines.forEach((line, idx) => {
        const lineNum = idx + 1;
        const match = line.match(directiveRegex);
        if (match) {
            const cmd = match[1].toLowerCase();
            if (cmd === 'highlight' || cmd === 'hl') inlineHighlights.add(lineNum);
            else if (cmd === 'focus') inlineFocus.add(lineNum);
            else if (cmd === '++') diffAdd.add(lineNum);
            else if (cmd === '--') diffRemove.add(lineNum);
            cleanLines.push(line.slice(0, match.index));
        } else {
            cleanLines.push(line);
        }
    });

    return {
        cleanCode: cleanLines.join('\n'),
        lineCount: cleanLines.length,
        inlineHighlights,
        inlineFocus,
        diffAdd,
        diffRemove
    };
}

function adjustHexColor(hex, delta) {
    if (!hex || typeof hex !== 'string') return null;
    const m = hex.trim().match(/^#([0-9a-f]{6})/i);
    if (!m) return null;
    const num = parseInt(m[1], 16);
    const r = Math.min(255, Math.max(0, ((num >> 16) & 255) + delta));
    const g = Math.min(255, Math.max(0, ((num >> 8) & 255) + delta));
    const b = Math.min(255, Math.max(0, (num & 255) + delta));
    return `#${((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1)}`;
}

function applyThemePalette(wrapper, themeId, bg, fg) {
    const isLight = LIGHT_THEME_IDS.has(themeId);
    wrapper.classList.toggle('cbp-light', isLight);

    const safeBg = bg || (isLight ? '#ffffff' : '#282c34');
    const safeFg = fg || (isLight ? '#24292f' : '#abb2bf');
    const headerBg = adjustHexColor(safeBg, isLight ? -10 : -8) || (isLight ? '#f6f8fa' : '#21252b');

    wrapper.style.setProperty('--cbp-bg', safeBg);
    wrapper.style.setProperty('--cbp-fg', safeFg);
    wrapper.style.setProperty('--cbp-header-bg', headerBg);
    wrapper.style.setProperty('--cbp-header-fg', isLight ? '#334155' : '#cbd5e1');
    wrapper.style.setProperty('--cbp-border', isLight ? 'rgba(15, 23, 42, 0.14)' : 'rgba(148, 163, 184, 0.22)');
    wrapper.style.setProperty('--cbp-pill-bg', isLight ? 'rgba(15, 23, 42, 0.06)' : 'rgba(255, 255, 255, 0.08)');
    wrapper.style.setProperty('--cbp-btn-bg', isLight ? 'rgba(15, 23, 42, 0.05)' : 'rgba(255, 255, 255, 0.07)');
    wrapper.style.setProperty('--cbp-btn-hover-bg', isLight ? 'rgba(15, 23, 42, 0.11)' : 'rgba(255, 255, 255, 0.15)');
    wrapper.style.setProperty('--cbp-ln-color', isLight ? 'rgba(100, 116, 139, 0.55)' : 'rgba(148, 163, 184, 0.45)');
    wrapper.style.setProperty('--cbp-line-hover', isLight ? 'rgba(15, 23, 42, 0.035)' : 'rgba(255, 255, 255, 0.04)');
    wrapper.style.setProperty('--cbp-hl-bg', isLight ? 'rgba(14, 165, 233, 0.12)' : 'rgba(56, 189, 248, 0.14)');
    wrapper.style.setProperty('--cbp-hl-border', isLight ? '#0284c7' : '#38bdf8');
    wrapper.style.setProperty('--cbp-accent', isLight ? '#059669' : '#34d399');
    wrapper.style.setProperty('--cbp-focus-bg', isLight ? 'rgba(16, 185, 129, 0.08)' : 'rgba(16, 185, 129, 0.09)');
}

function buildLinesDom(codeEl, linesTokens, options) {
    const {
        startLine,
        highlightLines,
        focusLines,
        diffAdd,
        diffRemove
    } = options;

    const fragment = document.createDocumentFragment();
    const hasFocus = focusLines.size > 0;
    codeEl.classList.toggle('cbp-has-focus', hasFocus);

    const maxLineNumber = startLine + linesTokens.length - 1;
    const digits = String(maxLineNumber).length;
    codeEl.style.setProperty('--cbp-ln-width', `${Math.max(2.8, digits + 1.6)}em`);

    linesTokens.forEach((lineTokens, idx) => {
        const relLine = idx + 1;
        const displayNum = startLine + idx;

        const lineDiv = document.createElement('div');
        lineDiv.className = 'cbp-line';

        if (highlightLines.has(relLine)) lineDiv.classList.add('cbp-line-highlight');
        if (focusLines.has(relLine)) lineDiv.classList.add('cbp-line-focus');
        if (diffAdd.has(relLine)) lineDiv.classList.add('cbp-line-diff-add');
        if (diffRemove.has(relLine)) lineDiv.classList.add('cbp-line-diff-remove');

        const lnSpan = document.createElement('span');
        lnSpan.className = 'cbp-ln';
        lnSpan.setAttribute('aria-hidden', 'true');
        lnSpan.textContent = String(displayNum);

        const contentSpan = document.createElement('span');
        contentSpan.className = 'cbp-line-content';

        if (diffAdd.has(relLine) || diffRemove.has(relLine)) {
            const diffMark = document.createElement('span');
            diffMark.className = 'cbp-diff-mark';
            diffMark.textContent = diffAdd.has(relLine) ? '+' : '-';
            contentSpan.appendChild(diffMark);
        }

        if (Array.isArray(lineTokens) && lineTokens.length > 0) {
            for (const token of lineTokens) {
                const tokenSpan = document.createElement('span');
                tokenSpan.textContent = token.content;
                if (token.color) tokenSpan.style.color = token.color;
                if (token.bgColor) tokenSpan.style.backgroundColor = token.bgColor;
                if (token.fontStyle) {
                    if (token.fontStyle & 1) tokenSpan.style.fontStyle = 'italic';
                    if (token.fontStyle & 2) tokenSpan.style.fontWeight = '700';
                    if (token.fontStyle & 4) tokenSpan.style.textDecoration = 'underline';
                    if (token.fontStyle & 8) tokenSpan.style.textDecoration = 'line-through';
                }
                contentSpan.appendChild(tokenSpan);
            }
        } else {
            // Preserve empty line height
            contentSpan.appendChild(document.createTextNode('\n'));
        }

        lineDiv.appendChild(lnSpan);
        lineDiv.appendChild(contentSpan);
        fragment.appendChild(lineDiv);
    });

    codeEl.replaceChildren(fragment);
}

function buildPlainTokens(cleanCode) {
    return cleanCode.split('\n').map(line => (line ? [{ content: line }] : []));
}

function createCodeBlockElement(metaRaw, rawCode) {
    const meta = parseFenceMeta(metaRaw);
    const processed = preprocessCodeDirectives(rawCode);

    const highlightLines = parseLineSpec(meta.highlightSpec, meta.startLine);
    processed.inlineHighlights.forEach(n => highlightLines.add(n));

    const focusLines = parseLineSpec(meta.focusSpec, meta.startLine);
    processed.inlineFocus.forEach(n => focusLines.add(n));

    const wrapper = document.createElement('div');
    wrapper.className = 'cbp-wrapper';
    if (!meta.showLines) wrapper.classList.add('cbp-nolines');
    if (meta.wordWrap) wrapper.classList.add('cbp-wrap');

    const currentPref = getSavedThemePreference();
    applyThemePalette(wrapper, resolveActualTheme(currentPref, meta.explicitTheme));

    // --- Header (macOS Style) ---
    const header = document.createElement('div');
    header.className = 'cbp-header';

    const headerLeft = document.createElement('div');
    headerLeft.className = 'cbp-header-left';

    const dots = document.createElement('span');
    dots.className = 'cbp-dots';
    dots.setAttribute('aria-hidden', 'true');
    ['cbp-dot-red', 'cbp-dot-yellow', 'cbp-dot-green'].forEach(cls => {
        const dot = document.createElement('span');
        dot.className = `cbp-dot ${cls}`;
        dots.appendChild(dot);
    });
    headerLeft.appendChild(dots);

    if (meta.title) {
        const fileBadge = document.createElement('span');
        fileBadge.className = 'cbp-filename';
        fileBadge.title = meta.title;
        fileBadge.textContent = `📄 ${meta.title}`;
        headerLeft.appendChild(fileBadge);
    }

    const langBadge = document.createElement('span');
    langBadge.className = 'cbp-lang-badge';
    langBadge.textContent = meta.displayLang;
    headerLeft.appendChild(langBadge);

    const headerActions = document.createElement('div');
    headerActions.className = 'cbp-header-actions no-print';

    // Theme Selector
    const themeSelect = document.createElement('select');
    themeSelect.className = 'cbp-theme-select';
    themeSelect.setAttribute('aria-label', '코드 테마 선택');
    themeSelect.title = 'VS Code 테마 변경';
    THEME_OPTIONS.forEach(opt => {
        const optionEl = document.createElement('option');
        optionEl.value = opt.id;
        optionEl.textContent = opt.label;
        themeSelect.appendChild(optionEl);
    });
    themeSelect.value = meta.explicitTheme || currentPref;

    // Line Numbers Toggle Button
    const linesBtn = document.createElement('button');
    linesBtn.type = 'button';
    linesBtn.className = 'cbp-btn' + (meta.showLines ? ' cbp-btn-active' : '');
    linesBtn.textContent = '#';
    linesBtn.title = '줄 번호 표시/숨김';
    linesBtn.setAttribute('aria-label', '줄 번호 표시 토글');
    linesBtn.addEventListener('click', () => {
        const hidden = wrapper.classList.toggle('cbp-nolines');
        linesBtn.classList.toggle('cbp-btn-active', !hidden);
    });

    // Word Wrap Toggle Button
    const wrapBtn = document.createElement('button');
    wrapBtn.type = 'button';
    wrapBtn.className = 'cbp-btn' + (meta.wordWrap ? ' cbp-btn-active' : '');
    wrapBtn.textContent = '↩';
    wrapBtn.title = '자동 줄바꿈 토글';
    wrapBtn.setAttribute('aria-label', '자동 줄바꿈 토글');
    wrapBtn.addEventListener('click', () => {
        const wrapped = wrapper.classList.toggle('cbp-wrap');
        wrapBtn.classList.toggle('cbp-btn-active', wrapped);
    });

    // Copy Button
    const copyBtn = document.createElement('button');
    copyBtn.type = 'button';
    copyBtn.className = 'cbp-btn';
    const setCopyState = (icon, label, copied) => {
        copyBtn.classList.toggle('cbp-btn-copied', copied);
        copyBtn.replaceChildren(document.createTextNode(`${icon} ${label}`));
    };
    setCopyState('📋', '복사', false);

    copyBtn.addEventListener('click', async () => {
        try {
            await navigator.clipboard.writeText(processed.cleanCode);
        } catch (err) {
            const tempArea = document.createElement('textarea');
            tempArea.value = processed.cleanCode;
            tempArea.style.position = 'fixed';
            tempArea.style.opacity = '0';
            document.body.appendChild(tempArea);
            tempArea.select();
            document.execCommand('copy');
            document.body.removeChild(tempArea);
        }
        setCopyState('✓', '복사됨', true);
        setTimeout(() => setCopyState('📋', '복사', false), 1800);
    });

    headerActions.appendChild(themeSelect);
    headerActions.appendChild(linesBtn);
    headerActions.appendChild(wrapBtn);
    headerActions.appendChild(copyBtn);

    header.appendChild(headerLeft);
    header.appendChild(headerActions);

    // --- Body ---
    const body = document.createElement('div');
    body.className = 'cbp-body';

    const pre = document.createElement('pre');
    pre.className = 'cbp-pre';

    const codeEl = document.createElement('code');
    codeEl.className = 'cbp-code';

    const lineRenderOpts = {
        startLine: meta.startLine,
        highlightLines,
        focusLines,
        diffAdd: processed.diffAdd,
        diffRemove: processed.diffRemove
    };

    // Immediate non-blocking render before Shiki resolves
    buildLinesDom(codeEl, buildPlainTokens(processed.cleanCode), lineRenderOpts);

    pre.appendChild(codeEl);
    body.appendChild(pre);

    wrapper.appendChild(header);
    wrapper.appendChild(body);

    // --- Collapse / Expand for Long Code Blocks ---
    if (processed.lineCount > COLLAPSE_LINE_THRESHOLD) {
        body.classList.add('cbp-collapsed');

        const overlay = document.createElement('div');
        overlay.className = 'cbp-expand-overlay no-print';

        const expandBtn = document.createElement('button');
        expandBtn.type = 'button';
        expandBtn.className = 'cbp-expand-btn';
        expandBtn.textContent = `▼ 코드 전체 보기 (총 ${processed.lineCount}줄)`;
        overlay.appendChild(expandBtn);
        body.appendChild(overlay);

        const collapseBar = document.createElement('div');
        collapseBar.className = 'cbp-collapse-bar no-print hidden';

        const collapseBtn = document.createElement('button');
        collapseBtn.type = 'button';
        collapseBtn.className = 'cbp-expand-btn';
        collapseBtn.textContent = '▲ 코드 접기';
        collapseBar.appendChild(collapseBtn);
        wrapper.appendChild(collapseBar);

        expandBtn.addEventListener('click', () => {
            body.classList.remove('cbp-collapsed');
            overlay.classList.add('hidden');
            collapseBar.classList.remove('hidden');
        });

        collapseBtn.addEventListener('click', () => {
            body.classList.add('cbp-collapsed');
            overlay.classList.remove('hidden');
            collapseBar.classList.add('hidden');
            wrapper.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        });
    }

    // --- Shiki Async Highlighting ---
    let renderTokenId = 0;

    async function highlightWithTheme(themePref, forceBlockOverride = false) {
        const myId = ++renderTokenId;
        const resolved = resolveActualTheme(themePref, forceBlockOverride ? '' : meta.explicitTheme);

        const shiki = await loadShiki();
        if (!shiki || myId !== renderTokenId) return;

        let result = null;
        try {
            result = await shiki.codeToTokens(processed.cleanCode, {
                lang: meta.shikiLang,
                theme: resolved
            });
        } catch (langErr) {
            try {
                result = await shiki.codeToTokens(processed.cleanCode, {
                    lang: 'text',
                    theme: resolved
                });
            } catch (fallbackErr) {
                console.warn('[CodeBlockPro] Shiki 토큰화 실패:', fallbackErr);
                return;
            }
        }

        if (myId !== renderTokenId || !result) return;
        applyThemePalette(wrapper, resolved, result.bg, result.fg);
        buildLinesDom(codeEl, result.tokens, lineRenderOpts);
    }

    const controller = {
        syncTheme(newPref) {
            if (!document.contains(wrapper)) {
                activeBlockControllers.delete(controller);
                return;
            }
            themeSelect.value = newPref;
            highlightWithTheme(newPref, true);
        },
        onSiteModeChange() {
            if (!document.contains(wrapper)) {
                activeBlockControllers.delete(controller);
                return;
            }
            if (themeSelect.value === 'auto') {
                highlightWithTheme('auto', true);
            }
        }
    };

    themeSelect.addEventListener('change', () => {
        const selected = themeSelect.value;
        setSavedThemePreference(selected);
        // Sync all code blocks on the page to the chosen VS Code theme
        activeBlockControllers.forEach(ctrl => ctrl.syncTheme(selected));
    });

    activeBlockControllers.add(controller);
    ensureSiteThemeObserver();

    // Kick off Shiki rendering
    highlightWithTheme(currentPref, false);

    return wrapper;
}

function ensureSiteThemeObserver() {
    if (themeObserverInitialized) return;
    themeObserverInitialized = true;

    const observer = new MutationObserver(mutations => {
        for (const m of mutations) {
            if (m.attributeName === 'class') {
                activeBlockControllers.forEach(ctrl => ctrl.onSiteModeChange());
                break;
            }
        }
    });
    observer.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
}

function appendTextSegment(container, text, afterCodeBlock = false) {
    if (!text.trim()) return;
    // After a code block, drop only the newline that ends the closing fence line
    // so blank lines typed by the author are kept
    const leading = afterCodeBlock ? /^[ \t]*\r?\n/ : /^(?:\r?\n)+/;
    const trimmed = text.replace(leading, '').replace(/(?:\r?\n)+$/, '');

    const p = document.createElement('div');
    p.className = 'whitespace-pre-line break-words tn-prose text-[16px] leading-[1.8] text-slate-800';

    const inlineRegex = /`([^`\r\n]+)`/g;
    let lastIdx = 0;
    let m;
    while ((m = inlineRegex.exec(trimmed)) !== null) {
        if (m.index > lastIdx) {
            p.appendChild(document.createTextNode(trimmed.slice(lastIdx, m.index)));
        }
        const inlineCode = document.createElement('code');
        inlineCode.className = 'cbp-inline-code px-1.5 py-0.5 mx-0.5 rounded bg-slate-100 border border-slate-200 text-rose-600 font-mono text-[14px]';
        inlineCode.textContent = m[1];
        p.appendChild(inlineCode);
        lastIdx = inlineRegex.lastIndex;
    }
    if (lastIdx < trimmed.length) {
        p.appendChild(document.createTextNode(trimmed.slice(lastIdx)));
    }

    container.appendChild(p);
}

/**
 * Render markdown-fenced code blocks + inline code into target container
 */
export function renderTechNoteContent(containerEl, rawText, options = {}) {
    if (!containerEl) return false;
    const text = rawText ?? '';
    const { preservePlainFallback = false } = options;

    if (!text.trim()) {
        if (!preservePlainFallback) {
            const empty = document.createElement('p');
            empty.className = 'text-sm text-slate-400';
            empty.textContent = '미리볼 내용이 없습니다.';
            containerEl.replaceChildren(empty);
        }
        return false;
    }

    const fragment = document.createDocumentFragment();
    const fenceRegex = /```([^\r\n`]*)\r?\n([\s\S]*?)```/g;
    let lastIndex = 0;
    let match;
    let hasFormatting = false;

    while ((match = fenceRegex.exec(text)) !== null) {
        hasFormatting = true;
        if (match.index > lastIndex) {
            appendTextSegment(fragment, text.slice(lastIndex, match.index), lastIndex > 0);
        }
        const metaRaw = match[1] || '';
        const codeText = match[2].replace(/\r?\n$/, '');
        fragment.appendChild(createCodeBlockElement(metaRaw, codeText));
        lastIndex = fenceRegex.lastIndex;
    }

    if (lastIndex < text.length) {
        const remaining = text.slice(lastIndex);
        if (!hasFormatting && preservePlainFallback && !/`[^`\r\n]+`/.test(remaining)) {
            return false;
        }
        appendTextSegment(fragment, remaining, hasFormatting);
    }

    containerEl.classList.remove('whitespace-pre-wrap');
    containerEl.classList.add('space-y-4');
    containerEl.replaceChildren(fragment);
    return true;
}

window.TechNoteCodeBlockPro = {
    render: renderTechNoteContent
};

window.dispatchEvent(new CustomEvent('technote:cbp-ready', { detail: window.TechNoteCodeBlockPro }));
