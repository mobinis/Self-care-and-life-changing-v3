#!/usr/bin/env python3
"""Parse Android/Gradle/Kotlin build logs and emit GitHub Actions annotations,
a concise mobile-friendly stdout summary, and a $GITHUB_STEP_SUMMARY section.
"""

from __future__ import annotations

import argparse
import os
import re
import sys
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class BuildIssue:
    file: str | None
    line: int | None
    col: int | None
    message: str


KOTLIN_FILE_LINE_COL_RE = re.compile(
    r"^e:\s*file://(.+?):(\d+):(\d+)\s+(.+?)\s*$"
)
KOTLIN_FILE_LINE_RE = re.compile(
    r"^e:\s*file://(.+?):(\d+)\s+(.+?)\s*$"
)
KSP_ERR_RE = re.compile(r"^e:\s*\[ksp\]\s*(.+?)\s*$")
GENERIC_KOTLIN_ERR_RE = re.compile(r"^e:\s+(.+?)\s*$")
JAVA_OR_PATH_ERR_RE = re.compile(
    r"^(?:ERROR:\s*)?(/[^:\s]+\.(?:kt|kts|java|xml|gradle)):(\d+)(?::(\d+))?:?\s*(?:error:\s*)?(.+?)\s*$"
)
AAPT_ERR_RE = re.compile(r"^(?:ERROR:\s*)?(AAPT:\s*error:\s*.+?)\s*$")
TASK_FAILED_RE = re.compile(r"^>\s*Task\s+(:[\w:.-]+)\s+FAILED\s*$")
TEST_FAILED_RE = re.compile(r"^([\w.$]+)\s+>\s+(.+?)\s+FAILED\s*$")
RUNNER_PREFIX_RE = re.compile(r"^/home/runner/work/[^/]+/[^/]+/")


def normalize_path(raw_path: str, workspace: str) -> str:
    path = raw_path.strip()
    if workspace:
        ws = workspace.rstrip("/") + "/"
        if path.startswith(ws):
            path = path[len(ws) :]
    path = RUNNER_PREFIX_RE.sub("", path)
    return path.lstrip("/") if path.startswith("/native/") else path


def escape_prop(value: str) -> str:
    return (
        value.replace("%", "%25")
        .replace("\r", "%0D")
        .replace("\n", "%0A")
        .replace(":", "%3A")
        .replace(",", "%2C")
    )


def escape_data(value: str) -> str:
    return value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def parse_log(text: str, workspace: str) -> tuple[list[str], list[BuildIssue]]:
    failed_tasks: list[str] = []
    issues: list[BuildIssue] = []
    seen: set[BuildIssue] = set()

    def add_issue(
        file: str | None, line: int | None, col: int | None, message: str
    ) -> None:
        cleaned = " ".join(message.strip().split())
        if not cleaned:
            return
        norm_file = normalize_path(file, workspace) if file else None
        issue = BuildIssue(norm_file, line, col, cleaned)
        if issue not in seen:
            seen.add(issue)
            issues.append(issue)

    lines = text.splitlines()
    in_what_went_wrong = False
    what_went_wrong_lines: list[str] = []

    idx = 0
    while idx < len(lines):
        raw = lines[idx]
        idx += 1
        line = raw.rstrip("\r\n")
        stripped = line.strip()

        m_task = TASK_FAILED_RE.match(stripped)
        if m_task:
            task_name = m_task.group(1)
            if task_name not in failed_tasks:
                failed_tasks.append(task_name)
            continue

        m_kt = KOTLIN_FILE_LINE_COL_RE.match(stripped)
        if m_kt:
            msg = m_kt.group(4)
            if msg.rstrip().endswith(":") and idx < len(lines):
                cont = lines[idx].strip()
                if cont and not cont.startswith(("e:", "w:", "> Task", "FAILURE:", "BUILD FAILED", "gradle/actions:")):
                    msg = f"{msg.rstrip()} {cont}"
                    idx += 1
            add_issue(m_kt.group(1), int(m_kt.group(2)), int(m_kt.group(3)), msg)
            continue

        m_kt2 = KOTLIN_FILE_LINE_RE.match(stripped)
        if m_kt2:
            msg = m_kt2.group(3)
            if msg.rstrip().endswith(":") and idx < len(lines):
                cont = lines[idx].strip()
                if cont and not cont.startswith(("e:", "w:", "> Task", "FAILURE:", "BUILD FAILED", "gradle/actions:")):
                    msg = f"{msg.rstrip()} {cont}"
                    idx += 1
            add_issue(m_kt2.group(1), int(m_kt2.group(2)), None, msg)
            continue

        m_ksp = KSP_ERR_RE.match(stripped)
        if m_ksp:
            ksp_body = m_ksp.group(1)
            m_ksp_path = JAVA_OR_PATH_ERR_RE.match(ksp_body)
            if m_ksp_path:
                add_issue(
                    m_ksp_path.group(1),
                    int(m_ksp_path.group(2)),
                    int(m_ksp_path.group(3)) if m_ksp_path.group(3) else None,
                    f"[ksp] {m_ksp_path.group(4)}",
                )
            else:
                add_issue(None, None, None, f"[ksp] {ksp_body}")
            continue

        m_gen = GENERIC_KOTLIN_ERR_RE.match(stripped)
        if m_gen:
            add_issue(None, None, None, m_gen.group(1))
            continue

        m_path = JAVA_OR_PATH_ERR_RE.match(stripped)
        if m_path:
            add_issue(
                m_path.group(1),
                int(m_path.group(2)),
                int(m_path.group(3)) if m_path.group(3) else None,
                m_path.group(4),
            )
            continue

        m_aapt = AAPT_ERR_RE.match(stripped)
        if m_aapt:
            add_issue(None, None, None, m_aapt.group(1))
            continue

        m_test = TEST_FAILED_RE.match(stripped)
        if m_test:
            add_issue(None, None, None, f"Test failed: {m_test.group(1)} > {m_test.group(2)}")
            continue

        if "OutOfMemoryError" in stripped and (
            stripped.startswith("Caused by:") or stripped.startswith("java.lang.OutOfMemoryError")
        ):
            add_issue(None, None, None, stripped)
            continue

        if stripped.startswith("> Not enough memory to run compilation"):
            add_issue(None, None, None, stripped.lstrip("> ").strip())
            continue

        if stripped == "* What went wrong:":
            in_what_went_wrong = True
            continue
        if in_what_went_wrong:
            if stripped.startswith("* Try:") or stripped.startswith("* Exception is:") or stripped.startswith("BUILD FAILED"):
                in_what_went_wrong = False
            elif stripped:
                what_went_wrong_lines.append(stripped)

    if not issues and what_went_wrong_lines:
        for msg in what_went_wrong_lines[:15]:
            add_issue(None, None, None, msg)

    if not issues:
        tail = [ln.strip() for ln in lines if ln.strip()][-10:]
        if tail:
            add_issue(None, None, None, " | ".join(tail[-3:]))

    return failed_tasks, issues


def collapse_same_line_issues(issues: list[BuildIssue]) -> list[tuple[BuildIssue, int]]:
    """Keep the first (root-cause) error per (file, line, message) and count cascades on that line."""
    grouped: dict[tuple[str | None, int | None, str], tuple[BuildIssue, int]] = {}
    order: list[tuple[str | None, int | None, str]] = []
    for issue in issues:
        key = (issue.file, issue.line, issue.message)
        if key not in grouped:
            grouped[key] = (issue, 1)
            order.append(key)
        else:
            first, count = grouped[key]
            if (
                first.col is not None
                and issue.col is not None
                and issue.col < first.col
            ):
                first = issue
            grouped[key] = (first, count + 1)
    return [grouped[k] for k in order]


def format_issue_message(issue: BuildIssue, repeat_count: int) -> str:
    if repeat_count > 1:
        extra = repeat_count - 1
        return f"{issue.message} (+{extra} more on line {issue.line})"
    return issue.message


def format_location(issue: BuildIssue) -> str:
    if not issue.file:
        return ""
    if issue.line is not None and issue.col is not None:
        return f"{issue.file}:{issue.line}:{issue.col}"
    if issue.line is not None:
        return f"{issue.file}:{issue.line}"
    return issue.file


def emit_annotation(level: str, issue: BuildIssue, title: str, message_override: str | None = None) -> None:
    props: list[str] = []
    if issue.file:
        props.append(f"file={escape_prop(issue.file)}")
    if issue.line is not None:
        props.append(f"line={issue.line}")
    if issue.col is not None:
        props.append(f"col={issue.col}")
    if title:
        props.append(f"title={escape_prop(title)}")
    prop_str = (" " + ",".join(props)) if props else ""
    msg = message_override if message_override is not None else issue.message
    print(f"::{level}{prop_str}::{escape_data(msg)}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--log", required=True, help="Path to Gradle log file")
    parser.add_argument("--title", default="Gradle Build", help="Step title")
    parser.add_argument(
        "--level", choices=["error", "warning"], default="error", help="Annotation level"
    )
    parser.add_argument("--max-annotations", type=int, default=40)
    args = parser.parse_args()

    log_path = Path(args.log)
    if not log_path.exists():
        print(f"::{args.level} title={escape_prop(args.title)}::Log file not found: {log_path}")
        return 0

    text = log_path.read_text(encoding="utf-8", errors="replace")
    workspace = os.environ.get("GITHUB_WORKSPACE", "")
    failed_tasks, issues = parse_log(text, workspace)
    grouped = collapse_same_line_issues(issues)

    # 1. Emit GitHub Actions annotations (readable in UI + public Check Runs API)
    for issue, count in grouped[: args.max_annotations]:
        emit_annotation(args.level, issue, args.title, format_issue_message(issue, count))
    if len(grouped) > args.max_annotations:
        remaining = len(grouped) - args.max_annotations
        print(
            f"::{args.level} title={escape_prop(args.title)}::"
            f"... and {remaining} more unique error line(s). Download Cairn-Failure-Reports for the full log."
        )

    # 2. Print concise mobile-friendly summary at the bottom of stdout
    banner = "=" * 64
    print("")
    print(banner)
    print(
        f"{args.title.upper()} — {len(issues)} issue(s) ({len(grouped)} unique line/message)"
    )
    if failed_tasks:
        print(f"Failed task(s): {', '.join(failed_tasks)}")
    print(banner)
    for idx, (issue, count) in enumerate(grouped[: args.max_annotations], start=1):
        loc = format_location(issue)
        msg = format_issue_message(issue, count)
        if loc:
            print(f"{idx}. {loc} — {msg}")
        else:
            print(f"{idx}. {msg}")
    if len(grouped) > args.max_annotations:
        print(
            f"... and {len(grouped) - args.max_annotations} more unique error line(s) in {log_path.name}"
        )
    print(banner)

    # 3. Append Markdown summary to $GITHUB_STEP_SUMMARY
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY", "")
    if summary_path:
        icon = "Warning" if args.level == "warning" else "Failed"
        md_lines = [
            f"### {args.title} ({icon} — {len(issues)} issue(s), {len(grouped)} unique line/message)"
        ]
        if failed_tasks:
            tasks_fmt = ", ".join(f"`{t}`" for t in failed_tasks)
            md_lines.append(f"- **Failed task(s):** {tasks_fmt}")
        md_lines.append("")
        for idx, (issue, count) in enumerate(grouped[:50], start=1):
            loc = format_location(issue)
            msg = format_issue_message(issue, count)
            if loc:
                md_lines.append(f"{idx}. `{loc}` — {msg}")
            else:
                md_lines.append(f"{idx}. {msg}")
        if len(grouped) > 50:
            md_lines.append(
                f"\n_...and {len(grouped) - 50} more unique error line(s). See `Cairn-Failure-Reports` artifact._"
            )
        md_lines.append("")
        with open(summary_path, "a", encoding="utf-8") as fh:
            fh.write("\n".join(md_lines) + "\n")

    return 0


if __name__ == "__main__":
    sys.exit(main())
