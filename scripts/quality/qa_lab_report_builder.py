#!/usr/bin/env python3
"""Self-Contained Interactive HTML Visual QA Lab Report & Sticky PR Comment Builder.

Generates:
  - `qa-lab-report.html`: zero-CDN, offline-ready visual QA dashboard with:
      * Honest overall verdict (PASS, FAIL, PARTIAL_OR_BLOCKED, VISUAL_REVIEW)
      * Interactive screenshot gallery with toggleable SVG bounding-box overlays
        pinpointing exact pixel/layout/a11y/diff bugs directly on the screen
      * Click-to-zoom modal inspector with user-impact copy & replay commands
      * Change-Impact & Untested-New-Changes matrix
      * AI-Agent Limitation & Anti-Cheat Guardrails audit
      * Deduplicated root-cause Bug Radar findings with one-click Markdown copy
  - `pr-comment.md`: crisp sticky PR/commit comment (replaces issue-flooding!)

Pure Python stdlib — zero external dependencies.
"""

from __future__ import annotations

import argparse
import html
import json
import tempfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


def _load_json(path_str: str | None) -> dict[str, Any] | None:
    if not path_str:
        return None
    p = Path(path_str)
    if not p.is_file():
        return None
    try:
        data = json.loads(p.read_text(encoding="utf-8", errors="replace"))
        return data if isinstance(data, dict) else None
    except (json.JSONDecodeError, OSError):
        return None


def _compute_verdict(
    guardrails: dict[str, Any] | None,
    bug_log: dict[str, Any] | None,
    visual: dict[str, Any] | None,
    change_impact: dict[str, Any] | None,
) -> tuple[str, str]:
    if guardrails and guardrails.get("status") == "FAIL":
        return "FAIL", "Blocking guardrail violation detected"
    if bug_log and bug_log.get("status") in ("BUILD_OR_INFRA_FAILED", "BUGS_FOUND"):
        return "FAIL", f"Bug Radar reported {bug_log['status']}"
    if visual and visual.get("status") == "FAIL":
        return "FAIL", f"Visual QA Lab found {visual['critical_count'] + visual['high_count']} critical/high defect(s)"
    caps = (guardrails or {}).get("capabilities") or {}
    if guardrails and not caps.get("can_run_gradle_jvm") and not (bug_log and bug_log.get("junit_cases_found", 0) > 0):
        return "PARTIAL_LOCAL", "Runnable checks passed; Android/JDK/emulator NOT executed in this environment"
    if visual and visual.get("status") == "VISUAL_REVIEW":
        return "VISUAL_REVIEW", "Screenshots differ from approved baselines — manual review required"
    if guardrails and guardrails.get("status") == "REVIEW_REQUIRED":
        return "REVIEW_REQUIRED", "Protected security/schema invariant touched — human review required"
    if change_impact and int(change_impact.get("no_matching_test_count") or 0) > 0:
        return "WARN_UNTESTED", f"{change_impact['no_matching_test_count']} changed production file(s) lack matching tests"
    return "PASS", "All executed QA Lab gates passed"


def build_pr_comment(
    *,
    run_label: str,
    verdict: str,
    verdict_detail: str,
    guardrails: dict[str, Any] | None,
    change_impact: dict[str, Any] | None,
    bug_log: dict[str, Any] | None,
    visual: dict[str, Any] | None,
    artifact_url: str = "",
) -> str:
    badge = {
        "PASS": "PASS",
        "FAIL": "FAIL",
        "VISUAL_REVIEW": "NEEDS VISUAL REVIEW",
        "REVIEW_REQUIRED": "SECURITY REVIEW REQUIRED",
        "PARTIAL_LOCAL": "PARTIAL (ANDROID BLOCKED)",
        "WARN_UNTESTED": "WARN (UNTESTED CHANGES)",
    }.get(verdict, verdict)

    lines = [
        "<!-- cairn-qa-lab-sticky-comment -->",
        f"## Cairn QA Lab v2 — `{badge}`",
        "",
        f"**Run:** `{run_label}` · **Summary:** {verdict_detail}",
        "",
        "| Gate | Status | Key Metric |",
        "|---|---|---|",
    ]
    if guardrails:
        lines.append(
            f"| Agent Guardrails | `{guardrails.get('status')}` | blocking=`{guardrails.get('blocking_count', 0)}`, review=`{guardrails.get('review_required_count', 0)}`, warnings=`{guardrails.get('warning_count', 0)}` |"
        )
    if change_impact:
        lines.append(
            f"| Change Impact | `INFO` | changed=`{change_impact.get('changed_files_count', 0)}`, untested=`{change_impact.get('untested_changes_count', 0)}` (`{change_impact.get('no_matching_test_count', 0)}` no matching test) |"
        )
    if bug_log:
        c = bug_log.get("counts") or {}
        lines.append(
            f"| Bug Radar | `{bug_log.get('status')}` | unique=`{bug_log.get('total_unique_bugs', 0)}` · pass=`{c.get('passed', 0)}` fail=`{c.get('failed', 0)}` skip=`{c.get('skipped', 0)}` blocked=`{c.get('blocked', 0)}` |"
        )
    if visual:
        lines.append(
            f"| Visual QA Lab | `{visual.get('status')}` | screens=`{visual.get('screens_analyzed', 0)}` · pixel=`{visual.get('pixel_defects', 0)}` layout=`{visual.get('layout_defects', 0)}` a11y=`{visual.get('a11y_defects', 0)}` diff=`{visual.get('visual_diff_count', 0)}` |"
        )

    if artifact_url:
        lines.extend(["", f"**Interactive HTML Visual Report & Evidence:** {artifact_url}"])

    if visual and visual.get("findings"):
        lines.extend(["", "### Top Visual Bugs Pinpointed"])
        for f in visual["findings"][:6]:
            bstr = f" `{f['bounds']}`" if f.get("bounds") else ""
            lines.append(f"- **{f['severity']}** `{f['route']}` (`{f['kind']}`{bstr}): {f['user_impact']}")

    if change_impact and change_impact.get("untested_changes"):
        lines.extend(["", "### Changed Production Files Needing Tests"])
        for u in change_impact["untested_changes"][:6]:
            lines.append(f"- `{u['file']}` — `{u['reason']}`")

    return "\n".join(lines) + "\n"


def render_html_report(
    *,
    run_label: str,
    guardrails: dict[str, Any] | None,
    change_impact: dict[str, Any] | None,
    bug_log: dict[str, Any] | None,
    visual: dict[str, Any] | None,
) -> str:
    verdict, verdict_detail = _compute_verdict(guardrails, bug_log, visual, change_impact)
    generated = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    payload = {
        "run_label": run_label,
        "generated": generated,
        "verdict": verdict,
        "verdict_detail": verdict_detail,
        "guardrails": guardrails or {},
        "change_impact": change_impact or {},
        "bug_log": bug_log or {},
        "visual": visual or {},
    }
    safe_json = json.dumps(payload).replace("</", "<\\/")

    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>Cairn QA Lab v2 — {html.escape(run_label)}</title>
<style>
:root {{
  --bg: #0c1117; --panel: #131b24; --panel-2: #192330; --line: #263445;
  --text: #e6edf5; --muted: #93a4b8; --ok: #2ecc71; --warn: #f1a638;
  --fail: #ff5c6c; --info: #4db8ff; --purple: #a78bfa;
}}
* {{ box-sizing: border-box; }}
body {{ margin: 0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background: var(--bg); color: var(--text); line-height: 1.45; }}
.wrap {{ max-width: 1320px; margin: 0 auto; padding: 20px; }}
header {{ display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 16px; padding: 18px 22px; background: var(--panel); border: 1px solid var(--line); border-radius: 12px; }}
h1 {{ margin: 0; font-size: 20px; letter-spacing: -0.02em; }}
.sub {{ color: var(--muted); font-size: 13px; margin-top: 4px; }}
.verdict {{ padding: 8px 14px; border-radius: 8px; font-weight: 700; font-size: 13px; letter-spacing: .04em; border: 1px solid transparent; }}
.v-PASS {{ background: rgba(46,204,113,.14); color: var(--ok); border-color: rgba(46,204,113,.4); }}
.v-FAIL {{ background: rgba(255,92,108,.15); color: var(--fail); border-color: rgba(255,92,108,.45); }}
.v-PARTIAL_LOCAL, .v-VISUAL_REVIEW, .v-REVIEW_REQUIRED, .v-WARN_UNTESTED {{ background: rgba(241,166,56,.14); color: var(--warn); border-color: rgba(241,166,56,.4); }}
.kpis {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin-top: 16px; }}
.kpi {{ background: var(--panel); border: 1px solid var(--line); border-radius: 10px; padding: 14px; }}
.kpi .label {{ font-size: 11px; text-transform: uppercase; letter-spacing: .06em; color: var(--muted); }}
.kpi .val {{ font-size: 24px; font-weight: 700; margin-top: 4px; font-variant-numeric: tabular-nums; }}
nav.tabs {{ display: flex; flex-wrap: wrap; gap: 8px; margin: 20px 0 14px; }}
nav.tabs button {{ background: var(--panel); color: var(--muted); border: 1px solid var(--line); border-radius: 8px; padding: 8px 14px; font-size: 13px; cursor: pointer; font-weight: 600; }}
nav.tabs button.active {{ background: var(--panel-2); color: var(--text); border-color: var(--info); }}
section.panel {{ display: none; background: var(--panel); border: 1px solid var(--line); border-radius: 12px; padding: 18px; }}
section.panel.active {{ display: block; }}
.toolbar {{ display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 14px; }}
.gallery {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; }}
.card {{ background: var(--panel-2); border: 1px solid var(--line); border-radius: 10px; overflow: hidden; cursor: pointer; transition: border-color .15s; }}
.card:hover {{ border-color: var(--info); }}
.shot-box {{ position: relative; background: #070a0e; aspect-ratio: 9/16; overflow: hidden; display: flex; align-items: center; justify-content: center; }}
.shot-box img {{ width: 100%; height: 100%; object-fit: contain; display: block; }}
.shot-box svg {{ position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; }}
.card-body {{ padding: 12px; }}
.card-title {{ display: flex; justify-content: space-between; align-items: center; gap: 8px; font-size: 13px; font-weight: 700; }}
.tag {{ font-size: 10px; font-weight: 700; padding: 2px 7px; border-radius: 5px; text-transform: uppercase; letter-spacing: .04em; }}
.t-FAIL, .t-CRITICAL {{ background: rgba(255,92,108,.18); color: var(--fail); }}
.t-HIGH {{ background: rgba(255,140,80,.18); color: #ff9c5a; }}
.t-MEDIUM, .t-WARN, .t-VISUAL_REVIEW {{ background: rgba(241,166,56,.16); color: var(--warn); }}
.t-PASS {{ background: rgba(46,204,113,.16); color: var(--ok); }}
.t-INFO {{ background: rgba(77,184,255,.16); color: var(--info); }}
table {{ width: 100%; border-collapse: collapse; font-size: 13px; }}
th, td {{ text-align: left; padding: 9px 10px; border-bottom: 1px solid var(--line); vertical-align: top; }}
th {{ color: var(--muted); font-size: 11px; text-transform: uppercase; letter-spacing: .05em; }}
code {{ font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; background: rgba(255,255,255,.06); padding: 1px 5px; border-radius: 4px; word-break: break-word; }}
.replay-cmd {{ display: block; overflow-x: auto; white-space: pre; word-break: normal; padding: 6px 8px; }}
.btn {{ background: var(--panel-2); color: var(--text); border: 1px solid var(--line); border-radius: 7px; padding: 6px 10px; font-size: 12px; cursor: pointer; }}
.btn:hover {{ border-color: var(--info); }}
.modal {{ display: none; position: fixed; inset: 0; background: rgba(0,0,0,.8); z-index: 50; padding: 24px; overflow: auto; }}
.modal.open {{ display: flex; justify-content: center; align-items: flex-start; }}
.modal-card {{ background: var(--panel); border: 1px solid var(--line); border-radius: 12px; max-width: 1100px; width: 100%; padding: 20px; display: grid; grid-template-columns: minmax(260px, 380px) minmax(0, 1fr); gap: 20px; }}
.modal-card > div {{ min-width: 0; }}
@media (max-width: 780px) {{ .modal-card {{ grid-template-columns: 1fr; }} }}
.finding-item {{ padding: 10px 12px; border: 1px solid var(--line); border-radius: 8px; margin-bottom: 10px; background: var(--panel-2); }}
.empty {{ color: var(--muted); padding: 20px 0; font-size: 14px; }}
</style>
</head>
<body>
<div class="wrap">
  <header>
    <div>
      <h1>Cairn Visual QA Lab v2</h1>
      <div class="sub" id="meta-line"></div>
    </div>
    <div id="verdict-badge" class="verdict"></div>
  </header>

  <div class="kpis" id="kpi-grid"></div>

  <nav class="tabs">
    <button data-tab="visual" class="active">Visual Gallery &amp; Pinpoints</button>
    <button data-tab="changes">Change Impact &amp; Untested Code</button>
    <button data-tab="bugs">Bug Radar (Root-Cause)</button>
    <button data-tab="guardrails">AI Guardrails &amp; Boundaries</button>
  </nav>

  <section id="tab-visual" class="panel active">
    <div class="toolbar">
      <div style="display:flex;gap:8px;flex-wrap:wrap">
        <button class="btn" id="filter-all">All screens</button>
        <button class="btn" id="filter-issues">Only defects / review</button>
        <label style="font-size:12px;color:var(--muted);display:flex;align-items:center;gap:6px">
          <input type="checkbox" id="toggle-boxes" checked/> Show pinpoint boxes
        </label>
      </div>
      <span class="sub" id="visual-meta"></span>
    </div>
    <div class="gallery" id="gallery"></div>
  </section>

  <section id="tab-changes" class="panel">
    <div id="changes-content"></div>
  </section>

  <section id="tab-bugs" class="panel">
    <div class="toolbar">
      <span class="sub">Duplicate infra failures are collapsed to 1 shared root cause (never hiding true failed test counts).</span>
      <button class="btn" id="copy-bugs">Copy Markdown Checklist</button>
    </div>
    <div id="bugs-content"></div>
  </section>

  <section id="tab-guardrails" class="panel">
    <div id="guardrails-content"></div>
  </section>
</div>

<div class="modal" id="modal">
  <div class="modal-card">
    <div>
      <div class="shot-box" id="modal-shot"></div>
    </div>
    <div>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
        <h2 style="margin:0;font-size:18px" id="modal-title"></h2>
        <button class="btn" id="modal-close">Close</button>
      </div>
      <div class="sub" id="modal-sub" style="margin-bottom:14px"></div>
      <div id="modal-findings"></div>
    </div>
  </div>
</div>

<script id="qa-data" type="application/json">{safe_json}</script>
<script>
const D = JSON.parse(document.getElementById('qa-data').textContent);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({{'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}}[c]));
document.getElementById('meta-line').textContent = `${{D.run_label}} · Generated ${{D.generated}} · ${{D.verdict_detail}}`;
const vb = document.getElementById('verdict-badge');
vb.textContent = D.verdict.replace(/_/g, ' ');
vb.classList.add('v-' + D.verdict);

const counts = (D.bug_log && D.bug_log.counts) || {{}};
const kpis = [
  ['Screens Analyzed', D.visual.screens_analyzed ?? 0, 'var(--info)'],
  ['Visual Defects', D.visual.findings_total ?? 0, (D.visual.findings_total||0)>0 ? 'var(--fail)' : 'var(--ok)'],
  ['Tests Passed', counts.passed ?? 0, 'var(--ok)'],
  ['Tests Failed', counts.failed ?? 0, (counts.failed||0)>0 ? 'var(--fail)' : 'var(--ok)'],
  ['Blocked / Not Run', (counts.blocked ?? 0) + (counts.not_run ?? 0), ((counts.blocked||0)+(counts.not_run||0))>0 ? 'var(--warn)' : 'var(--muted)'],
  ['Untested Changes', D.change_impact.untested_changes_count ?? 0, (D.change_impact.no_matching_test_count||0)>0 ? 'var(--warn)' : 'var(--ok)'],
  ['Guardrail Blocks', D.guardrails.blocking_count ?? 0, (D.guardrails.blocking_count||0)>0 ? 'var(--fail)' : 'var(--ok)'],
];
document.getElementById('kpi-grid').innerHTML = kpis.map(([l,v,c]) =>
  `<div class="kpi"><div class="label">${{esc(l)}}</div><div class="val" style="color:${{c}}">${{esc(v)}}</div></div>`
).join('');

document.querySelectorAll('nav.tabs button').forEach(btn => btn.addEventListener('click', () => {{
  document.querySelectorAll('nav.tabs button').forEach(b => b.classList.remove('active'));
  document.querySelectorAll('section.panel').forEach(p => p.classList.remove('active'));
  btn.classList.add('active');
  document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
}}));

function colorFor(f) {{
  if (f.category === 'visual_diff') return '#4db8ff';
  if (f.severity === 'CRITICAL' || f.severity === 'HIGH') return '#ff5c6c';
  return '#f1a638';
}}
function renderOverlaySvg(screen, show) {{
  if (!show || !screen.findings || !screen.findings.length) return '';
  const w = screen.width || 1080, h = screen.height || 2400;
  const sevRank = {{ INFO: 0, LOW: 1, MEDIUM: 2, HIGH: 3, CRITICAL: 4 }};
  const rects = screen.findings.filter(f => Array.isArray(f.bounds) && f.bounds.length === 4).slice().sort((a, b) => (sevRank[a.severity] ?? 0) - (sevRank[b.severity] ?? 0)).map(f => {{
    const [x1,y1,x2,y2] = f.bounds;
    const col = colorFor(f);
    return `<rect x="${{x1}}" y="${{y1}}" width="${{Math.max(2,x2-x1)}}" height="${{Math.max(2,y2-y1)}}" fill="none" stroke="${{col}}" stroke-width="${{Math.max(2, w/220)}}" stroke-dasharray="${{f.category==='visual_diff'?'8,4':'none'}}" />`;
  }}).join('');
  return `<svg viewBox="0 0 ${{w}} ${{h}}" preserveAspectRatio="xMidYMid meet">${{rects}}</svg>`;
}}

let onlyIssues = false;
function renderGallery() {{
  const showBoxes = document.getElementById('toggle-boxes').checked;
  const list = (D.visual.screens || []).filter(s => !onlyIssues || s.status !== 'PASS');
  document.getElementById('visual-meta').textContent = `Showing ${{list.length}} of ${{(D.visual.screens||[]).length}} screen(s)`;
  const el = document.getElementById('gallery');
  if (!list.length) {{
    el.innerHTML = `<div class="empty">${{(D.visual.screens||[]).length ? 'No screens match this filter.' : 'No screenshots were provided in this run (run on emulator or pass --capture-dir to populate).'}}</div>`;
    return;
  }}
  el.innerHTML = list.map((s, idx) => {{
    const src = s.thumbnail_data_uri || s.screenshot || '';
    const imgHtml = src ? `<img src="${{esc(src)}}" alt="${{esc(s.route)}}"/>` : `<span class="sub">No PNG captured</span>`;
    return `<div class="card" data-sid="${{esc(s.id)}}">
      <div class="shot-box">${{imgHtml}}${{renderOverlaySvg(s, showBoxes)}}</div>
      <div class="card-body">
        <div class="card-title"><span>${{esc(s.route)}}</span><span class="tag t-${{esc(s.status)}}">${{esc(s.status)}}</span></div>
        <div class="sub">${{esc(s.device_profile)}} · ${{s.width}}×${{s.height}} · ${{s.findings_count}} finding(s)</div>
      </div>
    </div>`;
  }}).join('');
  el.querySelectorAll('.card').forEach(card => card.addEventListener('click', () => openModal(card.dataset.sid)));
}}
document.getElementById('filter-all').onclick = () => {{ onlyIssues = false; renderGallery(); }};
document.getElementById('filter-issues').onclick = () => {{ onlyIssues = true; renderGallery(); }};
document.getElementById('toggle-boxes').onchange = renderGallery;

function openModal(sid) {{
  const s = (D.visual.screens || []).find(x => x.id === sid);
  if (!s) return;
  const src = s.thumbnail_data_uri || s.screenshot || '';
  document.getElementById('modal-shot').innerHTML = (src ? `<img src="${{esc(src)}}" alt="${{esc(s.route)}}"/>` : '<span class="sub">No PNG</span>') + renderOverlaySvg(s, true);
  document.getElementById('modal-title').textContent = s.route;
  document.getElementById('modal-sub').textContent = `${{s.device_profile}} · ${{s.width}}×${{s.height}} · Status: ${{s.status}}`;
  const list = s.findings || [];
  document.getElementById('modal-findings').innerHTML = list.length ? list.map(f => `
    <div class="finding-item">
      <div style="display:flex;gap:8px;align-items:center;margin-bottom:4px">
        <span class="tag t-${{esc(f.severity)}}">${{esc(f.severity)}}</span>
        <code>${{esc(f.kind)}}</code>
        <span class="sub">${{esc(f.category)}}</span>
      </div>
      <div>${{esc(f.user_impact)}}</div>
      <div class="sub" style="margin-top:4px">${{esc(f.detail)}} ${{f.bounds ? '· bounds <code>'+esc(JSON.stringify(f.bounds))+'</code>' : ''}}</div>
      ${{f.replay_command ? `<div style="margin-top:6px"><code class="replay-cmd">${{esc(f.replay_command)}}</code></div>` : ''}}
    </div>
  `).join('') : '<div class="empty">No defects found on this screen.</div>';
  document.getElementById('modal').classList.add('open');
}}
document.getElementById('modal-close').onclick = () => document.getElementById('modal').classList.remove('open');
document.getElementById('modal').onclick = e => {{ if (e.target.id === 'modal') e.currentTarget.classList.remove('open'); }};

// Change Impact
const ci = D.change_impact || {{}};
const untested = ci.untested_changes || [];
document.getElementById('changes-content').innerHTML = `
  <div class="sub" style="margin-bottom:12px">Changed files: <code>${{ci.changed_files_count ?? 0}}</code> · Untested attention: <code>${{ci.untested_changes_count ?? 0}}</code> · Protected invariants touched: <code>${{(ci.protected_invariants_touched||[]).length}}</code></div>
  ${{untested.length ? `<table><thead><tr><th>Production File</th><th>Gap</th><th>Action</th></tr></thead><tbody>${{
    untested.map(u => `<tr><td><code>${{esc(u.file)}}</code></td><td><code>${{esc(u.reason)}}</code></td><td>${{esc(u.recommendation)}}</td></tr>`).join('')
  }}</tbody></table>` : '<div class="empty">No untested production file gaps detected in the provided change set.</div>'}}
  ${{(ci.target_test_classes||[]).length ? `<div style="margin-top:14px"><div class="sub">Mapped Test Classes:</div><code>${{esc(ci.target_test_classes.join(', '))}}</code></div>` : ''}}
`;

// Bugs
const bugs = (D.bug_log && D.bug_log.bugs) || [];
document.getElementById('bugs-content').innerHTML = bugs.length ? `
  <table><thead><tr><th>Severity</th><th>Class</th><th>Category</th><th>Signature</th><th>Details</th></tr></thead><tbody>${{
    bugs.map(b => `<tr><td><span class="tag t-${{esc(b.severity)}}">${{esc(b.severity)}}</span></td><td><code>${{esc(b.finding_class||'')}}</code></td><td><code>${{esc(b.category)}}</code></td><td><code>${{esc(b.signature)}}</code></td><td>${{esc(b.message)}}</td></tr>`).join('')
  }}</tbody></table>` : '<div class="empty">No Bug Radar defects recorded in this run.</div>';
document.getElementById('copy-bugs').onclick = () => {{
  const md = bugs.map(b => `- [ ] **${{b.severity}}** \`${{b.signature}}\` — ${{b.message}}`).join('\\n') || 'No bugs recorded.';
  navigator.clipboard?.writeText(md);
}};

// Guardrails
const gr = D.guardrails || {{}};
const gf = gr.findings || [];
const lims = gr.known_limitations || [];
const caps = gr.capabilities || {{}};
document.getElementById('guardrails-content').innerHTML = `
  <div class="sub" style="margin-bottom:12px">Environment: <code>${{esc(caps.environment_kind||'unknown')}}</code> · JDK=<code>${{esc(caps.has_jdk)}}</code> · SDK=<code>${{esc(caps.has_android_sdk)}}</code> · ADB=<code>${{esc(caps.has_adb)}}</code> · KVM=<code>${{esc(caps.has_kvm)}}</code> · Bun=<code>${{esc(caps.has_bun)}}</code></div>
  ${{gf.length ? `<table><thead><tr><th>Severity</th><th>Category</th><th>File</th><th>Finding</th></tr></thead><tbody>${{
    gf.map(f => `<tr><td><span class="tag t-${{esc(f.severity)}}">${{esc(f.severity)}}</span></td><td><code>${{esc(f.category)}}</code></td><td><code>${{esc(f.file)}}</code></td><td>${{esc(f.message)}}</td></tr>`).join('')
  }}</tbody></table>` : '<div class="empty">All AI-agent &amp; anti-cheat guardrails passed cleanly.</div>'}}
  ${{lims.length ? `<div style="margin-top:16px"><strong>Explicit Verification Boundaries</strong><ul>${{lims.map(l => `<li>${{esc(l)}}</li>`).join('')}}</ul></div>` : ''}}
`;

renderGallery();
</script>
</body>
</html>
"""


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        out_html = Path(tmp) / "qa-lab-report.html"
        out_pr = Path(tmp) / "pr-comment.md"
        rc = main([
            "--run-label", "self-test-run",
            "--output-html", str(out_html),
            "--output-pr-comment", str(out_pr),
        ])
        assert rc == 0
        txt = out_html.read_text(encoding="utf-8")
        assert "Cairn Visual QA Lab v2" in txt
        assert "Show pinpoint boxes" in txt
        pr = out_pr.read_text(encoding="utf-8")
        assert "cairn-qa-lab-sticky-comment" in pr
    print("[self-test] PASS: qa_lab_report_builder.py (self-contained HTML dashboard + sticky PR comment)")
    return 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Build interactive HTML Visual QA Lab report & sticky PR comment.")
    ap.add_argument("--run-label", default="local-qa-lab")
    ap.add_argument("--guardrails-json", default="")
    ap.add_argument("--change-impact-json", default="")
    ap.add_argument("--bug-log-json", default="")
    ap.add_argument("--visual-qa-json", default="")
    ap.add_argument("--artifact-url", default="")
    ap.add_argument("--output-html", default="")
    ap.add_argument("--output-pr-comment", default="")
    ap.add_argument("--self-test", action="store_true")
    args = ap.parse_args(argv)

    if args.self_test:
        return _run_self_test()

    guardrails = _load_json(args.guardrails_json)
    change_impact = _load_json(args.change_impact_json)
    bug_log = _load_json(args.bug_log_json)
    visual = _load_json(args.visual_qa_json)
    verdict, verdict_detail = _compute_verdict(guardrails, bug_log, visual, change_impact)

    if args.output_html:
        p = Path(args.output_html)
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(
            render_html_report(
                run_label=args.run_label,
                guardrails=guardrails,
                change_impact=change_impact,
                bug_log=bug_log,
                visual=visual,
            ),
            encoding="utf-8",
        )
    if args.output_pr_comment:
        p = Path(args.output_pr_comment)
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(
            build_pr_comment(
                run_label=args.run_label,
                verdict=verdict,
                verdict_detail=verdict_detail,
                guardrails=guardrails,
                change_impact=change_impact,
                bug_log=bug_log,
                visual=visual,
                artifact_url=args.artifact_url,
            ),
            encoding="utf-8",
        )
    print(f"[qa-lab-report] verdict={verdict} detail={verdict_detail}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
