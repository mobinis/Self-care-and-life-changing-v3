#!/usr/bin/env python3
"""Aggregates JVM JUnit XML, Android instrumentation XML, Gradle compile/build logs,
Monkey output, and Cairn-scoped Logcat crashes into a deduplicated BUG_LOG.md + bug-log.json.

Never reports CLEAN when Gradle failed or when --require-tests sees 0 executed tests.
Filters out benign Android OS / GMS background chatter in logcat so reports point cleanly
at real Cairn crashes, ANRs, and app-scoped exceptions.
"""

from __future__ import annotations

import argparse
import datetime
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

CAIRN_PKG = "io.github.mobinis.cairn"
CAIRN_CODE_PREFIX = "com.selfcarehero.nativeapp"

THREADTIME_RE = re.compile(
    r"^\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+(\d+)\s+\d+\s+([VDIWEFA])\s+([^:]+):\s*(.*)$"
)
START_PROC_CAIRN_RE = re.compile(r"Start proc\s+(\d+):io\.github\.mobinis\.cairn\b")
FATAL_EXCEPTION_RE = re.compile(r"FATAL EXCEPTION:\s*(\S*)")
PROCESS_LINE_RE = re.compile(r"\bProcess:\s*([^\s,]+)")
CAIRN_EXCEPTION_RE = re.compile(
    r"(OutOfMemoryError|SecurityException|SQLite(?:DatabaseCorrupt|Full|CantOpen)?Exception|"
    r"NoSuchElementException|IndexOutOfBoundsException|ActivityNotFoundException|"
    r"NullPointerException|IllegalStateException|DateTimeParseException|StackOverflowError)"
)
MONKEY_CRASH_RE = re.compile(r"(CRASH:.*|ANR in .*|shortMsg=.*|// NOT RESPONDING.*)")
GRADLE_ERROR_RE = re.compile(
    r"(^e:\s+file:///.*|^FAILURE:\s+Build failed.*|^> Task\s+:[\w:.-]+\s+FAILED|"
    r"^Execution failed for task\s+.*|Unresolved reference.*|Type mismatch.*|"
    r"No parameter with name.*|Argument type mismatch.*)"
)


def parse_junit_dir(root: Path | None, source_label: str) -> tuple[list[dict[str, Any]], int, int]:
    if not root or not root.is_dir():
        return [], 0, 0
    bugs: list[dict[str, Any]] = []
    xml_count = 0
    case_count = 0
    for xml_path in sorted(root.rglob("TEST-*.xml")):
        xml_count += 1
        try:
            tree = ET.parse(xml_path)
        except ET.ParseError as exc:
            bugs.append({
                "severity": "HIGH",
                "source": source_label,
                "signature": f"MALFORMED_XML:{xml_path.name}",
                "location": str(xml_path),
                "message": str(exc)[:400],
            })
            continue
        xroot = tree.getroot()
        suites = list(xroot.findall(".//testsuite")) if xroot.tag == "testsuites" else [xroot]
        for suite in suites:
            suite_name = suite.attrib.get("name", xml_path.stem)
            for case in suite.findall("testcase"):
                case_count += 1
                cls = case.attrib.get("classname", suite_name)
                meth = case.attrib.get("name", "unknown")
                for kind in ("failure", "error"):
                    node = case.find(kind)
                    if node is not None:
                        msg = (node.attrib.get("message") or node.text or kind).strip().replace("\n", " ")
                        bugs.append({
                            "severity": "HIGH" if kind == "error" else "MEDIUM",
                            "source": source_label,
                            "signature": f"{cls}#{meth}",
                            "location": xml_path.name,
                            "message": msg[:500],
                        })
    return bugs, xml_count, case_count


def parse_log_file(path: Path | None, source_label: str, pattern: re.Pattern[str]) -> list[dict[str, Any]]:
    if not path or not path.is_file():
        return []
    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    for line_no, raw in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), start=1):
        if pattern.search(raw):
            normalized = re.sub(r"\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+\d+\s+\d+\s+", "", raw).strip()
            sig = normalized[:120]
            if sig in seen:
                continue
            seen.add(sig)
            bugs.append({
                "severity": "CRITICAL" if ("FATAL EXCEPTION" in raw or "ANR in" in raw or "CRASH:" in raw) else "HIGH",
                "source": source_label,
                "signature": sig,
                "location": f"{path.name}:{line_no}",
                "message": normalized[:500],
            })
    return bugs


def parse_logcat_crashes(path: Path | None) -> list[dict[str, Any]]:
    """Parses Android logcat cleanly, grouping FATAL EXCEPTION blocks and filtering out
    benign system_server / GMS background logcat noise unrelated to Cairn.
    """
    if not path or not path.is_file():
        return []

    lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
    cairn_pids: set[str] = set()
    for raw in lines:
        m = START_PROC_CAIRN_RE.search(raw)
        if m:
            cairn_pids.add(m.group(1))
        tm = THREADTIME_RE.match(raw)
        if tm and (CAIRN_PKG in tm.group(4) or CAIRN_CODE_PREFIX in tm.group(4)):
            # Only attribute PID directly if logged by our app tag or Process: line
            if f"Process: {CAIRN_PKG}" in tm.group(4) or CAIRN_CODE_PREFIX in tm.group(3):
                cairn_pids.add(tm.group(1))

    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    n = len(lines)
    i = 0

    while i < n:
        raw = lines[i]
        tm = THREADTIME_RE.match(raw)
        pid = tm.group(1) if tm else None
        msg = tm.group(4) if tm else raw

        if f"ANR in {CAIRN_PKG}" in raw:
            sig = f"ANR:{CAIRN_PKG}"
            if sig not in seen:
                seen.add(sig)
                bugs.append({
                    "severity": "CRITICAL",
                    "source": "logcat",
                    "signature": sig,
                    "location": f"{path.name}:{i + 1}",
                    "message": msg.strip()[:500],
                })
            i += 1
            continue

        if "FATAL EXCEPTION" in raw:
            start_line = i + 1
            block_lines = [msg.strip()]
            j = i + 1
            while j < n and j < i + 30:
                nxt = lines[j]
                nxt_tm = THREADTIME_RE.match(nxt)
                nxt_tag = nxt_tm.group(3).strip() if nxt_tm else ""
                nxt_msg = nxt_tm.group(4).strip() if nxt_tm else nxt.strip()
                nxt_pid = nxt_tm.group(1) if nxt_tm else None
                if nxt_tm and pid and nxt_pid != pid and "AndroidRuntime" not in nxt_tag:
                    break
                if not nxt_msg:
                    break
                block_lines.append(nxt_msg)
                j += 1

            block_text = "\n".join(block_lines)
            proc_match = PROCESS_LINE_RE.search(block_text)
            other_process = proc_match and proc_match.group(1) != CAIRN_PKG and not proc_match.group(1).startswith(CAIRN_PKG + ":")
            has_cairn = (
                (proc_match and proc_match.group(1).startswith(CAIRN_PKG))
                or (CAIRN_PKG in block_text)
                or (CAIRN_CODE_PREFIX in block_text)
                or (pid is not None and pid in cairn_pids)
            )
            if not other_process or has_cairn:
                cairn_frame = next(
                    (ln.strip() for ln in block_lines if CAIRN_CODE_PREFIX in ln),
                    "",
                )
                exc_line = next(
                    (ln.strip() for ln in block_lines if "Exception" in ln or "Error" in ln or "Caused by" in ln),
                    block_lines[0],
                )
                sig_core = f"FATAL:{exc_line[:80]}" + (f"@{cairn_frame[:60]}" if cairn_frame else "")
                sig = sig_core[:120]
                if sig not in seen:
                    seen.add(sig)
                    bugs.append({
                        "severity": "CRITICAL",
                        "source": "logcat",
                        "signature": sig,
                        "location": f"{path.name}:{start_line}",
                        "message": " | ".join(block_lines[:6])[:500],
                    })
            i = j
            continue

        exc_m = CAIRN_EXCEPTION_RE.search(msg)
        if exc_m:
            belongs_to_cairn = (
                (pid is not None and pid in cairn_pids)
                or (CAIRN_PKG in msg)
                or (CAIRN_CODE_PREFIX in msg)
            )
            if belongs_to_cairn:
                normalized = re.sub(r"\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+\d+\s+\d+\s+", "", raw).strip()
                sig = normalized[:120]
                if sig not in seen:
                    seen.add(sig)
                    bugs.append({
                        "severity": "HIGH",
                        "source": "logcat",
                        "signature": sig,
                        "location": f"{path.name}:{i + 1}",
                        "message": normalized[:500],
                    })
        i += 1

    return bugs


def parse_gradle_log(path: Path | None, gradle_rc: int | None) -> list[dict[str, Any]]:
    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    if path and path.is_file():
        lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
        for line_no, raw in enumerate(lines, start=1):
            stripped = raw.strip()
            if GRADLE_ERROR_RE.search(stripped):
                rel_clean = re.sub(r"file:///.*?/native/", "native/", stripped)
                sig = rel_clean[:120]
                if sig in seen:
                    continue
                seen.add(sig)
                is_compile = stripped.startswith("e: file:///") or "Unresolved reference" in stripped or "mismatch" in stripped
                bugs.append({
                    "severity": "CRITICAL",
                    "source": "gradle_compile" if is_compile else "gradle_build",
                    "signature": sig,
                    "location": f"{path.name}:{line_no}",
                    "message": rel_clean[:500],
                })
    if gradle_rc is not None and gradle_rc != 0 and not bugs:
        bugs.append({
            "severity": "CRITICAL",
            "source": "gradle_build",
            "signature": f"GRADLE_EXIT_{gradle_rc}",
            "location": path.name if path else "gradle",
            "message": f"Gradle exited with code {gradle_rc} without emitting parsed compiler errors or test XML.",
        })
    return bugs


def render_markdown(report: dict[str, Any]) -> str:
    bugs = report["bugs"]
    lines = [
        "# Cairn Automated Bug Log",
        "",
        f"- **Generated (UTC):** `{report['generated_at_utc']}`",
        f"- **Status:** `{report['status']}`",
        f"- **JUnit XML Files Parsed:** `{report['junit_files_parsed']}` (`{report['junit_cases_found']}` test cases)",
        f"- **Total Unique Findings:** `{len(bugs)}`",
        "",
    ]
    if not bugs:
        lines.append("No build failures, test failures, Monkey crashes, ANRs, or fatal Cairn exceptions were found.")
        return "\n".join(lines) + "\n"

    lines.append("| # | Severity | Source | Signature | Location | Details |")
    lines.append("|---:|---|---|---|---|---|")
    for idx, b in enumerate(bugs, start=1):
        msg = b["message"].replace("|", "\\|")
        sig = b["signature"].replace("|", "\\|")
        lines.append(f"| {idx} | **{b['severity']}** | `{b['source']}` | `{sig}` | `{b['location']}` | {msg} |")
    lines.append("")
    lines.append("## Fix-One-By-One Checklist")
    for idx, b in enumerate(bugs, start=1):
        lines.append(f"- [ ] **Bug #{idx} ({b['severity']}):** `{b['signature']}` — `{b['location']}`")
    return "\n".join(lines) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Aggregate all Cairn QA results into a deduplicated bug log.")
    parser.add_argument("--jvm-xml-dir", default="", help="JVM test-results directory")
    parser.add_argument("--android-xml-dir", default="", help="connectedDebugAndroidTest results directory")
    parser.add_argument("--gradle-log", default="", help="Path to captured Gradle stdout/stderr log")
    parser.add_argument("--gradle-rc", type=int, default=None, help="Exit code of Gradle invocation")
    parser.add_argument("--require-tests", action="store_true", help="Flag an error if 0 JUnit testcases were found")
    parser.add_argument("--monkey-log", default="", help="Path to monkey.txt")
    parser.add_argument("--logcat-log", default="", help="Path to logcat.txt or crash-triage.txt")
    parser.add_argument("--output-dir", required=True, help="Output directory for BUG_LOG.md and bug-log.json")
    args = parser.parse_args(argv)

    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    bugs: list[dict[str, Any]] = []
    xml_total = 0
    cases_total = 0

    if args.jvm_xml_dir:
        found, x_n, c_n = parse_junit_dir(Path(args.jvm_xml_dir), "jvm_unit")
        bugs.extend(found); xml_total += x_n; cases_total += c_n
    if args.android_xml_dir:
        found, x_n, c_n = parse_junit_dir(Path(args.android_xml_dir), "android_emulator")
        bugs.extend(found); xml_total += x_n; cases_total += c_n
    if args.gradle_log or args.gradle_rc is not None:
        bugs.extend(parse_gradle_log(Path(args.gradle_log) if args.gradle_log else None, args.gradle_rc))
    if args.monkey_log:
        bugs.extend(parse_log_file(Path(args.monkey_log), "monkey_chaos", MONKEY_CRASH_RE))
    if args.logcat_log:
        bugs.extend(parse_logcat_crashes(Path(args.logcat_log)))

    build_failed = (args.gradle_rc is not None and args.gradle_rc != 0) or any(
        b["source"] in ("gradle_compile", "gradle_build") for b in bugs
    )
    if args.require_tests and cases_total == 0:
        bugs.append({
            "severity": "HIGH",
            "source": "qa_pipeline",
            "signature": "ZERO_TESTS_EXECUTED",
            "location": args.android_xml_dir or args.jvm_xml_dir or "junit",
            "message": "0 JUnit test cases were parsed — refusing to report CLEAN.",
        })

    order = {"CRITICAL": 0, "HIGH": 1, "MEDIUM": 2, "LOW": 3}
    bugs.sort(key=lambda item: (order.get(item["severity"], 9), item["signature"]))

    if not bugs:
        status = "CLEAN"
    elif build_failed or (args.require_tests and cases_total == 0):
        status = "BUILD_OR_INFRA_FAILED"
    else:
        status = "BUGS_FOUND"

    report = {
        "schema_version": 2,
        "generated_at_utc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "status": status,
        "junit_files_parsed": xml_total,
        "junit_cases_found": cases_total,
        "total_unique_bugs": len(bugs),
        "bugs": bugs,
    }
    (out_dir / "bug-log.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    md = render_markdown(report)
    (out_dir / "BUG_LOG.md").write_text(md, encoding="utf-8")
    print(md)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
