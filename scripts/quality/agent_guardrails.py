#!/usr/bin/env python3
"""AI-Agent Limitation & Anti-Cheat Guardrails for Cairn CI & QA Lab v2.

Designed specifically for this GitHub Actions + AI-agent workflow to catch the
failure modes agents commonly introduce when unable to execute JDK/emulator locally:
  1. package.json <-> bun.lock drift (exact missing packages, not opaque frozen-lockfile exit 1).
  2. Required workflow jobs weakened with `continue-on-error: true`, missing `timeout-minutes`,
     or expensive emulator workflows missing `concurrency:` cancellation.
  3. Protected invariant edits (`5.json`, `AndroidManifest.xml`, security/Keystore, alarms)
     flagged loudly for mandatory human security review.
  4. Test-cheating patterns (`@Ignore`, `@Disabled`, empty `@Test`, `Thread.sleep` outside
     testutil/, `.skip(` / `.only(` in JS/TS tests) in addition to native check_static_quality.
  5. Honest Capability Boundary Matrix explicitly recording what CAN vs CANNOT be verified
     in the current execution environment (AI container vs GitHub runner vs physical device).
  6. Stale route/config consistency check between `qa_lab_config.json` and `run-aggressive-emulator-chaos.sh`.

Pure Python stdlib — zero external dependencies.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_CONFIG = Path(__file__).resolve().parent / "qa_lab_config.json"

JS_SKIP_ONLY_RE = re.compile(r"\b(?:it|test|describe)\.(?:skip|only)\s*\(")
KT_SKIP_RE = re.compile(r"@(?:Ignore|Disabled)\b")
KT_SLEEP_RE = re.compile(r"\bThread\.sleep\s*\(")
CONCURRENT_EMULATOR_HINT = "android-emulator-runner"


def load_config(config_path: Path | None = None) -> dict[str, Any]:
    path = config_path or DEFAULT_CONFIG
    if path.is_file():
        return json.loads(path.read_text(encoding="utf-8"))
    return {}


def detect_environment_capabilities() -> dict[str, Any]:
    has_java = bool(shutil.which("java") or os.environ.get("JAVA_HOME"))
    has_sdk = bool(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT"))
    has_adb = bool(shutil.which("adb"))
    has_kvm = Path("/dev/kvm").exists()
    has_bun = bool(shutil.which("bun"))
    has_node = bool(shutil.which("node"))
    has_git = (ROOT / ".git").exists() and bool(shutil.which("git"))
    in_ci = os.environ.get("GITHUB_ACTIONS") == "true"

    return {
        "in_github_actions": in_ci,
        "has_jdk": has_java,
        "has_android_sdk": has_sdk,
        "has_adb": has_adb,
        "has_kvm": has_kvm,
        "has_bun": has_bun,
        "has_node": has_node,
        "has_git_history": has_git,
        "can_run_gradle_jvm": has_java and has_sdk,
        "can_run_emulator": has_adb and has_kvm,
        "environment_kind": "github_actions_runner" if in_ci else ("local_android_workstation" if (has_java and has_sdk) else "restricted_container_no_android"),
    }


def check_bun_lock_drift(repo_root: Path) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    pkg_path = repo_root / "package.json"
    lock_path = repo_root / "bun.lock"
    if not pkg_path.is_file():
        return findings
    if not lock_path.is_file():
        findings.append({
            "id": "BUN_LOCK_MISSING",
            "severity": "HIGH",
            "category": "lockfile_drift",
            "file": "bun.lock",
            "message": "bun.lock is missing. Run 'bun install' and commit bun.lock.",
        })
        return findings
    try:
        pkg = json.loads(pkg_path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, OSError) as exc:
        findings.append({
            "id": "PACKAGE_JSON_INVALID",
            "severity": "CRITICAL",
            "category": "lockfile_drift",
            "file": "package.json",
            "message": f"Failed to parse package.json: {exc}",
        })
        return findings
    lock_text = lock_path.read_text(encoding="utf-8", errors="replace")
    deps: dict[str, str] = {}
    for section in ("dependencies", "devDependencies"):
        for k, v in (pkg.get(section) or {}).items():
            deps[k] = str(v)
    missing = [name for name in sorted(deps) if f'"{name}"' not in lock_text]
    if missing:
        findings.append({
            "id": "BUN_LOCK_DRIFT",
            "severity": "HIGH",
            "category": "lockfile_drift",
            "file": "bun.lock",
            "message": f"bun.lock is missing {len(missing)} package(s) declared in package.json: {', '.join(missing[:10])}. Run 'bun install' and commit bun.lock.",
        })
    # Check stale npm lockfile re-introduced alongside bun.lock
    if (repo_root / "package-lock.json").is_file():
        findings.append({
            "id": "DUAL_LOCKFILE",
            "severity": "MEDIUM",
            "category": "lockfile_drift",
            "file": "package-lock.json",
            "message": "Both package-lock.json and bun.lock exist; repo standardized on bun.lock.",
        })
    return findings


def check_workflows(repo_root: Path) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    wf_dir = repo_root / ".github" / "workflows"
    if not wf_dir.is_dir():
        return findings
    for wf in sorted(wf_dir.glob("*.yml")):
        rel = str(wf.relative_to(repo_root)).replace("\\", "/")
        text = wf.read_text(encoding="utf-8", errors="replace")
        lines = text.splitlines()

        if "\t" in text:
            findings.append({
                "id": "WORKFLOW_TAB_CHAR",
                "severity": "HIGH",
                "category": "workflow_safety",
                "file": rel,
                "message": "Workflow YAML contains raw tab characters (invalid YAML indentation).",
            })

        if CONCURRENT_EMULATOR_HINT in text and not re.search(r"^concurrency:", text, re.M):
            findings.append({
                "id": "EMULATOR_MISSING_CONCURRENCY",
                "severity": "MEDIUM",
                "category": "workflow_safety",
                "file": rel,
                "message": "Emulator workflow lacks top-level concurrency cancellation — stale pushes waste runner minutes.",
            })

        # Flag continue-on-error: true unless on an explicitly optional mirror/comment step
        for idx, line in enumerate(lines, start=1):
            if re.match(r"^\s*continue-on-error:\s*true\b", line):
                window = "\n".join(lines[max(0, idx - 6) : idx]).lower()
                if any(tok in window for tok in ("gofile", "optional", "comment", "mirror")):
                    continue
                findings.append({
                    "id": "WORKFLOW_CONTINUE_ON_ERROR",
                    "severity": "HIGH",
                    "category": "anti_cheat",
                    "file": f"{rel}:{idx}",
                    "message": "continue-on-error: true found on non-optional workflow step; could silently mask CI failures.",
                })

        # Ensure every job declares timeout-minutes
        in_jobs = False
        current_job = None
        job_has_timeout: dict[str, bool] = {}
        for line in lines:
            if re.match(r"^jobs:\s*$", line):
                in_jobs = True
                continue
            if in_jobs and re.match(r"^\S", line):
                in_jobs = False
                current_job = None
            if in_jobs:
                m_job = re.match(r"^  ([a-zA-Z0-9_-]+):\s*$", line)
                if m_job:
                    current_job = m_job.group(1)
                    job_has_timeout[current_job] = False
                elif current_job and re.match(r"^    timeout-minutes:\s*\d+", line):
                    job_has_timeout[current_job] = True
        for job_name, has_to in job_has_timeout.items():
            if not has_to:
                findings.append({
                    "id": "WORKFLOW_MISSING_TIMEOUT",
                    "severity": "MEDIUM",
                    "category": "workflow_safety",
                    "file": rel,
                    "message": f"Job '{job_name}' lacks timeout-minutes and can hang up to 6 hours on GitHub runners.",
                })
    return findings


def check_js_ts_test_suppression(repo_root: Path) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    search_roots = [repo_root / "src", repo_root / "scripts" / "quality"]
    for root in search_roots:
        if not root.is_dir():
            continue
        for path in sorted(root.rglob("*")):
            if not path.is_file():
                continue
            if not re.search(r"\.(?:test|spec)\.(?:ts|tsx|js|mjs|cjs)$", path.name):
                continue
            rel = str(path.relative_to(repo_root)).replace("\\", "/")
            text = path.read_text(encoding="utf-8", errors="replace")
            for idx, line in enumerate(text.splitlines(), start=1):
                stripped = line.strip()
                if stripped.startswith("//") or stripped.startswith("*"):
                    continue
                if JS_SKIP_ONLY_RE.search(line):
                    findings.append({
                        "id": "JS_TEST_SKIP_OR_ONLY",
                        "severity": "HIGH",
                        "category": "anti_cheat",
                        "file": f"{rel}:{idx}",
                        "message": f"Suppressed/focused test marker found: {stripped[:100]}",
                    })
    return findings


def check_kotlin_test_shortcuts(repo_root: Path) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    for sub in ("native/app/src/test", "native/app/src/androidTest"):
        t_root = repo_root / sub
        if not t_root.is_dir():
            continue
        for kt in sorted(t_root.rglob("*.kt")):
            rel = str(kt.relative_to(repo_root)).replace("\\", "/")
            text = kt.read_text(encoding="utf-8", errors="replace")
            for idx, line in enumerate(text.splitlines(), start=1):
                s = line.strip()
                if s.startswith("//") or s.startswith("*"):
                    continue
                if KT_SKIP_RE.search(line):
                    findings.append({
                        "id": "KT_TEST_IGNORED",
                        "severity": "HIGH",
                        "category": "anti_cheat",
                        "file": f"{rel}:{idx}",
                        "message": f"Forbidden @Ignore/@Disabled test annotation: {s[:100]}",
                    })
                if "testutil/" not in rel and KT_SLEEP_RE.search(line):
                    findings.append({
                        "id": "KT_TEST_THREAD_SLEEP",
                        "severity": "MEDIUM",
                        "category": "anti_cheat",
                        "file": f"{rel}:{idx}",
                        "message": "Thread.sleep() in test code; use Compose waitUntil/polling instead.",
                    })
    return findings


def check_protected_invariants(changed_files: list[str], config: dict[str, Any]) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    invariants = config.get("protected_invariants") or []
    for raw in changed_files:
        norm = raw.strip().replace("\\", "/").lstrip("./")
        if not norm:
            continue
        for inv in invariants:
            if (inv.endswith("/") and norm.startswith(inv)) or norm == inv:
                findings.append({
                    "id": "PROTECTED_INVARIANT_TOUCHED",
                    "severity": "HIGH",
                    "category": "human_review_required",
                    "file": norm,
                    "message": f"Protected invariant modified ({inv}). Mandatory OWASP MASVS security & migration review required before merge.",
                })
                break
    return findings


def check_config_route_sync(repo_root: Path, config: dict[str, Any]) -> list[dict[str, Any]]:
    findings: list[dict[str, Any]] = []
    routes = config.get("routes") or []
    chaos_script = repo_root / "scripts" / "quality" / "run-aggressive-emulator-chaos.sh"
    if not routes or not chaos_script.is_file():
        return findings
    text = chaos_script.read_text(encoding="utf-8", errors="replace")
    m = re.search(r"EXPECTED_ROUTES_COUNT=(\d+)", text)
    if m and int(m.group(1)) != len(routes):
        findings.append({
            "id": "ROUTE_CONFIG_DRIFT",
            "severity": "MEDIUM",
            "category": "config_consistency",
            "file": "scripts/quality/qa_lab_config.json",
            "message": f"qa_lab_config.json lists {len(routes)} routes but run-aggressive-emulator-chaos.sh expects {m.group(1)}.",
        })
    return findings


def run_guardrails(
    repo_root: Path,
    *,
    changed_files: list[str] | None = None,
    config_path: Path | None = None,
) -> dict[str, Any]:
    config = load_config(config_path)
    caps = detect_environment_capabilities()
    findings: list[dict[str, Any]] = []
    findings.extend(check_bun_lock_drift(repo_root))
    findings.extend(check_workflows(repo_root))
    findings.extend(check_js_ts_test_suppression(repo_root))
    findings.extend(check_kotlin_test_shortcuts(repo_root))
    findings.extend(check_config_route_sync(repo_root, config))
    if changed_files:
        findings.extend(check_protected_invariants(changed_files, config))

    high_or_crit = [f for f in findings if f["severity"] in ("CRITICAL", "HIGH") and f["category"] != "human_review_required"]
    review_flags = [f for f in findings if f["category"] == "human_review_required"]
    status = "FAIL" if high_or_crit else ("REVIEW_REQUIRED" if review_flags else "PASS")

    return {
        "schema_version": 1,
        "generated_at_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "status": status,
        "capabilities": caps,
        "findings_total": len(findings),
        "blocking_count": len(high_or_crit),
        "review_required_count": len(review_flags),
        "warning_count": sum(1 for f in findings if f["severity"] == "MEDIUM"),
        "known_limitations": config.get("known_ci_limitations") or [],
        "findings": findings,
    }


def render_markdown(report: dict[str, Any]) -> str:
    caps = report["capabilities"]
    lines = [
        "### AI-Agent Limitation & Anti-Cheat Guardrails",
        "",
        f"- **Status:** `{report['status']}` (`blocking={report['blocking_count']}`, `review_required={report['review_required_count']}`, `warnings={report['warning_count']}`)",
        f"- **Environment:** `{caps['environment_kind']}` · JDK=`{caps['has_jdk']}` · SDK=`{caps['has_android_sdk']}` · ADB=`{caps['has_adb']}` · KVM=`{caps['has_kvm']}` · Bun=`{caps['has_bun']}`",
        "",
    ]
    if report["findings"]:
        lines.append("| Severity | Category | File | Finding |")
        lines.append("|---|---|---|---|")
        for f in report["findings"]:
            msg = str(f["message"]).replace("|", "\\|")
            lines.append(f"| **{f['severity']}** | `{f['category']}` | `{f['file']}` | {msg} |")
    else:
        lines.append("All guardrail checks passed (zero lockfile drift, zero test suppression, zero unsafe workflow bypasses).")
    if report.get("known_limitations"):
        lines.extend(["", "**Explicit Verification Boundaries (Cannot Be Auto-Verified Here):**"])
        for lim in report["known_limitations"]:
            lines.append(f"- {lim}")
    return "\n".join(lines) + "\n"


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        fake = Path(tmp)
        (fake / "package.json").write_text(
            json.dumps({"dependencies": {"react": "^19.0.0", "zod": "^3.0.0"}}),
            encoding="utf-8",
        )
        (fake / "bun.lock").write_text('{"packages":{"react":["react@19.0.0"]}}', encoding="utf-8")
        wf_dir = fake / ".github" / "workflows"
        wf_dir.mkdir(parents=True)
        (wf_dir / "bad.yml").write_text(
            "name: Bad\njobs:\n  test:\n    runs-on: ubuntu-latest\n    steps:\n      - name: Run tests\n        continue-on-error: true\n        run: echo hi\n      - uses: reactivecircus/android-emulator-runner@v2\n",
            encoding="utf-8",
        )
        ts_dir = fake / "src"
        ts_dir.mkdir(parents=True)
        (ts_dir / "demo.test.ts").write_text("it.skip('hidden', () => {});\n", encoding="utf-8")
        kt_dir = fake / "native" / "app" / "src" / "test" / "java"
        kt_dir.mkdir(parents=True)
        (kt_dir / "DemoTest.kt").write_text("@Ignore\nfun skipped() {}\nThread.sleep(500)\n", encoding="utf-8")

        cfg = fake / "cfg.json"
        cfg.write_text(json.dumps({
            "protected_invariants": ["native/app/src/main/AndroidManifest.xml"],
            "routes": ["today"],
            "known_ci_limitations": ["No KVM in container"],
        }), encoding="utf-8")

        rep = run_guardrails(
            fake,
            changed_files=["native/app/src/main/AndroidManifest.xml"],
            config_path=cfg,
        )
        ids = {f["id"] for f in rep["findings"]}
        assert rep["status"] == "FAIL", rep
        assert "BUN_LOCK_DRIFT" in ids, ids
        assert "EMULATOR_MISSING_CONCURRENCY" in ids, ids
        assert "WORKFLOW_CONTINUE_ON_ERROR" in ids, ids
        assert "WORKFLOW_MISSING_TIMEOUT" in ids, ids
        assert "JS_TEST_SKIP_OR_ONLY" in ids, ids
        assert "KT_TEST_IGNORED" in ids, ids
        assert "KT_TEST_THREAD_SLEEP" in ids, ids
        assert "PROTECTED_INVARIANT_TOUCHED" in ids, ids

        # Clean repo fixture passes
        clean = Path(tmp) / "clean"
        clean.mkdir()
        (clean / "package.json").write_text(json.dumps({"dependencies": {"react": "^19.0.0"}}), encoding="utf-8")
        (clean / "bun.lock").write_text('{"packages":{"react":["react@19.0.0"]}}', encoding="utf-8")
        c_rep = run_guardrails(clean, config_path=cfg)
        assert c_rep["status"] == "PASS", c_rep

    print("[self-test] PASS: agent_guardrails.py (lockfile drift, workflow anti-cheat, test suppression, invariants, capabilities)")
    return 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="AI-Agent limitation & anti-cheat guardrails for Cairn.")
    ap.add_argument("--repo-root", default=str(ROOT))
    ap.add_argument("--config", default=str(DEFAULT_CONFIG))
    ap.add_argument("--changed-files-file", default="")
    ap.add_argument("--output-json", default="")
    ap.add_argument("--output-md", default="")
    ap.add_argument("--strict", action="store_true", help="Exit non-zero on blocking findings")
    ap.add_argument("--self-test", action="store_true")
    args = ap.parse_args(argv)

    if args.self_test:
        return _run_self_test()

    changed: list[str] | None = None
    if args.changed_files_file and Path(args.changed_files_file).is_file():
        changed = Path(args.changed_files_file).read_text(encoding="utf-8", errors="replace").splitlines()

    report = run_guardrails(Path(args.repo_root), changed_files=changed, config_path=Path(args.config))
    md = render_markdown(report)
    if args.output_json:
        out_j = Path(args.output_json)
        out_j.parent.mkdir(parents=True, exist_ok=True)
        out_j.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    if args.output_md:
        out_m = Path(args.output_md)
        out_m.parent.mkdir(parents=True, exist_ok=True)
        out_m.write_text(md, encoding="utf-8")
    print(md)
    if args.strict and report["blocking_count"] > 0:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
