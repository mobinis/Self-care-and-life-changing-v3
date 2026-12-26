#!/usr/bin/env python3
"""Change-Impact & New-Change Test Coverage Verifier for Cairn CI & QA Lab v2.

Given a list of changed files (from git diff base..head, a file list, or explicit args),
determines:
  1. Which CI lanes actually need to run (`web`, `android_jvm`, `android_apk`, `emulator`, `qa_scripts`).
  2. Which existing unit tests (`src/test/`), instrumentation tests (`src/androidTest/`),
     and Cairn routes/screens are impacted by the change.
  3. Whether modified production source files have ANY matching test file or test update
     in the same change set — loudly surfacing untested new changes!
  4. Whether any AGENTS.md protected invariant was modified.

Pure Python stdlib — works with or without `.git/` history.
"""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import tempfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_CONFIG = Path(__file__).resolve().parent / "qa_lab_config.json"

ROUTE_KEYWORDS: dict[str, tuple[str, ...]] = {
    "today": ("today", "home", "dashboard", "almanac"),
    "plan": ("plan", "goal", "task", "milestone"),
    "timeblocking": ("timeblock", "almanac", "schedule", "grid"),
    "learn": ("learn", "course", "library", "resource", "study"),
    "vault": ("vault", "inbox", "note", "playbook", "ledger", "capture triage"),
    "you": ("profile", "identity", "you", "reward", "streak"),
    "growth": ("growth", "money", "career", "skill", "pillar", "hub"),
    "insights": ("insight", "analytics", "chart", "metric", "report"),
    "reflect": ("reflect", "journal", "diary", "review"),
    "urge": ("urge", "breath", "pacer", "calm", "surf"),
    "settings": ("setting", "theme", "pin", "lock", "biometric", "backup", "export"),
    "reminders": ("alarm", "reminder", "notification", "schedule"),
    "plugins": ("plugin", "builder", "template", "trigger"),
}


def load_config(config_path: Path | None = None) -> dict[str, Any]:
    path = config_path or DEFAULT_CONFIG
    if path.is_file():
        return json.loads(path.read_text(encoding="utf-8"))
    return {}


def get_changed_files_from_git(repo_root: Path, base_ref: str, head_ref: str = "HEAD") -> list[str]:
    if not base_ref:
        return []
    try:
        proc = subprocess.run(
            ["git", "diff", "--name-only", f"{base_ref}...{head_ref}"],
            cwd=str(repo_root),
            capture_output=True,
            text=True,
            timeout=20,
            check=False,
        )
        if proc.returncode == 0 and proc.stdout.strip():
            return [line.strip().replace("\\", "/") for line in proc.stdout.splitlines() if line.strip()]
        # Fallback to two-dot diff (e.g., initial push/shallow clone)
        proc2 = subprocess.run(
            ["git", "diff", "--name-only", base_ref, head_ref],
            cwd=str(repo_root),
            capture_output=True,
            text=True,
            timeout=20,
            check=False,
        )
        if proc2.returncode == 0:
            return [line.strip().replace("\\", "/") for line in proc2.stdout.splitlines() if line.strip()]
    except (OSError, subprocess.TimeoutExpired):
        pass
    return []


def _stem_tokens(path_str: str) -> list[str]:
    stem = Path(path_str).stem
    parts = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", stem).replace("-", "_").lower().split("_")
    return [p for p in parts if len(p) >= 4 and p not in ("view", "views", "screen", "screens", "test", "tests", "impl", "util", "utils", "data", "state", "model", "helper", "manager")]


def _index_tests(repo_root: Path) -> tuple[list[str], list[str], list[str]]:
    jvm_tests: list[str] = []
    android_tests: list[str] = []
    web_tests: list[str] = []
    for sub, target in (
        ("native/app/src/test", jvm_tests),
        ("native/app/src/androidTest", android_tests),
    ):
        root = repo_root / sub
        if root.is_dir():
            for f in sorted(root.rglob("*.kt")):
                target.append(str(f.relative_to(repo_root)).replace("\\", "/"))
    src_root = repo_root / "src"
    if src_root.is_dir():
        for f in sorted(src_root.rglob("*")):
            if f.is_file() and re.search(r"\.(?:test|spec)\.(?:ts|tsx|js|mjs)$", f.name):
                web_tests.append(str(f.relative_to(repo_root)).replace("\\", "/"))
    q_root = repo_root / "scripts" / "quality"
    if q_root.is_dir():
        for f in sorted(q_root.glob("*.test.*")):
            web_tests.append(str(f.relative_to(repo_root)).replace("\\", "/"))
    return jvm_tests, android_tests, web_tests


def _is_production_file(norm: str) -> bool:
    if norm.startswith("native/app/src/main/java/") and norm.endswith(".kt"):
        return True
    if norm.startswith("src/") and re.search(r"\.(?:ts|tsx)$", norm) and not re.search(r"\.(?:test|spec)\.", norm):
        return True
    return False


def _is_test_file(norm: str) -> bool:
    if "/src/test/" in norm or "/src/androidTest/" in norm:
        return True
    if re.search(r"\.(?:test|spec)\.(?:ts|tsx|js|mjs|cjs)$", norm):
        return True
    return False


def _match_tests(source_file: str, candidates: list[str]) -> list[str]:
    stem = Path(source_file).stem.lower()
    tokens = _stem_tokens(source_file)
    exact: list[str] = []
    fuzzy: list[str] = []
    for cand in candidates:
        c_low = Path(cand).stem.lower()
        if stem and stem in c_low:
            exact.append(cand)
        elif tokens and sum(1 for t in tokens if t in c_low) >= 1:
            fuzzy.append(cand)
    return (exact + [c for c in fuzzy if c not in exact])[:6]


def _match_routes(path_str: str) -> list[str]:
    low = path_str.lower()
    matched = [route for route, kws in ROUTE_KEYWORDS.items() if any(kw in low for kw in kws)]
    return matched


def plan_change_impact(
    repo_root: Path,
    changed_files: list[str],
    *,
    config_path: Path | None = None,
    unknown_diff: bool = False,
) -> dict[str, Any]:
    config = load_config(config_path)
    invariants = config.get("protected_invariants") or []
    jvm_tests, android_tests, web_tests = _index_tests(repo_root)

    clean_files = sorted({f.strip().replace("\\", "/").lstrip("./") for f in changed_files if f.strip()})
    changed_tests = {f for f in clean_files if _is_test_file(f)}

    run_web = unknown_diff or not clean_files
    run_android_jvm = unknown_diff or not clean_files
    run_android_apk = unknown_diff or not clean_files
    run_emulator = unknown_diff or not clean_files
    run_qa_scripts = unknown_diff or not clean_files

    protected_hits: list[str] = []
    impacted_routes: set[str] = set()
    impacted_jvm_tests: set[str] = set()
    impacted_android_tests: set[str] = set()
    impacted_web_tests: set[str] = set()
    file_matrix: list[dict[str, Any]] = []
    untested_changes: list[dict[str, Any]] = []

    for f in clean_files:
        risk = "docs"
        if f.startswith(".github/") or f.startswith("scripts/quality/"):
            risk = "ci_qa_infra"
            run_qa_scripts = True
            if f.startswith(".github/workflows/cairn-qa-emulator") or f.startswith(".github/actions/setup-cairn-android"):
                run_android_jvm = True
                run_android_apk = True
                run_emulator = True
            if f.startswith(".github/actions/setup-cairn-bun") or f.startswith(".github/workflows/repo-checks"):
                run_web = True
        elif f.startswith("native/"):
            risk = "android_ui" if "/ui/" in f or "Theme" in f or "Screen" in f or "Views" in f else "android_core"
            run_android_jvm = True
            run_android_apk = True
            if risk == "android_ui" or "/src/androidTest/" in f or "AndroidManifest.xml" in f or "/data/" in f or "/security/" in f or "/alarm/" in f:
                run_emulator = True
        elif f.startswith("src/") or f in ("package.json", "bun.lock", "vite.config.ts", "tsconfig.json", "index.html"):
            risk = "web"
            run_web = True
        elif f.endswith(".md") or f.startswith("docs/"):
            risk = "docs"
        else:
            run_qa_scripts = True
            risk = "other"

        for inv in invariants:
            if (inv.endswith("/") and f.startswith(inv)) or f == inv:
                protected_hits.append(f)
                risk = "security_protected"
                run_android_jvm = True
                run_android_apk = True
                run_emulator = True
                break

        routes = _match_routes(f)
        impacted_routes.update(routes)

        matched_jvm = _match_tests(f, jvm_tests) if f.startswith("native/") else []
        matched_and = _match_tests(f, android_tests) if f.startswith("native/") else []
        matched_web = _match_tests(f, web_tests) if (f.startswith("src/") or f.startswith("scripts/quality/")) else []
        impacted_jvm_tests.update(matched_jvm)
        impacted_android_tests.update(matched_and)
        impacted_web_tests.update(matched_web)

        has_updated_test = any(t in changed_tests for t in (matched_jvm + matched_and + matched_web))
        has_existing_test = bool(matched_jvm or matched_and or matched_web)
        is_prod = _is_production_file(f)

        entry = {
            "file": f,
            "risk": risk,
            "routes": routes,
            "matched_jvm_tests": matched_jvm,
            "matched_android_tests": matched_and,
            "matched_web_tests": matched_web,
            "has_existing_test": has_existing_test,
            "has_updated_test": has_updated_test,
            "needs_test_attention": is_prod and not has_updated_test,
        }
        file_matrix.append(entry)
        if is_prod and not has_existing_test:
            untested_changes.append({
                "file": f,
                "reason": "no_matching_test_file_found",
                "recommendation": f"Add a focused test covering {Path(f).stem} (unit or instrumentation).",
            })
        elif is_prod and not has_updated_test:
            untested_changes.append({
                "file": f,
                "reason": "existing_tests_not_updated",
                "recommendation": f"Verify/update existing tests: {', '.join((matched_jvm + matched_and + matched_web)[:3])}",
            })

    target_test_classes = sorted({Path(p).stem for p in (impacted_jvm_tests | impacted_android_tests)})

    return {
        "schema_version": 1,
        "generated_at_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "unknown_diff": unknown_diff,
        "changed_files_count": len(clean_files),
        "lanes": {
            "run_web": run_web,
            "run_android_jvm": run_android_jvm,
            "run_android_apk": run_android_apk,
            "run_emulator": run_emulator,
            "run_qa_scripts": run_qa_scripts,
        },
        "protected_invariants_touched": sorted(set(protected_hits)),
        "target_routes": sorted(impacted_routes),
        "target_test_classes": target_test_classes,
        "untested_changes_count": len(untested_changes),
        "untested_changes": untested_changes,
        "no_matching_test_count": sum(1 for u in untested_changes if u["reason"] == "no_matching_test_file_found"),
        "files": file_matrix,
    }


def render_markdown(plan: dict[str, Any]) -> str:
    lanes = plan["lanes"]
    lines = [
        "### Change-Impact & New-Change Verification Plan",
        "",
        f"- **Changed Files:** `{plan['changed_files_count']}`" + (" (`full fallback — diff unavailable`)" if plan["unknown_diff"] else ""),
        f"- **Active Lanes:** web=`{lanes['run_web']}` · android_jvm=`{lanes['run_android_jvm']}` · android_apk=`{lanes['run_android_apk']}` · emulator=`{lanes['run_emulator']}` · qa_scripts=`{lanes['run_qa_scripts']}`",
        f"- **Targeted Routes:** `{', '.join(plan['target_routes']) or 'all'}`",
        f"- **New-Change Test Attention:** `{plan['untested_changes_count']}` file(s) (`{plan['no_matching_test_count']}` with **no** matching test file)",
    ]
    if plan["protected_invariants_touched"]:
        lines.append(f"- **Protected Invariants Touched (MANDATORY HUMAN SECURITY REVIEW):** `{', '.join(plan['protected_invariants_touched'])}`")
    if plan["untested_changes"]:
        lines.extend(["", "| Changed Production File | Gap | Recommended Action |", "|---|---|---|"])
        for u in plan["untested_changes"][:20]:
            rec = u["recommendation"].replace("|", "\\|")
            lines.append(f"| `{u['file']}` | `{u['reason']}` | {rec} |")
    if plan["target_test_classes"]:
        lines.extend(["", f"**Mapped Test Classes ({len(plan['target_test_classes'])}):** `{', '.join(plan['target_test_classes'][:20])}`"])
    return "\n".join(lines) + "\n"


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        fake = Path(tmp)
        (fake / "native/app/src/main/java/com/selfcarehero/nativeapp/ui").mkdir(parents=True)
        (fake / "native/app/src/main/java/com/selfcarehero/nativeapp/ui/FocusTimerScreen.kt").write_text("", encoding="utf-8")
        (fake / "native/app/src/main/java/com/selfcarehero/nativeapp/ui/BrandNewUnverified.kt").write_text("", encoding="utf-8")
        (fake / "native/app/src/test/java").mkdir(parents=True)
        (fake / "native/app/src/test/java/FocusTimerScreenTest.kt").write_text("", encoding="utf-8")
        (fake / "src").mkdir(parents=True)
        (fake / "src/moneyEngine.ts").write_text("", encoding="utf-8")
        (fake / "src/moneyEngine.test.ts").write_text("", encoding="utf-8")

        cfg = fake / "cfg.json"
        cfg.write_text(json.dumps({"protected_invariants": ["native/app/src/main/AndroidManifest.xml"]}), encoding="utf-8")

        # Test 1: UI change + untouched test + brand new untested file + web change with test updated
        plan = plan_change_impact(
            fake,
            [
                "native/app/src/main/java/com/selfcarehero/nativeapp/ui/FocusTimerScreen.kt",
                "native/app/src/main/java/com/selfcarehero/nativeapp/ui/BrandNewUnverified.kt",
                "src/moneyEngine.ts",
                "src/moneyEngine.test.ts",
            ],
            config_path=cfg,
        )
        assert plan["lanes"]["run_android_jvm"] is True
        assert plan["lanes"]["run_emulator"] is True
        assert plan["lanes"]["run_web"] is True
        assert "FocusTimerScreenTest" in plan["target_test_classes"]
        reasons = {u["file"]: u["reason"] for u in plan["untested_changes"]}
        assert reasons["native/app/src/main/java/com/selfcarehero/nativeapp/ui/BrandNewUnverified.kt"] == "no_matching_test_file_found"
        assert reasons["native/app/src/main/java/com/selfcarehero/nativeapp/ui/FocusTimerScreen.kt"] == "existing_tests_not_updated"
        assert "src/moneyEngine.ts" not in reasons, reasons

        # Test 2: Docs-only change skips emulator & android builds
        docs_plan = plan_change_impact(fake, ["docs/README.md"], config_path=cfg)
        assert docs_plan["lanes"]["run_emulator"] is False
        assert docs_plan["lanes"]["run_android_apk"] is False
        assert docs_plan["lanes"]["run_web"] is False

        # Test 3: Protected invariant forces full Android + emulator verification
        sec_plan = plan_change_impact(fake, ["native/app/src/main/AndroidManifest.xml"], config_path=cfg)
        assert sec_plan["lanes"]["run_emulator"] is True
        assert sec_plan["protected_invariants_touched"] == ["native/app/src/main/AndroidManifest.xml"]

    print("[self-test] PASS: change_impact_planner.py (test mapping, untested-change detection, lane routing, invariants)")
    return 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Map changed files to impacted tests, routes, CI lanes, and untested gaps.")
    ap.add_argument("--repo-root", default=str(ROOT))
    ap.add_argument("--config", default=str(DEFAULT_CONFIG))
    ap.add_argument("--base-ref", default="")
    ap.add_argument("--head-ref", default="HEAD")
    ap.add_argument("--changed-files-file", default="")
    ap.add_argument("--files", nargs="*", default=[])
    ap.add_argument("--output-json", default="")
    ap.add_argument("--output-md", default="")
    ap.add_argument("--github-output", default="")
    ap.add_argument("--self-test", action="store_true")
    args = ap.parse_args(argv)

    if args.self_test:
        return _run_self_test()

    repo = Path(args.repo_root)
    changed: list[str] = list(args.files or [])
    unknown_diff = False
    if args.changed_files_file and Path(args.changed_files_file).is_file():
        changed.extend(Path(args.changed_files_file).read_text(encoding="utf-8", errors="replace").splitlines())
    elif args.base_ref:
        changed = get_changed_files_from_git(repo, args.base_ref, args.head_ref)
        if not changed:
            unknown_diff = True
    elif not changed:
        unknown_diff = True

    plan = plan_change_impact(repo, changed, config_path=Path(args.config), unknown_diff=unknown_diff)
    md = render_markdown(plan)

    if args.output_json:
        out_j = Path(args.output_json)
        out_j.parent.mkdir(parents=True, exist_ok=True)
        out_j.write_text(json.dumps(plan, indent=2) + "\n", encoding="utf-8")
    if args.output_md:
        out_m = Path(args.output_md)
        out_m.parent.mkdir(parents=True, exist_ok=True)
        out_m.write_text(md, encoding="utf-8")
    if args.github_output:
        lanes = plan["lanes"]
        with Path(args.github_output).open("a", encoding="utf-8") as fh:
            fh.write(f"run_web={'true' if lanes['run_web'] else 'false'}\n")
            fh.write(f"run_android_jvm={'true' if lanes['run_android_jvm'] else 'false'}\n")
            fh.write(f"run_android_apk={'true' if lanes['run_android_apk'] else 'false'}\n")
            fh.write(f"run_emulator={'true' if lanes['run_emulator'] else 'false'}\n")
            fh.write(f"run_qa_scripts={'true' if lanes['run_qa_scripts'] else 'false'}\n")
            fh.write(f"untested_changes_count={plan['untested_changes_count']}\n")
            fh.write(f"target_routes={','.join(plan['target_routes'])}\n")
    print(md)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
