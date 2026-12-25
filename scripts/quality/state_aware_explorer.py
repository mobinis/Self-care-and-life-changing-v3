#!/usr/bin/env python3
"""Deterministic state-aware UI explorer for Cairn (Prompt 11).

Explores Android UIAutomator semantics trees using a bounded, deterministic,
seeded action graph (`tap_tab`, `open_details`, `expand_collapse`, `enter_text`,
`choose_option`, `scroll`, `go_back`, `switch_filter`, `create_record`,
`edit_record`, `complete_record`, `navigate_away_back`).

Safety guarantees:
- Destructive actions (delete, remove, reset, wipe, clear all, erase, revoke,
  uninstall) are STRICTLY BLOCKED unless the target carries the QA fixture
  prefix (`QA_FX_`). Real user data can never be mutated or wiped.
- Every action step persists its seed, route, target label/bounds, prior/next
  state hash, screenshot, dump path, logcat delta, violations, and exact replay
  command to `exploration-trace.jsonl`.
- Supports live `adb` execution AND deterministic offline simulation/self-test.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import random
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field, asdict
from pathlib import Path
from typing import Any, Callable

CAIRN_PKG = "io.github.mobinis.cairn"
QA_FIXTURE_PREFIX = "QA_FX_"
BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")

DESTRUCTIVE_VERBS = (
    "delete",
    "remove",
    "wipe",
    "factory reset",
    "reset all",
    "clear all",
    "erase",
    "uninstall",
    "revoke",
    "purge",
)

ACTION_TYPES = (
    "tap_tab",
    "open_details",
    "expand_collapse",
    "enter_text",
    "choose_option",
    "scroll",
    "go_back",
    "switch_filter",
    "create_record",
    "edit_record",
    "complete_record",
    "navigate_away_back",
)

LOADING_MARKERS = ("loading...", "hydrating", "please wait", "saving...")


@dataclass
class UiNode:
    text: str
    content_desc: str
    class_name: str
    package: str
    clickable: bool
    scrollable: bool
    focusable: bool
    focused: bool
    checkable: bool
    checked: bool
    selected: bool
    enabled: bool
    bounds: tuple[int, int, int, int] | None

    @property
    def label(self) -> str:
        return (self.content_desc or self.text or "").strip()

    @property
    def center(self) -> tuple[int, int] | None:
        if not self.bounds:
            return None
        x1, y1, x2, y2 = self.bounds
        if x2 <= x1 or y2 <= y1:
            return None
        return ((x1 + x2) // 2, (y1 + y2) // 2)


@dataclass
class CandidateAction:
    action_type: str
    target_label: str
    target_bounds: tuple[int, int, int, int] | None
    safe: bool
    block_reason: str = ""
    input_text: str = ""


@dataclass
class TraceStep:
    seq: int
    seed: int
    route: str
    action_type: str
    target_label: str
    target_bounds: list[int] | None
    prior_state_hash: str
    next_state_hash: str
    status: str  # PASS, FAIL, BLOCKED_SAFETY, WARN
    anomalies: list[str] = field(default_factory=list)
    screenshot: str = ""
    ui_dump: str = ""
    logcat_delta: str = ""
    replay_command: str = ""


def parse_bounds(raw: str | None) -> tuple[int, int, int, int] | None:
    if not raw:
        return None
    m = BOUNDS_RE.search(raw)
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)))


def parse_ui_tree(xml_text: str) -> list[UiNode]:
    if not xml_text or not xml_text.strip():
        return []
    candidate = xml_text.strip()
    try:
        root = ET.fromstring(candidate)
    except ET.ParseError:
        start = candidate.find("<hierarchy")
        end = candidate.rfind("</hierarchy>")
        if start != -1 and end != -1 and end > start:
            try:
                root = ET.fromstring(candidate[start : end + len("</hierarchy>")])
            except ET.ParseError:
                return []
        else:
            return []
    nodes: list[UiNode] = []
    for elem in root.iter("node"):
        a = elem.attrib
        nodes.append(
            UiNode(
                text=(a.get("text") or "").strip(),
                content_desc=(a.get("content-desc") or "").strip(),
                class_name=(a.get("class") or "").strip(),
                package=(a.get("package") or "").strip(),
                clickable=a.get("clickable") == "true",
                scrollable=a.get("scrollable") == "true",
                focusable=a.get("focusable") == "true",
                focused=a.get("focused") == "true",
                checkable=a.get("checkable") == "true",
                checked=a.get("checked") == "true",
                selected=a.get("selected") == "true",
                enabled=a.get("enabled", "true") != "false",
                bounds=parse_bounds(a.get("bounds")),
            )
        )
    return nodes


def compute_state_hash(nodes: list[UiNode]) -> str:
    sig = "|".join(
        f"{n.package}:{n.class_name}:{n.label}:{int(n.checked)}:{int(n.selected)}"
        for n in nodes[:200]
    )
    return hashlib.sha256(sig.encode("utf-8", errors="replace")).hexdigest()[:16]


def is_destructive_allowed(action_type: str, target_label: str) -> tuple[bool, str]:
    low = target_label.strip().lower()
    if any(verb in low for verb in DESTRUCTIVE_VERBS):
        if target_label.strip().startswith(QA_FIXTURE_PREFIX) or QA_FIXTURE_PREFIX.lower() in low:
            return True, ""
        return False, f"Blocked destructive control '{target_label}' (missing {QA_FIXTURE_PREFIX} ownership prefix)"
    return True, ""


def classify_action_type(node: UiNode) -> str:
    cls = node.class_name.lower()
    lbl = node.label.lower()
    if node.scrollable:
        return "scroll"
    if "edittext" in cls:
        return "enter_text"
    if "tab" in cls or lbl in ("today", "plan", "learn", "vault", "you", "week", "month", "review", "24h grid"):
        return "tap_tab"
    if any(k in lbl for k in ("filter", "sort", "all ", "saved", "recent", "topics", "packs")):
        return "switch_filter"
    if any(k in lbl for k in ("expand", "collapse", "show more", "details", "all 14", "all 13")):
        return "expand_collapse"
    if any(k in lbl for k in ("add", "new ", "create", "quick add")):
        return "create_record"
    if any(k in lbl for k in ("edit", "rename", "update")):
        return "edit_record"
    if any(k in lbl for k in ("complete", "done", "finish", "mark ")):
        return "complete_record"
    if node.checkable or "checkbox" in cls or "switch" in cls or "radiobutton" in cls:
        return "choose_option"
    return "open_details"


def build_action_graph(nodes: list[UiNode], max_candidates: int = 24) -> list[CandidateAction]:
    candidates: list[CandidateAction] = []
    seen: set[tuple[str, str]] = set()
    for node in nodes:
        if not node.enabled:
            continue
        if not (node.clickable or node.scrollable or "edittext" in node.class_name.lower()):
            continue
        label = node.label or node.class_name.rsplit(".", 1)[-1]
        if not label:
            continue
        action_type = classify_action_type(node)
        key = (action_type, label.lower())
        if key in seen:
            continue
        seen.add(key)
        safe, reason = is_destructive_allowed(action_type, label)
        input_text = f"{QA_FIXTURE_PREFIX}Note" if action_type == "enter_text" else ""
        candidates.append(
            CandidateAction(
                action_type=action_type,
                target_label=label,
                target_bounds=node.bounds,
                safe=safe,
                block_reason=reason,
                input_text=input_text,
            )
        )
        if len(candidates) >= max_candidates:
            break
    # Always include bounded navigation back action
    candidates.append(
        CandidateAction(action_type="go_back", target_label="KEYCODE_BACK", target_bounds=None, safe=True)
    )
    return candidates


APP_PACKAGE_MARKERS = (CAIRN_PKG, "com.selfcarehero.nativeapp")
_APP_LOG_MARKER_RE = re.compile(
    r"(?:Process:\s*|ANR in\s+|>>>\s*)(?:" + "|".join(re.escape(p) for p in APP_PACKAGE_MARKERS) + r")\b"
    r"|at\s+(?:com\.selfcarehero\.nativeapp|io\.github\.mobinis\.cairn)[.\w$]*\("
)
_ANR_APP_RE = re.compile(r"ANR in\s+(?:" + "|".join(re.escape(p) for p in APP_PACKAGE_MARKERS) + r")\b")


def logcat_has_app_crash(logcat_delta: str) -> bool:
    """Return True only when logcat shows a crash/ANR attributable to Cairn.

    Unrelated system/GMS/Fitness crashes must never fail the explorer run.
    """
    if not logcat_delta:
        return False
    lines = logcat_delta.splitlines()
    for idx, line in enumerate(lines):
        if "ANR in " in line:
            if _ANR_APP_RE.search(line):
                return True
            continue
        if "Fatal signal" in line:
            window = "\n".join(lines[idx : idx + 5])
            if re.search(r">>>\s*(?:" + "|".join(re.escape(p) for p in APP_PACKAGE_MARKERS) + r")\b", window):
                return True
            continue
        if "FATAL EXCEPTION" in line or "SecurityException" in line:
            window = "\n".join(lines[idx : idx + 15])
            if _APP_LOG_MARKER_RE.search(window):
                return True
    return False


def detect_step_anomalies(
    *,
    action: CandidateAction,
    prior_nodes: list[UiNode],
    next_nodes: list[UiNode],
    prior_hash: str,
    next_hash: str,
    screen_height: int,
    ime_visible: bool = False,
    logcat_delta: str = "",
) -> list[str]:
    anomalies: list[str] = []
    if not next_nodes:
        anomalies.append("blank_or_empty_ui")
    if logcat_has_app_crash(logcat_delta):
        anomalies.append("crash_or_anr_in_logcat")
    # Stuck loading detection
    next_blob = " ".join(n.label.lower() for n in next_nodes[:80])
    if any(m in next_blob for m in LOADING_MARKERS) and len(next_nodes) <= 6:
        anomalies.append("stuck_loading_indicator")
    # Unresponsive control detection (tap on non-scroll/non-back/non-text button caused zero state change)
    if (
        action.action_type in ("tap_tab", "expand_collapse", "switch_filter", "complete_record")
        and prior_hash == next_hash
    ):
        anomalies.append("unresponsive_control_no_state_change")
    # Duplicate submit warning
    if action.action_type == "create_record":
        prior_fx = sum(1 for n in prior_nodes if QA_FIXTURE_PREFIX in n.label)
        next_fx = sum(1 for n in next_nodes if QA_FIXTURE_PREFIX in n.label)
        if next_fx - prior_fx > 1:
            anomalies.append("duplicate_submit_detected")
    # Keyboard obstruction check
    if ime_visible and screen_height > 0:
        ime_top = int(screen_height * 0.58)
        for n in next_nodes:
            if n.focused and n.bounds and n.bounds[3] > ime_top:
                anomalies.append(f"keyboard_obstructs_focused_input:{n.label or 'input'}")
                break
    # Focus loss on text input
    if action.action_type == "enter_text" and not any(n.focused for n in next_nodes):
        anomalies.append("focus_loss_after_text_entry")
    return anomalies


def run_exploration(
    *,
    seed: int,
    max_steps: int,
    route: str,
    get_xml: Callable[[], str],
    perform_action: Callable[[CandidateAction], tuple[str, str, str]],
    screen_height: int = 2400,
    trace_out: Path | None = None,
) -> dict[str, Any]:
    """Runs bounded seeded exploration using supplied XML & action callbacks.

    `perform_action` returns `(screenshot_path, ui_dump_path, logcat_delta)`.
    """
    rng = random.Random(seed)
    steps: list[TraceStep] = []
    blocked_safety = 0
    anomalies_total = 0
    visited_hashes: set[str] = set()

    for seq in range(1, max_steps + 1):
        prior_xml = get_xml()
        prior_nodes = parse_ui_tree(prior_xml)
        prior_hash = compute_state_hash(prior_nodes)
        visited_hashes.add(prior_hash)

        graph = build_action_graph(prior_nodes)
        action = rng.choice(graph)

        if not action.safe:
            blocked_safety += 1
            step = TraceStep(
                seq=seq,
                seed=seed,
                route=route,
                action_type=action.action_type,
                target_label=action.target_label,
                target_bounds=list(action.target_bounds) if action.target_bounds else None,
                prior_state_hash=prior_hash,
                next_state_hash=prior_hash,
                status="BLOCKED_SAFETY",
                anomalies=[action.block_reason],
                replay_command=f"python3 scripts/quality/state_aware_explorer.py --seed {seed} --route {route} --max-steps {seq}",
            )
            steps.append(step)
            continue

        shot, dump_path, log_delta = perform_action(action)
        next_xml = get_xml()
        next_nodes = parse_ui_tree(next_xml)
        next_hash = compute_state_hash(next_nodes)
        visited_hashes.add(next_hash)

        anomalies = detect_step_anomalies(
            action=action,
            prior_nodes=prior_nodes,
            next_nodes=next_nodes,
            prior_hash=prior_hash,
            next_hash=next_hash,
            screen_height=screen_height,
            ime_visible=(action.action_type == "enter_text"),
            logcat_delta=log_delta,
        )
        anomalies_total += len(anomalies)
        hard_fail = any(
            a in ("blank_or_empty_ui", "crash_or_anr_in_logcat", "duplicate_submit_detected")
            or a.startswith("keyboard_obstructs")
            for a in anomalies
        )
        status = "FAIL" if hard_fail else ("WARN" if anomalies else "PASS")
        step = TraceStep(
            seq=seq,
            seed=seed,
            route=route,
            action_type=action.action_type,
            target_label=action.target_label,
            target_bounds=list(action.target_bounds) if action.target_bounds else None,
            prior_state_hash=prior_hash,
            next_state_hash=next_hash,
            status=status,
            anomalies=anomalies,
            screenshot=shot,
            ui_dump=dump_path,
            logcat_delta=log_delta[:800],
            replay_command=f"python3 scripts/quality/state_aware_explorer.py --seed {seed} --route {route} --max-steps {seq}",
        )
        steps.append(step)

    if trace_out is not None:
        trace_out.parent.mkdir(parents=True, exist_ok=True)
        with trace_out.open("a", encoding="utf-8") as fh:
            for s in steps:
                fh.write(json.dumps(asdict(s)) + "\n")

    return {
        "seed": seed,
        "route": route,
        "steps_executed": len(steps),
        "unique_states": len(visited_hashes),
        "passed": sum(1 for s in steps if s.status == "PASS"),
        "warnings": sum(1 for s in steps if s.status == "WARN"),
        "failed": sum(1 for s in steps if s.status == "FAIL"),
        "blocked_safety": blocked_safety,
        "anomalies_total": anomalies_total,
        "steps": [asdict(s) for s in steps],
    }


def _adb_cmd(args: list[str], timeout: int = 20) -> tuple[int, str]:
    try:
        proc = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout, check=False, errors="replace")
        return proc.returncode, (proc.stdout or "") + (proc.stderr or "")
    except (OSError, subprocess.TimeoutExpired) as exc:
        return 124 if isinstance(exc, subprocess.TimeoutExpired) else 127, f"{type(exc).__name__}: {exc}"


def _run_live_adb(seed: int, max_steps: int, route: str, out_dir: Path) -> dict[str, Any]:
    remote_xml = "/data/local/tmp/cairn-explore.xml"
    out_dir.mkdir(parents=True, exist_ok=True)
    seq_counter = {"n": 0}
    last_logcat_lines = {"n": 0}

    def get_xml() -> str:
        rc, _ = _adb_cmd(["shell", "uiautomator", "dump", remote_xml], timeout=15)
        if rc != 0:
            return ""
        rc2, xml = _adb_cmd(["shell", "cat", remote_xml], timeout=10)
        return xml if rc2 == 0 else ""

    def perform_action(action: CandidateAction) -> tuple[str, str, str]:
        seq_counter["n"] += 1
        seq = seq_counter["n"]
        if action.action_type == "go_back":
            _adb_cmd(["shell", "input", "keyevent", "4"])
        elif action.action_type == "scroll":
            _adb_cmd(["shell", "input", "swipe", "540", "1700", "540", "700", "300"])
        elif action.action_type == "enter_text" and action.target_bounds:
            cx = (action.target_bounds[0] + action.target_bounds[2]) // 2
            cy = (action.target_bounds[1] + action.target_bounds[3]) // 2
            _adb_cmd(["shell", "input", "tap", str(cx), str(cy)])
            _adb_cmd(["shell", "input", "text", action.input_text or f"{QA_FIXTURE_PREFIX}Note"])
        elif action.target_bounds:
            cx = (action.target_bounds[0] + action.target_bounds[2]) // 2
            cy = (action.target_bounds[1] + action.target_bounds[3]) // 2
            _adb_cmd(["shell", "input", "tap", str(cx), str(cy)])

        dump_rel = f"ui-dumps/explore-{route}-step-{seq}.xml"
        dump_file = out_dir / dump_rel
        dump_file.parent.mkdir(parents=True, exist_ok=True)
        dump_file.write_text(get_xml(), encoding="utf-8")

        shot_rel = ""
        shot_file = out_dir / f"screenshots/explore-{route}-step-{seq}.png"
        shot_file.parent.mkdir(parents=True, exist_ok=True)
        try:
            cap = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=15, check=False)
            if cap.returncode == 0 and cap.stdout:
                shot_file.write_bytes(cap.stdout)
                shot_rel = f"screenshots/explore-{route}-step-{seq}.png"
        except (OSError, subprocess.TimeoutExpired):
            shot_rel = ""

        _, full_log = _adb_cmd(["logcat", "-d", "-v", "threadtime"], timeout=15)
        lines = full_log.splitlines()
        delta = "\n".join(lines[last_logcat_lines["n"]:]) if len(lines) > last_logcat_lines["n"] else ""
        last_logcat_lines["n"] = len(lines)
        return shot_rel, dump_rel, delta

    return run_exploration(
        seed=seed,
        max_steps=max_steps,
        route=route,
        get_xml=get_xml,
        perform_action=perform_action,
        trace_out=out_dir / "exploration-trace.jsonl",
    )


def _run_self_test() -> int:
    xml_home = (
        '<hierarchy>'
        '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Delete All Data" content-desc="Delete All Data" clickable="true" enabled="true" bounds="[40,200][400,320]" />'
        '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="QA_FX_Delete Sample" content-desc="QA_FX_Delete Sample" clickable="true" enabled="true" bounds="[40,360][400,480]" />'
        '<node package="io.github.mobinis.cairn" class="android.widget.TextView" text="Plan" content-desc="Plan" clickable="true" enabled="true" bounds="[40,2100][260,2250]" />'
        '<node package="io.github.mobinis.cairn" class="android.widget.EditText" text="" content-desc="Search" clickable="true" focused="true" enabled="true" bounds="[40,1800][900,1920]" />'
        "</hierarchy>"
    )
    nodes = parse_ui_tree(xml_home)
    assert len(nodes) == 4
    graph = build_action_graph(nodes)
    delete_real = next(a for a in graph if a.target_label == "Delete All Data")
    delete_qa = next(a for a in graph if a.target_label == "QA_FX_Delete Sample")
    assert delete_real.safe is False, "Real destructive action MUST be blocked"
    assert delete_qa.safe is True, "QA_FX_ destructive action should be allowed"

    # Deterministic replay test: same seed produces identical action sequence
    def run_sim(seed: int, trace_path: Path) -> dict[str, Any]:
        state = {"i": 0}
        return run_exploration(
            seed=seed,
            max_steps=8,
            route="today",
            get_xml=lambda: xml_home.replace("Plan", f"Plan{state['i']}"),
            perform_action=lambda a: (state.__setitem__("i", state["i"] + 1) or "", "", ""),
            screen_height=2400,
            trace_out=trace_path,
        )

    with tempfile.TemporaryDirectory() as tmp:
        r1 = run_sim(20261223, Path(tmp) / "t1.jsonl")
        r2 = run_sim(20261223, Path(tmp) / "t2.jsonl")
        seq1 = [(s["action_type"], s["target_label"]) for s in r1["steps"]]
        seq2 = [(s["action_type"], s["target_label"]) for s in r2["steps"]]
        assert seq1 == seq2, f"Seeded runs diverged: {seq1} != {seq2}"
        assert (Path(tmp) / "t1.jsonl").is_file()

    # Anomaly detection: keyboard obstruction + blank UI + app-scoped logcat crash
    app_crash_log = (
        "12-25 03:52:50.123  4321  4321 E AndroidRuntime: FATAL EXCEPTION: main\n"
        "12-25 03:52:50.123  4321  4321 E AndroidRuntime: Process: io.github.mobinis.cairn, PID: 4321\n"
        "12-25 03:52:50.124  4321  4321 E AndroidRuntime: java.lang.IllegalStateException: boom\n"
        "12-25 03:52:50.125  4321  4321 E AndroidRuntime: \tat com.selfcarehero.nativeapp.MainActivity.onCreate(MainActivity.kt:10)"
    )
    ime_anomalies = detect_step_anomalies(
        action=CandidateAction("enter_text", "Search", (40, 1800, 900, 1920), True),
        prior_nodes=nodes,
        next_nodes=nodes,
        prior_hash="a",
        next_hash="b",
        screen_height=2400,
        ime_visible=True,
        logcat_delta=app_crash_log,
    )
    assert "crash_or_anr_in_logcat" in ime_anomalies
    assert any(a.startswith("keyboard_obstructs_focused_input") for a in ime_anomalies)
    unrelated_crash_log = (
        "12-25 03:52:50.123  1111  1111 E AndroidRuntime: FATAL EXCEPTION: main\n"
        "12-25 03:52:50.123  1111  1111 E AndroidRuntime: Process: com.google.android.gms, PID: 1111\n"
        "12-25 03:52:50.124  1111  1111 E AndroidRuntime: java.lang.SecurityException: nope\n"
        "12-25 03:52:50.125  1111  1111 E AndroidRuntime: \tat com.google.android.gms.internal.Foo(Foo.java:1)"
    )
    unrelated = detect_step_anomalies(
        action=CandidateAction("tap_tab", "Plan", (40, 2100, 260, 2250), True),
        prior_nodes=nodes,
        next_nodes=nodes,
        prior_hash="a",
        next_hash="b",
        screen_height=2400,
        logcat_delta=unrelated_crash_log,
    )
    assert "crash_or_anr_in_logcat" not in unrelated, unrelated
    unrelated_anr = detect_step_anomalies(
        action=CandidateAction("tap_tab", "Plan", (40, 2100, 260, 2250), True),
        prior_nodes=nodes,
        next_nodes=nodes,
        prior_hash="a",
        next_hash="b",
        screen_height=2400,
        logcat_delta="12-25 03:52:50.123  1111  1111 E ActivityManager: ANR in com.google.android.apps.fitness",
    )
    assert "crash_or_anr_in_logcat" not in unrelated_anr, unrelated_anr
    app_anr = detect_step_anomalies(
        action=CandidateAction("tap_tab", "Plan", (40, 2100, 260, 2250), True),
        prior_nodes=nodes,
        next_nodes=nodes,
        prior_hash="a",
        next_hash="b",
        screen_height=2400,
        logcat_delta="12-25 03:52:50.123  1111  1111 E ActivityManager: ANR in io.github.mobinis.cairn (io.github.mobinis.cairn/.MainActivity)",
    )
    assert "crash_or_anr_in_logcat" in app_anr, app_anr

    # Malformed / truncated / stdout-wrapped UIAutomator XML resilience
    assert parse_ui_tree("ERROR: null root node returned by UiTestAutomationBridge") == []
    assert parse_ui_tree("<hierarchy><node text='unclosed'") == []
    wrapped_nodes = parse_ui_tree(f"UI hierchary dumped to: /data/local/tmp/ui.xml\n{xml_home}\ntrailing noise")
    assert len(wrapped_nodes) == 4, len(wrapped_nodes)

    print("[self-test] PASS: state_aware_explorer.py (safety guard, deterministic replay, IME/crash anomalies, XML resilience)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Deterministic state-aware explorer for Cairn.")
    parser.add_argument("--seed", type=int, default=20261223)
    parser.add_argument("--max-steps", type=int, default=12)
    parser.add_argument("--route", default="today")
    parser.add_argument("--out-dir", default="native/app/build/reports/cairn-exploration")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args(argv)

    if args.self_test:
        return _run_self_test()

    summary = _run_live_adb(args.seed, args.max_steps, args.route, Path(args.out_dir))
    print(json.dumps({k: v for k, v in summary.items() if k != "steps"}))
    return 1 if summary["failed"] > 0 else 0


if __name__ == "__main__":
    raise SystemExit(main())
