#!/usr/bin/env python3
"""
Cairn Native Android QA Report Generator & Gate.

Parses JUnit XML test results, Android Lint XML results (optional), and the
Cairn QA Test Catalogue JSON to produce:
  - summary.json (machine-readable)
  - summary.md   (terminal / GitHub Actions step summary)
  - summary.html (standalone offline HTML report)

Exits with a non-zero status code if:
  - Zero unit tests were executed
  - Any unit test failed or errored
  - Android Lint reported any Error or Fatal severity issue
"""

from __future__ import annotations

import argparse
import datetime
import html
import json
import os
import re
import sys
import uuid
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any


def load_catalogue(catalogue_path: Path | None) -> dict[tuple[str, str], dict[str, Any]]:
    mapping: dict[tuple[str, str], dict[str, Any]] = {}
    if not catalogue_path or not catalogue_path.is_file():
        return mapping
    try:
        data = json.loads(catalogue_path.read_text(encoding="utf-8"))
        for entry in data.get("tests", []):
            cls = str(entry.get("kotlin_class", ""))
            meth = str(entry.get("kotlin_method", ""))
            if cls and meth:
                mapping[(cls, meth)] = entry
    except Exception:
        return {}
    return mapping


def infer_test_id(classname: str, method: str, catalogue: dict[tuple[str, str], dict[str, Any]]) -> str:
    found = catalogue.get((classname, method))
    if found and found.get("id"):
        return str(found["id"])
    m = re.match(r"^cairn(Dom|Db|Vm|Ui|And|Sec|Perf)(\d+)_", method)
    if m:
        return f"CAIRN-{m.group(1).upper()}-{m.group(2)}"
    return f"{classname.split('.')[-1]}.{method}"


def parse_junit_xml_dir(
    junit_dir: Path,
    catalogue: dict[tuple[str, str], dict[str, Any]],
) -> dict[str, Any]:
    total = 0
    passed = 0
    failed = 0
    errors = 0
    skipped = 0
    duration_sec = 0.0
    failed_cases: list[dict[str, Any]] = []
    skipped_cases: list[dict[str, Any]] = []
    suite_summaries: list[dict[str, Any]] = []
    category_counts: dict[str, dict[str, int]] = {}

    xml_files = sorted(junit_dir.glob("TEST-*.xml")) if junit_dir.is_dir() else []
    for xml_file in xml_files:
        try:
            tree = ET.parse(xml_file)
            root = tree.getroot()
        except ET.ParseError as exc:
            errors += 1
            failed_cases.append(
                {
                    "id": xml_file.name,
                    "classname": xml_file.name,
                    "method": "<xml-parse-error>",
                    "category": "Infrastructure",
                    "duration_seconds": 0.0,
                    "kind": "error",
                    "message": f"Malformed JUnit XML: {exc}",
                    "stack_trace": "",
                }
            )
            continue

        suites = [root] if root.tag == "testsuite" else list(root.findall(".//testsuite"))
        for suite in suites:
            s_name = suite.attrib.get("name", xml_file.stem)
            s_time = float(suite.attrib.get("time", "0") or 0.0)
            s_total = 0
            s_failed = 0
            s_errors = 0
            s_skipped = 0

            for tc in suite.findall("testcase"):
                s_total += 1
                total += 1
                cls = tc.attrib.get("classname", s_name)
                meth = tc.attrib.get("name", "unknown")
                t_sec = float(tc.attrib.get("time", "0") or 0.0)
                duration_sec += t_sec

                tid = infer_test_id(cls, meth, catalogue)
                cat_entry = catalogue.get((cls, meth))
                cat_label = (
                    f"{cat_entry['category_code']}: {cat_entry['category_name']}"
                    if cat_entry
                    else "Existing / Core Suite"
                )
                cat_bucket = category_counts.setdefault(
                    cat_label, {"total": 0, "passed": 0, "failed": 0, "skipped": 0}
                )
                cat_bucket["total"] += 1

                failure_el = tc.find("failure")
                error_el = tc.find("error")
                skipped_el = tc.find("skipped")

                if failure_el is not None:
                    failed += 1
                    s_failed += 1
                    cat_bucket["failed"] += 1
                    failed_cases.append(
                        {
                            "id": tid,
                            "classname": cls,
                            "method": meth,
                            "category": cat_label,
                            "duration_seconds": round(t_sec, 4),
                            "kind": "failure",
                            "message": (failure_el.attrib.get("message") or "").strip(),
                            "stack_trace": (failure_el.text or "").strip()[:4000],
                        }
                    )
                elif error_el is not None:
                    errors += 1
                    s_errors += 1
                    cat_bucket["failed"] += 1
                    failed_cases.append(
                        {
                            "id": tid,
                            "classname": cls,
                            "method": meth,
                            "category": cat_label,
                            "duration_seconds": round(t_sec, 4),
                            "kind": "error",
                            "message": (error_el.attrib.get("message") or "").strip(),
                            "stack_trace": (error_el.text or "").strip()[:4000],
                        }
                    )
                elif skipped_el is not None:
                    skipped += 1
                    s_skipped += 1
                    cat_bucket["skipped"] += 1
                    skipped_cases.append(
                        {
                            "id": tid,
                            "classname": cls,
                            "method": meth,
                            "reason": (skipped_el.attrib.get("message") or skipped_el.text or "").strip(),
                        }
                    )
                else:
                    passed += 1
                    cat_bucket["passed"] += 1

            suite_summaries.append(
                {
                    "suite": s_name,
                    "total": s_total,
                    "passed": s_total - s_failed - s_errors - s_skipped,
                    "failed": s_failed,
                    "errors": s_errors,
                    "skipped": s_skipped,
                    "duration_seconds": round(s_time, 4),
                }
            )

    return {
        "xml_file_count": len(xml_files),
        "total": total,
        "passed": passed,
        "failed": failed,
        "errors": errors,
        "skipped": skipped,
        "duration_seconds": round(duration_sec, 4),
        "category_breakdown": category_counts,
        "failed_cases": failed_cases,
        "skipped_cases": skipped_cases,
        "suites": suite_summaries,
    }


def parse_lint_xml(lint_xml: Path | None) -> dict[str, Any]:
    if not lint_xml or not lint_xml.is_file():
        return {"present": False, "fatal": 0, "errors": 0, "warnings": 0, "issues": []}
    try:
        tree = ET.parse(lint_xml)
        root = tree.getroot()
    except ET.ParseError as exc:
        return {
            "present": True,
            "fatal": 0,
            "errors": 1,
            "warnings": 0,
            "issues": [{"id": "LintXmlParseError", "severity": "Error", "message": str(exc), "location": str(lint_xml)}],
        }

    fatal = 0
    errors = 0
    warnings = 0
    issues: list[dict[str, Any]] = []
    for issue in root.findall("issue"):
        sev = issue.attrib.get("severity", "Warning")
        if sev == "Fatal":
            fatal += 1
        elif sev == "Error":
            errors += 1
        elif sev == "Warning":
            warnings += 1
        if sev in ("Fatal", "Error"):
            loc = issue.find("location")
            loc_str = ""
            if loc is not None:
                loc_str = f"{loc.attrib.get('file', '')}:{loc.attrib.get('line', '')}"
            issues.append(
                {
                    "id": issue.attrib.get("id", ""),
                    "severity": sev,
                    "message": issue.attrib.get("message", ""),
                    "location": loc_str,
                }
            )
    return {"present": True, "fatal": fatal, "errors": errors, "warnings": warnings, "issues": issues}


def render_markdown(report: dict[str, Any]) -> str:
    t = report["tests"]
    l = report["lint"]
    lines = [
        f"# Cairn QA Verification Summary ({report['status']})",
        "",
        f"- **Run ID:** `{report['run_id']}`",
        f"- **Timestamp (UTC):** `{report['timestamp_utc']}`",
        f"- **Build Variant:** `{report['build_variant']}`",
        f"- **Unit Tests:** **{t['passed']} passed**, **{t['failed']} failed**, **{t['errors']} errors**, **{t['skipped']} skipped** (total **{t['total']}** in `{t['duration_seconds']}s`)",
        f"- **Android Lint:** {'present' if l['present'] else 'not present'} (`fatal={l['fatal']}`, `errors={l['errors']}`, `warnings={l['warnings']}`)",
        "",
        "## Category Breakdown",
        "",
        "| Category | Total | Passed | Failed | Skipped |",
        "|---|---:|---:|---:|---:|",
    ]
    for cat, stats in sorted(t["category_breakdown"].items()):
        lines.append(
            f"| {cat} | {stats['total']} | {stats['passed']} | {stats['failed']} | {stats['skipped']} |"
        )
    lines.append("")

    if t["failed_cases"]:
        lines.append("## Failed Tests")
        lines.append("")
        for fc in t["failed_cases"]:
            lines.append(f"### `{fc['id']}` — `{fc['classname']}.{fc['method']}` ({fc['kind']}, {fc['duration_seconds']}s)")
            if fc["message"]:
                lines.append(f"- **Message:** {fc['message']}")
            if fc["stack_trace"]:
                lines.append("```text")
                lines.append(fc["stack_trace"])
                lines.append("```")
            lines.append("")

    if l["issues"]:
        lines.append("## Blocking Android Lint Errors")
        lines.append("")
        for li in l["issues"]:
            lines.append(f"- **[{li['severity']}] `{li['id']}`** ({li['location']}): {li['message']}")
        lines.append("")

    lines.append("## Repeatable Commands")
    lines.append("")
    for cmd in report["repeatable_commands"]:
        lines.append(f"- `{cmd}`")
    lines.append("")
    return "\n".join(lines)


def render_html(report: dict[str, Any]) -> str:
    t = report["tests"]
    l = report["lint"]
    badge_color = "#1f6f43" if report["status"] == "PASS" else "#b42318"
    rows = []
    for cat, stats in sorted(t["category_breakdown"].items()):
        rows.append(
            f"<tr><td>{html.escape(cat)}</td><td>{stats['total']}</td>"
            f"<td>{stats['passed']}</td><td>{stats['failed']}</td><td>{stats['skipped']}</td></tr>"
        )
    fail_blocks = []
    for fc in t["failed_cases"]:
        fail_blocks.append(
            "<div class='fail'>"
            f"<h3>{html.escape(fc['id'])} — {html.escape(fc['classname'])}.{html.escape(fc['method'])}</h3>"
            f"<p><strong>{html.escape(fc['kind'].upper())}</strong> ({fc['duration_seconds']}s): {html.escape(fc['message'])}</p>"
            f"<pre>{html.escape(fc['stack_trace'])}</pre>"
            "</div>"
        )
    lint_blocks = []
    for li in l["issues"]:
        lint_blocks.append(
            f"<li><strong>[{html.escape(li['severity'])}] {html.escape(li['id'])}</strong> "
            f"({html.escape(li['location'])}): {html.escape(li['message'])}</li>"
        )
    cmds = "".join(f"<li><code>{html.escape(c)}</code></li>" for c in report["repeatable_commands"])

    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>Cairn QA Verification Report — {html.escape(report['status'])}</title>
<style>
body {{ font-family: system-ui, -apple-system, sans-serif; margin: 24px; color: #1b2420; background: #fafaf7; }}
.badge {{ display: inline-block; padding: 4px 10px; border-radius: 6px; color: #fff; background: {badge_color}; font-weight: 700; }}
table {{ border-collapse: collapse; width: 100%; max-width: 960px; margin: 16px 0; background: #fff; }}
th, td {{ border: 1px solid #d5ddd8; padding: 8px 12px; text-align: left; }}
th {{ background: #eef3f0; }}
.fail {{ border: 1px solid #e5b4b0; background: #fff5f5; padding: 12px; margin: 12px 0; border-radius: 8px; }}
pre {{ overflow-x: auto; font-size: 12px; background: #f6f8f7; padding: 10px; border-radius: 6px; }}
</style>
</head>
<body>
<h1>Cairn QA Verification Report <span class="badge">{html.escape(report['status'])}</span></h1>
<p><strong>Run ID:</strong> <code>{html.escape(report['run_id'])}</code> |
<strong>Timestamp (UTC):</strong> <code>{html.escape(report['timestamp_utc'])}</code> |
<strong>Variant:</strong> <code>{html.escape(report['build_variant'])}</code></p>
<p><strong>Unit Tests:</strong> {t['passed']} passed, {t['failed']} failed, {t['errors']} errors, {t['skipped']} skipped (total {t['total']} in {t['duration_seconds']}s)</p>
<p><strong>Android Lint:</strong> fatal={l['fatal']}, errors={l['errors']}, warnings={l['warnings']}</p>
<h2>Category Breakdown</h2>
<table><thead><tr><th>Category</th><th>Total</th><th>Passed</th><th>Failed</th><th>Skipped</th></tr></thead>
<tbody>{''.join(rows)}</tbody></table>
{'<h2>Failed Tests</h2>' + ''.join(fail_blocks) if fail_blocks else '<p>All executed tests passed.</p>'}
{'<h2>Blocking Lint Issues</h2><ul>' + ''.join(lint_blocks) + '</ul>' if lint_blocks else ''}
<h2>Repeatable Commands</h2>
<ul>{cmds}</ul>
</body>
</html>
"""


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate Cairn QA verification reports and enforce pass/fail gate.")
    parser.add_argument("--junit-dir", required=True, help="Directory containing JUnit TEST-*.xml files")
    parser.add_argument("--lint-xml", default="", help="Optional path to lint-results-debug.xml")
    parser.add_argument("--catalogue-json", default="", help="Optional path to cairn_qa_test_catalogue.json")
    parser.add_argument("--output-dir", required=True, help="Directory where summary.json, summary.md, summary.html are written")
    parser.add_argument("--variant", default="debug", help="Build variant label")
    parser.add_argument("--min-tests", type=int, default=1, help="Minimum expected executed test count")
    args = parser.parse_args(argv)

    junit_dir = Path(args.junit_dir)
    lint_xml = Path(args.lint_xml) if args.lint_xml else None
    cat_json = Path(args.catalogue_json) if args.catalogue_json else None
    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    catalogue = load_catalogue(cat_json)
    tests_summary = parse_junit_xml_dir(junit_dir, catalogue)
    lint_summary = parse_lint_xml(lint_xml)

    has_failure = (
        tests_summary["total"] < args.min_tests
        or tests_summary["failed"] > 0
        or tests_summary["errors"] > 0
        or lint_summary["fatal"] > 0
        or lint_summary["errors"] > 0
    )

    report = {
        "schema_version": 1,
        "run_id": f"cairn-qa-{uuid.uuid4().hex[:12]}",
        "timestamp_utc": datetime.datetime.now(datetime.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "build_variant": args.variant,
        "status": "FAIL" if has_failure else "PASS",
        "tests": tests_summary,
        "lint": lint_summary,
        "repeatable_commands": [
            "cd native && ./gradlew :app:cairnQaVerify --no-daemon",
            "cd native && ./gradlew :app:testDebugUnitTest --no-daemon",
            "cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon",
            "cd native && ./gradlew :app:testDebugUnitTest --tests \"com.selfcarehero.nativeapp.qa.*\" --no-daemon",
        ],
    }

    (out_dir / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    (out_dir / "summary.md").write_text(render_markdown(report), encoding="utf-8")
    (out_dir / "summary.html").write_text(render_html(report), encoding="utf-8")

    print(
        f"[cairn-qa] status={report['status']} run_id={report['run_id']} "
        f"total={tests_summary['total']} passed={tests_summary['passed']} "
        f"failed={tests_summary['failed']} errors={tests_summary['errors']} "
        f"skipped={tests_summary['skipped']} lint_errors={lint_summary['errors'] + lint_summary['fatal']}"
    )
    print(f"[cairn-qa] reports written to {out_dir}")
    if has_failure:
        if tests_summary["total"] < args.min_tests:
            print(f"[cairn-qa] FAIL: executed {tests_summary['total']} tests (< min {args.min_tests})", file=sys.stderr)
        for fc in tests_summary["failed_cases"]:
            print(f"[cairn-qa] FAILED {fc['id']} ({fc['classname']}.{fc['method']}): {fc['message']}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
