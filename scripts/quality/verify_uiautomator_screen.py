#!/usr/bin/env python3
"""Deterministic Android UIAutomator hierarchy verifier for Cairn emulator QA.

Replaces shallow `pidof`-only "process alive" route checks with genuine UI state
verification against Android `uiautomator dump` XML output:
- Rejects missing/malformed XML and empty/blank view hierarchies.
- Detects OS ANR / crash dialogs ("keeps stopping", "isn't responding", etc.).
- Verifies at least one expected destination text/content-desc token appears.
- Emits structured JSON diagnostics for chaos-events.jsonl and BUG_LOG triage.
"""

from __future__ import annotations

import argparse
import json
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

CRASH_OR_ANR_MARKERS = (
    "keeps stopping",
    "isn't responding",
    "not responding",
    "close app",
    "has stopped",
)

# Exact destination strings derived from TodayNavigationEngine.resolveRouteMeta()
# and AppShellChrome.kt header rendering.
ROUTE_EXPECTED_TOKENS: dict[str, tuple[str, ...]] = {
    "today": ("Cairn", "Small stones, steady days."),
    "timeblocking": ("Time Blocking", "Planned vs actual timeline"),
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


def inspect_dump(
    xml_path: Path,
    expected_any: list[str] | None = None,
    min_text_nodes: int = 1,
    require_package: str = "",
) -> dict[str, Any]:
    if not xml_path.is_file():
        return {
            "ok": False,
            "status": "MISSING_DUMP",
            "reason": f"UI dump file missing: {xml_path}",
            "matched": None,
            "anr_or_crash_dialog": False,
            "node_count": 0,
            "text_count": 0,
            "packages": [],
            "sample_texts": [],
        }

    raw = xml_path.read_text(encoding="utf-8", errors="replace").strip()
    if not raw:
        return {
            "ok": False,
            "status": "EMPTY_DUMP",
            "reason": "uiautomator dump produced empty output",
            "matched": None,
            "anr_or_crash_dialog": False,
            "node_count": 0,
            "text_count": 0,
            "packages": [],
            "sample_texts": [],
        }

    try:
        root = ET.fromstring(raw)
    except ET.ParseError as exc:
        return {
            "ok": False,
            "status": "MALFORMED_XML",
            "reason": f"Malformed uiautomator XML: {exc}",
            "matched": None,
            "anr_or_crash_dialog": False,
            "node_count": 0,
            "text_count": 0,
            "packages": [],
            "sample_texts": [],
        }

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
    dialog_hit = next((m for m in CRASH_OR_ANR_MARKERS if m in lower_blob), None)
    if dialog_hit is not None:
        return {
            "ok": False,
            "status": "CRASH_OR_ANR_DIALOG",
            "reason": f"System crash/ANR dialog detected ('{dialog_hit}')",
            "matched": None,
            "anr_or_crash_dialog": True,
            "node_count": len(nodes),
            "text_count": len(texts),
            "packages": sorted(packages),
            "sample_texts": texts[:12],
        }

    if len(texts) < min_text_nodes:
        return {
            "ok": False,
            "status": "BLANK_UI",
            "reason": f"Expected at least {min_text_nodes} text/content-desc nodes, found {len(texts)}",
            "matched": None,
            "anr_or_crash_dialog": False,
            "node_count": len(nodes),
            "text_count": len(texts),
            "packages": sorted(packages),
            "sample_texts": texts[:12],
        }

    if require_package and require_package not in packages:
        return {
            "ok": False,
            "status": "WRONG_PACKAGE",
            "reason": f"Expected foreground package '{require_package}', saw {sorted(packages)}",
            "matched": None,
            "anr_or_crash_dialog": False,
            "node_count": len(nodes),
            "text_count": len(texts),
            "packages": sorted(packages),
            "sample_texts": texts[:12],
        }

    if expected_any:
        matched = next(
            (token for token in expected_any if token and token.lower() in lower_blob),
            None,
        )
        if matched is None:
            return {
                "ok": False,
                "status": "WRONG_DESTINATION",
                "reason": f"None of expected UI tokens {expected_any} found in hierarchy",
                "matched": None,
                "anr_or_crash_dialog": False,
                "node_count": len(nodes),
                "text_count": len(texts),
                "packages": sorted(packages),
                "sample_texts": texts[:12],
            }
        return {
            "ok": True,
            "status": "PASS",
            "reason": f"Matched expected UI token '{matched}'",
            "matched": matched,
            "anr_or_crash_dialog": False,
            "node_count": len(nodes),
            "text_count": len(texts),
            "packages": sorted(packages),
            "sample_texts": texts[:12],
        }

    return {
        "ok": True,
        "status": "PASS",
        "reason": f"Non-blank UI rendered ({len(texts)} text/desc nodes)",
        "matched": None,
        "anr_or_crash_dialog": False,
        "node_count": len(nodes),
        "text_count": len(texts),
        "packages": sorted(packages),
        "sample_texts": texts[:12],
    }


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        d = Path(tmp)

        valid_xml = d / "valid.xml"
        valid_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="io.github.mobinis.cairn" text="Reflect &amp; Journal" content-desc="" />'
            '<node package="io.github.mobinis.cairn" text="Daily notes, reviews &amp; mood" content-desc="" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(valid_xml, list(ROUTE_EXPECTED_TOKENS["reflect"]), require_package="io.github.mobinis.cairn")
        assert res["ok"] is True and res["matched"] == "Reflect & Journal", res

        wrong_xml = d / "wrong.xml"
        wrong_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="io.github.mobinis.cairn" text="Insights" content-desc="" />'
            '<node package="io.github.mobinis.cairn" text="Progression, balance &amp; adherence" content-desc="" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(wrong_xml, list(ROUTE_EXPECTED_TOKENS["reflect"]), require_package="io.github.mobinis.cairn")
        assert res["ok"] is False and res["status"] == "WRONG_DESTINATION", res

        anr_xml = d / "anr.xml"
        anr_xml.write_text(
            '<hierarchy rotation="0">'
            '<node package="android" text="Cairn isn\'t responding" content-desc="" />'
            '<node package="android" text="Close app" content-desc="" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = inspect_dump(anr_xml, list(ROUTE_EXPECTED_TOKENS["today"]))
        assert res["ok"] is False and res["status"] == "CRASH_OR_ANR_DIALOG" and res["anr_or_crash_dialog"] is True, res

        blank_xml = d / "blank.xml"
        blank_xml.write_text('<hierarchy rotation="0"><node package="io.github.mobinis.cairn" text="" content-desc="" /></hierarchy>', encoding="utf-8")
        res = inspect_dump(blank_xml, min_text_nodes=1)
        assert res["ok"] is False and res["status"] == "BLANK_UI", res

        other_pkg = d / "other_pkg.xml"
        other_pkg.write_text('<hierarchy rotation="0"><node package="com.android.launcher" text="Cairn" content-desc="" /></hierarchy>', encoding="utf-8")
        res = inspect_dump(other_pkg, ["Cairn"], require_package="io.github.mobinis.cairn")
        assert res["ok"] is False and res["status"] == "WRONG_PACKAGE", res

        bad_xml = d / "bad.xml"
        bad_xml.write_text("<hierarchy><unclosed>", encoding="utf-8")
        res = inspect_dump(bad_xml, ["Cairn"])
        assert res["ok"] is False and res["status"] == "MALFORMED_XML", res

        assert set(ROUTE_EXPECTED_TOKENS.keys()) == {
            "today", "timeblocking", "growth", "insights", "reflect", "urge",
            "settings", "reminders", "ai_hub", "plugins", "plugin_editor", "plugin_detail",
        }
        assert len(GROWTH_HUB_EXPECTED_TOKENS) == 14

    print("[self-test] PASS: verify_uiautomator_screen.py (UI destination, blank, package, ANR/crash, malformed XML)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verify Android uiautomator dump XML for real UI state.")
    parser.add_argument("--xml", default="", help="Path to uiautomator dump XML file")
    parser.add_argument("--route", default="", help="Known SanctuaryRoute ID to assert expected screen title")
    parser.add_argument("--hub", default="", help="Known GrowthHub ID to assert expected hub title")
    parser.add_argument("--expect", action="append", default=[], help="Expected substring (repeatable; matches any)")
    parser.add_argument("--require-package", default="", help="Require foreground package in XML dump")
    parser.add_argument("--min-text-nodes", type=int, default=1, help="Minimum non-empty text/content-desc nodes")
    parser.add_argument("--self-test", action="store_true", help="Run built-in self-tests")
    args = parser.parse_args(argv)

    if args.self_test:
        return _run_self_test()
    if not args.xml:
        parser.error("--xml is required unless --self-test is specified.")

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
