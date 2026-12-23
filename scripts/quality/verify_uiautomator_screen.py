#!/usr/bin/env python3
"""Deterministic Android UIAutomator hierarchy verifier & modal classifier for Cairn emulator QA.

Replaces shallow `pidof`-only "process alive" route checks with genuine UI state
verification against Android `uiautomator dump` XML output:
- Rejects missing/malformed XML, empty hierarchies, and blank application screens.
- Distinguishes Cairn crashes/ANRs from Pixel/Nexus Launcher ANRs, Android system ANRs,
  ambiguous system dialogs, permission dialogs, and wrong foreground apps.
- Verifies expected destination text/content-desc tokens across all 16 routes & 14 GrowthHubs.
- Emits structured JSON diagnostics + button tap coordinates for controlled recovery.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

CAIRN_PKG = "io.github.mobinis.cairn"
CAIRN_APP_MARKERS = ("cairn", "selfcarehero", CAIRN_PKG)

CRASH_OR_ANR_MARKERS = (
    "keeps stopping",
    "isn't responding",
    "isn’t responding",
    "not responding",
    "has stopped",
    "close app",
)

ANR_ONLY_MARKERS = (
    "isn't responding",
    "isn’t responding",
    "not responding",
)

CRASH_ONLY_MARKERS = (
    "keeps stopping",
    "has stopped",
)

LAUNCHER_MARKERS = (
    "pixel launcher",
    "nexuslauncher",
    "quickstep",
    "trebuchet",
    "launcher3",
    "launcher isn't responding",
    "launcher isn’t responding",
    "launcher keeps stopping",
)

SYSTEM_UI_OR_OS_MARKERS = (
    "system ui",
    "com.android.systemui",
    "process system",
    "android system",
    "system server",
    "system_server",
    "google play services",
    "com.google.android.gms",
)

PERMISSION_PACKAGES = {
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
}

PERMISSION_BUTTON_MARKERS = (
    "while using the app",
    "only this time",
    "don't allow",
    "don’t allow",
    "allow all",
)

BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")

# Exact destination strings derived from TodayNavigationEngine.resolveRouteMeta()
# and AppShellChrome.kt header rendering.
ROUTE_EXPECTED_TOKENS: dict[str, tuple[str, ...]] = {
    "today": ("Cairn", "Small stones, steady days."),
    "plan": ("Plan", "Goals, tasks, routines & reviews"),
    "timeblocking": ("Time Blocking", "Planned vs actual timeline"),
    "learn": ("Learn", "Personal development, languages & study"),
    "vault": ("Vault", "Journal, knowledge & saved resources"),
    "you": ("You", "Profile, insights, body & settings"),
    "growth": ("Growth", "Domains & Skills", "Life Systems"),
    "insights": ("Insights", "Progression, balance & adherence"),
    "reflect": ("Reflect & Journal", "Daily notes, reviews & mood"),
    "urge": ("Urge Surfing", "Wave timer & calm recovery"),
    "settings": ("Settings", "Themes, security & backups"),
    "reminders": ("Alarms & Reminders", "Schedules & alarm reliability"),
    "ai_hub": ("AI Co-Pilot", "Freefall"),
    "plugins": ("Plugins & Add-ons", "Offline declarative bundles"),
    "plugin_editor": ("Visual Plugin Builder", "Drag-and-drop declarative studio"),
    "plugin_detail": ("Plugin Runner", "Isolated offline execution"),
}

GROWTH_HUB_EXPECTED_TOKENS: dict[str, tuple[str, ...]] = {
    "domains": ("Domains & Skills",),
    "systems": ("Life Systems",),
    "things_learned": ("Things I Learned",),
    "roadmap": ("Roadmap",),
    "mindmap": ("Mind Map",),
    "body": ("Calisthenics & Body",),
    "studio": ("Transformation Studio",),
    "lab": ("Progression Lab",),
    "recall": ("Feynman Recall",),
    "library": ("Library",),
    "exploration": ("Explorations",),
    "compounding": ("Compounding",),
    "virtues": ("Franklin Virtues",),
    "life_atlas": ("Life Atlas",),
}


def find_button_center(xml_path: Path, candidate_labels: list[str]) -> tuple[int, int] | None:
    """Finds the screen center (x, y) for the first matching clickable button label in uiautomator XML."""
    if not xml_path.is_file():
        return None
    try:
        root = ET.fromstring(xml_path.read_text(encoding="utf-8", errors="replace"))
    except ET.ParseError:
        return None
    wanted = [lbl.strip().lower() for lbl in candidate_labels if lbl.strip()]
    for label in wanted:
        for node in root.iter("node"):
            txt = (node.attrib.get("text") or "").strip().lower()
            desc = (node.attrib.get("content-desc") or "").strip().lower()
            if txt == label or desc == label:
                m = BOUNDS_RE.search(node.attrib.get("bounds") or "")
                if m:
                    x1, y1, x2, y2 = (int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)))
                    if x2 > x1 and y2 > y1:
                        return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def _base_result(
    *,
    ok: bool,
    status: str,
    classification: str,
    reason: str,
    is_cairn_defect: bool,
    is_infra_defect: bool,
    owner_process: str,
    matched: str | None = None,
    anr_or_crash_dialog: bool = False,
    should_recover_infra: bool = False,
    dialog_text: str | None = None,
    node_count: int = 0,
    text_count: int = 0,
    packages: list[str] | None = None,
    sample_texts: list[str] | None = None,
) -> dict[str, Any]:
    return {
        "ok": ok,
        "status": status,
        "classification": classification,
        "reason": reason,
        "matched": matched,
        "anr_or_crash_dialog": anr_or_crash_dialog,
        "is_cairn_defect": is_cairn_defect,
        "is_infra_defect": is_infra_defect,
        "should_recover_infra": should_recover_infra,
        "owner_process": owner_process,
        "dialog_text": dialog_text,
        "node_count": node_count,
        "text_count": text_count,
        "packages": packages or [],
        "sample_texts": sample_texts or [],
    }


def _classify_anr_or_crash_dialog(
    texts: list[str],
    packages: set[str],
    dialog_hit: str,
) -> dict[str, Any]:
    lower_blob = " | ".join(texts).lower()
    dialog_text = " | ".join(texts[:6])
    is_anr = any(m in lower_blob for m in ANR_ONLY_MARKERS)
    is_crash = any(m in lower_blob for m in CRASH_ONLY_MARKERS)

    # 1. Explicit Cairn attribution in dialog text
    if any(marker in lower_blob for marker in CAIRN_APP_MARKERS):
        classification = "CAIRN_ANR" if (is_anr and not is_crash) else "CAIRN_CRASH"
        return {
            "status": "CRASH_OR_ANR_DIALOG",
            "classification": classification,
            "reason": f"Cairn crash/ANR dialog detected ('{dialog_hit}'): {dialog_text[:180]}",
            "is_cairn_defect": True,
            "is_infra_defect": False,
            "should_recover_infra": False,
            "owner_process": CAIRN_PKG,
            "dialog_text": dialog_text,
        }

    # 2. Pixel / Nexus / AOSP Launcher ANR
    if any(marker in lower_blob for marker in LAUNCHER_MARKERS) or any(
        "nexuslauncher" in p or "launcher" in p for p in packages
    ):
        owner = next(
            (p for p in sorted(packages) if "launcher" in p),
            "com.google.android.apps.nexuslauncher",
        )
        return {
            "status": "LAUNCHER_ANR_DIALOG",
            "classification": "LAUNCHER_ANR",
            "reason": f"System launcher ANR/crash dialog detected ('{dialog_hit}'): {dialog_text[:180]}",
            "is_cairn_defect": False,
            "is_infra_defect": True,
            "should_recover_infra": True,
            "owner_process": owner,
            "dialog_text": dialog_text,
        }

    # 3. Android OS / SystemUI / GMS modal dialog
    if any(marker in lower_blob for marker in SYSTEM_UI_OR_OS_MARKERS) or any(
        p in ("com.android.systemui", "com.google.android.gms") for p in packages
    ):
        owner = "com.android.systemui" if "system ui" in lower_blob or "com.android.systemui" in packages else (
            "com.google.android.gms" if "google play services" in lower_blob or "com.google.android.gms" in packages else "android"
        )
        return {
            "status": "SYSTEM_ANR_DIALOG",
            "classification": "SYSTEM_ANR",
            "reason": f"Android system/OS process ANR/crash dialog detected ('{dialog_hit}'): {dialog_text[:180]}",
            "is_cairn_defect": False,
            "is_infra_defect": True,
            "should_recover_infra": True,
            "owner_process": owner,
            "dialog_text": dialog_text,
        }

    # 4. Ambiguous system dialog (e.g., hosted by `android` without naming an app)
    non_android_pkgs = sorted(p for p in packages if p and p != "android")
    owner = non_android_pkgs[0] if len(non_android_pkgs) == 1 else "ambiguous (android)"
    return {
        "status": "AMBIGUOUS_SYSTEM_DIALOG",
        "classification": "AMBIGUOUS_SYSTEM_DIALOG",
        "reason": f"Ambiguous OS crash/ANR modal detected ('{dialog_hit}', packages={sorted(packages)}): {dialog_text[:180]}",
        "is_cairn_defect": False,
        "is_infra_defect": True,
        "should_recover_infra": True,
        "owner_process": owner,
        "dialog_text": dialog_text,
    }


def _is_permission_dialog(texts: list[str], packages: set[str]) -> bool:
    if packages & PERMISSION_PACKAGES:
        return True
    lower_blob = " | ".join(texts).lower()
    if ("android" in packages or not packages) and "allow " in lower_blob:
        if any(btn in lower_blob for btn in PERMISSION_BUTTON_MARKERS):
            return True
    return False


def inspect_dump(
    xml_path: Path,
    expected_any: list[str] | None = None,
    min_text_nodes: int = 1,
    require_package: str = "",
) -> dict[str, Any]:
    if not xml_path.is_file():
        return _base_result(
            ok=False,
            status="MISSING_DUMP",
            classification="MISSING_DUMP",
            reason=f"UI dump file missing: {xml_path}",
            is_cairn_defect=False,
            is_infra_defect=True,
            owner_process="unknown",
        )

    raw = xml_path.read_text(encoding="utf-8", errors="replace").strip()
    if not raw:
        return _base_result(
            ok=False,
            status="EMPTY_DUMP",
            classification="EMPTY_DUMP",
            reason="uiautomator dump produced empty output",
            is_cairn_defect=False,
            is_infra_defect=True,
            owner_process="unknown",
        )

    try:
        root = ET.fromstring(raw)
    except ET.ParseError as exc:
        return _base_result(
            ok=False,
            status="MALFORMED_XML",
            classification="MALFORMED_XML",
            reason=f"Malformed uiautomator XML: {exc}",
            is_cairn_defect=False,
            is_infra_defect=True,
            owner_process="unknown",
        )

    nodes = list(root.iter("node"))
    texts: list[str] = []
    packages: set[str] = set()
    for node in nodes:
        pkg = (node.attrib.get("package") or "").strip()
        if pkg:
            packages.add(pkg)
        txt = (node.attrib.get("text") or "").strip()
        desc = (node.attrib.get("content-desc") or "").strip()
        if txt:
            texts.append(txt)
        if desc and desc != txt:
            texts.append(desc)

    lower_blob = " | ".join(texts).lower()

    # Detect permission dialogs first so ordinary permission prompts aren't mislabeled as ANRs or crashes.
    if _is_permission_dialog(texts, packages):
        owner = next(
            (p for p in sorted(packages) if p in PERMISSION_PACKAGES),
            "com.android.permissioncontroller",
        )
        dialog_text = " | ".join(texts[:6])
        return _base_result(
            ok=False,
            status="PERMISSION_DIALOG",
            classification="PERMISSION_DIALOG",
            reason=f"Android runtime permission dialog visible: {dialog_text[:180]}",
            is_cairn_defect=False,
            is_infra_defect=True,
            should_recover_infra=True,
            owner_process=owner,
            dialog_text=dialog_text,
            node_count=len(nodes),
            text_count=len(texts),
            packages=sorted(packages),
            sample_texts=texts[:12],
        )

    dialog_hit = next((m for m in CRASH_OR_ANR_MARKERS if m in lower_blob), None)
    # Require either ANR/crash phrasing OR "close app" accompanied by modal dialog host package (not Cairn UI copy)
    if dialog_hit == "close app" and require_package and packages == {require_package}:
        if not any(m in lower_blob for m in ANR_ONLY_MARKERS + CRASH_ONLY_MARKERS):
            dialog_hit = None

    if dialog_hit is not None:
        info = _classify_anr_or_crash_dialog(texts, packages, dialog_hit)
        return _base_result(
            ok=False,
            status=info["status"],
            classification=info["classification"],
            reason=info["reason"],
            is_cairn_defect=info["is_cairn_defect"],
            is_infra_defect=info["is_infra_defect"],
            should_recover_infra=info["should_recover_infra"],
            owner_process=info["owner_process"],
            dialog_text=info["dialog_text"],
            anr_or_crash_dialog=True,
            node_count=len(nodes),
            text_count=len(texts),
            packages=sorted(packages),
            sample_texts=texts[:12],
        )

    if len(nodes) == 0:
        return _base_result(
            ok=False,
            status="BLANK_UI",
            classification="EMPTY_HIERARCHY",
            reason="UI hierarchy contains 0 <node> elements",
            is_cairn_defect=True,
            is_infra_defect=False,
            owner_process=require_package or "unknown",
            node_count=0,
            text_count=0,
            packages=sorted(packages),
            sample_texts=[],
        )

    if len(texts) < min_text_nodes:
        owner = sorted(packages)[0] if packages else (require_package or "unknown")
        return _base_result(
            ok=False,
            status="BLANK_UI",
            classification="BLANK_SCREEN",
            reason=f"Expected at least {min_text_nodes} text/content-desc nodes, found {len(texts)}",
            is_cairn_defect=True,
            is_infra_defect=False,
            owner_process=owner,
            node_count=len(nodes),
            text_count=len(texts),
            packages=sorted(packages),
            sample_texts=texts[:12],
        )

    if require_package and require_package not in packages:
        fg_owner = sorted(packages)[0] if packages else "unknown"
        return _base_result(
            ok=False,
            status="WRONG_PACKAGE",
            classification="WRONG_PACKAGE",
            reason=f"Expected foreground package '{require_package}', saw {sorted(packages)}",
            is_cairn_defect=True,
            is_infra_defect=False,
            owner_process=fg_owner,
            node_count=len(nodes),
            text_count=len(texts),
            packages=sorted(packages),
            sample_texts=texts[:12],
        )

    fg_owner = require_package if require_package and require_package in packages else (sorted(packages)[0] if packages else CAIRN_PKG)

    if expected_any:
        matched = next(
            (token for token in expected_any if token and token.lower() in lower_blob),
            None,
        )
        if matched is None:
            return _base_result(
                ok=False,
                status="WRONG_DESTINATION",
                classification="WRONG_DESTINATION",
                reason=f"None of expected UI tokens {expected_any} found in hierarchy",
                is_cairn_defect=True,
                is_infra_defect=False,
                owner_process=fg_owner,
                node_count=len(nodes),
                text_count=len(texts),
                packages=sorted(packages),
                sample_texts=texts[:12],
            )
        return _base_result(
            ok=True,
            status="PASS",
            classification="LEGITIMATE_CAIRN_SCREEN",
            reason=f"Matched expected UI token '{matched}'",
            matched=matched,
            is_cairn_defect=False,
            is_infra_defect=False,
            owner_process=fg_owner,
            node_count=len(nodes),
            text_count=len(texts),
            packages=sorted(packages),
            sample_texts=texts[:12],
        )

    return _base_result(
        ok=True,
        status="PASS",
        classification="LEGITIMATE_CAIRN_SCREEN",
        reason=f"Non-blank UI rendered ({len(texts)} text/desc nodes)",
        is_cairn_defect=False,
        is_infra_defect=False,
        owner_process=fg_owner,
        node_count=len(nodes),
        text_count=len(texts),
        packages=sorted(packages),
        sample_texts=texts[:12],
    )


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        d = Path(tmp)

        # 1. Legitimate Cairn screen
        valid_xml = d / "legit_cairn.xml"
        valid_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="io.github.mobinis.cairn" text="Reflect &amp; Journal" content-desc="" />'
            '<node package="io.github.mobinis.cairn" text="Daily notes, reviews &amp; mood" content-desc="" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(valid_xml, list(ROUTE_EXPECTED_TOKENS["reflect"]), require_package=CAIRN_PKG)
        assert res["ok"] is True and res["status"] == "PASS" and res["classification"] == "LEGITIMATE_CAIRN_SCREEN", res
        assert res["is_cairn_defect"] is False and res["is_infra_defect"] is False, res
        assert res["matched"] == "Reflect & Journal", res

        # 2. Cairn ANR (must stay hard Cairn failure!)
        cairn_anr_xml = d / "cairn_anr.xml"
        cairn_anr_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="android" text="Cairn isn\'t responding" content-desc="" bounds="[40,800][1000,900]" />'
            '<node package="android" text="Close app" content-desc="" bounds="[100,1000][500,1120]" />'
            '<node package="android" text="Wait" content-desc="" bounds="[540,1000][940,1120]" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(cairn_anr_xml, list(ROUTE_EXPECTED_TOKENS["today"]), require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "CRASH_OR_ANR_DIALOG", res
        assert res["classification"] == "CAIRN_ANR" and res["is_cairn_defect"] is True and res["is_infra_defect"] is False, res
        assert res["owner_process"] == CAIRN_PKG, res

        # 3. Pixel/Nexus Launcher ANR (Run #26 API 35 incident)
        launcher_anr_xml = d / "launcher_anr.xml"
        launcher_anr_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="android" text="Pixel Launcher isn\'t responding" content-desc="" bounds="[40,800][1000,900]" />'
            '<node package="android" text="Close app" content-desc="" bounds="[100,1000][500,1120]" />'
            '<node package="android" text="Wait" content-desc="" bounds="[540,1000][940,1120]" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(launcher_anr_xml, list(ROUTE_EXPECTED_TOKENS["today"]), require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "LAUNCHER_ANR_DIALOG", res
        assert res["classification"] == "LAUNCHER_ANR" and res["is_cairn_defect"] is False and res["is_infra_defect"] is True, res
        assert res["owner_process"] == "com.google.android.apps.nexuslauncher", res
        assert res["should_recover_infra"] is True, res
        assert find_button_center(launcher_anr_xml, ["Close app", "Wait"]) == (300, 1060)

        # 4. Android system dialog with ambiguous package attribution
        ambiguous_xml = d / "ambiguous_system_dialog.xml"
        ambiguous_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="android" text="Application is not responding" content-desc="" />'
            '<node package="android" text="Close app" content-desc="" />'
            '<node package="android" text="Wait" content-desc="" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(ambiguous_xml, list(ROUTE_EXPECTED_TOKENS["today"]), require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "AMBIGUOUS_SYSTEM_DIALOG", res
        assert res["classification"] == "AMBIGUOUS_SYSTEM_DIALOG" and res["is_infra_defect"] is True and res["is_cairn_defect"] is False, res

        # 5. Ordinary Android runtime permission dialog
        perm_xml = d / "permission_dialog.xml"
        perm_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="com.google.android.permissioncontroller" text="Allow Cairn to send you notifications?" content-desc="" />'
            '<node package="com.google.android.permissioncontroller" text="Allow" content-desc="" bounds="[100,900][500,1000]" />'
            '<node package="com.google.android.permissioncontroller" text="Don\'t allow" content-desc="" bounds="[540,900][940,1000]" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(perm_xml, list(ROUTE_EXPECTED_TOKENS["today"]), require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "PERMISSION_DIALOG", res
        assert res["classification"] == "PERMISSION_DIALOG" and res["is_cairn_defect"] is False and res["is_infra_defect"] is True, res
        assert res["owner_process"] == "com.google.android.permissioncontroller", res

        # 6. Empty UI hierarchy (0 <node> elements)
        empty_hierarchy_xml = d / "empty_hierarchy.xml"
        empty_hierarchy_xml.write_text('<hierarchy rotation="0" />', encoding="utf-8")
        res = inspect_dump(empty_hierarchy_xml, min_text_nodes=1, require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "BLANK_UI" and res["classification"] == "EMPTY_HIERARCHY", res
        assert res["is_cairn_defect"] is True, res

        # 7. Blank application screen (nodes present, 0 visible texts)
        blank_xml = d / "blank_screen.xml"
        blank_xml.write_text(
            '<hierarchy rotation="0"><node package="io.github.mobinis.cairn" text="" content-desc="" /></hierarchy>',
            encoding="utf-8",
        )
        res = inspect_dump(blank_xml, min_text_nodes=1, require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "BLANK_UI" and res["classification"] == "BLANK_SCREEN", res
        assert res["is_cairn_defect"] is True, res

        # 8. Wrong application in foreground
        other_pkg = d / "wrong_app.xml"
        other_pkg.write_text(
            '<hierarchy rotation="0"><node package="com.android.settings" text="Settings" content-desc="" /></hierarchy>',
            encoding="utf-8",
        )
        res = inspect_dump(other_pkg, ["Settings"], require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "WRONG_PACKAGE" and res["classification"] == "WRONG_PACKAGE", res
        assert res["is_cairn_defect"] is True and res["owner_process"] == "com.android.settings", res

        # Additional guards: wrong destination, malformed XML, system UI ANR
        wrong_dest = d / "wrong_dest.xml"
        wrong_dest.write_text(
            '<hierarchy rotation="0"><node package="io.github.mobinis.cairn" text="Insights" content-desc="" /></hierarchy>',
            encoding="utf-8",
        )
        res = inspect_dump(wrong_dest, list(ROUTE_EXPECTED_TOKENS["reflect"]), require_package=CAIRN_PKG)
        assert res["ok"] is False and res["status"] == "WRONG_DESTINATION" and res["classification"] == "WRONG_DESTINATION", res

        sys_anr = d / "system_anr.xml"
        sys_anr.write_text(
            '<hierarchy rotation="0"><node package="android" text="System UI isn\'t responding" content-desc="" /><node package="android" text="Wait" content-desc="" /></hierarchy>',
            encoding="utf-8",
        )
        res = inspect_dump(sys_anr, ["Cairn"], require_package=CAIRN_PKG)
        assert res["ok"] is False and res["classification"] == "SYSTEM_ANR" and res["owner_process"] == "com.android.systemui", res

        bad_xml = d / "bad.xml"
        bad_xml.write_text("<hierarchy><unclosed>", encoding="utf-8")
        res = inspect_dump(bad_xml, ["Cairn"])
        assert res["ok"] is False and res["status"] == "MALFORMED_XML" and res["classification"] == "MALFORMED_XML", res

        assert set(ROUTE_EXPECTED_TOKENS.keys()) == {
            "today", "plan", "timeblocking", "learn", "vault", "you",
            "growth", "insights", "reflect", "urge", "settings", "reminders",
            "ai_hub", "plugins", "plugin_editor", "plugin_detail",
        }
        assert len(GROWTH_HUB_EXPECTED_TOKENS) == 14

    print("[self-test] PASS: verify_uiautomator_screen.py (all 8 modal/screen fixtures + route/hub/XML guards)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verify Android uiautomator dump XML for real UI state.")
    parser.add_argument("--xml", default="", help="Path to uiautomator dump XML file")
    parser.add_argument("--route", default="", help="Known SanctuaryRoute ID to assert expected screen title")
    parser.add_argument("--hub", default="", help="Known GrowthHub ID to assert expected hub title")
    parser.add_argument("--expect", action="append", default=[], help="Expected substring (repeatable; matches any)")
    parser.add_argument("--require-package", default="", help="Require foreground package in XML dump")
    parser.add_argument("--min-text-nodes", type=int, default=1, help="Minimum non-empty text/content-desc nodes")
    parser.add_argument("--find-button", action="append", default=[], help="Print 'x y' center of first matching node label and exit")
    parser.add_argument("--self-test", action="store_true", help="Run built-in self-tests")
    args = parser.parse_args(argv)

    if args.self_test:
        return _run_self_test()
    if not args.xml:
        parser.error("--xml is required unless --self-test is specified.")

    if args.find_button:
        coords = find_button_center(Path(args.xml), args.find_button)
        if coords is None:
            return 1
        print(f"{coords[0]} {coords[1]}")
        return 0

    expected = list(args.expect)
    if args.hub:
        expected.extend(GROWTH_HUB_EXPECTED_TOKENS.get(args.hub, ()))
    elif args.route:
        expected.extend(ROUTE_EXPECTED_TOKENS.get(args.route, ()))

    result = inspect_dump(
        Path(args.xml),
        expected_any=expected or None,
        min_text_nodes=args.min_text_nodes,
        require_package=args.require_package,
    )
    print(json.dumps(result))
    return 0 if result["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
