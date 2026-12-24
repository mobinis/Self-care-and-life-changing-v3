#!/usr/bin/env python3
"""Bug Radar v3: Aggregates JVM JUnit XML, Android instrumentation XML, Android Lint XML,
Gradle compile/build logs, Chaos harness failures, Monkey output, Cairn-scoped Logcat
crashes, and per-test timing leaderboards into a deduplicated BUG_LOG.md + bug-log.json.

Never reports CLEAN when Gradle failed, when Lint reported Error/Fatal, or when
--require-tests sees 0 executed tests. Filters benign Android OS / GMS background
noise in logcat so reports highlight real Cairn defects.
"""

from __future__ import annotations

import argparse
import datetime
import hashlib
import json
import re
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

CAIRN_PKG = "io.github.mobinis.cairn"
CAIRN_CODE_PREFIX = "com.selfcarehero.nativeapp"

THREADTIME_RE = re.compile(
    r"^\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+(\d+)\s+\d+\s+([VDIWEFA])\s+([^:]+):\s*(.*)$"
)
START_PROC_CAIRN_RE = re.compile(r"Start proc\s+(\d+):io\.github\.mobinis\.cairn\b")
PROCESS_LINE_RE = re.compile(r"\bProcess:\s*([^\s,]+)")
CAIRN_EXCEPTION_RE = re.compile(
    r"(OutOfMemoryError|SecurityException|SQLite(?:DatabaseCorrupt|Full|CantOpen)?Exception|"
    r"NoSuchElementException|IndexOutOfBoundsException|ActivityNotFoundException|"
    r"NullPointerException|IllegalStateException|DateTimeParseException|StackOverflowError)"
)
MONKEY_CRASH_RE = re.compile(r"(CRASH:.*|ANR in .*|shortMsg=.*|// NOT RESPONDING.*)")
GRADLE_SUMMARY_RE = re.compile(
    r"(^> Task\s+:[\w:.-]+\s+FAILED\b|^Execution failed for task\s+.*|^FAILURE:\s+Build failed.*)"
)
GRADLE_COMPILE_RE = re.compile(
    r"(^e:\s+(?:file:///|native/|/).*|^e:\s+.*(?:error|Unresolved|mismatch|Overload|Expecting|exhaustiveness).*|"
    r"Unresolved reference.*|Type mismatch.*|Argument type mismatch.*|"
    r"No parameter with name.*|'when' expression must be exhaustive.*|"
    r"Overload resolution ambiguity.*|Return type mismatch.*)"
)
JUNIT_INFRA_RE = re.compile(
    r"(Failed to fetch maven artifact\s+\S+|"
    r"Could not resolve\s+\S+|"
    r"Could not download\s+\S+|"
    r"Could not GET\s+\S+|"
    r"java\.net\.UnknownHostException(?::\s*\S+)?|"
    r"No space left on device|"
    r"Cannot allocate memory)",
    re.IGNORECASE,
)


def normalize_signature(signature: str) -> str:
    """Strips line numbers, timestamps, and hex addresses so shifting code does not mint duplicates."""
    s = signature.strip().lower()
    s = re.sub(r"\b\d{4}-\d{2}-\d{2}[t ]\d{2}:\d{2}:\d{2}(?:\.\d+)?z?\b", "<ts>", s)
    s = re.sub(r":\d+:\d+", ":<loc>", s)
    s = re.sub(r":\d+\b", ":<line>", s)
    s = re.sub(r"\bline\s+\d+\b", "line <n>", s)
    s = re.sub(r"\b0x[0-9a-f]{4,}\b", "<hex>", s)
    s = re.sub(r"\s+", " ", s)
    return s[:160]


def compute_fingerprint(source: str, signature: str) -> str:
    raw = f"{source}|{normalize_signature(signature)}".encode("utf-8", errors="replace")
    return hashlib.sha256(raw).hexdigest()[:12]


def infer_category(source: str, signature: str, message: str = "") -> str:
    blob = f"{signature} {message}".upper()
    if source == "gradle_compile":
        return "COMPILE"
    if source == "android_lint":
        return "LINT"
    if source == "chaos_harness":
        return "CHAOS"
    if source in ("gradle_build", "qa_pipeline"):
        return "INFRA"
    if "ANR" in blob or "NOT RESPONDING" in blob:
        return "ANR"
    if source == "monkey_chaos" or "FATAL:" in blob or "CRASH" in blob or "PROCESSCRASH" in blob:
        return "CRASH"
    if source in ("jvm_unit", "android_emulator"):
        return "TEST_FAILURE"
    return "CRASH" if source == "logcat" else "INFRA"


def infer_finding_class(source: str, category: str, message: str = "") -> str:
    msg_up = message.upper()
    if any(
        tok in msg_up
        for tok in (
            "UNABLE TO FIND INSTRUMENTATION",
            "TEST RUN FAILED TO COMPLETE",
            "NO TESTS FOUND",
            "INSTALL_FAILED_TEST_ONLY",
            "TEST INVENTORY",
            "TEST_HARNESS",
        )
    ):
        return "test_harness_defect"
    if "TIMED OUT WHILE" in msg_up or "INCONCLUSIVE" in msg_up or "WITHOUT EMITTING" in msg_up:
        return "inconclusive"
    if category == "INFRA" or source in ("qa_pipeline", "gradle_build"):
        return "infra_failure"
    if category in ("COMPILE", "LINT", "CRASH", "ANR", "STRICT_MODE", "CHAOS"):
        return "app_defect"
    if source in ("jvm_unit", "android_emulator") and category == "TEST_FAILURE":
        if "TIMED OUT" in msg_up:
            return "inconclusive"
        if "MISSING REQUIRED" in msg_up or "EXPECTED ROLE.TAB" in msg_up:
            return "app_defect"
        return "app_defect"
    return "inconclusive"


def make_bug(
    *,
    severity: str,
    source: str,
    signature: str,
    location: str,
    message: str,
    category: str | None = None,
    finding_class: str | None = None,
) -> dict[str, Any]:
    sig = signature[:120]
    cat = category or infer_category(source, sig, message)
    fclass = finding_class or infer_finding_class(source, cat, message)
    return {
        "fingerprint": compute_fingerprint(source, sig),
        "category": cat,
        "finding_class": fclass,
        "severity": severity,
        "source": source,
        "signature": sig,
        "location": location,
        "message": message[:1500],
    }


def parse_junit_dir(
    root: Path | None,
    source_label: str,
) -> tuple[list[dict[str, Any]], int, int, dict[str, int]]:
    counts = {"passed": 0, "failed": 0, "skipped": 0}
    if not root or not root.is_dir():
        return [], 0, 0, counts
    bugs: list[dict[str, Any]] = []
    infra_groups: dict[str, dict[str, Any]] = {}
    xml_count = 0
    case_count = 0
    for xml_path in sorted(root.rglob("TEST-*.xml")):
        xml_count += 1
        try:
            tree = ET.parse(xml_path)
        except ET.ParseError as exc:
            bugs.append(
                make_bug(
                    severity="HIGH",
                    source=source_label,
                    signature=f"MALFORMED_XML:{xml_path.name}",
                    location=str(xml_path),
                    message=str(exc),
                    category="INFRA",
                    finding_class="infra_failure",
                )
            )
            continue
        xroot = tree.getroot()
        suites = list(xroot.findall(".//testsuite")) if xroot.tag == "testsuites" else [xroot]
        for suite in suites:
            suite_name = suite.attrib.get("name", xml_path.stem)
            for case in suite.findall("testcase"):
                case_count += 1
                cls = case.attrib.get("classname", suite_name)
                meth = case.attrib.get("name", "unknown")
                if case.find("skipped") is not None:
                    counts["skipped"] += 1
                    continue
                had_failure = False
                for kind in ("failure", "error"):
                    node = case.find(kind)
                    if node is not None:
                        had_failure = True
                        counts["failed"] += 1
                        err_type = node.attrib.get("type", "")
                        attr_msg = (node.attrib.get("message") or "").strip()
                        body_txt = (node.text or "").strip()
                        if body_txt and (not attr_msg or attr_msg.endswith(":") or (len(attr_msg) < 80 and "\n" in body_txt)):
                            body_head = body_txt.split("\n\tat ", 1)[0].strip()
                            msg = (body_head or attr_msg or kind).replace("\n", " | ")
                        else:
                            msg = (attr_msg or body_txt or kind).replace("\n", " ")
                        is_crash = err_type == "ProcessCrash" or "process crashed" in msg.lower()
                        infra_match = None if is_crash else JUNIT_INFRA_RE.search(msg)
                        if infra_match:
                            infra_detail = re.sub(r"\s+", " ", infra_match.group(1).strip().rstrip(".,;:"))
                            infra_sig = f"JUNIT_INFRA:{infra_detail}"[:120]
                            test_id = f"{cls}#{meth}"
                            parent = infra_groups.get(infra_sig)
                            if parent is None:
                                parent = make_bug(
                                    severity="HIGH",
                                    source=source_label,
                                    signature=infra_sig,
                                    location=xml_path.name,
                                    message=msg,
                                    category="INFRA",
                                    finding_class="infra_failure",
                                )
                                parent["affected_count"] = 1
                                parent["child_evidence"] = []
                                infra_groups[infra_sig] = parent
                                bugs.append(parent)
                            else:
                                parent["affected_count"] = int(parent.get("affected_count", 1)) + 1
                                children = parent.setdefault("child_evidence", [])
                                if len(children) < 25:
                                    children.append(test_id)
                        else:
                            bugs.append(
                                make_bug(
                                    severity="CRITICAL" if is_crash else ("HIGH" if kind == "error" else "MEDIUM"),
                                    source=source_label,
                                    signature=f"{cls}#{meth}",
                                    location=xml_path.name,
                                    message=msg,
                                    category="CRASH" if is_crash else "TEST_FAILURE",
                                    finding_class="app_defect",
                                )
                            )
                        break
                if not had_failure:
                    counts["passed"] += 1
    return bugs, xml_count, case_count, counts


def parse_lint_xml(path: Path | None) -> list[dict[str, Any]]:
    """Parses Android Lint XML (lint-results-debug.xml) for Error/Fatal issues."""
    if not path or not path.is_file():
        return []
    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        return [
            make_bug(
                severity="HIGH",
                source="android_lint",
                signature=f"MALFORMED_LINT_XML:{path.name}",
                location=str(path),
                message=str(exc),
                category="INFRA",
            )
        ]

    for issue in tree.getroot().findall(".//issue"):
        sev_raw = issue.attrib.get("severity", "").strip()
        if sev_raw not in ("Fatal", "Error"):
            continue
        issue_id = issue.attrib.get("id", "LintError").strip()
        message = issue.attrib.get("message", "").strip().replace("\n", " ")
        loc_node = issue.find("location")
        loc_str = path.name
        if loc_node is not None:
            raw_file = loc_node.attrib.get("file", "")
            rel_file = re.sub(r"^.*?/native/", "native/", raw_file) if "/native/" in raw_file else Path(raw_file).name
            line = loc_node.attrib.get("line", "")
            loc_str = f"{rel_file}:{line}" if line else rel_file
        sig = f"{issue_id}@{loc_str}"[:120]
        if sig in seen:
            continue
        seen.add(sig)
        bugs.append(
            make_bug(
                severity="CRITICAL" if sev_raw == "Fatal" else "HIGH",
                source="android_lint",
                signature=sig,
                location=loc_str,
                message=message,
                category="LINT",
            )
        )
    return bugs


def parse_chaos_failures(path: Path | None) -> list[dict[str, Any]]:
    if not path or not path.is_file():
        return []
    bugs: list[dict[str, Any]] = []
    seen: set[str] = set()
    for line_no, raw in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), start=1):
        line = raw.strip()
        if not line:
            continue
        parts = [p.strip() for p in line.split("|", 2)]
        step = parts[0] if parts else line[:60]
        kind = parts[1].upper() if len(parts) >= 2 else ""
        detail = parts[2] if len(parts) >= 3 else (parts[1] if len(parts) >= 2 else line)
        sig = f"CHAOS:{step}"[:120]
        if sig in seen:
            continue
        seen.add(sig)
        if kind.startswith("INFRA") or kind in ("CMD_FAILED", "DUMP_FAILED", "LOGCAT_FAILED"):
            sev = "HIGH"
            cat = "INFRA"
        elif kind == "CAIRN_ANR" or "CAIRN_ANR" in detail.upper():
            sev = "CRITICAL"
            cat = "ANR"
        elif kind in ("DEAD", "CAIRN_CRASH", "CRASH_OR_SEC_EXCEPTION") or "dead" in detail.lower() or "crash" in detail.lower():
            sev = "CRITICAL"
            cat = "CRASH" if kind != "DEAD" else "CHAOS"
        else:
            sev = "HIGH"
            cat = "CHAOS"
        bugs.append(
            make_bug(
                severity=sev,
                source="chaos_harness",
                signature=sig,
                location=f"{path.name}:{line_no}",
                message=f"[{kind or 'CHAOS'}] {detail}" if kind else detail,
                category=cat,
            )
        )
    return bugs


def count_jsonl_events(path: Path | None) -> int:
    if not path or not path.is_file():
        return 0
    return sum(
        1 for line in path.read_text(encoding="utf-8", errors="replace").splitlines() if line.strip()
    )


def parse_rc_arg(raw: str) -> int | None:
    text = raw.strip()
    if not text:
        return None
    candidate = Path(text)
    if candidate.is_file():
        text = candidate.read_text(encoding="utf-8", errors="replace").strip()
        if not text:
            return None
    try:
        return int(text)
    except ValueError:
        return 1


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
            is_anr = "ANR in" in raw or "NOT RESPONDING" in raw
            is_crit = is_anr or "FATAL EXCEPTION" in raw or "CRASH:" in raw
            bugs.append(
                make_bug(
                    severity="CRITICAL" if is_crit else "HIGH",
                    source=source_label,
                    signature=sig,
                    location=f"{path.name}:{line_no}",
                    message=normalized,
                    category="ANR" if is_anr else "CRASH",
                )
            )
    return bugs


def parse_logcat_crashes(path: Path | None) -> list[dict[str, Any]]:
    """Parses Android logcat, grouping FATAL EXCEPTION blocks and filtering benign
    system_server / GMS chatter unrelated to Cairn.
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
        tag = tm.group(3).strip() if tm else ""
        msg = tm.group(4) if tm else raw

        if "ANR in " in raw:
            anr_m = re.search(r"ANR in\s+([^\s(,:]+)", msg)
            anr_proc = anr_m.group(1) if anr_m else ""
            if anr_proc == CAIRN_PKG or CAIRN_PKG in raw:
                sig = f"ANR:{CAIRN_PKG}"
                if sig not in seen:
                    seen.add(sig)
                    bugs.append(
                        make_bug(
                            severity="CRITICAL",
                            source="logcat",
                            signature=sig,
                            location=f"{path.name}:{i + 1}",
                            message=msg.strip(),
                            category="ANR",
                        )
                    )
                i += 1
                continue
            if anr_proc in ("com.google.android.apps.nexuslauncher", "com.android.systemui"):
                sig = f"INFRA_ANR:{anr_proc}"
                if sig not in seen:
                    seen.add(sig)
                    bugs.append(
                        make_bug(
                            severity="HIGH",
                            source="logcat",
                            signature=sig,
                            location=f"{path.name}:{i + 1}",
                            message=f"Platform/Launcher process ANR ({anr_proc}): {msg.strip()}",
                            category="INFRA",
                        )
                    )
                i += 1
                continue

        if "FATAL EXCEPTION" in raw:
            start_line = i + 1
            block_lines = [msg.strip()]
            j = i + 1
            while j < n and j < i + 30:
                nxt = lines[j]
                if (
                    "FATAL EXCEPTION" in nxt
                    or "StrictMode policy violation" in nxt
                    or "ANR in " in nxt
                ):
                    break
                nxt_tm = THREADTIME_RE.match(nxt)
                nxt_msg = nxt_tm.group(4).strip() if nxt_tm else nxt.strip()
                nxt_pid = nxt_tm.group(1) if nxt_tm else None
                nxt_tag = nxt_tm.group(3).strip() if nxt_tm else ""
                if nxt_tm and pid and nxt_pid != pid:
                    break
                if nxt_tm and tag and nxt_tag and nxt_tag != tag:
                    break
                if not nxt_msg:
                    break
                block_lines.append(nxt_msg)
                j += 1

            block_text = "\n".join(block_lines)
            proc_match = PROCESS_LINE_RE.search(block_text)
            other_process = (
                proc_match
                and proc_match.group(1) != CAIRN_PKG
                and not proc_match.group(1).startswith(CAIRN_PKG + ":")
            )
            has_cairn = (
                (proc_match and proc_match.group(1).startswith(CAIRN_PKG))
                or (CAIRN_PKG in block_text)
                or (CAIRN_CODE_PREFIX in block_text)
                or (pid is not None and pid in cairn_pids)
            )
            framework_tool_only = (
                bool(
                    re.search(
                        r"\b(?:com\.android\.uiautomator\.|com\.android\.commands\.uiautomator|com\.android\.server\.wm\.)",
                        block_text,
                    )
                )
                and CAIRN_CODE_PREFIX not in block_text
                and not (proc_match and proc_match.group(1).startswith(CAIRN_PKG))
            )
            if (not other_process or has_cairn) and not framework_tool_only:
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
                    bugs.append(
                        make_bug(
                            severity="CRITICAL",
                            source="logcat",
                            signature=sig,
                            location=f"{path.name}:{start_line}",
                            message=" | ".join(block_lines[:6]),
                            category="CRASH",
                        )
                    )
            i = j
            continue

        if "StrictMode policy violation" in msg or (
            tag == "StrictMode" and "violation" in msg.lower()
        ):
            start_line = i + 1
            block_lines = [msg.strip()]
            j = i + 1
            while j < n and j < i + 48:
                nxt = lines[j]
                nxt_tm = THREADTIME_RE.match(nxt)
                nxt_pid = nxt_tm.group(1) if nxt_tm else None
                nxt_tag = nxt_tm.group(3).strip() if nxt_tm else ""
                nxt_msg = nxt_tm.group(4).strip() if nxt_tm else nxt.strip()
                if nxt_tm and pid and nxt_pid != pid:
                    break
                if nxt_tag and nxt_tag != "StrictMode":
                    break
                if not nxt_msg or (nxt_msg and "StrictMode policy violation" in nxt_msg):
                    break
                block_lines.append(nxt_msg)
                j += 1

            block_text = "\n".join(block_lines)
            other_pkg_in_stack = bool(
                re.search(
                    r"(?:\b(?:com\.google\.android\.gms|com\.android\.systemui|system_server|com\.android\.server\.wm\.|com\.android\.uiautomator\.)|com\.android\.internal\.util\.FastPrintWriter|IInputMethodManager\$Stub\$Proxy\.startInputOrWindowGainedFocus|android\.view\.(?:InsetsSourceControl|SurfaceControl)\.finalize\b)",
                    block_text,
                )
                and CAIRN_CODE_PREFIX not in block_text
            )
            belongs_to_cairn = not other_pkg_in_stack and (
                (pid is not None and pid in cairn_pids)
                or (CAIRN_PKG in block_text)
                or (CAIRN_CODE_PREFIX in block_text)
            )
            if belongs_to_cairn:
                kind_match = re.search(r"(DiskReadViolation|DiskWriteViolation|NetworkViolation|CustomSlowCallViolation|[A-Za-z0-9]+Violation)", block_text)
                kind_label = kind_match.group(1) if kind_match else "StrictModeViolation"
                cairn_frame = next(
                    (ln.strip() for ln in block_lines if CAIRN_CODE_PREFIX in ln),
                    "",
                )
                sig_core = f"STRICT_MODE:{kind_label}" + (f"@{cairn_frame[:72]}" if cairn_frame else "")
                sig = sig_core[:120]
                if sig not in seen:
                    seen.add(sig)
                    bugs.append(
                        make_bug(
                            severity="HIGH",
                            source="logcat",
                            signature=sig,
                            location=f"{path.name}:{start_line}",
                            message=" | ".join(block_lines[:48]),
                            category="STRICT_MODE",
                        )
                    )
            i = j
            continue

        exc_m = CAIRN_EXCEPTION_RE.search(msg)
        if exc_m:
            is_benign_binder_finalized = (
                tag == "System"
                and "Binder has been finalized!" in msg
                and CAIRN_CODE_PREFIX not in msg
            )
            belongs_to_cairn = (
                not is_benign_binder_finalized
                and (
                    (pid is not None and pid in cairn_pids)
                    or (CAIRN_PKG in msg)
                    or (CAIRN_CODE_PREFIX in msg)
                )
            )
            if belongs_to_cairn:
                normalized = re.sub(r"\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d+\s+\d+\s+\d+\s+", "", raw).strip()
                sig = normalized[:120]
                if sig not in seen:
                    seen.add(sig)
                    bugs.append(
                        make_bug(
                            severity="HIGH",
                            source="logcat",
                            signature=sig,
                            location=f"{path.name}:{i + 1}",
                            message=normalized,
                            category="CRASH",
                        )
                    )
        i += 1

    return bugs


def _classify_gradle_failure_without_compile(
    lines: list[str],
    summary_lines: list[dict[str, str]],
    path: Path | None,
    gradle_rc: int | None,
) -> dict[str, Any]:
    joined = "\n".join(lines)
    upper = joined.upper()
    loc = summary_lines[0]["location"] if summary_lines else (path.name if path else "gradle")

    def _pick_detail(patterns: tuple[str, ...]) -> str:
        for raw in lines:
            st = raw.strip()
            if any(re.search(pat, st, re.IGNORECASE) for pat in patterns):
                return st[:350]
        return summary_lines[0]["message"] if summary_lines else f"Gradle exited with code {gradle_rc}"

    infra_patterns = (
        (r"SDK location not found|Failed to find target with hash string|Build Tools revision|Java toolchain|Could not determine java version", "GRADLE_INFRA_MISSING_SDK"),
        (r"No connected devices|DeviceException|emulator.*offline|Unable to detect adb|INSTALL_FAILED_INSUFFICIENT_STORAGE", "GRADLE_INFRA_EMULATOR"),
        (r"Could not resolve|Could not GET|UnknownHostException|Connection timed out|Read timed out|ConnectException|PKIX path building failed|502 Bad Gateway|503 Service Unavailable", "GRADLE_INFRA_NETWORK"),
        (r"Gradle build daemon disappeared|OutOfMemoryError: Metaspace|No space left on device", "GRADLE_INFRA_DAEMON_OR_DISK"),
    )
    for pat, sig_prefix in infra_patterns:
        if re.search(pat, joined, re.IGNORECASE):
            detail = _pick_detail((pat,))
            bug = make_bug(
                severity="CRITICAL",
                source="gradle_build",
                signature=f"{sig_prefix}:{detail[:80]}",
                location=loc,
                message=detail,
                category="INFRA",
                finding_class="infra_failure",
            )
            if summary_lines:
                bug["build_summary_evidence"] = summary_lines
            return bug

    harness_patterns = (
        r"Unable to find instrumentation info|Test run failed to complete|No tests found|INSTALL_FAILED_TEST_ONLY",
    )
    if any(re.search(pat, joined, re.IGNORECASE) for pat in harness_patterns):
        detail = _pick_detail(harness_patterns)
        bug = make_bug(
            severity="HIGH",
            source="gradle_build",
            signature=f"GRADLE_HARNESS:{detail[:90]}",
            location=loc,
            message=detail,
            category="TEST_FAILURE",
            finding_class="test_harness_defect",
        )
        if summary_lines:
            bug["build_summary_evidence"] = summary_lines
        return bug

    app_build_patterns = (
        r"Android resource linking failed|AAPT:\s*error:|Manifest merger failed|Duplicate class|Missing classes detected while running R8|Room cannot verify the data integrity",
    )
    if any(re.search(pat, joined, re.IGNORECASE) for pat in app_build_patterns):
        detail = _pick_detail(app_build_patterns)
        bug = make_bug(
            severity="HIGH",
            source="gradle_build",
            signature=f"GRADLE_APP_BUILD:{detail[:90]}",
            location=loc,
            message=detail,
            category="COMPILE",
            finding_class="app_defect",
        )
        if summary_lines:
            bug["build_summary_evidence"] = summary_lines
        return bug

    # Extract any non-generic '* What went wrong:' or 'Caused by:' line before declaring inconclusive.
    detail_line = ""
    for idx, raw in enumerate(lines):
        st = raw.strip()
        if st.startswith("Caused by:") or st.startswith("> ") and not GRADLE_SUMMARY_RE.search(st):
            detail_line = st
            break
        if "* What went wrong:" in st and idx + 1 < len(lines):
            nxt = lines[idx + 1].strip()
            if nxt and not GRADLE_SUMMARY_RE.search(nxt):
                detail_line = nxt
                break

    msg = detail_line or (
        f"Gradle exited with code {gradle_rc} without emitting parsed compiler errors, test XML, or known infra diagnostics."
    )
    if "EMULATOR" in upper or "TIMEOUT" in upper:
        fclass = "infra_failure"
    else:
        fclass = "inconclusive"
    bug = make_bug(
        severity="CRITICAL" if gradle_rc is not None and gradle_rc != 0 else "HIGH",
        source="gradle_build",
        signature=f"GRADLE_EXIT_{gradle_rc if gradle_rc is not None else 'FAILED'}",
        location=loc,
        message=msg,
        category="INFRA",
        finding_class=fclass,
    )
    if summary_lines:
        bug["build_summary_evidence"] = summary_lines
    return bug


def parse_gradle_log(
    path: Path | None,
    gradle_rc: int | None,
    primary_bugs: list[dict[str, Any]] | None = None,
) -> list[dict[str, Any]]:
    compile_bugs: list[dict[str, Any]] = []
    summary_lines: list[dict[str, str]] = []
    seen_compile: set[str] = set()
    seen_summary: set[str] = set()
    lines: list[str] = []

    if path and path.is_file():
        lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
        for line_no, raw in enumerate(lines, start=1):
            stripped = raw.strip()
            if not stripped:
                continue
            rel_clean = re.sub(r"file:///.*?/native/", "native/", stripped)
            if GRADLE_SUMMARY_RE.search(stripped):
                sig = rel_clean[:120]
                if sig not in seen_summary:
                    seen_summary.add(sig)
                    summary_lines.append({
                        "signature": sig,
                        "location": f"{path.name}:{line_no}",
                        "message": rel_clean[:300],
                    })
                continue
            if GRADLE_COMPILE_RE.search(stripped):
                sig = rel_clean[:120]
                if sig in seen_compile:
                    continue
                seen_compile.add(sig)
                compile_bugs.append(
                    make_bug(
                        severity="HIGH",
                        source="gradle_compile",
                        signature=sig,
                        location=f"{path.name}:{line_no}",
                        message=rel_clean,
                        category="COMPILE",
                        finding_class="app_defect",
                    )
                )

    if compile_bugs:
        grouped = group_cascading_compile_errors(compile_bugs)
        if summary_lines and grouped:
            grouped[0]["build_summary_evidence"] = summary_lines
        return grouped

    # If JUnit/Lint already recorded primary defects explaining a failed test/lint task, attach summary lines cleanly.
    primary_list = primary_bugs or []
    summary_blob = " ".join(s["signature"] for s in summary_lines).lower()
    explained_by_primary = bool(primary_list) and (
        not summary_lines
        or ":test" in summary_blob
        or "lint" in summary_blob
        or "androidtest" in summary_blob
        or "cairnqareport" in summary_blob
    )
    if explained_by_primary:
        if summary_lines:
            primary_list[0].setdefault("build_summary_evidence", []).extend(summary_lines)
        return []

    if (gradle_rc is not None and gradle_rc != 0) or summary_lines:
        return [_classify_gradle_failure_without_compile(lines, summary_lines, path, gradle_rc)]
    return []


def group_cascading_compile_errors(bugs: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """Groups multiple compile errors in the same source file into one parent incident with child_evidence."""
    grouped: dict[str, dict[str, Any]] = {}
    passthrough: list[dict[str, Any]] = []
    for bug in bugs:
        if bug.get("source") != "gradle_compile":
            passthrough.append(bug)
            continue
        m = re.search(r"(native/[^\s:]+\.kt|\b[\w.-]+\.kt)", bug.get("message", ""))
        key = m.group(1).lower() if m else bug.get("signature", "").lower()
        existing = grouped.get(key)
        if existing is None:
            parent = dict(bug)
            parent["child_evidence"] = []
            grouped[key] = parent
        else:
            existing["child_evidence"].append({
                "signature": bug.get("signature", ""),
                "location": bug.get("location", ""),
                "message": bug.get("message", "")[:300],
            })
    return list(grouped.values()) + passthrough


def load_timings(path: Path | None, slow_test_ms: float) -> tuple[list[dict[str, Any]], dict[str, Any] | None]:
    if not path or not path.is_file():
        return [], None
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, OSError):
        return [], None
    slow = list(data.get("slow_tests") or [])[:15]
    summary = {
        "total_duration_ms": data.get("total_duration_ms", 0),
        "slow_threshold_ms": slow_test_ms,
        "slow_count": sum(1 for t in (data.get("tests") or []) if float(t.get("duration_ms", 0)) >= slow_test_ms),
    }
    return slow, summary


def render_markdown(report: dict[str, Any]) -> str:
    bugs = report["bugs"]
    counts = report.get("counts") or {}
    meta = report.get("run_metadata") or {}
    lines = [
        "# Cairn Automated Bug Log",
        "",
        f"- **Generated (UTC):** `{report['generated_at_utc']}`",
        f"- **Status:** `{report['status']}`",
        f"- **Verification Mode:** `{meta.get('mode', 'runtime')}`"
        + (" (static signal only — NOT runtime proof)" if meta.get("static_only") else ""),
        f"- **JUnit XML Files Parsed:** `{report['junit_files_parsed']}` (`{report['junit_cases_found']}` test cases)",
        f"- **Outcome Counts:** `passed={counts.get('passed', 0)}` · `failed={counts.get('failed', 0)}` · "
        f"`skipped={counts.get('skipped', 0)}` · `blocked={counts.get('blocked', 0)}` · "
        f"`not_run={counts.get('not_run', 0)}` · `inconclusive={counts.get('inconclusive', 0)}`",
        f"- **Total Unique Findings:** `{len(bugs)}`",
    ]
    timing_summary = report.get("timing_summary")
    if timing_summary:
        lines.append(
            f"- **Instrumentation Wall Time:** `{float(timing_summary['total_duration_ms']) / 1000.0:.2f}s` "
            f"(`{timing_summary['slow_count']}` tests >= `{float(timing_summary['slow_threshold_ms']):.0f}ms`)"
        )
    if report.get("chaos_events_found") is not None:
        lines.append(f"- **Exploration Steps Executed:** `{report['chaos_events_found']}`")
    coverage = report.get("coverage")
    if coverage:
        lines.append(
            f"- **Route / Hub Coverage:** `apk_installed={coverage.get('apk_installed')}` · "
            f"`routes={coverage.get('visited_routes', 0)}/{coverage.get('expected_routes', 0)}` "
            f"(pass `{coverage.get('passed_routes', 0)}`) · "
            f"`hubs={coverage.get('visited_hubs', 0)}/{coverage.get('expected_hubs', 0)}` "
            f"(pass `{coverage.get('passed_hubs', 0)}`)"
        )
    lines.append("")

    if not bugs:
        lines.append("No build failures, Lint errors, test failures, chaos/Monkey crashes, ANRs, or fatal Cairn exceptions were found.")
    else:
        lines.append("| # | Severity | Class | Category | Source | Signature | Location | Details |")
        lines.append("|---:|---|---|---|---|---|---|---|")
        for idx, b in enumerate(bugs, start=1):
            msg = b["message"].replace("|", "\\|")
            children = b.get("child_evidence") or []
            if children:
                affected_n = int(b.get("affected_count") or (len(children) + 1))
                if b.get("category") == "INFRA":
                    msg = f"{msg} ({affected_n} affected test(s) collapsed into 1 shared root cause)"
                else:
                    msg = f"{msg} (+{len(children)} cascading in same file)"
            summary_ev = b.get("build_summary_evidence") or []
            if summary_ev:
                msg = f"{msg} (+{len(summary_ev)} build summary line(s))"
            sig = b["signature"].replace("|", "\\|")
            fclass = b.get("finding_class", "inconclusive")
            lines.append(
                f"| {idx} | **{b['severity']}** | `{fclass}` | `{b['category']}` | `{b['source']}` | `{sig}` | `{b['location']}` | {msg} |"
            )
        lines.append("")
        lines.append("## Fix-One-By-One Checklist")
        for idx, b in enumerate(bugs, start=1):
            fclass = b.get("finding_class", "inconclusive")
            lines.append(
                f"- [ ] **Bug #{idx} ({b['severity']} / {fclass} / {b['category']}):** `{b['signature']}` — `{b['location']}` (`{b['fingerprint']}`)"
            )

    slow_tests = report.get("slow_tests") or []
    if slow_tests:
        lines.extend(["", "## Slowest Tests", "| # | Duration | Status | Test |", "|---:|---:|---|---|"])
        for idx, item in enumerate(slow_tests[:10], start=1):
            cls_short = str(item.get("classname", "")).rsplit(".", 1)[-1]
            lines.append(
                f"| {idx} | `{float(item.get('duration_ms', 0)):.0f}ms` | `{item.get('status', 'unknown')}` | `{cls_short}#{item.get('name', 'unknown')}` |"
            )
    return "\n".join(lines) + "\n"


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)

        # JUnit XML fixture (1 pass, 1 failure, 1 crash error)
        xml_dir = tmp_path / "junit"
        xml_dir.mkdir()
        (xml_dir / "TEST-Sample.xml").write_text(
            """<?xml version="1.0" encoding="utf-8"?>
<testsuite name="com.selfcarehero.nativeapp.SampleTest" tests="3" failures="1" errors="1" skipped="0">
  <testcase classname="com.selfcarehero.nativeapp.SampleTest" name="passes"/>
  <testcase classname="com.selfcarehero.nativeapp.SampleTest" name="badMath">
    <failure message="expected 2 but was 3" type="AssertionError">trace</failure>
  </testcase>
  <testcase classname="com.selfcarehero.nativeapp.SampleTest" name="boom">
    <error message="Process crashed while executing boom" type="ProcessCrash">crash</error>
  </testcase>
</testsuite>""",
            encoding="utf-8",
        )

        # Lint XML fixture (1 Fatal, 1 Error, 1 Warning that MUST be ignored)
        lint_xml = tmp_path / "lint-results-debug.xml"
        lint_xml.write_text(
            """<?xml version="1.0" encoding="UTF-8"?>
<issues format="6" by="lint">
  <issue id="MissingPermission" severity="Error" message="Call requires permission">
    <location file="/repo/native/app/src/main/java/Foo.kt" line="12"/>
  </issue>
  <issue id="NewApi" severity="Fatal" message="Requires API 33">
    <location file="/repo/native/app/src/main/java/Bar.kt" line="88"/>
  </issue>
  <issue id="UnusedResources" severity="Warning" message="Unused resource">
    <location file="/repo/native/app/src/main/res/values/strings.xml" line="4"/>
  </issue>
</issues>""",
            encoding="utf-8",
        )

        # Gradle log fixture (two cascading compile errors in same .kt file + generic task/build summary lines)
        gradle_log = tmp_path / "gradle.log"
        gradle_log.write_text(
            "e: file:///repo/native/app/src/main/java/X.kt:12:4 Unresolved reference 'foo'.\n"
            "e: file:///repo/native/app/src/main/java/X.kt:19:8 Type mismatch: inferred type is String but Int was expected.\n"
            "> Task :app:compileDebugKotlin FAILED\n"
            "Execution failed for task ':app:compileDebugKotlin'.\n"
            "FAILURE: Build failed with an exception.\n",
            encoding="utf-8",
        )

        # Logcat fixture (1 real Cairn crash + 1 Cairn StrictMode disk-read + unrelated GMS/system noise that MUST be ignored)
        logcat_log = tmp_path / "logcat.txt"
        logcat_log.write_text(
            "12-20 10:00:01.000   100   100 I ActivityManager: Start proc 5555:io.github.mobinis.cairn/u0a123\n"
            "12-20 10:00:02.000  9999  9999 E AndroidRuntime: FATAL EXCEPTION: main\n"
            "12-20 10:00:02.001  9999  9999 E AndroidRuntime: Process: com.google.android.gms, PID: 9999\n"
            "12-20 10:00:02.002  9999  9999 E AndroidRuntime: java.lang.RuntimeException: gms flake\n"
            "12-20 10:00:02.200  8888  8888 D StrictMode: StrictMode policy violation; ~duration=18 ms: android.os.strictmode.DiskReadViolation\n"
            "12-20 10:00:02.201  8888  8888 D StrictMode: \tat com.google.android.gms.common.Util.read(Util.java:10)\n"
            "12-20 10:00:02.250  7777  7777 E AndroidRuntime: FATAL EXCEPTION: main\n"
            "12-20 10:00:02.251  7777  7777 E AndroidRuntime: java.lang.NullPointerException: Attempt to invoke virtual method 'java.lang.CharSequence android.view.accessibility.AccessibilityNodeInfo.getContentDescription()' on a null object reference\n"
            "12-20 10:00:02.252  7777  7777 E AndroidRuntime: \tat com.android.uiautomator.core.AccessibilityNodeInfoDumper.childNafCheck(AccessibilityNodeInfoDumper.java:199)\n"
            "12-20 10:00:02.300  5555  5555 D StrictMode: StrictMode policy violation; ~duration=228 ms: android.os.strictmode.DiskReadViolation\n"
            "12-20 10:00:02.301  5555  5555 D StrictMode: \tat com.android.server.wm.TaskSnapshotLoader.loadTask(TaskSnapshotLoader.java:141)\n"
            "12-20 10:00:02.350  5555  5555 D StrictMode: StrictMode policy violation; ~duration=1 ms: android.os.strictmode.DiskWriteViolation\n"
            "12-20 10:00:02.351  5555  5555 D StrictMode: \tat java.io.FileOutputStream.write(FileOutputStream.java:348)\n"
            "12-20 10:00:02.352  5555  5555 D StrictMode: \tat com.android.internal.util.FastPrintWriter.flushBytesLocked(FastPrintWriter.java:349)\n"
            "12-20 10:00:02.400  5555  5555 D StrictMode: StrictMode policy violation: android.os.strictmode.UntaggedSocketViolation\n"
            "12-20 10:00:02.401  5555  5555 D StrictMode: \tat com.android.internal.view.IInputMethodManager$Stub$Proxy.startInputOrWindowGainedFocus(IInputMethodManager.java:1200)\n"
            "12-20 10:00:02.450  5555  5560 D StrictMode: StrictMode policy violation: android.os.strictmode.LeakedClosableViolation: A resource was acquired at attached stack trace but never released.\n"
            "12-20 10:00:02.451  5555  5560 D StrictMode: \tat android.view.SurfaceControl.finalize(SurfaceControl.java:1620)\n"
            "12-20 10:00:02.452  5555  5560 D StrictMode: \tat android.view.InsetsSourceControl.<init>(InsetsSourceControl.java:88)\n"
            "12-20 10:00:02.500  5555  5560 E System  : java.lang.IllegalStateException: Binder has been finalized!\n"
            "12-20 10:00:03.000  5555  5555 E AndroidRuntime: FATAL EXCEPTION: main\n"
            "12-20 10:00:03.001  5555  5555 E AndroidRuntime: Process: io.github.mobinis.cairn, PID: 5555\n"
            "12-20 10:00:03.002  5555  5555 E AndroidRuntime: java.lang.IllegalStateException: broken state\n"
            "12-20 10:00:03.003  5555  5555 E AndroidRuntime: \tat com.selfcarehero.nativeapp.MainActivity.onCreate(MainActivity.kt:40)\n"
            "12-20 10:00:04.000  5555  5555 D StrictMode: StrictMode policy violation; ~duration=14 ms: android.os.strictmode.DiskReadViolation\n"
            "12-20 10:00:04.001  5555  5555 D StrictMode: \tat com.selfcarehero.nativeapp.MainActivity.onCreate(MainActivity.kt:45)\n",
            encoding="utf-8",
        )

        # Chaos failures fixture (real Cairn crash vs launcher ANR infra incident vs Cairn ANR)
        chaos_log = tmp_path / "chaos-failures.txt"
        chaos_log.write_text(
            "route:settings|DEAD|Process dead after launching settings\n"
            "infra:LAUNCHER_ANR|INFRA_LAUNCHER_ANR|classification=LAUNCHER_ANR owner_process=com.google.android.apps.nexuslauncher dialog='Pixel Launcher isn\\'t responding'\n"
            "cold_launch|CAIRN_ANR|{\"classification\":\"CAIRN_ANR\",\"owner_process\":\"io.github.mobinis.cairn\"}\n",
            encoding="utf-8",
        )

        # Monkey crash fixture
        monkey_log = tmp_path / "monkey.txt"
        monkey_log.write_text("// CRASH: io.github.mobinis.cairn (pid 5555)\n", encoding="utf-8")

        # Timings fixture
        timings_json = tmp_path / "test-timings.json"
        timings_json.write_text(
            json.dumps({
                "total_duration_ms": 12450,
                "slow_tests": [{"classname": "com.selfcarehero.nativeapp.SlowTest", "name": "heavyDb", "status": "passed", "duration_ms": 4820}],
                "tests": [{"classname": "com.selfcarehero.nativeapp.SlowTest", "name": "heavyDb", "status": "passed", "duration_ms": 4820}],
            }),
            encoding="utf-8",
        )

        out_dir = tmp_path / "out"
        rc = main([
            "--android-xml-dir", str(xml_dir),
            "--lint-xml", str(lint_xml),
            "--gradle-log", str(gradle_log),
            "--gradle-rc", "1",
            "--chaos-failures", str(chaos_log),
            "--monkey-log", str(monkey_log),
            "--logcat-log", str(logcat_log),
            "--timings-json", str(timings_json),
            "--require-tests",
            "--output-dir", str(out_dir),
        ])
        assert rc == 0
        report = json.loads((out_dir / "bug-log.json").read_text(encoding="utf-8"))
        assert report["schema_version"] == 3
        assert report["status"] == "BUILD_OR_INFRA_FAILED"
        assert report["junit_cases_found"] == 3
        assert len(report["slow_tests"]) == 1
        categories = {b["category"] for b in report["bugs"]}
        assert {"COMPILE", "INFRA", "LINT", "TEST_FAILURE", "CRASH", "CHAOS", "ANR", "STRICT_MODE"}.issubset(categories), categories
        # Summary lines for compile failure MUST NOT mint standalone gradle_build INFRA incidents
        gradle_build_bugs = [b for b in report["bugs"] if b["source"] == "gradle_build"]
        assert len(gradle_build_bugs) == 0, gradle_build_bugs
        by_sig = {b["signature"]: b for b in report["bugs"]}
        assert by_sig["CHAOS:infra:LAUNCHER_ANR"]["category"] == "INFRA"
        assert by_sig["CHAOS:infra:LAUNCHER_ANR"]["severity"] == "HIGH"
        assert by_sig["CHAOS:cold_launch"]["category"] == "ANR"
        assert by_sig["CHAOS:cold_launch"]["severity"] == "CRITICAL"
        strict_bugs = [b for b in report["bugs"] if b["category"] == "STRICT_MODE"]
        assert len(strict_bugs) == 1, strict_bugs
        assert "DiskReadViolation" in strict_bugs[0]["signature"]
        # Verify GMS, framework/uiautomator, non-fatal Binder finalizer noise, & Lint warning ignored
        all_msgs = " ".join(b["message"] + " " + b["signature"] for b in report["bugs"])
        assert "gms flake" not in all_msgs
        assert "common.Util.read" not in all_msgs
        assert "AccessibilityNodeInfoDumper" not in all_msgs
        assert "TaskSnapshotLoader" not in all_msgs
        assert "FastPrintWriter" not in all_msgs
        assert "startInputOrWindowGainedFocus" not in all_msgs
        assert "SurfaceControl.finalize" not in all_msgs
        assert "InsetsSourceControl" not in all_msgs
        assert "Binder has been finalized!" not in all_msgs
        assert "UnusedResources" not in all_msgs
        assert "broken state" in all_msgs
        # Verify deterministic & line-independent fingerprints + cascade grouping + summary evidence attached
        compile_bugs = [b for b in report["bugs"] if b["source"] == "gradle_compile"]
        assert len(compile_bugs) == 1, compile_bugs
        assert compile_bugs[0]["severity"] == "HIGH", compile_bugs[0]
        assert compile_bugs[0]["finding_class"] == "app_defect", compile_bugs[0]
        assert len(compile_bugs[0].get("child_evidence") or []) == 1, compile_bugs[0]
        assert len(compile_bugs[0].get("build_summary_evidence") or []) == 3, compile_bugs[0]
        assert (
            compute_fingerprint("gradle_compile", "e: native/X.kt:12:4 Unresolved reference 'foo'.")
            == compute_fingerprint("gradle_compile", "e: native/X.kt:99:18 Unresolved reference 'foo'.")
        )
        assert (
            compute_fingerprint("logcat", "Crash 2026-12-23T04:00:00Z ptr=0x7f8a1b2c at Line 42")
            == compute_fingerprint("logcat", "Crash 2026-12-24T05:10:00Z ptr=0xdeadbeef at Line 88")
        )
        for b in report["bugs"]:
            assert re.fullmatch(r"[a-f0-9]{12}", b["fingerprint"]), b
            assert b["fingerprint"] == compute_fingerprint(b["source"], b["signature"])

        # Regression: Gradle compile-only run with summary lines produces 1 app_defect and 0 INFRA bugs
        compile_only_out = tmp_path / "compile_only_out"
        main([
            "--gradle-log", str(gradle_log),
            "--gradle-rc", "1",
            "--output-dir", str(compile_only_out),
        ])
        compile_only = json.loads((compile_only_out / "bug-log.json").read_text(encoding="utf-8"))
        assert len(compile_only["bugs"]) == 1, compile_only["bugs"]
        assert compile_only["bugs"][0]["category"] == "COMPILE"
        assert compile_only["bugs"][0]["finding_class"] == "app_defect"
        assert len(compile_only["bugs"][0].get("build_summary_evidence") or []) == 3

        # Regression: JUnit failure + ':app:testDebugUnitTest FAILED' + 'FAILURE: Build failed' -> no duplicate INFRA bug
        test_fail_log = tmp_path / "test_fail.log"
        test_fail_log.write_text(
            "> Task :app:testDebugUnitTest FAILED\n"
            "Execution failed for task ':app:testDebugUnitTest'.\n"
            "FAILURE: Build failed with an exception.\n",
            encoding="utf-8",
        )
        junit_only_out = tmp_path / "junit_only_out"
        main([
            "--jvm-xml-dir", str(xml_dir),
            "--gradle-log", str(test_fail_log),
            "--gradle-rc", "1",
            "--require-tests",
            "--output-dir", str(junit_only_out),
        ])
        junit_only = json.loads((junit_only_out / "bug-log.json").read_text(encoding="utf-8"))
        assert all(b["source"] != "gradle_build" for b in junit_only["bugs"]), junit_only["bugs"]

        # Regression: Genuine infra failures without source compile diagnostics preserve infra_failure
        for label, log_text in [
            ("sdk", "> Task :app:compileDebugKotlin FAILED\n* What went wrong:\nSDK location not found. Define a valid SDK location.\n"),
            ("net", "Could not resolve androidx.compose.ui:ui:1.7.0.\nCaused by: java.net.UnknownHostException: dl.google.com\nFAILURE: Build failed with an exception.\n"),
            ("emu", "com.android.builder.testing.api.DeviceException: No connected devices!\n> Task :app:connectedDebugAndroidTest FAILED\n"),
        ]:
            inf_log = tmp_path / f"infra_{label}.log"
            inf_log.write_text(log_text, encoding="utf-8")
            inf_out = tmp_path / f"infra_{label}_out"
            main(["--gradle-log", str(inf_log), "--gradle-rc", "1", "--output-dir", str(inf_out)])
            inf_rep = json.loads((inf_out / "bug-log.json").read_text(encoding="utf-8"))
            assert len(inf_rep["bugs"]) == 1, inf_rep["bugs"]
            assert inf_rep["bugs"][0]["category"] == "INFRA", inf_rep["bugs"]
            assert inf_rep["bugs"][0]["finding_class"] == "infra_failure", inf_rep["bugs"]

        # Regression: Test harness defect vs inconclusive opaque Gradle exit
        harness_log = tmp_path / "harness.log"
        harness_log.write_text(
            "Unable to find instrumentation info for ComponentInfo{io.github.mobinis.cairn.test}\n> Task :app:connectedDebugAndroidTest FAILED\n",
            encoding="utf-8",
        )
        harness_out = tmp_path / "harness_out"
        main(["--gradle-log", str(harness_log), "--gradle-rc", "1", "--output-dir", str(harness_out)])
        harness_rep = json.loads((harness_out / "bug-log.json").read_text(encoding="utf-8"))
        assert harness_rep["bugs"][0]["finding_class"] == "test_harness_defect", harness_rep["bugs"]

        opaque_log = tmp_path / "opaque.log"
        opaque_log.write_text("FAILURE: Build failed with an exception.\n", encoding="utf-8")
        opaque_out = tmp_path / "opaque_out"
        main(["--gradle-log", str(opaque_log), "--gradle-rc", "2", "--output-dir", str(opaque_out)])
        opaque_rep = json.loads((opaque_out / "bug-log.json").read_text(encoding="utf-8"))
        assert opaque_rep["bugs"][0]["finding_class"] == "inconclusive", opaque_rep["bugs"]

        # Verify ZERO_TESTS_EXECUTED refusal
        empty_out = tmp_path / "empty_out"
        empty_dir = tmp_path / "empty_xml"
        empty_dir.mkdir()
        main(["--android-xml-dir", str(empty_dir), "--require-tests", "--output-dir", str(empty_out)])
        empty_report = json.loads((empty_out / "bug-log.json").read_text(encoding="utf-8"))
        assert empty_report["status"] == "BUILD_OR_INFRA_FAILED"
        assert any(b["signature"] == "ZERO_TESTS_EXECUTED" for b in empty_report["bugs"])

        # Verify ZERO_EXPLORATION_STEPS and EXPLORATION_EXIT_1 refusal
        zero_exp_out = tmp_path / "zero_exp_out"
        empty_events = tmp_path / "chaos-events.jsonl"
        empty_events.write_text("", encoding="utf-8")
        nonzero_rc = tmp_path / "chaos.rc"
        nonzero_rc.write_text("1\n", encoding="utf-8")
        main([
            "--chaos-events", str(empty_events),
            "--chaos-rc", str(nonzero_rc),
            "--require-exploration-steps",
            "--output-dir", str(zero_exp_out),
        ])
        zero_exp_report = json.loads((zero_exp_out / "bug-log.json").read_text(encoding="utf-8"))
        assert zero_exp_report["status"] == "BUILD_OR_INFRA_FAILED"
        assert zero_exp_report["chaos_events_found"] == 0
        assert any(b["signature"] == "ZERO_EXPLORATION_STEPS" for b in zero_exp_report["bugs"])
        assert any(b["signature"] == "EXPLORATION_EXIT_1" for b in zero_exp_report["bugs"])

        # Verify Bug Radar v4: finding_class, counts, and incomplete 14-route-coverage / APK-not-installed refusal
        cov_file = tmp_path / "exploration-coverage.json"
        cov_file.write_text(
            json.dumps({
                "apk_installed": False,
                "expected_routes": 14,
                "visited_routes": 10,
                "passed_routes": 10,
                "failed_routes": 0,
                "blocked_routes": 4,
                "expected_hubs": 14,
                "visited_hubs": 10,
                "passed_hubs": 10,
                "failed_hubs": 0,
                "blocked_hubs": 4,
            }),
            encoding="utf-8",
        )
        cov_events = tmp_path / "cov-events.jsonl"
        cov_events.write_text('{"seq":1}\n', encoding="utf-8")
        cov_out = tmp_path / "cov_out"
        main([
            "--chaos-events", str(cov_events),
            "--coverage-json", str(cov_file),
            "--require-exploration-steps",
            "--require-route-coverage",
            "--require-apk-installed",
            "--output-dir", str(cov_out),
        ])
        cov_report = json.loads((cov_out / "bug-log.json").read_text(encoding="utf-8"))
        assert cov_report["status"] == "BUILD_OR_INFRA_FAILED", cov_report
        assert cov_report["counts"]["blocked"] == 8, cov_report["counts"]
        sigs = {b["signature"] for b in cov_report["bugs"]}
        assert "APK_NOT_INSTALLED" in sigs, sigs
        assert "INCOMPLETE_ROUTE_COVERAGE" in sigs, sigs
        assert "INCOMPLETE_HUB_COVERAGE" in sigs, sigs
        assert all("finding_class" in b for b in cov_report["bugs"])

        # Verify skipped test count reported separately
        skip_xml_dir = tmp_path / "skip_junit"
        skip_xml_dir.mkdir()
        (skip_xml_dir / "TEST-Skip.xml").write_text(
            """<?xml version="1.0" encoding="utf-8"?>
<testsuite name="com.selfcarehero.nativeapp.SkipTest" tests="2" failures="0" errors="0" skipped="1">
  <testcase classname="com.selfcarehero.nativeapp.SkipTest" name="ok"/>
  <testcase classname="com.selfcarehero.nativeapp.SkipTest" name="skippedCase"><skipped/></testcase>
</testsuite>""",
            encoding="utf-8",
        )
        skip_out = tmp_path / "skip_out"
        main(["--jvm-xml-dir", str(skip_xml_dir), "--require-tests", "--static-only", "--output-dir", str(skip_out)])
        skip_report = json.loads((skip_out / "bug-log.json").read_text(encoding="utf-8"))
        assert skip_report["counts"]["passed"] == 1 and skip_report["counts"]["skipped"] == 1, skip_report["counts"]
        assert skip_report["run_metadata"]["static_only"] is True

        # Verify multiline AssertionError details ending in ':' preserve body details (#298 blind spot)
        ml_xml_dir = tmp_path / "ml_junit"
        ml_xml_dir.mkdir()
        (ml_xml_dir / "TEST-A11y.xml").write_text(
            """<?xml version="1.0" encoding="utf-8"?>
<testsuite name="com.selfcarehero.nativeapp.A11yTest" tests="1" failures="1" errors="0" skipped="0">
  <testcase classname="com.selfcarehero.nativeapp.A11yTest" name="primaryRoutesHaveAccessibleLabels">
    <failure type="java.lang.AssertionError" message="java.lang.AssertionError: Accessibility label issues detected:">java.lang.AssertionError: Accessibility label issues detected:
Today: unlabeled clickable at (10,20,60,70)
\tat com.selfcarehero.nativeapp.A11yTest.primaryRoutesHaveAccessibleLabels(A11yTest.kt:109)</failure>
  </testcase>
</testsuite>""",
            encoding="utf-8",
        )
        ml_out = tmp_path / "ml_out"
        main(["--android-xml-dir", str(ml_xml_dir), "--require-tests", "--output-dir", str(ml_out)])
        ml_report = json.loads((ml_out / "bug-log.json").read_text(encoding="utf-8"))
        assert "unlabeled clickable at (10,20,60,70)" in ml_report["bugs"][0]["message"], ml_report["bugs"][0]["message"]

        # Regression: 3 identical Robolectric Maven-fetch failures collapse to 1 INFRA incident (no issue flood)
        rob_xml_dir = tmp_path / "rob_junit"
        rob_xml_dir.mkdir()
        (rob_xml_dir / "TEST-Robo.xml").write_text(
            """<?xml version="1.0" encoding="utf-8"?>
<testsuite name="com.selfcarehero.nativeapp.RoboTest" tests="4" failures="3" errors="0" skipped="0">
  <testcase classname="com.selfcarehero.nativeapp.RoboTest" name="ok"/>
  <testcase classname="com.selfcarehero.nativeapp.RoboTest" name="t1">
    <failure type="java.lang.AssertionError" message="java.lang.AssertionError: Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i7">trace</failure>
  </testcase>
  <testcase classname="com.selfcarehero.nativeapp.RoboTest" name="t2">
    <failure type="java.lang.AssertionError" message="java.lang.AssertionError: Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i7">trace</failure>
  </testcase>
  <testcase classname="com.selfcarehero.nativeapp.RoboTest" name="t3">
    <failure type="java.lang.AssertionError" message="java.lang.AssertionError: Failed to fetch maven artifact org.robolectric:android-all-instrumented:14-robolectric-10818077-i7">trace</failure>
  </testcase>
</testsuite>""",
            encoding="utf-8",
        )
        rob_out = tmp_path / "rob_out"
        main(["--jvm-xml-dir", str(rob_xml_dir), "--gradle-rc", "1", "--require-tests", "--output-dir", str(rob_out)])
        rob_report = json.loads((rob_out / "bug-log.json").read_text(encoding="utf-8"))
        assert rob_report["counts"]["failed"] == 3, rob_report["counts"]
        assert rob_report["counts"]["passed"] == 1, rob_report["counts"]
        assert rob_report["status"] == "BUILD_OR_INFRA_FAILED", rob_report["status"]
        assert len(rob_report["bugs"]) == 1, rob_report["bugs"]
        assert rob_report["bugs"][0]["category"] == "INFRA", rob_report["bugs"][0]
        assert rob_report["bugs"][0]["finding_class"] == "infra_failure", rob_report["bugs"][0]
        assert rob_report["bugs"][0]["affected_count"] == 3, rob_report["bugs"][0]
        assert len(rob_report["bugs"][0]["child_evidence"]) == 2, rob_report["bugs"][0]
        rob_md = (rob_out / "BUG_LOG.md").read_text(encoding="utf-8")
        assert "3 affected test(s) collapsed into 1 shared root cause" in rob_md, rob_md

    print("[self-test] PASS: generate-bug-report.py (Bug Radar v4 counts/class/coverage/gradle/infra-collapse checks passed)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Aggregate all Cairn QA results into a deduplicated BUG_LOG.md.")
    parser.add_argument("--jvm-xml-dir", default="", help="JVM test-results directory")
    parser.add_argument("--android-xml-dir", default="", help="Android instrumentation test-results directory")
    parser.add_argument("--lint-xml", default="", help="Path to Android Lint XML (lint-results-debug.xml)")
    parser.add_argument("--gradle-log", default="", help="Path to captured Gradle stdout/stderr log")
    parser.add_argument("--gradle-rc", type=int, default=None, help="Exit code of Gradle invocation")
    parser.add_argument("--require-tests", action="store_true", help="Flag an error if 0 JUnit testcases were found")
    parser.add_argument("--chaos-failures", default="", help="Path to chaos-failures.txt")
    parser.add_argument("--chaos-events", default="", help="Path to chaos-events.jsonl")
    parser.add_argument("--chaos-rc", default="", help="Exit code or path to chaos.rc from exploration harness")
    parser.add_argument("--require-exploration-steps", action="store_true", help="Flag an error if 0 exploration events ran")
    parser.add_argument("--coverage-json", default="", help="Path to exploration-coverage.json from chaos harness")
    parser.add_argument("--require-route-coverage", action="store_true", help="Refuse CLEAN unless all expected routes & hubs were visited")
    parser.add_argument("--require-apk-installed", action="store_true", help="Refuse CLEAN unless coverage JSON confirms apk_installed=true")
    parser.add_argument("--static-only", action="store_true", help="Mark report explicitly as static signal only (not runtime proof)")
    parser.add_argument("--run-label", default="", help="Optional human label for the QA run")
    parser.add_argument("--monkey-log", default="", help="Path to monkey.txt")
    parser.add_argument("--logcat-log", default="", help="Path to logcat.txt or crash-triage.txt")
    parser.add_argument("--timings-json", default="", help="Path to test-timings.json")
    parser.add_argument("--slow-test-ms", type=float, default=3000.0, help="Threshold for slow-test count")
    parser.add_argument("--output-dir", default="", help="Output directory for BUG_LOG.md and bug-log.json")
    parser.add_argument("--self-test", action="store_true", help="Run built-in unit self-tests")
    args = parser.parse_args(argv)

    if args.self_test:
        return _run_self_test()
    if not args.output_dir:
        parser.error("--output-dir is required unless --self-test is specified.")

    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    bugs: list[dict[str, Any]] = []
    xml_total = 0
    cases_total = 0
    counts = {
        "passed": 0,
        "failed": 0,
        "skipped": 0,
        "blocked": 0,
        "not_run": 0,
        "inconclusive": 0,
    }

    if args.jvm_xml_dir:
        found, x_n, c_n, j_counts = parse_junit_dir(Path(args.jvm_xml_dir), "jvm_unit")
        bugs.extend(found); xml_total += x_n; cases_total += c_n
        counts["passed"] += j_counts["passed"]
        counts["failed"] += j_counts["failed"]
        counts["skipped"] += j_counts["skipped"]
    if args.android_xml_dir:
        found, x_n, c_n, a_counts = parse_junit_dir(Path(args.android_xml_dir), "android_emulator")
        bugs.extend(found); xml_total += x_n; cases_total += c_n
        counts["passed"] += a_counts["passed"]
        counts["failed"] += a_counts["failed"]
        counts["skipped"] += a_counts["skipped"]
    if args.lint_xml:
        bugs.extend(parse_lint_xml(Path(args.lint_xml)))
    if args.gradle_log or args.gradle_rc is not None:
        bugs.extend(
            parse_gradle_log(
                Path(args.gradle_log) if args.gradle_log else None,
                args.gradle_rc,
                primary_bugs=bugs,
            )
        )
    if args.chaos_failures:
        bugs.extend(parse_chaos_failures(Path(args.chaos_failures)))
    if args.monkey_log:
        bugs.extend(parse_log_file(Path(args.monkey_log), "monkey_chaos", MONKEY_CRASH_RE))
    if args.logcat_log:
        bugs.extend(parse_logcat_crashes(Path(args.logcat_log)))

    coverage: dict[str, Any] | None = None
    coverage_failed = False
    if args.coverage_json:
        cov_path = Path(args.coverage_json)
        if cov_path.is_file():
            try:
                coverage = json.loads(cov_path.read_text(encoding="utf-8"))
            except (json.JSONDecodeError, OSError) as exc:
                coverage_failed = True
                counts["blocked"] += 1
                bugs.append(
                    make_bug(
                        severity="HIGH",
                        source="qa_pipeline",
                        signature="MALFORMED_COVERAGE_JSON",
                        location=str(cov_path),
                        message=f"Could not parse exploration coverage JSON: {exc}",
                        category="INFRA",
                        finding_class="infra_failure",
                    )
                )
        elif args.require_route_coverage or args.require_apk_installed:
            coverage_failed = True
            counts["not_run"] += 1
            bugs.append(
                make_bug(
                    severity="HIGH",
                    source="qa_pipeline",
                    signature="MISSING_COVERAGE_JSON",
                    location=str(cov_path),
                    message="exploration-coverage.json missing while route/APK coverage is required.",
                    category="INFRA",
                    finding_class="infra_failure",
                )
            )

    if coverage is not None:
        blocked_r = int(coverage.get("blocked_routes") or 0)
        blocked_h = int(coverage.get("blocked_hubs") or 0)
        counts["blocked"] += blocked_r + blocked_h
        if args.require_apk_installed and not bool(coverage.get("apk_installed")):
            coverage_failed = True
            bugs.append(
                make_bug(
                    severity="CRITICAL",
                    source="qa_pipeline",
                    signature="APK_NOT_INSTALLED",
                    location=args.coverage_json,
                    message="Exploration harness did not confirm debug APK installation — refusing CLEAN.",
                    category="INFRA",
                    finding_class="infra_failure",
                )
            )
        if args.require_route_coverage:
            exp_r = int(coverage.get("expected_routes") or 0)
            vis_r = int(coverage.get("visited_routes") or 0)
            exp_h = int(coverage.get("expected_hubs") or 0)
            vis_h = int(coverage.get("visited_hubs") or 0)
            if exp_r == 0 or vis_r < exp_r:
                coverage_failed = True
                bugs.append(
                    make_bug(
                        severity="HIGH",
                        source="qa_pipeline",
                        signature="INCOMPLETE_ROUTE_COVERAGE",
                        location=args.coverage_json,
                        message=f"Visited {vis_r}/{exp_r} expected SanctuaryRoutes — refusing CLEAN.",
                        category="INFRA",
                        finding_class="infra_failure",
                    )
                )
            if exp_h == 0 or vis_h < exp_h:
                coverage_failed = True
                bugs.append(
                    make_bug(
                        severity="HIGH",
                        source="qa_pipeline",
                        signature="INCOMPLETE_HUB_COVERAGE",
                        location=args.coverage_json,
                        message=f"Visited {vis_h}/{exp_h} expected GrowthHubs — refusing CLEAN.",
                        category="INFRA",
                        finding_class="infra_failure",
                    )
                )

    chaos_rc = parse_rc_arg(args.chaos_rc) if args.chaos_rc else None
    chaos_events_found = (
        count_jsonl_events(Path(args.chaos_events))
        if (args.chaos_events or args.require_exploration_steps)
        else None
    )
    exploration_failed = (chaos_rc is not None and chaos_rc != 0) or (
        args.require_exploration_steps and (chaos_events_found or 0) == 0
    )
    if args.require_exploration_steps and (chaos_events_found or 0) == 0:
        counts["not_run"] += 1
        bugs.append(
            make_bug(
                severity="HIGH",
                source="qa_pipeline",
                signature="ZERO_EXPLORATION_STEPS",
                location=args.chaos_events or "chaos-events.jsonl",
                message="0 emulator exploration events were recorded — refusing to report CLEAN.",
                category="INFRA",
                finding_class="infra_failure",
            )
        )
    if chaos_rc is not None and chaos_rc != 0 and not any(b["source"] == "chaos_harness" for b in bugs):
        bugs.append(
            make_bug(
                severity="CRITICAL",
                source="qa_pipeline",
                signature=f"EXPLORATION_EXIT_{chaos_rc}",
                location=args.chaos_rc or "chaos.rc",
                message=f"Emulator exploration harness exited with code {chaos_rc} without emitting parsed chaos failures.",
                category="INFRA",
                finding_class="infra_failure",
            )
        )

    build_failed = (args.gradle_rc is not None and args.gradle_rc != 0) or any(
        b["source"] in ("gradle_compile", "gradle_build") for b in bugs
    )
    if args.require_tests and cases_total == 0:
        counts["not_run"] += 1
        bugs.append(
            make_bug(
                severity="HIGH",
                source="qa_pipeline",
                signature="ZERO_TESTS_EXECUTED",
                location=args.android_xml_dir or args.jvm_xml_dir or "junit",
                message="0 JUnit test cases were parsed — refusing to report CLEAN.",
                category="INFRA",
                finding_class="infra_failure",
            )
        )

    # Deduplicate by fingerprint while keeping highest severity
    order = {"CRITICAL": 0, "HIGH": 1, "MEDIUM": 2, "LOW": 3}
    deduped: dict[str, dict[str, Any]] = {}
    for b in bugs:
        fp = b["fingerprint"]
        prev = deduped.get(fp)
        if prev is None or order.get(b["severity"], 9) < order.get(prev["severity"], 9):
            deduped[fp] = b
    bugs = sorted(deduped.values(), key=lambda item: (order.get(item["severity"], 9), item["category"], item["signature"]))
    counts["inconclusive"] += sum(1 for b in bugs if b.get("finding_class") == "inconclusive")

    if not bugs and counts["blocked"] == 0 and counts["not_run"] == 0 and counts["inconclusive"] == 0:
        status = "CLEAN"
    elif build_failed or exploration_failed or coverage_failed or (args.require_tests and cases_total == 0):
        status = "BUILD_OR_INFRA_FAILED"
    else:
        status = "BUGS_FOUND"

    slow_tests, timing_summary = load_timings(
        Path(args.timings_json) if args.timings_json else None,
        args.slow_test_ms,
    )

    report = {
        "schema_version": 3,
        "generated_at_utc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "status": status,
        "run_metadata": {
            "mode": "static_only" if args.static_only else "runtime",
            "static_only": bool(args.static_only),
            "label": args.run_label or "",
        },
        "counts": counts,
        "junit_files_parsed": xml_total,
        "junit_cases_found": cases_total,
        "chaos_events_found": chaos_events_found,
        "coverage": coverage,
        "total_unique_bugs": len(bugs),
        "bugs": bugs,
        "slow_tests": slow_tests,
        "timing_summary": timing_summary,
    }
    (out_dir / "bug-log.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    md = render_markdown(report)
    (out_dir / "BUG_LOG.md").write_text(md, encoding="utf-8")
    print(md)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
