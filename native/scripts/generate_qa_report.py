#!/usr/bin/env python3
"""
Cairn Native Android QA Report Generator & Gate.

Parses JUnit XML test results, Android Lint XML results (optional), JaCoCo XML
coverage reports (optional), Kotlin @Test source discovery, androidTest inventory,
TypeScript test summary JSON (optional), and the Cairn QA Test Catalogue JSON
to produce:
  - summary.json (machine-readable)
  - summary.md   (terminal / GitHub Actions step summary)
  - summary.html (standalone offline HTML report)

Exits with a non-zero status code if:
  - Fewer than --min-tests (or 0) unit tests executed
  - Any unit test failed, errored, or was skipped
  - Android Lint reported any Error or Fatal severity issue
  - Catalogue reconciliation found missing or skipped catalogue tests
  - Source test discovery found any @Test in --test-src-dir missing from executed JUnit XML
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

PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)", re.M)
CLASS_DECL_RE = re.compile(
    r"^(?:public\s+|internal\s+|private\s+|open\s+|abstract\s+|final\s+)*class\s+([A-Za-z_]\w*)\b"
)
TEST_FUN_RE = re.compile(
    r"@Test\b[\s\S]{0,240}?\bfun\s+(`[^`]+`|[A-Za-z_]\w*)\s*\("
)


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


def discover_kotlin_tests(src_dir: Path | None) -> list[dict[str, str]]:
    if not src_dir or not src_dir.is_dir():
        return []
    discovered: list[dict[str, str]] = []
    for path in sorted(src_dir.rglob("*.kt")):
        text = path.read_text(encoding="utf-8", errors="replace")
        pkg_match = PACKAGE_RE.search(text)
        pkg = pkg_match.group(1) if pkg_match else ""
        # Find top-level class declarations and offsets
        class_spans: list[tuple[int, str]] = []
        offset = 0
        for line in text.splitlines(keepends=True):
            cm = CLASS_DECL_RE.match(line)
            if cm:
                class_spans.append((offset, cm.group(1)))
            offset += len(line)
        if not class_spans:
            continue
        for tm in TEST_FUN_RE.finditer(text):
            pos = tm.start()
            cls_name = class_spans[0][1]
            for c_off, c_name in class_spans:
                if c_off <= pos:
                    cls_name = c_name
                else:
                    break
            fqcn = f"{pkg}.{cls_name}" if pkg else cls_name
            method_name = tm.group(1).strip("`")
            discovered.append({
                "kotlin_class": fqcn,
                "kotlin_method": method_name,
                "file": path.as_posix(),
            })
    return discovered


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
    executed_keys: set[tuple[str, str]] = set()
    skipped_keys: set[tuple[str, str]] = set()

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
                meth_base = meth.split("[", 1)[0].strip("`")
                t_sec = float(tc.attrib.get("time", "0") or 0.0)
                duration_sec += t_sec

                tid = infer_test_id(cls, meth_base, catalogue)
                cat_entry = catalogue.get((cls, meth_base))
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
                    executed_keys.add((cls, meth_base))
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
                    executed_keys.add((cls, meth_base))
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
                    skipped_keys.add((cls, meth_base))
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
                    executed_keys.add((cls, meth_base))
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
        "executed_keys": executed_keys,
        "skipped_keys": skipped_keys,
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


def parse_jacoco_xml(jacoco_xml: Path | None) -> dict[str, Any]:
    if not jacoco_xml or not jacoco_xml.is_file():
        return {"present": False, "counters": {}, "packages": []}
    try:
        tree = ET.parse(jacoco_xml)
        root = tree.getroot()
    except ET.ParseError as exc:
        return {"present": True, "parse_error": str(exc), "counters": {}, "packages": []}

    def extract_counters(elem: ET.Element) -> dict[str, dict[str, Any]]:
        out: dict[str, dict[str, Any]] = {}
        for c in elem.findall("counter"):
            ctype = c.attrib.get("type", "")
            missed = int(c.attrib.get("missed", "0") or 0)
            covered = int(c.attrib.get("covered", "0") or 0)
            total = missed + covered
            pct = round((covered / total) * 100.0, 2) if total > 0 else 0.0
            out[ctype] = {
                "covered": covered,
                "missed": missed,
                "total": total,
                "pct": pct,
            }
        return out

    global_counters = extract_counters(root)
    packages: list[dict[str, Any]] = []
    for pkg_el in root.findall("package"):
        pkg_name = pkg_el.attrib.get("name", "").replace("/", ".")
        pkg_counters = extract_counters(pkg_el)
        packages.append({
            "package": pkg_name,
            "line_pct": pkg_counters.get("LINE", {}).get("pct", 0.0),
            "branch_pct": pkg_counters.get("BRANCH", {}).get("pct", 0.0),
            "instruction_pct": pkg_counters.get("INSTRUCTION", {}).get("pct", 0.0),
            "lines_covered": pkg_counters.get("LINE", {}).get("covered", 0),
            "lines_total": pkg_counters.get("LINE", {}).get("total", 0),
        })
    packages.sort(key=lambda p: p["package"])
    return {
        "present": True,
        "counters": global_counters,
        "packages": packages,
    }


def reconcile_catalogue(
    catalogue: dict[tuple[str, str], dict[str, Any]],
    executed_keys: set[tuple[str, str]],
    skipped_keys: set[tuple[str, str]],
) -> dict[str, Any]:
    if not catalogue:
        return {
            "enforced": False,
            "catalogue_total": 0,
            "catalogue_executed": 0,
            "catalogue_skipped_count": 0,
            "catalogue_missing_count": 0,
            "missing_cases": [],
            "skipped_catalogue_cases": [],
        }
    missing_cases: list[dict[str, str]] = []
    skipped_catalogue_cases: list[dict[str, str]] = []
    executed_count = 0
    for key, entry in sorted(catalogue.items(), key=lambda kv: str(kv[1].get("id", ""))):
        item = {
            "id": str(entry.get("id", "")),
            "kotlin_class": key[0],
            "kotlin_method": key[1],
        }
        if key in executed_keys:
            executed_count += 1
        elif key in skipped_keys:
            skipped_catalogue_cases.append(item)
        else:
            missing_cases.append(item)
    return {
        "enforced": True,
        "catalogue_total": len(catalogue),
        "catalogue_executed": executed_count,
        "catalogue_skipped_count": len(skipped_catalogue_cases),
        "catalogue_missing_count": len(missing_cases),
        "missing_cases": missing_cases,
        "skipped_catalogue_cases": skipped_catalogue_cases,
    }


def reconcile_discovered_tests(
    discovered: list[dict[str, str]],
    executed_keys: set[tuple[str, str]],
    skipped_keys: set[tuple[str, str]],
) -> dict[str, Any]:
    if not discovered:
        return {
            "enforced": False,
            "discovered_total": 0,
            "executed_count": 0,
            "skipped_count": 0,
            "unexecuted_count": 0,
            "unexecuted_cases": [],
        }
    executed_count = 0
    skipped_count = 0
    unexecuted_cases: list[dict[str, str]] = []
    for entry in discovered:
        key = (entry["kotlin_class"], entry["kotlin_method"])
        if key in executed_keys:
            executed_count += 1
        elif key in skipped_keys:
            skipped_count += 1
        else:
            unexecuted_cases.append(entry)
    return {
        "enforced": True,
        "discovered_total": len(discovered),
        "executed_count": executed_count,
        "skipped_count": skipped_count,
        "unexecuted_count": len(unexecuted_cases),
        "unexecuted_cases": unexecuted_cases,
    }


def render_markdown(report: dict[str, Any]) -> str:
    t = report["tests"]
    l = report["lint"]
    c = report.get("catalogue_reconciliation", {})
    d = report.get("discovery_reconciliation", {})
    cov = report.get("coverage", {})
    instr = report.get("instrumentation_inventory", {})
    prov = report.get("provenance", {})

    lines = [
        f"# Cairn QA Verification Summary ({report['status']})",
        "",
        f"- **Run ID:** `{report['run_id']}`",
        f"- **Timestamp (UTC):** `{report['timestamp_utc']}`",
        f"- **Build Variant:** `{report['build_variant']}`",
        f"- **Git SHA / Branch:** `{prov.get('git_sha') or 'local'}` (`{prov.get('git_branch') or 'working-tree'}`)",
        f"- **Unit Tests:** **{t['passed']} passed**, **{t['failed']} failed**, **{t['errors']} errors**, **{t['skipped']} skipped** (total **{t['total']}** in `{t['duration_seconds']}s`)",
        f"- **Android Lint:** {'present' if l['present'] else 'not present'} (`fatal={l['fatal']}`, `errors={l['errors']}`, `warnings={l['warnings']}`)",
    ]
    if c.get("enforced"):
        lines.append(
            f"- **Catalogue Reconciliation:** **{c['catalogue_executed']}/{c['catalogue_total']} executed**, "
            f"**{c['catalogue_missing_count']} missing**, **{c['catalogue_skipped_count']} skipped**"
        )
    if d.get("enforced"):
        lines.append(
            f"- **Source Discovery Reconciliation:** **{d['executed_count']}/{d['discovered_total']} `@Test` methods executed**, "
            f"**{d['unexecuted_count']} unexecuted**, **{d['skipped_count']} skipped**"
        )
    if instr.get("test_count", 0) > 0:
        lines.append(
            f"- **Android Instrumentation (`androidTest`):** **{instr['test_count']} tests across {instr['file_count']} file(s)** — status `{instr['status']}`"
        )
    if cov.get("present") and cov.get("counters"):
        ctr = cov["counters"]
        lines.append(
            f"- **JaCoCo Coverage:** Lines **{ctr.get('LINE', {}).get('pct', 0.0)}%**, "
            f"Branches **{ctr.get('BRANCH', {}).get('pct', 0.0)}%**, "
            f"Instructions **{ctr.get('INSTRUCTION', {}).get('pct', 0.0)}%**"
        )

    lines.extend([
        "",
        "## Category Breakdown",
        "",
        "| Category | Total | Passed | Failed | Skipped |",
        "|---|---:|---:|---:|---:|",
    ])
    for cat, stats in sorted(t["category_breakdown"].items()):
        lines.append(
            f"| {cat} | {stats['total']} | {stats['passed']} | {stats['failed']} | {stats['skipped']} |"
        )
    lines.append("")

    if cov.get("present") and cov.get("packages"):
        lines.extend([
            "## JaCoCo Coverage by Package",
            "",
            "| Package | Line % | Covered / Total | Branch % | Instruction % |",
            "|---|---:|---:|---:|---:|",
        ])
        for p in cov["packages"]:
            lines.append(
                f"| `{p['package']}` | {p['line_pct']}% | {p['lines_covered']}/{p['lines_total']} | {p['branch_pct']}% | {p['instruction_pct']}% |"
            )
        lines.append("")

    if d.get("unexecuted_cases"):
        lines.append("## Unexecuted `@Test` Methods Found in Source")
        lines.append("")
        for uc in d["unexecuted_cases"][:50]:
            lines.append(f"- `{uc['kotlin_class']}.{uc['kotlin_method']}` (`{uc['file']}`)")
        lines.append("")

    if c.get("missing_cases"):
        lines.append("## Missing Catalogue Tests")
        lines.append("")
        for mc in c["missing_cases"][:50]:
            lines.append(f"- `{mc['id']}` — `{mc['kotlin_class']}.{mc['kotlin_method']}`")
        if len(c["missing_cases"]) > 50:
            lines.append(f"- ... and {len(c['missing_cases']) - 50} more missing catalogue test(s)")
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
    c = report.get("catalogue_reconciliation", {})
    d = report.get("discovery_reconciliation", {})
    cov = report.get("coverage", {})
    badge_color = "#1f6f43" if report["status"] == "PASS" else "#b42318"
    rows = []
    for cat, stats in sorted(t["category_breakdown"].items()):
        rows.append(
            f"<tr><td>{html.escape(cat)}</td><td>{stats['total']}</td>"
            f"<td>{stats['passed']}</td><td>{stats['failed']}</td><td>{stats['skipped']}</td></tr>"
        )
    cov_rows = []
    for p in cov.get("packages", []):
        cov_rows.append(
            f"<tr><td><code>{html.escape(p['package'])}</code></td>"
            f"<td>{p['line_pct']}%</td><td>{p['lines_covered']}/{p['lines_total']}</td>"
            f"<td>{p['branch_pct']}%</td><td>{p['instruction_pct']}%</td></tr>"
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
    cat_html = ""
    if c.get("enforced"):
        cat_html = (
            f"<p><strong>Catalogue Reconciliation:</strong> {c['catalogue_executed']}/{c['catalogue_total']} executed, "
            f"{c['catalogue_missing_count']} missing, {c['catalogue_skipped_count']} skipped</p>"
        )
    disc_html = ""
    if d.get("enforced"):
        disc_html = (
            f"<p><strong>Source Test Discovery:</strong> {d['executed_count']}/{d['discovered_total']} `@Test` executed, "
            f"{d['unexecuted_count']} unexecuted</p>"
        )
    cov_html = (
        f"<h2>JaCoCo Coverage by Package</h2><table><thead><tr><th>Package</th><th>Line %</th><th>Lines</th><th>Branch %</th><th>Instruction %</th></tr></thead><tbody>{''.join(cov_rows)}</tbody></table>"
        if cov_rows
        else ""
    )
    cmds = "".join(f"<li><code>{html.escape(cmd)}</code></li>" for cmd in report["repeatable_commands"])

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
{cat_html}
{disc_html}
<h2>Category Breakdown</h2>
<table><thead><tr><th>Category</th><th>Total</th><th>Passed</th><th>Failed</th><th>Skipped</th></tr></thead>
<tbody>{''.join(rows)}</tbody></table>
{cov_html}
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
    parser.add_argument("--jacoco-xml", default="", help="Optional path to JaCoCo XML report")
    parser.add_argument("--test-src-dir", default="", help="Optional path to src/test/java for @Test reconciliation")
    parser.add_argument("--android-test-dir", default="", help="Optional path to src/androidTest/java for inventory")
    parser.add_argument("--catalogue-json", default="", help="Optional path to cairn_qa_test_catalogue.json")
    parser.add_argument("--ts-summary-json", default="", help="Optional path to TS test summary JSON")
    parser.add_argument("--output-dir", required=True, help="Directory where summary.json, summary.md, summary.html are written")
    parser.add_argument("--variant", default="debug", help="Build variant label")
    parser.add_argument("--min-tests", type=int, default=1, help="Minimum expected executed test count")
    parser.add_argument("--git-sha", default=os.environ.get("GITHUB_SHA", ""), help="Git commit SHA")
    parser.add_argument("--git-branch", default=os.environ.get("GITHUB_REF_NAME", ""), help="Git branch/ref")
    parser.add_argument("--ci-run-id", default=os.environ.get("GITHUB_RUN_ID", ""), help="CI workflow run ID")
    args = parser.parse_args(argv)

    junit_dir = Path(args.junit_dir)
    lint_xml = Path(args.lint_xml) if args.lint_xml else None
    jacoco_xml = Path(args.jacoco_xml) if args.jacoco_xml else None
    test_src_dir = Path(args.test_src_dir) if args.test_src_dir else None
    android_test_dir = Path(args.android_test_dir) if args.android_test_dir else None
    cat_json = Path(args.catalogue_json) if args.catalogue_json else None
    ts_json = Path(args.ts_summary_json) if args.ts_summary_json else None
    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    catalogue = load_catalogue(cat_json)
    tests_summary = parse_junit_xml_dir(junit_dir, catalogue)
    executed_keys = tests_summary.pop("executed_keys")
    skipped_keys = tests_summary.pop("skipped_keys")

    catalogue_reconciliation = reconcile_catalogue(catalogue, executed_keys, skipped_keys)
    discovered_unit = discover_kotlin_tests(test_src_dir)
    discovery_reconciliation = reconcile_discovered_tests(discovered_unit, executed_keys, skipped_keys)

    discovered_android = discover_kotlin_tests(android_test_dir)
    instrumentation_inventory = {
        "file_count": len(list(android_test_dir.rglob("*.kt"))) if android_test_dir and android_test_dir.is_dir() else 0,
        "test_count": len(discovered_android),
        "status": "NOT_EXECUTED_REQUIRES_DEVICE" if discovered_android else "NONE",
        "tests": discovered_android,
    }

    lint_summary = parse_lint_xml(lint_xml)
    coverage_summary = parse_jacoco_xml(jacoco_xml)
    ts_summary = None
    if ts_json and ts_json.is_file():
        try:
            ts_summary = json.loads(ts_json.read_text(encoding="utf-8"))
        except Exception:
            ts_summary = {"error": "failed_to_parse_ts_summary"}

    has_failure = (
        tests_summary["total"] <= 0
        or tests_summary["total"] < args.min_tests
        or tests_summary["failed"] > 0
        or tests_summary["errors"] > 0
        or tests_summary["skipped"] > 0
        or lint_summary["fatal"] > 0
        or lint_summary["errors"] > 0
        or (
            catalogue_reconciliation["enforced"]
            and (
                catalogue_reconciliation["catalogue_missing_count"] > 0
                or catalogue_reconciliation["catalogue_skipped_count"] > 0
            )
        )
        or (
            discovery_reconciliation["enforced"]
            and (
                discovery_reconciliation["unexecuted_count"] > 0
                or discovery_reconciliation["skipped_count"] > 0
            )
        )
    )

    report = {
        "schema_version": 2,
        "run_id": f"cairn-qa-{uuid.uuid4().hex[:12]}",
        "timestamp_utc": datetime.datetime.now(datetime.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "build_variant": args.variant,
        "provenance": {
            "git_sha": args.git_sha,
            "git_branch": args.git_branch,
            "ci_run_id": args.ci_run_id,
        },
        "status": "FAIL" if has_failure else "PASS",
        "tests": tests_summary,
        "lint": lint_summary,
        "coverage": coverage_summary,
        "catalogue_reconciliation": catalogue_reconciliation,
        "discovery_reconciliation": discovery_reconciliation,
        "instrumentation_inventory": instrumentation_inventory,
        "ts_summary": ts_summary,
        "repeatable_commands": [
            "cd native && ./gradlew :app:cairnQaVerify --no-daemon",
            "cd native && ./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport --no-daemon",
            "cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon",
            "python3 native/scripts/check_static_quality.py",
            "npm run lint && npm test && npm run build",
        ],
    }

    (out_dir / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    (out_dir / "summary.md").write_text(render_markdown(report), encoding="utf-8")
    (out_dir / "summary.html").write_text(render_html(report), encoding="utf-8")

    line_pct = coverage_summary.get("counters", {}).get("LINE", {}).get("pct", "n/a")
    print(
        f"[cairn-qa] status={report['status']} run_id={report['run_id']} "
        f"total={tests_summary['total']} passed={tests_summary['passed']} "
        f"failed={tests_summary['failed']} errors={tests_summary['errors']} "
        f"skipped={tests_summary['skipped']} "
        f"catalogue={catalogue_reconciliation['catalogue_executed']}/{catalogue_reconciliation['catalogue_total']} "
        f"discovered={discovery_reconciliation['executed_count']}/{discovery_reconciliation['discovered_total']} "
        f"line_cov={line_pct}% "
        f"lint_errors={lint_summary['errors'] + lint_summary['fatal']}"
    )
    print(f"[cairn-qa] reports written to {out_dir}")
    if has_failure:
        if tests_summary["total"] < args.min_tests:
            print(f"[cairn-qa] FAIL: executed {tests_summary['total']} tests (< min {args.min_tests})", file=sys.stderr)
        if tests_summary["skipped"] > 0:
            print(f"[cairn-qa] FAIL: {tests_summary['skipped']} test(s) were skipped", file=sys.stderr)
        if catalogue_reconciliation["catalogue_missing_count"] > 0:
            print(
                f"[cairn-qa] FAIL: {catalogue_reconciliation['catalogue_missing_count']} catalogue test(s) missing from JUnit XML",
                file=sys.stderr,
            )
        if discovery_reconciliation["unexecuted_count"] > 0:
            print(
                f"[cairn-qa] FAIL: {discovery_reconciliation['unexecuted_count']} discovered @Test method(s) did not execute",
                file=sys.stderr,
            )
        for fc in tests_summary["failed_cases"]:
            print(f"[cairn-qa] FAILED {fc['id']} ({fc['classname']}.{fc['method']}): {fc['message']}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
