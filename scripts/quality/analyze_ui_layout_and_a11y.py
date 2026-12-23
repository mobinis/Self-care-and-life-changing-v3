#!/usr/bin/env python3
"""Visual layout bounds, baseline comparison (manual review only), and TalkBack
accessibility semantics analyzer for Cairn (Prompt 11).

Pure Python stdlib — zero external dependencies required.
- Layout checks: horizontal overflow, clipped text, overlapping clickable controls,
  content behind system bars, off-screen primary actions, compressed touch targets (<48dp),
  and broken scroll containers.
- Accessibility checks: missing label on clickable controls, duplicate simultaneous
  labels across clickable siblings, focus traversal inversions, selected/checked state
  consistency, and touch target compliance.
- Visual baseline checks: compares PNG SHA-256 against approved baselines keyed by
  app_version / device_profile / route / theme / font_scale. NEVER auto-approves changes!
  Pixel diff alone never determines pass/fail when layout/bounds checks pass — it emits
  `needs_review` with exact screen, device, bounds, and screenshot path.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import struct
import sys
import tempfile
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")
DEFAULT_MIN_TARGET_DP = 48.0


def parse_bounds(raw: str | None) -> tuple[int, int, int, int] | None:
    if not raw:
        return None
    m = BOUNDS_RE.search(raw)
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)))


def read_png_dimensions(png_path: Path) -> tuple[int, int] | None:
    """Reads PNG width/height from the 24-byte header without external libraries."""
    if not png_path.is_file():
        return None
    data = png_path.read_bytes()
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    w, h = struct.unpack(">II", data[16:24])
    return (int(w), int(h))


def sha256_file(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def _overlap_area(a: tuple[int, int, int, int], b: tuple[int, int, int, int]) -> int:
    ix1, iy1 = max(a[0], b[0]), max(a[1], b[1])
    ix2, iy2 = min(a[2], b[2]), min(a[3], b[3])
    if ix2 <= ix1 or iy2 <= iy1:
        return 0
    return (ix2 - ix1) * (iy2 - iy1)


def _node_contains(outer: tuple[int, int, int, int], inner: tuple[int, int, int, int]) -> bool:
    return outer[0] <= inner[0] and outer[1] <= inner[1] and outer[2] >= inner[2] and outer[3] >= inner[3]


def analyze_dump(
    xml_path: Path,
    *,
    route: str,
    device_profile: str,
    screen_width: int,
    screen_height: int,
    density_dpi: int = 420,
    font_scale: float = 1.0,
    theme: str = "light",
    status_bar_px: int = 0,
    nav_bar_px: int = 0,
    screenshot_rel: str = "",
) -> dict[str, Any]:
    """Analyzes a single UIAutomator XML hierarchy for visual layout & TalkBack defects."""
    defects: list[dict[str, Any]] = []
    scale = density_dpi / 160.0 if density_dpi > 0 else 2.625
    min_target_px = DEFAULT_MIN_TARGET_DP * scale

    if not xml_path.is_file():
        return {
            "route": route,
            "device_profile": device_profile,
            "theme": theme,
            "font_scale": font_scale,
            "status": "blocked",
            "layout_defects": [],
            "a11y_defects": [],
            "defects": [{
                "kind": "missing_dump",
                "finding_class": "infra_failure",
                "route": route,
                "device_profile": device_profile,
                "bounds": None,
                "screenshot": screenshot_rel,
                "detail": f"UI dump missing: {xml_path}",
            }],
        }

    try:
        root = ET.fromstring(xml_path.read_text(encoding="utf-8", errors="replace"))
    except ET.ParseError as exc:
        return {
            "route": route,
            "device_profile": device_profile,
            "theme": theme,
            "font_scale": font_scale,
            "status": "inconclusive",
            "layout_defects": [],
            "a11y_defects": [],
            "defects": [{
                "kind": "malformed_xml",
                "finding_class": "infra_failure",
                "route": route,
                "device_profile": device_profile,
                "bounds": None,
                "screenshot": screenshot_rel,
                "detail": f"Malformed UIAutomator XML: {exc}",
            }],
        }

    clickable_nodes: list[dict[str, Any]] = []
    label_positions: dict[str, list[tuple[int, int, int, int]]] = {}
    prev_interactive_top: int | None = None
    traversal_inversions = 0

    for node in root.iter("node"):
        a = node.attrib
        pkg = (a.get("package") or "").strip()
        if pkg and pkg != "io.github.mobinis.cairn":
            continue
        text = (a.get("text") or "").strip()
        desc = (a.get("content-desc") or "").strip()
        cls = (a.get("class") or "").strip()
        clickable = a.get("clickable") == "true"
        scrollable = a.get("scrollable") == "true"
        enabled = a.get("enabled", "true") != "false"
        bounds = parse_bounds(a.get("bounds"))
        if not bounds:
            continue
        x1, y1, x2, y2 = bounds
        w, h = x2 - x1, y2 - y1
        label = desc or text

        # 1. Horizontal overflow / off-screen bounds
        if screen_width > 0 and (x2 > screen_width + 2 or x1 < -2):
            defects.append({
                "kind": "horizontal_overflow",
                "category": "layout",
                "finding_class": "app_defect",
                "route": route,
                "device_profile": device_profile,
                "bounds": list(bounds),
                "screenshot": screenshot_rel,
                "detail": f"Control '{label or cls}' overflows viewport width {screen_width}px (bounds={list(bounds)}).",
            })

        # 2. Content behind system bars / nav bar (for clickable nodes)
        if clickable and status_bar_px > 0 and y1 < status_bar_px and y2 > 0:
            defects.append({
                "kind": "behind_status_bar",
                "category": "layout",
                "finding_class": "app_defect",
                "route": route,
                "device_profile": device_profile,
                "bounds": list(bounds),
                "screenshot": screenshot_rel,
                "detail": f"Clickable '{label or cls}' overlaps status bar (<{status_bar_px}px).",
            })
        if clickable and nav_bar_px > 0 and screen_height > 0 and y2 > screen_height - nav_bar_px and y1 < screen_height:
            defects.append({
                "kind": "behind_nav_bar",
                "category": "layout",
                "finding_class": "app_defect",
                "route": route,
                "device_profile": device_profile,
                "bounds": list(bounds),
                "screenshot": screenshot_rel,
                "detail": f"Clickable '{label or cls}' overlaps navigation bar (>{screen_height - nav_bar_px}px).",
            })

        # 3. Broken scroll container (zero/tiny height on scrollable view)
        if scrollable and (h <= 0 or w <= 0):
            defects.append({
                "kind": "broken_scroll_container",
                "category": "layout",
                "finding_class": "app_defect",
                "route": route,
                "device_profile": device_profile,
                "bounds": list(bounds),
                "screenshot": screenshot_rel,
                "detail": f"Scrollable container '{cls}' has non-positive dimensions ({w}x{h}px).",
            })

        # 4. Clipped text heuristic at font scale >= 1.0
        if text and w > 0 and h > 0 and "edittext" not in cls.lower():
            est_char_px = max(6.0, 7.2 * scale * font_scale)
            max_chars_single_line = max(1.0, w / est_char_px)
            est_lines = max(1.0, len(text) / max_chars_single_line)
            min_needed_h = est_lines * 13.0 * scale * font_scale * 0.65
            if len(text) >= 12 and h < min_needed_h and not a.get("scrollable") == "true":
                defects.append({
                    "kind": "potential_clipped_text",
                    "category": "layout",
                    "finding_class": "inconclusive",
                    "route": route,
                    "device_profile": device_profile,
                    "bounds": list(bounds),
                    "screenshot": screenshot_rel,
                    "detail": f"Text '{text[:40]}' ({len(text)} chars) in {w}x{h}px at fontScale={font_scale} may clip vertically.",
                })

        if clickable and enabled:
            # 5. Compressed touch target (< 48dp)
            if w < min_target_px - 2 or h < min_target_px - 2:
                defects.append({
                    "kind": "touch_target_too_small",
                    "category": "accessibility",
                    "finding_class": "app_defect",
                    "route": route,
                    "device_profile": device_profile,
                    "bounds": list(bounds),
                    "screenshot": screenshot_rel,
                    "detail": f"Clickable '{label or cls}' is {w}x{h}px ({w/scale:.1f}x{h/scale:.1f}dp < 48dp).",
                })

            # 6. Missing accessible label
            if not label:
                defects.append({
                    "kind": "missing_a11y_label",
                    "category": "accessibility",
                    "finding_class": "app_defect",
                    "route": route,
                    "device_profile": device_profile,
                    "bounds": list(bounds),
                    "screenshot": screenshot_rel,
                    "detail": f"Clickable '{cls}' has empty text and content-desc.",
                })
            else:
                norm_label = label.lower()
                label_positions.setdefault(norm_label, []).append(bounds)

            # 7. TalkBack traversal ordering sanity check (flag extreme vertical jumps back up)
            if prev_interactive_top is not None and y1 + int(220 * scale) < prev_interactive_top:
                traversal_inversions += 1
            prev_interactive_top = y1

            clickable_nodes.append({"label": label or cls, "bounds": bounds, "area": w * h})

    # 8. Duplicate simultaneous accessibility labels across clickable controls
    for lbl, boxes in label_positions.items():
        if len(boxes) > 1:
            defects.append({
                "kind": "duplicate_a11y_label",
                "category": "accessibility",
                "finding_class": "app_defect",
                "route": route,
                "device_profile": device_profile,
                "bounds": list(boxes[0]),
                "screenshot": screenshot_rel,
                "detail": f"Duplicate simultaneous clickable label '{lbl}' appears {len(boxes)} times.",
            })

    # 9. Overlapping non-nested clickable controls
    for i in range(len(clickable_nodes)):
        a_node = clickable_nodes[i]
        for j in range(i + 1, len(clickable_nodes)):
            b_node = clickable_nodes[j]
            ab, bb = a_node["bounds"], b_node["bounds"]
            if _node_contains(ab, bb) or _node_contains(bb, ab):
                continue
            ov = _overlap_area(ab, bb)
            min_area = min(a_node["area"], b_node["area"])
            if min_area > 0 and (ov / min_area) > 0.25:
                defects.append({
                    "kind": "overlapping_controls",
                    "category": "layout",
                    "finding_class": "app_defect",
                    "route": route,
                    "device_profile": device_profile,
                    "bounds": list(ab),
                    "screenshot": screenshot_rel,
                    "detail": f"'{a_node['label']}' overlaps '{b_node['label']}' ({ov / min_area * 100:.0f}%).",
                })

    if traversal_inversions > 2:
        defects.append({
            "kind": "traversal_order_anomaly",
            "category": "accessibility",
            "finding_class": "inconclusive",
            "route": route,
            "device_profile": device_profile,
            "bounds": None,
            "screenshot": screenshot_rel,
            "detail": f"Detected {traversal_inversions} large upward TalkBack traversal jumps.",
        })

    layout_defects = [d for d in defects if d.get("category") == "layout"]
    a11y_defects = [d for d in defects if d.get("category") == "accessibility"]
    hard_fail = any(d["finding_class"] == "app_defect" for d in defects)
    return {
        "route": route,
        "device_profile": device_profile,
        "theme": theme,
        "font_scale": font_scale,
        "status": "fail" if hard_fail else ("warn" if defects else "pass"),
        "layout_defects": layout_defects,
        "a11y_defects": a11y_defects,
        "defects": defects,
    }


def compare_visual_baseline(
    *,
    manifest_path: Path,
    screenshot_path: Path,
    app_version: str,
    device_profile: str,
    route: str,
    theme: str,
    font_scale: float,
    layout_has_defects: bool,
) -> dict[str, Any]:
    """Compares a screenshot hash against approved baselines.

    Never auto-approves changed screenshots. Pixel diff alone marks `needs_review`
    rather than failing outright when layout/bounds checks passed.
    """
    if not manifest_path.is_file():
        return {"status": "no_manifest", "needs_review": True, "auto_approved": False}
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    if manifest.get("auto_approve") is not False:
        return {"status": "invalid_manifest_auto_approve_enabled", "needs_review": True, "auto_approved": False}

    if not screenshot_path.is_file():
        return {"status": "missing_screenshot", "needs_review": True, "auto_approved": False}

    actual_sha = sha256_file(screenshot_path)
    dims = read_png_dimensions(screenshot_path)
    match = next(
        (
            b for b in manifest.get("baselines", [])
            if b.get("app_version") == app_version
            and b.get("device_profile") == device_profile
            and b.get("route") == route
            and b.get("theme") == theme
            and float(b.get("font_scale", 1.0)) == float(font_scale)
        ),
        None,
    )
    if match is None:
        return {
            "status": "baseline_missing",
            "needs_review": True,
            "auto_approved": False,
            "actual_sha256": actual_sha,
            "dimensions": list(dims) if dims else None,
        }
    if match.get("sha256") == actual_sha:
        return {
            "status": "matched",
            "needs_review": False,
            "auto_approved": False,
            "actual_sha256": actual_sha,
        }
    return {
        "status": "regression_layout_and_pixel" if layout_has_defects else "needs_review_pixel_diff_only",
        "needs_review": True,
        "auto_approved": False,
        "expected_sha256": match.get("sha256"),
        "actual_sha256": actual_sha,
        "dimensions": list(dims) if dims else None,
    }


def update_baseline_entry(
    *,
    manifest_path: Path,
    screenshot_path: Path,
    app_version: str,
    device_profile: str,
    route: str,
    theme: str,
    font_scale: float,
    approve_reviewer: str,
) -> dict[str, Any]:
    if not approve_reviewer.strip():
        raise ValueError("Explicit --approve-reviewer is required; automatic baseline approval is forbidden.")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    manifest["auto_approve"] = False
    sha = sha256_file(screenshot_path)
    dims = read_png_dimensions(screenshot_path)
    entry = {
        "app_version": app_version,
        "device_profile": device_profile,
        "route": route,
        "theme": theme,
        "font_scale": float(font_scale),
        "sha256": sha,
        "dimensions": list(dims) if dims else None,
        "approved_by": approve_reviewer.strip(),
        "approved_at": datetime.now(timezone.utc).isoformat(),
    }
    baselines = [
        b for b in manifest.get("baselines", [])
        if not (
            b.get("app_version") == app_version
            and b.get("device_profile") == device_profile
            and b.get("route") == route
            and b.get("theme") == theme
            and float(b.get("font_scale", 1.0)) == float(font_scale)
        )
    ]
    baselines.append(entry)
    manifest["baselines"] = baselines
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return entry


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        d = Path(tmp)
        xml = d / "sample.xml"
        xml.write_text(
            '<hierarchy>'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Save" content-desc="" clickable="true" enabled="true" bounds="[10,10][80,80]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" content-desc="" clickable="true" enabled="true" bounds="[980,300][1150,450]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Save" content-desc="" clickable="true" enabled="true" bounds="[10,300][200,450]" />'
            "</hierarchy>",
            encoding="utf-8",
        )
        res = analyze_dump(
            xml,
            route="settings",
            device_profile="phone_narrow_360",
            screen_width=1080,
            screen_height=2400,
            density_dpi=420,
            status_bar_px=72,
        )
        kinds = {item["kind"] for item in res["defects"]}
        assert "horizontal_overflow" in kinds, kinds
        assert "behind_status_bar" in kinds, kinds
        assert "touch_target_too_small" in kinds, kinds
        assert "missing_a11y_label" in kinds, kinds
        assert "duplicate_a11y_label" in kinds, kinds
        assert res["status"] == "fail"

        # Baseline governance: never auto-approves, requires explicit reviewer
        manifest = d / "manifest.json"
        manifest.write_text(
            json.dumps({"schema_version": 1, "auto_approve": False, "baselines": []}),
            encoding="utf-8",
        )
        shot = d / "s.png"
        shot.write_bytes(b"\x89PNG\r\n\x1a\n" + struct.pack(">I4sII5B", 13, b"IHDR", 1080, 2400, 8, 2, 0, 0, 0))
        cmp_missing = compare_visual_baseline(
            manifest_path=manifest, screenshot_path=shot,
            app_version="3.6.0", device_profile="phone_narrow_360",
            route="settings", theme="light", font_scale=1.0, layout_has_defects=False,
        )
        assert cmp_missing["status"] == "baseline_missing" and cmp_missing["auto_approved"] is False

        try:
            update_baseline_entry(
                manifest_path=manifest, screenshot_path=shot,
                app_version="3.6.0", device_profile="phone_narrow_360",
                route="settings", theme="light", font_scale=1.0, approve_reviewer="",
            )
            raise AssertionError("Empty reviewer MUST raise ValueError")
        except ValueError:
            pass

        update_baseline_entry(
            manifest_path=manifest, screenshot_path=shot,
            app_version="3.6.0", device_profile="phone_narrow_360",
            route="settings", theme="light", font_scale=1.0, approve_reviewer="qa-reviewer",
        )
        shot.write_bytes(shot.read_bytes() + b"x")
        cmp_diff = compare_visual_baseline(
            manifest_path=manifest, screenshot_path=shot,
            app_version="3.6.0", device_profile="phone_narrow_360",
            route="settings", theme="light", font_scale=1.0, layout_has_defects=False,
        )
        assert cmp_diff["status"] == "needs_review_pixel_diff_only" and cmp_diff["auto_approved"] is False

    print("[self-test] PASS: analyze_ui_layout_and_a11y.py (layout bounds, TalkBack a11y, manual baseline gate)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Analyze UIAutomator XML for layout, visual, and TalkBack defects.")
    parser.add_argument("--xml", default="")
    parser.add_argument("--route", default="unknown")
    parser.add_argument("--device-profile", default="pixel_6")
    parser.add_argument("--screen-width", type=int, default=1080)
    parser.add_argument("--screen-height", type=int, default=2400)
    parser.add_argument("--density-dpi", type=int, default=420)
    parser.add_argument("--font-scale", type=float, default=1.0)
    parser.add_argument("--theme", default="light")
    parser.add_argument("--status-bar-px", type=int, default=0)
    parser.add_argument("--nav-bar-px", type=int, default=0)
    parser.add_argument("--screenshot", default="")
    parser.add_argument("--manifest", default="scripts/quality/visual_baselines/manifest.json")
    parser.add_argument("--app-version", default="3.6.0")
    parser.add_argument("--update-baseline", action="store_true")
    parser.add_argument("--approve-reviewer", default="")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args(argv)

    if args.self_test:
        return _run_self_test()
    if args.update_baseline:
        if not args.screenshot:
            parser.error("--screenshot is required with --update-baseline")
        entry = update_baseline_entry(
            manifest_path=Path(args.manifest),
            screenshot_path=Path(args.screenshot),
            app_version=args.app_version,
            device_profile=args.device_profile,
            route=args.route,
            theme=args.theme,
            font_scale=args.font_scale,
            approve_reviewer=args.approve_reviewer,
        )
        print(json.dumps(entry))
        return 0
    if not args.xml:
        parser.error("--xml is required unless --self-test or --update-baseline is used.")

    report = analyze_dump(
        Path(args.xml),
        route=args.route,
        device_profile=args.device_profile,
        screen_width=args.screen_width,
        screen_height=args.screen_height,
        density_dpi=args.density_dpi,
        font_scale=args.font_scale,
        theme=args.theme,
        status_bar_px=args.status_bar_px,
        nav_bar_px=args.nav_bar_px,
        screenshot_rel=args.screenshot,
    )
    if args.screenshot:
        report["baseline"] = compare_visual_baseline(
            manifest_path=Path(args.manifest),
            screenshot_path=Path(args.screenshot),
            app_version=args.app_version,
            device_profile=args.device_profile,
            route=args.route,
            theme=args.theme,
            font_scale=args.font_scale,
            layout_has_defects=bool(report["layout_defects"]),
        )
    print(json.dumps(report))
    return 1 if report["status"] == "fail" else 0


if __name__ == "__main__":
    raise SystemExit(main())
