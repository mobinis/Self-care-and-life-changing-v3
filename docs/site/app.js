(() => {
  'use strict';

  // Theme preference (persists only when toggled explicitly)
  const themeBtn = document.getElementById('theme-toggle');
  const root = document.documentElement;
  const savedTheme = (() => {
    try { return window.localStorage.getItem('cairn-site-theme'); } catch { return null; }
  })();
  if (savedTheme === 'dark' || savedTheme === 'light') {
    root.setAttribute('data-theme', savedTheme);
  }
  const updateThemeAria = () => {
    if (!themeBtn) return;
    const isDark = root.getAttribute('data-theme') === 'dark' ||
      (!root.getAttribute('data-theme') && window.matchMedia('(prefers-color-scheme: dark)').matches);
    themeBtn.setAttribute('aria-pressed', String(isDark));
    themeBtn.setAttribute('aria-label', isDark ? 'Switch to light theme' : 'Switch to dark theme');
  };
  updateThemeAria();
  themeBtn?.addEventListener('click', () => {
    const currentlyDark = root.getAttribute('data-theme') === 'dark' ||
      (!root.getAttribute('data-theme') && window.matchMedia('(prefers-color-scheme: dark)').matches);
    const next = currentlyDark ? 'light' : 'dark';
    root.setAttribute('data-theme', next);
    try { window.localStorage.setItem('cairn-site-theme', next); } catch { /* ignore */ }
    updateThemeAria();
  });

  // Mobile navigation toggle
  const navToggle = document.getElementById('nav-toggle');
  const nav = document.getElementById('primary-nav');
  if (navToggle && nav) {
    navToggle.addEventListener('click', () => {
      const open = nav.classList.toggle('open');
      navToggle.setAttribute('aria-expanded', String(open));
    });
    nav.querySelectorAll('a').forEach((link) => {
      link.addEventListener('click', () => {
        nav.classList.remove('open');
        navToggle.setAttribute('aria-expanded', 'false');
      });
    });
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && nav.classList.contains('open')) {
        nav.classList.remove('open');
        navToggle.setAttribute('aria-expanded', 'false');
        navToggle.focus();
      }
    });
  }

  // Accessible workflow tabs (keyboard ArrowLeft/ArrowRight/Home/End)
  const tabButtons = Array.from(document.querySelectorAll('[role="tab"]'));
  const activateTab = (targetBtn, moveFocus = false) => {
    const panelId = targetBtn.getAttribute('aria-controls');
    tabButtons.forEach((btn) => {
      const active = btn === targetBtn;
      btn.setAttribute('aria-selected', String(active));
      btn.tabIndex = active ? 0 : -1;
      const pId = btn.getAttribute('aria-controls');
      const panel = pId ? document.getElementById(pId) : null;
      if (panel) panel.hidden = !active;
    });
    if (panelId && moveFocus) {
      targetBtn.focus();
    }
  };

  tabButtons.forEach((btn, idx) => {
    btn.addEventListener('click', () => activateTab(btn, false));
    btn.addEventListener('keydown', (e) => {
      let nextIdx = -1;
      if (e.key === 'ArrowRight') nextIdx = (idx + 1) % tabButtons.length;
      else if (e.key === 'ArrowLeft') nextIdx = (idx - 1 + tabButtons.length) % tabButtons.length;
      else if (e.key === 'Home') nextIdx = 0;
      else if (e.key === 'End') nextIdx = tabButtons.length - 1;
      if (nextIdx >= 0) {
        e.preventDefault();
        activateTab(tabButtons[nextIdx], true);
      }
    });
  });

  // Copy buttons for local build commands
  document.querySelectorAll('[data-copy-target]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const targetId = btn.getAttribute('data-copy-target');
      const codeEl = targetId ? document.getElementById(targetId) : null;
      if (!codeEl) return;
      const original = btn.textContent;
      try {
        await navigator.clipboard.writeText(codeEl.textContent || '');
        btn.textContent = 'Copied';
      } catch {
        btn.textContent = 'Select & copy';
      }
      window.setTimeout(() => { btn.textContent = original; }, 1800);
    });
  });

  // Conceptual Full-Energy vs Low-Energy (MVD) day switch
  const modeButtons = Array.from(document.querySelectorAll('.mode-btn'));
  const mvdPreview = document.getElementById('mvd-preview');
  const mvdSummary = document.getElementById('mvd-summary');
  if (modeButtons.length && mvdPreview && mvdSummary) {
    modeButtons.forEach((btn) => {
      btn.addEventListener('click', () => {
        const mode = btn.getAttribute('data-day-mode') === 'mvd' ? 'mvd' : 'full';
        mvdPreview.setAttribute('data-mode', mode);
        modeButtons.forEach((b) => b.setAttribute('aria-pressed', String(b === btn)));
        const strong = document.createElement('strong');
        if (mode === 'mvd') {
          strong.textContent = '3 core anchors';
          mvdSummary.replaceChildren('Showing ', strong, ' — 3 optional blocks gently paused for a low-energy day.');
        } else {
          strong.textContent = '6 scheduled blocks';
          mvdSummary.replaceChildren('Showing ', strong, ' (3 core anchors + 3 optional stretch blocks).');
        }
      });
    });
  }

  // Progressive-enhancement scroll reveal (content stays visible without JS or under reduced motion)
  const prefersReduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const revealEls = Array.from(document.querySelectorAll('[data-reveal]'));
  if (!prefersReduced && 'IntersectionObserver' in window && revealEls.length) {
    root.classList.add('js-reveal');
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { rootMargin: '0px 0px -40px 0px', threshold: 0.08 });
    revealEls.forEach((el) => observer.observe(el));
  }

  // Load deployed static-site build identity stamped by .github/workflows/pages.yml
  const identityEl = document.getElementById('site-build-identity');
  if (identityEl && typeof window.fetch === 'function') {
    window.fetch('./build-identity.json', { cache: 'no-store' })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!data || !data.commit_sha) {
          identityEl.textContent = 'Static documentation site (not the native Android app) · Revision: local / un-stamped';
          return;
        }
        const shortSha = String(data.commit_sha).slice(0, 10);
        const runId = data.run_id ? String(data.run_id) : 'local';
        const deployed = data.deployed_at_utc ? String(data.deployed_at_utc) : 'unknown';
        identityEl.textContent = `Static documentation site (NOT native Android app) · rev ${shortSha} · run ${runId} · deployed ${deployed}`;
      })
      .catch(() => {
        identityEl.textContent = 'Static documentation site (not the native Android app) · Revision: unavailable';
      });
  }
})();
