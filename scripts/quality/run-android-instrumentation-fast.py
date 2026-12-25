#!/usr/bin/env python3
"""Fast zero-Gradle Android instrumentation test runner using adb directly.

Installs prebuilt debug + androidTest APKs via ``adb install -r -t -g`` and runs
``adb shell am instrument -w -r`` without launching Gradle, JDK, or Kotlin daemons
inside emulator runners. Emits standard JUnit XML (compatible with
``summarize_android_tests.py`` and ``generate-bug-report.py``) plus per-test
timing leaderboards (``test-timings.json`` and ``test-timings.md``).
"""

from __future__ import annotations

import argparse
import dataclasses
import datetime as dt
import json
import os
import random
import re
import subprocess
import sys
import tempfile
import threading
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Callable

STATUS_START = 1
STATUS_OK = 0
STATUS_ERROR = -1
STATUS_FAILURE = -2
STATUS_IGNORED = -3
STATUS_ASSUMPTION_FAILURE = -4

_XML_INVALID_RE = re.compile(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f-\x84\x86-\x9f]")
_SAFE_FILE_RE = re.compile(r"[^A-Za-z0-9._-]+")
_CRASH_MARKERS = (
    "INSTRUMENTATION_FAILED",
    "Process crashed",
    "Process crashed while executing",
    "Native crash",
    "FATAL EXCEPTION",
    "ANR in ",
)


@dataclasses.dataclass
class TestResult:
    classname: str
    name: str
    status: str  # "passed" | "failed" | "error" | "skipped"
    duration_ms: float
    message: str = ""
    stack: str = ""
    stream: str = ""


@dataclasses.dataclass
class RunSummary:
    results: list[TestResult]
    runner_error: str | None = None
    timed_out: bool = False
    instrumentation_code: int | None = None
    instrumentation_short_msg: str = ""
    instrumentation_long_msg: str = ""
    total_duration_ms: float = 0.0
    raw_lines: list[str] = dataclasses.field(default_factory=list)


def sanitize_xml_text(text: str) -> str:
    return _XML_INVALID_RE.sub("", text or "")


def safe_filename(classname: str) -> str:
    cleaned = _SAFE_FILE_RE.sub("_", classname.strip()) or "unknown"
    return f"TEST-{cleaned}.xml"


def build_adb_prefix(serial: str | None) -> list[str]:
    return ["adb", "-s", serial] if serial else ["adb"]


def build_instrument_command(
    runner: str,
    *,
    serial: str | None = None,
    num_shards: int | None = None,
    shard_index: int | None = None,
    class_filter: str | None = None,
    extra_args: dict[str, str] | None = None,
) -> list[str]:
    cmd = build_adb_prefix(serial) + ["shell", "am", "instrument", "-w", "-r"]
    if num_shards is not None:
        if num_shards < 1:
            raise ValueError("num_shards must be >= 1")
        if shard_index is None or shard_index < 0 or shard_index >= num_shards:
            raise ValueError(f"shard_index must be in [0, {num_shards - 1}]")
        cmd += ["-e", "numShards", str(num_shards), "-e", "shardIndex", str(shard_index)]
    if class_filter:
        cmd += ["-e", "class", class_filter]
    if extra_args:
        for key, value in sorted(extra_args.items()):
            cmd += ["-e", str(key), str(value)]
    cmd.append(runner)
    return cmd


def shuffle_test_classes(classes: list[str], seed: int) -> list[str]:
    ordered = list(dict.fromkeys(c.strip() for c in classes if c.strip()))
    rng = random.Random(seed)
    rng.shuffle(ordered)
    return ordered


def chunk_test_classes(classes: list[str], chunk_size: int = 12) -> list[list[str]]:
    if chunk_size < 1:
        raise ValueError("chunk_size must be >= 1")
    return [classes[i : i + chunk_size] for i in range(0, len(classes), chunk_size)]


def merge_run_summaries(summaries: list[RunSummary]) -> RunSummary:
    if not summaries:
        return RunSummary(results=[])
    merged_results: list[TestResult] = []
    seen_idx: dict[tuple[str, str], int] = {}
    runner_errors: list[str] = []
    raw_lines: list[str] = []
    timed_out = False
    total_duration_ms = 0.0
    last_code: int | None = None
    last_short = ""
    last_long = ""
    for summary in summaries:
        total_duration_ms += summary.total_duration_ms
        timed_out = timed_out or summary.timed_out
        if summary.runner_error:
            runner_errors.append(summary.runner_error)
        if summary.instrumentation_code is not None:
            last_code = summary.instrumentation_code
        if summary.instrumentation_short_msg:
            last_short = summary.instrumentation_short_msg
        if summary.instrumentation_long_msg:
            last_long = summary.instrumentation_long_msg
        raw_lines.extend(summary.raw_lines)
        for res in summary.results:
            key = (res.classname, res.name)
            if key in seen_idx:
                merged_results[seen_idx[key]] = res
            else:
                seen_idx[key] = len(merged_results)
                merged_results.append(res)
    return RunSummary(
        results=merged_results,
        runner_error=" | ".join(dict.fromkeys(runner_errors)) if runner_errors else None,
        timed_out=timed_out,
        instrumentation_code=last_code,
        instrumentation_short_msg=last_short,
        instrumentation_long_msg=last_long,
        total_duration_ms=total_duration_ms,
        raw_lines=raw_lines,
    )


def discover_test_classes(
    runner: str,
    *,
    serial: str | None = None,
    class_filter: str | None = None,
    timeout_seconds: int = 60,
) -> list[str]:
    extra = {"log": "true"}
    cmd = build_instrument_command(
        runner,
        serial=serial,
        class_filter=class_filter,
        extra_args=extra,
    )
    print(f"[fast-adb] Discovering test classes for shuffle: {' '.join(cmd)}", flush=True)
    try:
        proc = subprocess.run(
            cmd,
            capture_output=True,
            text=True,
            timeout=timeout_seconds,
            check=False,
            errors="replace",
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        print(
            f"[fast-adb] WARN: test class discovery failed ({type(exc).__name__}: {exc}); falling back to single-pass run.",
            file=sys.stderr,
            flush=True,
        )
        return []
    classes: list[str] = []
    seen: set[str] = set()
    for line in ((proc.stdout or "") + "\n" + (proc.stderr or "")).splitlines():
        line = line.strip()
        if line.startswith("INSTRUMENTATION_STATUS: class="):
            cls = line.split("=", 1)[1].strip()
            if cls and cls not in seen:
                seen.add(cls)
                classes.append(cls)
    return classes


class InstrumentationStreamParser:
    """Streaming parser for ``adb shell am instrument -w -r`` output."""

    def __init__(
        self,
        clock: Callable[[], float] = time.monotonic,
        on_test_result: Callable[[TestResult], None] | None = None,
    ) -> None:
        self._clock = clock
        self._on_test_result = on_test_result
        self._start_time = clock()
        self._section: str | None = None  # "status" | "result"
        self._active_key: str | None = None
        self._status_fields: dict[str, list[str]] = {}
        self._result_fields: dict[str, list[str]] = {}
        self._in_flight: tuple[str, str, float, dict[str, str]] | None = None
        self.results: list[TestResult] = []
        self.runner_errors: list[str] = []
        self.instrumentation_code: int | None = None
        self.instrumentation_short_msg: str = ""
        self.instrumentation_long_msg: str = ""
        self.raw_lines: list[str] = []
        self._seen_keys: set[tuple[str, str]] = set()

    def feed_line(self, raw_line: str) -> None:
        line = raw_line.rstrip("\r\n")
        self.raw_lines.append(line)

        if line.startswith("INSTRUMENTATION_STATUS: "):
            self._section = "status"
            self._append_kv(self._status_fields, line[len("INSTRUMENTATION_STATUS: ") :])
            return

        if line.startswith("INSTRUMENTATION_STATUS_CODE: "):
            self._section = None
            self._active_key = None
            code_str = line[len("INSTRUMENTATION_STATUS_CODE: ") :].strip()
            self._handle_status_code(code_str)
            self._status_fields = {}
            return

        if line.startswith("INSTRUMENTATION_RESULT: "):
            self._section = "result"
            self._append_kv(self._result_fields, line[len("INSTRUMENTATION_RESULT: ") :])
            return

        if line.startswith("INSTRUMENTATION_CODE: "):
            self._section = None
            self._active_key = None
            code_str = line[len("INSTRUMENTATION_CODE: ") :].strip()
            try:
                self.instrumentation_code = int(code_str)
            except ValueError:
                self.runner_errors.append(f"Invalid INSTRUMENTATION_CODE: {code_str}")
            short_msg = self._join_field(self._result_fields, "shortMsg")
            long_msg = self._join_field(self._result_fields, "longMsg")
            if short_msg:
                self.instrumentation_short_msg = short_msg
            if long_msg:
                self.instrumentation_long_msg = long_msg
            stream = self._join_field(self._result_fields, "stream")
            if short_msg or (self.instrumentation_code not in (None, -1) and "Error" in stream):
                self.runner_errors.append(
                    f"Instrumentation ended with code {self.instrumentation_code}: "
                    f"{short_msg or long_msg or stream[:300]}"
                )
            self._result_fields = {}
            return

        if line.startswith("INSTRUMENTATION_ABORTED:"):
            self._section = None
            self._active_key = None
            self.runner_errors.append(line)
            return

        if line.startswith("INSTRUMENTATION_FAILED:"):
            self._section = None
            self._active_key = None
            self.runner_errors.append(line)
            return

        # Multi-line continuation of stack / stream / longMsg fields
        if self._section == "status" and self._active_key:
            self._status_fields[self._active_key].append(line)
            return
        if self._section == "result" and self._active_key:
            self._result_fields[self._active_key].append(line)
            return

        if any(marker in line for marker in _CRASH_MARKERS):
            self.runner_errors.append(line)

    def _append_kv(self, target: dict[str, list[str]], payload: str) -> None:
        if "=" in payload:
            key, val = payload.split("=", 1)
            key = key.strip()
            target.setdefault(key, []).append(val)
            self._active_key = key
        elif self._active_key:
            target.setdefault(self._active_key, []).append(payload)

    @staticmethod
    def _join_field(target: dict[str, list[str]], key: str) -> str:
        values = target.get(key)
        return "\n".join(values).strip() if values else ""

    def _handle_status_code(self, code_str: str) -> None:
        try:
            code = int(code_str)
        except ValueError:
            self.runner_errors.append(f"Invalid INSTRUMENTATION_STATUS_CODE: {code_str}")
            return

        fields = {k: "\n".join(v).strip() for k, v in self._status_fields.items()}
        classname = fields.get("class", "").strip()
        testname = fields.get("test", "").strip()
        now = self._clock()

        # Ignore status blocks unrelated to an actual test method (e.g., progress messages)
        if not classname or not testname:
            if fields.get("Error") or fields.get("shortMsg"):
                self.runner_errors.append(fields.get("Error") or fields.get("shortMsg", ""))
            return

        if code == STATUS_START:
            # If a previous test started and never emitted a terminal code, record it as crashed.
            if self._in_flight is not None:
                prev_cls, prev_test, prev_t0, prev_fields = self._in_flight
                if (prev_cls, prev_test) != (classname, testname):
                    self._emit_result(
                        TestResult(
                            classname=prev_cls,
                            name=prev_test,
                            status="error",
                            duration_ms=max(0.0, (now - prev_t0) * 1000.0),
                            message="Test did not finish before next test started",
                            stack=prev_fields.get("stack", ""),
                            stream=prev_fields.get("stream", ""),
                        )
                    )
            self._in_flight = (classname, testname, now, fields)
            return

        duration_ms = 0.0
        if self._in_flight and self._in_flight[0] == classname and self._in_flight[1] == testname:
            duration_ms = max(0.0, (now - self._in_flight[2]) * 1000.0)
            self._in_flight = None

        stack = fields.get("stack", "")
        stream = fields.get("stream", "")

        if code == STATUS_OK:
            status = "passed"
            msg = ""
        elif code == STATUS_FAILURE:
            status = "failed"
            msg = _first_non_empty_line(stack) or _first_non_empty_line(stream) or "Assertion failure"
        elif code == STATUS_ERROR:
            status = "error"
            msg = _first_non_empty_line(stack) or _first_non_empty_line(stream) or "Instrumentation error"
        elif code == STATUS_IGNORED:
            status = "skipped"
            msg = "Ignored (@Ignore)"
        elif code == STATUS_ASSUMPTION_FAILURE:
            status = "skipped"
            msg = _first_non_empty_line(stack) or "Assumption failure"
        else:
            status = "error"
            msg = f"Unexpected instrumentation status code {code}"

        self._emit_result(
            TestResult(
                classname=classname,
                name=testname,
                status=status,
                duration_ms=duration_ms,
                message=msg,
                stack=stack,
                stream=stream,
            )
        )

    def _emit_result(self, result: TestResult) -> None:
        key = (result.classname, result.name)
        # Keep the last terminal state if AndroidJUnitRunner emits e.g. START then IGNORED
        if key in self._seen_keys:
            for idx, existing in enumerate(self.results):
                if (existing.classname, existing.name) == key:
                    if existing.status == "passed" and result.status != "passed":
                        self.results[idx] = result
                    elif result.duration_ms > existing.duration_ms and existing.status == result.status:
                        self.results[idx] = result
                    break
        else:
            self._seen_keys.add(key)
            self.results.append(result)
        if self._on_test_result:
            self._on_test_result(result)

    def finalize(self, *, timed_out: bool = False, return_code: int | None = None) -> RunSummary:
        now = self._clock()
        total_ms = max(0.0, (now - self._start_time) * 1000.0)

        # Surface any test that was running when the process crashed / timed out.
        if self._in_flight is not None:
            cls, test, t0, fields = self._in_flight
            self._in_flight = None
            reason = (
                "Test timed out before emitting completion status"
                if timed_out
                else (
                    self.instrumentation_short_msg
                    or (self.runner_errors[-1] if self.runner_errors else "")
                    or "Process crashed before test completed"
                )
            )
            detail_parts = [reason]
            if self.instrumentation_long_msg:
                detail_parts.append(self.instrumentation_long_msg)
            if self.runner_errors:
                detail_parts.extend(self.runner_errors[-5:])
            self._emit_result(
                TestResult(
                    classname=cls,
                    name=test,
                    status="error",
                    duration_ms=max(0.0, (now - t0) * 1000.0),
                    message=reason,
                    stack="\n".join(dict.fromkeys(p for p in detail_parts if p)),
                    stream=fields.get("stream", ""),
                )
            )

        runner_error: str | None = None
        if timed_out:
            runner_error = "Instrumentation timed out"
        elif self.runner_errors:
            runner_error = " | ".join(dict.fromkeys(self.runner_errors[:5]))
        elif return_code not in (None, 0):
            runner_error = f"adb shell am instrument exited with code {return_code}"

        # If runner died before any test emitted results, synthesize an explicit error entry
        # so downstream JUnit parsers never silently treat a crash as empty success.
        if not self.results and (runner_error or self.instrumentation_short_msg):
            err_msg = runner_error or self.instrumentation_short_msg or "Runner failed before executing any tests"
            self._emit_result(
                TestResult(
                    classname="com.selfcarehero.nativeapp.InstrumentationRunner",
                    name="runnerExecution",
                    status="error",
                    duration_ms=total_ms,
                    message=err_msg,
                    stack="\n".join(
                        p
                        for p in (
                            err_msg,
                            self.instrumentation_long_msg,
                            "\n".join(self.raw_lines[-30:]),
                        )
                        if p
                    ),
                )
            )

        return RunSummary(
            results=self.results,
            runner_error=runner_error,
            timed_out=timed_out,
            instrumentation_code=self.instrumentation_code,
            instrumentation_short_msg=self.instrumentation_short_msg,
            instrumentation_long_msg=self.instrumentation_long_msg,
            total_duration_ms=total_ms,
            raw_lines=self.raw_lines,
        )


def _first_non_empty_line(text: str) -> str:
    for line in (text or "").splitlines():
        stripped = line.strip()
        if stripped:
            return stripped[:1500]
    return ""


def write_junit_xml(summary: RunSummary, xml_out_dir: Path) -> list[Path]:
    xml_out_dir.mkdir(parents=True, exist_ok=True)
    grouped: dict[str, list[TestResult]] = {}
    for item in summary.results:
        grouped.setdefault(item.classname, []).append(item)

    written: list[Path] = []
    timestamp = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    for classname, items in sorted(grouped.items()):
        failures = sum(1 for r in items if r.status == "failed")
        errors = sum(1 for r in items if r.status == "error")
        skipped = sum(1 for r in items if r.status == "skipped")
        total_sec = sum(r.duration_ms for r in items) / 1000.0

        suite = ET.Element(
            "testsuite",
            attrib={
                "name": sanitize_xml_text(classname),
                "tests": str(len(items)),
                "failures": str(failures),
                "errors": str(errors),
                "skipped": str(skipped),
                "time": f"{total_sec:.3f}",
                "timestamp": timestamp,
            },
        )
        for r in items:
            case = ET.SubElement(
                suite,
                "testcase",
                attrib={
                    "classname": sanitize_xml_text(r.classname),
                    "name": sanitize_xml_text(r.name),
                    "time": f"{r.duration_ms / 1000.0:.3f}",
                },
            )
            if r.status == "failed":
                node = ET.SubElement(
                    case,
                    "failure",
                    attrib={"message": sanitize_xml_text(r.message or "Assertion failure"), "type": "AssertionError"},
                )
                node.text = sanitize_xml_text(r.stack or r.message)
            elif r.status == "error":
                err_type = "ProcessCrash" if "crash" in (r.message + r.stack).lower() else "InstrumentationError"
                node = ET.SubElement(
                    case,
                    "error",
                    attrib={"message": sanitize_xml_text(r.message or "Error"), "type": err_type},
                )
                node.text = sanitize_xml_text(r.stack or r.message)
            elif r.status == "skipped":
                ET.SubElement(case, "skipped", attrib={"message": sanitize_xml_text(r.message or "Skipped")})

        tree = ET.ElementTree(suite)
        ET.indent(tree, space="  ")
        out_path = xml_out_dir / safe_filename(classname)
        tree.write(out_path, encoding="utf-8", xml_declaration=True)
        written.append(out_path)
    return written


def build_timing_report(summary: RunSummary, *, slow_threshold_ms: float = 3000.0, top_n: int = 15) -> dict:
    sorted_tests = sorted(summary.results, key=lambda r: r.duration_ms, reverse=True)
    counts = {
        "total": len(summary.results),
        "passed": sum(1 for r in summary.results if r.status == "passed"),
        "failed": sum(1 for r in summary.results if r.status == "failed"),
        "error": sum(1 for r in summary.results if r.status == "error"),
        "skipped": sum(1 for r in summary.results if r.status == "skipped"),
    }

    def serialize(r: TestResult) -> dict:
        return {
            "classname": r.classname,
            "name": r.name,
            "status": r.status,
            "duration_ms": round(r.duration_ms, 1),
            "slow": r.duration_ms >= slow_threshold_ms,
        }

    return {
        "generated_utc": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "total_duration_ms": round(summary.total_duration_ms, 1),
        "sum_test_duration_ms": round(sum(r.duration_ms for r in summary.results), 1),
        "slow_threshold_ms": slow_threshold_ms,
        "counts": counts,
        "runner_error": summary.runner_error,
        "timed_out": summary.timed_out,
        "slow_tests": [serialize(r) for r in sorted_tests[:top_n]],
        "tests": [serialize(r) for r in sorted_tests],
    }


def render_timing_markdown(report: dict) -> str:
    counts = report["counts"]
    total_s = report["total_duration_ms"] / 1000.0
    slow_ms = report["slow_threshold_ms"]
    lines = [
        "### Fast ADB Instrumentation Timing Leaderboard",
        "",
        (
            f"- **Wall Time:** `{total_s:.2f}s` · **Tests:** `{counts['total']}` "
            f"(`{counts['passed']}` passed, `{counts['failed']}` failed, "
            f"`{counts['error']}` errors, `{counts['skipped']}` skipped)"
        ),
        f"- **Slow Test Threshold:** `{slow_ms:.0f}ms`",
    ]
    if report.get("runner_error"):
        lines.append(f"- **Runner Error:** `{report['runner_error']}`")
    lines.extend(["", "| # | Duration | Status | Test |", "|---:|---:|---|---|"])
    for idx, item in enumerate(report["slow_tests"], start=1):
        short_cls = item["classname"].rsplit(".", 1)[-1]
        flag = " (slow)" if item.get("slow") else ""
        lines.append(
            f"| {idx} | `{item['duration_ms']:.0f}ms`{flag} | `{item['status']}` | `{short_cls}#{item['name']}` |"
        )
    if not report["slow_tests"]:
        lines.append("| — | — | — | No tests executed |")
    lines.append("")
    return "\n".join(lines)


def write_reports(summary: RunSummary, xml_out_dir: Path, report_dir: Path, slow_threshold_ms: float) -> dict:
    report_dir.mkdir(parents=True, exist_ok=True)
    write_junit_xml(summary, xml_out_dir)

    raw_path = report_dir / "instrumentation-raw.txt"
    raw_path.write_text("\n".join(summary.raw_lines) + ("\n" if summary.raw_lines else ""), encoding="utf-8")

    timing = build_timing_report(summary, slow_threshold_ms=slow_threshold_ms)
    (report_dir / "test-timings.json").write_text(json.dumps(timing, indent=2) + "\n", encoding="utf-8")
    (report_dir / "test-timings.md").write_text(render_timing_markdown(timing), encoding="utf-8")
    return timing


def install_apk(apk_path: Path, serial: str | None) -> tuple[bool, str]:
    if not apk_path.is_file():
        return False, f"APK not found: {apk_path}"
    cmd = build_adb_prefix(serial) + ["install", "-r", "-t", "-g", str(apk_path)]
    print(f"[fast-adb] Installing {apk_path.name} ({' '.join(cmd)})", flush=True)
    t0 = time.monotonic()
    proc = subprocess.run(cmd, capture_output=True, text=True, check=False)
    elapsed_ms = (time.monotonic() - t0) * 1000.0
    combined = ((proc.stdout or "") + "\n" + (proc.stderr or "")).strip()
    if proc.returncode != 0 or "Success" not in combined:
        return False, f"Failed to install {apk_path.name} (exit {proc.returncode}, {elapsed_ms:.0f}ms): {combined}"
    print(f"[fast-adb] Installed {apk_path.name} in {elapsed_ms:.0f}ms", flush=True)
    return True, combined


def print_live_result(result: TestResult) -> None:
    tag = {"passed": "PASS", "failed": "FAIL", "error": "ERR ", "skipped": "SKIP"}.get(result.status, "INFO")
    short_cls = result.classname.rsplit(".", 1)[-1]
    suffix = f" — {result.message}" if result.message and result.status != "passed" else ""
    print(f"[{tag} {result.duration_ms:6.0f}ms] {short_cls}#{result.name}{suffix}", flush=True)


def capture_timeout_diagnostics(
    serial: str | None,
    report_dir: Path | None,
    *,
    package_name: str = "io.github.mobinis.cairn",
    label: str = "timeout",
) -> None:
    """Capture bounded thread dump, activity top, and logcat before killing a hung batch.

    Best-effort only; never alters the timed_out failure result or exit code.
    """
    if report_dir is None:
        return
    try:
        report_dir.mkdir(parents=True, exist_ok=True)
    except OSError:
        return
    adb = build_adb_prefix(serial)

    def _run_adb(args: list[str], out_name: str, timeout_s: int = 8) -> str:
        try:
            res = subprocess.run(
                adb + args,
                capture_output=True,
                text=True,
                errors="replace",
                timeout=timeout_s,
                check=False,
            )
            content = ((res.stdout or "") + ("\n" + res.stderr if res.stderr else "")).strip()
        except (OSError, subprocess.TimeoutExpired) as exc:
            content = f"[capture failed: {exc}]"
        try:
            (report_dir / out_name).write_text(content + "\n", encoding="utf-8")
        except OSError:
            pass
        return content

    print(f"[fast-adb] Capturing pre-kill {label} diagnostics into {report_dir}", file=sys.stderr, flush=True)
    logcat_txt = _run_adb(["shell", "logcat", "-d", "-v", "threadtime", "-t", "300"], f"{label}-logcat.txt")
    _run_adb(["shell", "dumpsys", "activity", "top"], f"{label}-dumpsys-top.txt")
    pid_txt = _run_adb(["shell", "pidof", package_name], f"{label}-pid.txt").strip()
    pid = pid_txt.split()[0] if pid_txt and pid_txt.split()[0].isdigit() else ""
    if pid:
        _run_adb(["shell", "kill", "-3", pid], f"{label}-kill3.txt", timeout_s=5)
        trace_txt = _run_adb(["shell", "debuggerd", "-b", pid], f"{label}-thread-dump.txt", timeout_s=12)
        trace_tail = "\n".join(trace_txt.splitlines()[:60])
        if trace_tail:
            print(f"[fast-adb] Thread dump head (pid={pid}):\n{trace_tail}", file=sys.stderr, flush=True)
    log_tail = "\n".join(logcat_txt.splitlines()[-30:])
    if log_tail:
        print(f"[fast-adb] Logcat tail before kill:\n{log_tail}", file=sys.stderr, flush=True)


def run_instrumentation(
    cmd: list[str],
    *,
    timeout_seconds: int,
    on_result: Callable[[TestResult], None] = print_live_result,
    serial: str | None = None,
    report_dir: Path | None = None,
    diag_label: str = "timeout",
) -> RunSummary:
    print(f"[fast-adb] Executing: {' '.join(cmd)}", flush=True)
    parser = InstrumentationStreamParser(on_test_result=on_result)
    proc = subprocess.Popen(
        cmd,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        bufsize=1,
        errors="replace",
    )

    timed_out = threading.Event()

    def _on_timeout() -> None:
        timed_out.set()
        capture_timeout_diagnostics(serial, report_dir, label=diag_label)
        try:
            proc.kill()
        except OSError:
            pass

    timer = threading.Timer(timeout_seconds, _on_timeout)
    timer.daemon = True
    timer.start()
    try:
        assert proc.stdout is not None
        for line in proc.stdout:
            parser.feed_line(line)
        proc.wait(timeout=15)
    except subprocess.TimeoutExpired:
        timed_out.set()
        capture_timeout_diagnostics(serial, report_dir, label=diag_label)
        proc.kill()
        proc.wait()
    finally:
        timer.cancel()

    return parser.finalize(timed_out=timed_out.is_set(), return_code=proc.returncode)


def _run_self_test() -> int:
    """Comprehensive unit tests covering normal runs, failures, crashes, skips, shards, XML & timings."""

    class FakeClock:
        def __init__(self) -> None:
            self.now = 100.0

        def __call__(self) -> float:
            return self.now

    # 1. Shard & filter command generation
    cmd = build_instrument_command(
        "io.github.mobinis.cairn.test/androidx.test.runner.AndroidJUnitRunner",
        serial="emulator-5554",
        num_shards=3,
        shard_index=1,
        class_filter="com.selfcarehero.nativeapp.SmokeTest",
    )
    assert cmd == [
        "adb",
        "-s",
        "emulator-5554",
        "shell",
        "am",
        "instrument",
        "-w",
        "-r",
        "-e",
        "numShards",
        "3",
        "-e",
        "shardIndex",
        "1",
        "-e",
        "class",
        "com.selfcarehero.nativeapp.SmokeTest",
        "io.github.mobinis.cairn.test/androidx.test.runner.AndroidJUnitRunner",
    ], f"Unexpected command: {cmd}"

    # 2. Normal pass + assertion failure + ignored + assumption failure
    clock = FakeClock()
    parser = InstrumentationStreamParser(clock=clock)
    sample_lines = [
        "INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest",
        "INSTRUMENTATION_STATUS: current=1",
        "INSTRUMENTATION_STATUS: id=AndroidJUnitRunner",
        "INSTRUMENTATION_STATUS: numtests=4",
        "INSTRUMENTATION_STATUS: test=passesCleanly",
        "INSTRUMENTATION_STATUS_CODE: 1",
        # simulate 0.25s
    ]
    for ln in sample_lines:
        parser.feed_line(ln)
    clock.now += 0.25
    parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest")
    parser.feed_line("INSTRUMENTATION_STATUS: test=passesCleanly")
    parser.feed_line("INSTRUMENTATION_STATUS_CODE: 0")

    # Failure with multi-line stack and invalid XML control char
    parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest")
    parser.feed_line("INSTRUMENTATION_STATUS: test=failsAssertion")
    parser.feed_line("INSTRUMENTATION_STATUS_CODE: 1")
    clock.now += 4.2
    parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest")
    parser.feed_line("INSTRUMENTATION_STATUS: test=failsAssertion")
    parser.feed_line("INSTRUMENTATION_STATUS: stack=java.lang.AssertionError: expected \x07true")
    parser.feed_line("\tat com.selfcarehero.nativeapp.AlphaTest.failsAssertion(AlphaTest.kt:42)")
    parser.feed_line("INSTRUMENTATION_STATUS_CODE: -2")

    # Ignored test
    parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest")
    parser.feed_line("INSTRUMENTATION_STATUS: test=ignoredOne")
    parser.feed_line("INSTRUMENTATION_STATUS_CODE: -3")

    # Assumption failure
    parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.AlphaTest")
    parser.feed_line("INSTRUMENTATION_STATUS: test=skippedByAssume")
    parser.feed_line("INSTRUMENTATION_STATUS: stack=org.junit.AssumptionViolatedException: API < 33")
    parser.feed_line("INSTRUMENTATION_STATUS_CODE: -4")

    parser.feed_line("INSTRUMENTATION_RESULT: stream=OK (4 tests)")
    parser.feed_line("INSTRUMENTATION_CODE: -1")
    summary = parser.finalize(timed_out=False, return_code=0)

    by_name = {r.name: r for r in summary.results}
    assert by_name["passesCleanly"].status == "passed"
    assert abs(by_name["passesCleanly"].duration_ms - 250.0) < 0.1
    assert by_name["failsAssertion"].status == "failed"
    assert "AlphaTest.kt:42" in by_name["failsAssertion"].stack
    assert by_name["ignoredOne"].status == "skipped"
    assert by_name["skippedByAssume"].status == "skipped"
    assert summary.runner_error is None

    # 3. Mid-test native process crash must emit synthetic ProcessCrash error
    crash_clock = FakeClock()
    crash_parser = InstrumentationStreamParser(clock=crash_clock)
    crash_parser.feed_line("INSTRUMENTATION_STATUS: class=com.selfcarehero.nativeapp.BetaTest")
    crash_parser.feed_line("INSTRUMENTATION_STATUS: test=crashesHard")
    crash_parser.feed_line("INSTRUMENTATION_STATUS_CODE: 1")
    crash_clock.now += 0.8
    crash_parser.feed_line("INSTRUMENTATION_RESULT: shortMsg=Process crashed.")
    crash_parser.feed_line("INSTRUMENTATION_RESULT: longMsg=Process crashed while executing crashesHard")
    crash_parser.feed_line("INSTRUMENTATION_CODE: 0")
    crash_summary = crash_parser.finalize(timed_out=False, return_code=0)
    assert len(crash_summary.results) == 1
    assert crash_summary.results[0].status == "error"
    assert "Process crashed" in crash_summary.results[0].message
    assert crash_summary.runner_error is not None

    # 4. Pre-test runner failure must NOT silently return zero tests
    empty_parser = InstrumentationStreamParser()
    empty_parser.feed_line("INSTRUMENTATION_FAILED: io.github.mobinis.cairn.test/Runner")
    empty_summary = empty_parser.finalize(timed_out=False, return_code=1)
    assert len(empty_summary.results) == 1
    assert empty_summary.results[0].status == "error"
    assert empty_summary.results[0].name == "runnerExecution"

    # 5. JUnit XML & timing leaderboard output
    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        xml_dir = tmp_path / "xml"
        rep_dir = tmp_path / "rep"
        timing = write_reports(summary, xml_dir, rep_dir, slow_threshold_ms=3000.0)
        xml_file = xml_dir / "TEST-com.selfcarehero.nativeapp.AlphaTest.xml"
        assert xml_file.is_file(), f"Missing {xml_file}"
        tree = ET.parse(xml_file)
        root = tree.getroot()
        assert root.attrib["tests"] == "4"
        assert root.attrib["failures"] == "1"
        assert root.attrib["skipped"] == "2"
        assert root.attrib["errors"] == "0"

        assert timing["counts"] == {"total": 4, "passed": 1, "failed": 1, "error": 0, "skipped": 2}
        assert timing["slow_tests"][0]["name"] == "failsAssertion"
        assert timing["slow_tests"][0]["slow"] is True
        md = (rep_dir / "test-timings.md").read_text(encoding="utf-8")
        assert "failsAssertion" in md and "(slow)" in md

    # 6. Seeded shuffle, chunking & summary merging
    classes = [
        "com.selfcarehero.nativeapp.ATest",
        "com.selfcarehero.nativeapp.BTest",
        "com.selfcarehero.nativeapp.CTest",
        "com.selfcarehero.nativeapp.DTest",
    ]
    shuffled_a = shuffle_test_classes(classes, 20261434)
    shuffled_b = shuffle_test_classes(classes, 20261434)
    shuffled_c = shuffle_test_classes(classes, 20269999)
    assert shuffled_a == shuffled_b and set(shuffled_a) == set(classes), shuffled_a
    assert shuffled_a != classes or shuffled_c != classes
    chunks = chunk_test_classes(shuffled_a, chunk_size=2)
    assert len(chunks) == 2 and [c for ch in chunks for c in ch] == shuffled_a
    merged = merge_run_summaries(
        [
            RunSummary(results=[TestResult("ATest", "t1", "passed", 10.0)], total_duration_ms=15.0),
            RunSummary(results=[TestResult("BTest", "t2", "passed", 20.0)], total_duration_ms=25.0),
        ]
    )
    assert len(merged.results) == 2 and merged.total_duration_ms == 40.0

    # 7. Per-test timeout_msec extra_args propagation
    cmd_with_timeout = build_instrument_command(
        "io.github.mobinis.cairn.test/androidx.test.runner.AndroidJUnitRunner",
        serial="emulator-5554",
        extra_args={"timeout_msec": "240000"},
    )
    assert "-e" in cmd_with_timeout and "timeout_msec" in cmd_with_timeout and "240000" in cmd_with_timeout

    # 8. discover_test_classes degrades cleanly on TimeoutExpired / OSError without crashing
    real_run = subprocess.run
    def _raise_timeout(*_a, **_kw):
        raise subprocess.TimeoutExpired(cmd=["adb"], timeout=1)
    try:
        subprocess.run = _raise_timeout  # type: ignore[assignment]
        assert discover_test_classes("io.github.mobinis.cairn.test/Runner", timeout_seconds=1) == []
    finally:
        subprocess.run = real_run  # type: ignore[assignment]

    # 9. Default shuffle chunk size isolates each shuffled class into a clean process
    assert parse_args([]).shuffle_chunk_size == 1

    print("[self-test] PASS: run-android-instrumentation-fast.py (9/9 checks passed)")
    return 0


def parse_args(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description="Fast zero-Gradle Android instrumentation runner over adb.")
    ap.add_argument("--app-apk", type=Path, help="Path to prebuilt debug APK.")
    ap.add_argument("--test-apk", type=Path, help="Path to prebuilt androidTest APK.")
    ap.add_argument("--runner", default="io.github.mobinis.cairn.test/androidx.test.runner.AndroidJUnitRunner")
    ap.add_argument("--xml-out-dir", type=Path, help="Directory to write TEST-*.xml files.")
    ap.add_argument("--report-dir", type=Path, help="Directory to write timing & raw logs.")
    ap.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL") or None)
    ap.add_argument("--num-shards", type=int, default=None)
    ap.add_argument("--shard-index", type=int, default=None)
    ap.add_argument("--class-filter", default=None)
    ap.add_argument("--shuffle-seed", type=int, default=None, help="Deterministically shuffle discovered test class execution order.")
    ap.add_argument("--shuffle-chunk-size", type=int, default=1)
    ap.add_argument("--timeout-seconds", type=int, default=900)
    ap.add_argument(
        "--per-test-timeout-ms",
        type=int,
        default=None,
        help="Optional AndroidJUnitRunner -e timeout_msec so a hung test fails loudly with a stack trace.",
    )
    ap.add_argument("--slow-threshold-ms", type=float, default=3000.0)
    ap.add_argument("--skip-install", action="store_true")
    ap.add_argument("--self-test", action="store_true")
    return ap.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    if args.self_test:
        return _run_self_test()

    if not args.xml_out_dir or not args.report_dir:
        print("Error: --xml-out-dir and --report-dir are required.", file=sys.stderr)
        return 2
    if not args.skip_install and (not args.app_apk or not args.test_apk):
        print("Error: --app-apk and --test-apk are required unless --skip-install is set.", file=sys.stderr)
        return 2

    if not args.skip_install:
        for apk in (args.app_apk, args.test_apk):
            ok, msg = install_apk(apk, args.serial)
            if not ok:
                print(f"[fast-adb] ERROR: {msg}", file=sys.stderr, flush=True)
                summary = RunSummary(
                    results=[
                        TestResult(
                            classname="com.selfcarehero.nativeapp.ApkInstaller",
                            name="installApk",
                            status="error",
                            duration_ms=0.0,
                            message=msg[:1500],
                            stack=msg,
                        )
                    ],
                    runner_error=msg,
                )
                write_reports(summary, args.xml_out_dir, args.report_dir, args.slow_threshold_ms)
                return 1

    extra_args: dict[str, str] | None = None
    if args.per_test_timeout_ms is not None and args.per_test_timeout_ms > 0:
        extra_args = {"timeout_msec": str(args.per_test_timeout_ms)}

    if args.shuffle_seed is not None and args.num_shards is None:
        discovered = discover_test_classes(
            args.runner,
            serial=args.serial,
            class_filter=args.class_filter,
        )
        if discovered:
            shuffled = shuffle_test_classes(discovered, args.shuffle_seed)
            chunks = chunk_test_classes(shuffled, chunk_size=args.shuffle_chunk_size)
            print(
                f"[fast-adb] Running {len(shuffled)} classes in {len(chunks)} shuffled batches (seed={args.shuffle_seed})",
                flush=True,
            )
            batch_summaries: list[RunSummary] = []
            for idx, batch in enumerate(chunks, start=1):
                print(f"[fast-adb] Shuffled batch {idx}/{len(chunks)} ({len(batch)} classes)", flush=True)
                cmd = build_instrument_command(
                    args.runner,
                    serial=args.serial,
                    class_filter=",".join(batch),
                    extra_args=extra_args,
                )
                batch_summaries.append(
                    run_instrumentation(
                        cmd,
                        timeout_seconds=args.timeout_seconds,
                        serial=args.serial,
                        report_dir=args.report_dir,
                        diag_label=f"timeout-batch-{idx}",
                    )
                )
            summary = merge_run_summaries(batch_summaries)
        else:
            cmd = build_instrument_command(
                args.runner,
                serial=args.serial,
                num_shards=args.num_shards,
                shard_index=args.shard_index,
                class_filter=args.class_filter,
                extra_args=extra_args,
            )
            summary = run_instrumentation(
                cmd,
                timeout_seconds=args.timeout_seconds,
                serial=args.serial,
                report_dir=args.report_dir,
            )
    else:
        cmd = build_instrument_command(
            args.runner,
            serial=args.serial,
            num_shards=args.num_shards,
            shard_index=args.shard_index,
            class_filter=args.class_filter,
            extra_args=extra_args,
        )
        summary = run_instrumentation(
            cmd,
            timeout_seconds=args.timeout_seconds,
            serial=args.serial,
            report_dir=args.report_dir,
        )
    timing = write_reports(summary, args.xml_out_dir, args.report_dir, args.slow_threshold_ms)
    counts = timing["counts"]
    print(
        f"[fast-adb] Done in {timing['total_duration_ms']/1000.0:.2f}s — "
        f"total={counts['total']} passed={counts['passed']} "
        f"failed={counts['failed']} errors={counts['error']} skipped={counts['skipped']}",
        flush=True,
    )
    if summary.runner_error:
        print(
            f"[fast-adb] RUNNER_ABORTED_OR_ERROR: {summary.runner_error} (suite may be incomplete)",
            file=sys.stderr,
            flush=True,
        )
    if counts["total"] == 0 or counts["failed"] > 0 or counts["error"] > 0 or summary.runner_error:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
