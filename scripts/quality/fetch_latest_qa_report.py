#!/usr/bin/env python3
"""Fetch latest Cairn QA Lab v2 report bundle automatically for bug fixing.

Supports pulling from:
  1. An explicit HTTP(S) URL (for example, a QA Lab JSON artifact hosted by the owner).
  2. A local file path (CI artifact download or offline verification / self-test).

Saves the machine-readable JSON bundle, visual defects, Bug Radar entries, and optionally
downloads failing screenshot PNGs locally so an engineer or agent can inspect them directly.
"""

from __future__ import annotations

import argparse
import json
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any


def fetch_json_from_source(source: str, timeout_s: int = 20) -> dict[str, Any]:
    if source.startswith(("http://", "https://")):
        req = urllib.request.Request(source, headers={"User-Agent": "Cairn-QA-Lab-Fetcher/2.0"})
        with urllib.request.urlopen(req, timeout=timeout_s) as resp:
            return json.loads(resp.read().decode("utf-8", errors="replace"))
    return json.loads(Path(source).read_text(encoding="utf-8", errors="replace"))


def summarize_bundle(bundle: dict[str, Any]) -> str:
    visual = bundle.get("visual") or {}
    bug_log = bundle.get("bug_log") or {}
    ci = bundle.get("change_impact") or {}
    lines = [
        f"=== Cairn Latest QA Lab Bundle ({bundle.get('run_label', 'unknown')}) ===",
        f"Verdict: {bundle.get('verdict', 'UNKNOWN')} — {bundle.get('verdict_detail', '')}",
        f"Commit:  {bundle.get('commit_sha', 'unknown')} | Run ID: {bundle.get('run_id', 'unknown')}",
        f"Bugs:    unique={bug_log.get('total_unique_bugs', 0)} · status={bug_log.get('status', 'NONE')}",
        f"Visual:  screens={visual.get('screens_analyzed', 0)} · fail={visual.get('screens_failed', 0)} · findings={visual.get('findings_total', 0)}",
        f"Changes: changed={ci.get('changed_files_count', 0)} · untested={ci.get('untested_changes_count', 0)}",
    ]
    if bug_log.get("bugs"):
        lines.append("\nTop Bug Radar Findings:")
        for b in bug_log["bugs"][:10]:
            lines.append(f"  - [{b.get('severity')}] {b.get('category')} {b.get('signature')}: {str(b.get('message', ''))[:160]}")
    if visual.get("findings"):
        lines.append("\nTop Visual Bugs Pinpointed:")
        for f in visual["findings"][:10]:
            lines.append(f"  - [{f.get('severity')}] {f.get('route')} ({f.get('kind')} {f.get('bounds')}): {f.get('user_impact')}")
    return "\n".join(lines) + "\n"


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "qa-lab-latest.json"
        out = Path(tmp) / "fetched.json"
        src.write_text(json.dumps({
            "run_label": "ci-test",
            "verdict": "FAIL",
            "verdict_detail": "1 visual bug",
            "commit_sha": "abc123",
            "run_id": "42",
            "bug_log": {"status": "BUGS_FOUND", "total_unique_bugs": 1, "bugs": [{"severity": "HIGH", "category": "CRASH", "signature": "DemoCrash", "message": "boom"}]},
            "visual": {"screens_analyzed": 2, "screens_failed": 1, "findings_total": 1, "findings": [{"severity": "CRITICAL", "route": "today", "kind": "blank_or_solid_screen", "bounds": [0, 0, 100, 200], "user_impact": "blank"}]},
            "change_impact": {"changed_files_count": 3, "untested_changes_count": 1},
        }), encoding="utf-8")
        rc = main(["--source", str(src), "--output-json", str(out)])
        assert rc == 0
        loaded = json.loads(out.read_text(encoding="utf-8"))
        assert loaded["verdict"] == "FAIL"
    print("[self-test] PASS: fetch_latest_qa_report.py (bundle fetch + pinpoint summary)")
    return 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Pull latest Cairn QA Lab v2 report JSON from a URL or local file.")
    ap.add_argument("--source", default="", help="Full URL or local path to qa-lab-latest.json")
    ap.add_argument("--repo", default="", help="GitHub owner/repo shorthand (legacy Pages lookup disabled; run artifacts are used instead)")
    ap.add_argument("--output-json", default="")
    ap.add_argument("--download-screenshots-dir", default="")
    ap.add_argument("--self-test", action="store_true")
    args = ap.parse_args(argv)

    if args.self_test:
        return _run_self_test()

    source = args.source
    if not source and args.repo:
        print(
            "ERROR: GitHub Pages QA publishing was retired in Blueprint Phase 2. "
            "Download the cairn-qa-lab-html-<run_id> artifact from GitHub Actions and pass its qa-lab-latest.json path or URL via --source.",
            file=sys.stderr,
        )
        return 2
    if not source:
        ap.error("Provide --source <url-or-path>.")

    try:
        bundle = fetch_json_from_source(source)
    except (urllib.error.URLError, OSError, json.JSONDecodeError) as exc:
        print(f"ERROR: Could not fetch QA Lab bundle from {source}: {exc}", file=sys.stderr)
        return 1

    if args.output_json:
        p = Path(args.output_json)
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(json.dumps(bundle, indent=2) + "\n", encoding="utf-8")

    if args.download_screenshots_dir and source.startswith(("http://", "https://")):
        base_url = source.rsplit("/", 1)[0]
        dl_dir = Path(args.download_screenshots_dir)
        dl_dir.mkdir(parents=True, exist_ok=True)
        for scr in (bundle.get("visual") or {}).get("screens") or []:
            if scr.get("status") == "PASS" or not scr.get("screenshot"):
                continue
            shot_url = f"{base_url}/{scr['screenshot']}"
            dest = dl_dir / Path(scr["screenshot"]).name
            try:
                urllib.request.urlretrieve(shot_url, dest)
                print(f"Downloaded failing screenshot: {dest}")
            except (urllib.error.URLError, OSError) as exc:
                print(f"WARN: Failed to download {shot_url}: {exc}", file=sys.stderr)

    print(summarize_bundle(bundle))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
