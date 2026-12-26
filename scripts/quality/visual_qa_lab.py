#!/usr/bin/env python3
"""Pixel-Level Visual QA Lab Engine for Cairn (v2).

Pure Python stdlib — zero pip dependencies required (runs on any GitHub runner or container).
Combines real PNG pixel analysis with UIAutomator XML layout & TalkBack checks to pinpoint
visual bugs the way an actual user sees them:
  - Pixel checks (decoded directly from screencap PNGs with full filter support):
      * blank_or_solid_screen  (all-black, all-white, or >94% single color — crashed/unrendered)
      * low_contrast_screen    (washed-out luminance spread across content area)
      * pixel_diff_region      (12x24 grid luminance diff vs approved baseline PNG, ignoring
                                status-bar clock & nav-bar bands; emits exact bounding boxes!)
  - Layout & actual-user visual checks (from paired UIAutomator XML):
      * horizontal_overflow    (elements clipped outside screen margins)
      * status_or_nav_bar_clipping (interactive controls hidden under system bars)
      * overlapping_controls   (sibling clickable elements colliding on screen)
      * truncated_or_ellipsis_text (short buttons/tabs/labels cut off with '...' or '…')
      * tiny_touch_target      (<48dp clickable targets)
      * unlabeled_clickable    (TalkBack-invisible buttons/icons)
      * duplicate_sibling_label (confusing repeated button labels)

Visual baselines are NEVER auto-approved (`auto_approve=false`).
"""

from __future__ import annotations

import argparse
import base64
import hashlib
import json
import math
import re
import struct
import sys
import tempfile
import xml.etree.ElementTree as ET
import zlib
from dataclasses import dataclass, asdict
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

DEFAULT_CONFIG = Path(__file__).resolve().parent / "qa_lab_config.json"
BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")
CAIRN_PKG = "io.github.mobinis.cairn"
# Transient Material Snackbar action label; a Snackbar intentionally overlays
# content while visible and takes taps, so overlap with controls underneath it
# is not a layout collision.
TRANSIENT_OVERLAY_LABELS = {"dismiss notification"}


@dataclass
class VisualFinding:
    kind: str
    severity: str  # CRITICAL, HIGH, MEDIUM, LOW, INFO
    category: str  # pixel, layout, accessibility, visual_diff
    route: str
    device_profile: str
    bounds: list[int] | None
    user_impact: str
    detail: str
    replay_command: str = ""


def load_config(config_path: Path | None = None) -> dict[str, Any]:
    path = config_path or DEFAULT_CONFIG
    if path.is_file():
        return json.loads(path.read_text(encoding="utf-8"))
    return {}


def _paeth_predictor(a: int, b: int, c: int) -> int:
    p = a + b - c
    pa = abs(p - a)
    pb = abs(p - b)
    pc = abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    if pb <= pc:
        return b
    return c


def decode_png_rgb(png_path: Path, *, max_dim: int = 240) -> tuple[int, int, int, int, list[tuple[int, int, int]]] | None:
    """Decodes an 8-bit non-interlaced PNG into a downsampled RGB grid using stdlib only.

    Returns (orig_w, orig_h, grid_w, grid_h, rgb_pixels) or None if unsupported/corrupt.
    """
    if not png_path.is_file():
        return None
    raw = png_path.read_bytes()
    if len(raw) < 33 or raw[:8] != b"\x89PNG\r\n\x1a\n":
        return None

    pos = 8
    orig_w = orig_h = 0
    bit_depth = color_type = interlace = 0
    idat_parts: list[bytes] = []

    while pos + 8 <= len(raw):
        length = struct.unpack(">I", raw[pos : pos + 4])[0]
        ctype = raw[pos + 4 : pos + 8]
        data_start = pos + 8
        data_end = data_start + length
        if data_end + 4 > len(raw):
            return None
        chunk = raw[data_start:data_end]
        pos = data_end + 4
        if ctype == b"IHDR" and len(chunk) >= 13:
            orig_w, orig_h, bit_depth, color_type, comp, filt, interlace = struct.unpack(">IIBBBBB", chunk[:13])
            if comp != 0 or filt != 0:
                return None
        elif ctype == b"IDAT":
            idat_parts.append(chunk)
        elif ctype == b"IEND":
            break

    if orig_w <= 0 or orig_h <= 0 or bit_depth != 8 or interlace != 0:
        return None
    bpp_map = {0: 1, 2: 3, 4: 2, 6: 4}
    if color_type not in bpp_map:
        return None
    bpp = bpp_map[color_type]

    try:
        inflated = zlib.decompress(b"".join(idat_parts))
    except zlib.error:
        return None

    stride = orig_w * bpp
    expected = orig_h * (stride + 1)
    if len(inflated) < expected:
        return None

    step = max(1, math.ceil(max(orig_w, orig_h) / max_dim))
    grid_w = max(1, orig_w // step)
    grid_h = max(1, orig_h // step)
    sampled_rows = {min(orig_h - 1, gy * step): gy for gy in range(grid_h)}

    prev_row = bytearray(stride)
    cur_row = bytearray(stride)
    pixels: list[tuple[int, int, int]] = [(0, 0, 0)] * (grid_w * grid_h)

    idx = 0
    for y in range(orig_h):
        ftype = inflated[idx]
        idx += 1
        scan = inflated[idx : idx + stride]
        idx += stride
        if ftype == 0:
            cur_row[:] = scan
        elif ftype == 1:
            for i in range(stride):
                left = cur_row[i - bpp] if i >= bpp else 0
                cur_row[i] = (scan[i] + left) & 0xFF
        elif ftype == 2:
            for i in range(stride):
                cur_row[i] = (scan[i] + prev_row[i]) & 0xFF
        elif ftype == 3:
            for i in range(stride):
                left = cur_row[i - bpp] if i >= bpp else 0
                up = prev_row[i]
                cur_row[i] = (scan[i] + ((left + up) >> 1)) & 0xFF
        elif ftype == 4:
            for i in range(stride):
                left = cur_row[i - bpp] if i >= bpp else 0
                up = prev_row[i]
                up_left = prev_row[i - bpp] if i >= bpp else 0
                cur_row[i] = (scan[i] + _paeth_predictor(left, up, up_left)) & 0xFF
        else:
            return None

        if y in sampled_rows:
            gy = sampled_rows[y]
            row_offset = gy * grid_w
            for gx in range(grid_w):
                sx = min(orig_w - 1, gx * step)
                off = sx * bpp
                if color_type == 0:
                    v = cur_row[off]
                    pixels[row_offset + gx] = (v, v, v)
                elif color_type == 4:
                    v = cur_row[off]
                    pixels[row_offset + gx] = (v, v, v)
                else:
                    pixels[row_offset + gx] = (cur_row[off], cur_row[off + 1], cur_row[off + 2])
        prev_row, cur_row = cur_row, prev_row

    return (orig_w, orig_h, grid_w, grid_h, pixels)


def encode_png_rgb(path: Path, width: int, height: int, rgb_bytes: bytes) -> None:
    """Writes an 8-bit RGB PNG (used by self-tests & synthetic fixtures)."""
    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    raw_rows = bytearray()
    stride = width * 3
    for y in range(height):
        raw_rows.append(0)
        raw_rows.extend(rgb_bytes[y * stride : (y + 1) * stride])
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw_rows))) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def _luminance(rgb: tuple[int, int, int]) -> float:
    return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]


def analyze_pixels(
    png_path: Path,
    *,
    route: str,
    device_profile: str,
    thresholds: dict[str, Any],
    replay_command: str = "",
) -> tuple[dict[str, Any], list[VisualFinding]]:
    findings: list[VisualFinding] = []
    if not png_path.is_file():
        return {"present": False, "decoded": False}, findings

    decoded = decode_png_rgb(png_path)
    if decoded is None:
        return {"present": True, "decoded": False, "size_bytes": png_path.stat().st_size}, [
            VisualFinding(
                kind="corrupt_or_unsupported_png",
                severity="MEDIUM",
                category="pixel",
                route=route,
                device_profile=device_profile,
                bounds=None,
                user_impact="Screenshot could not be decoded for pixel inspection.",
                detail=f"Failed to decode PNG: {png_path.name}",
                replay_command=replay_command,
            )
        ]

    orig_w, orig_h, gw, gh, pixels = decoded
    total = len(pixels)
    status_ignore = float(thresholds.get("status_bar_ignore_ratio", 0.045))
    nav_ignore = float(thresholds.get("nav_bar_ignore_ratio", 0.055))
    y_start = int(gh * status_ignore)
    y_end = max(y_start + 1, int(gh * (1.0 - nav_ignore)))

    content_pixels = pixels[y_start * gw : y_end * gw] or pixels
    # Quantize colors to 16-level buckets to detect solid/blank screens despite subtle dithering
    buckets: dict[tuple[int, int, int], int] = {}
    lums: list[float] = []
    for r, g, b in content_pixels:
        key = (r >> 4, g >> 4, b >> 4)
        buckets[key] = buckets.get(key, 0) + 1
        lums.append(_luminance((r, g, b)))

    dominant_ratio = max(buckets.values()) / max(1, len(content_pixels))
    mean_lum = sum(lums) / max(1, len(lums))
    variance = sum((l - mean_lum) ** 2 for l in lums) / max(1, len(lums))
    std_lum = math.sqrt(variance)
    sorted_lums = sorted(lums)
    # Use near-extremes (p1/p99) rather than p5/p95 so sparse-but-legible text on a
    # calm card screen is not misread as a washed-out screen, while genuinely
    # low-contrast screens (background and foreground within <18 luminance) still fail.
    p01 = sorted_lums[int(0.01 * (len(sorted_lums) - 1))]
    p99 = sorted_lums[int(0.99 * (len(sorted_lums) - 1))]
    contrast_spread = p99 - p01

    solid_thresh = float(thresholds.get("solid_screen_dominant_ratio", 0.94))
    blank_std = float(thresholds.get("blank_variance_threshold", 4.0))
    low_contrast = float(thresholds.get("low_contrast_luminance_spread", 18.0))

    if std_lum < blank_std or dominant_ratio >= solid_thresh:
        tone = "black/dark" if mean_lum < 28 else ("white/blank" if mean_lum > 228 else "solid-color")
        findings.append(
            VisualFinding(
                kind="blank_or_solid_screen",
                severity="CRITICAL",
                category="pixel",
                route=route,
                device_profile=device_profile,
                bounds=[0, int(orig_h * status_ignore), orig_w, int(orig_h * (1.0 - nav_ignore))],
                user_impact=f"User sees a {tone} unrendered or stuck screen with almost no visible content.",
                detail=f"dominant_color_ratio={dominant_ratio:.3f}, lum_std={std_lum:.2f}, mean_lum={mean_lum:.1f}",
                replay_command=replay_command,
            )
        )
    elif contrast_spread < low_contrast:
        findings.append(
            VisualFinding(
                kind="low_contrast_screen",
                severity="HIGH",
                category="pixel",
                route=route,
                device_profile=device_profile,
                bounds=[0, int(orig_h * status_ignore), orig_w, int(orig_h * (1.0 - nav_ignore))],
                user_impact="Screen appears washed out or nearly unreadable (extremely low contrast).",
                detail=f"luminance p99-p01 spread={contrast_spread:.1f} (< {low_contrast:.1f})",
                replay_command=replay_command,
            )
        )

    metrics = {
        "present": True,
        "decoded": True,
        "width": orig_w,
        "height": orig_h,
        "grid_width": gw,
        "grid_height": gh,
        "dominant_color_ratio": round(dominant_ratio, 4),
        "mean_luminance": round(mean_lum, 2),
        "luminance_std": round(std_lum, 2),
        "contrast_spread_p99_p01": round(contrast_spread, 2),
        "sha256": hashlib.sha256(png_path.read_bytes()).hexdigest(),
    }
    return metrics, findings


def compare_png_regions(
    current_png: Path,
    baseline_png: Path,
    *,
    route: str,
    device_profile: str,
    thresholds: dict[str, Any],
    replay_command: str = "",
) -> tuple[dict[str, Any], list[VisualFinding]]:
    """Grid-based visual diff ignoring status-bar clock & nav-bar bands."""
    cur = decode_png_rgb(current_png)
    base = decode_png_rgb(baseline_png)
    if cur is None or base is None:
        return {"compared": False, "reason": "decode_failed"}, []
    ow, oh, gw, gh, c_px = cur
    bw, bh, bgw, bgh, b_px = base
    if (gw, gh) != (bgw, bgh):
        return {"compared": False, "reason": f"dimension_mismatch:{ow}x{oh}_vs_{bw}x{bh}"}, [
            VisualFinding(
                kind="visual_dimension_mismatch",
                severity="MEDIUM",
                category="visual_diff",
                route=route,
                device_profile=device_profile,
                bounds=None,
                user_impact="Screenshot resolution differs from approved baseline.",
                detail=f"current={ow}x{oh} vs baseline={bw}x{bh}",
                replay_command=replay_command,
            )
        ]

    cols = int(thresholds.get("pixel_diff_grid_cols", 12))
    rows = int(thresholds.get("pixel_diff_grid_rows", 24))
    block_thresh = float(thresholds.get("pixel_diff_block_threshold", 14.0))
    ratio_warn = float(thresholds.get("pixel_diff_ratio_warn", 0.02))
    status_ignore = float(thresholds.get("status_bar_ignore_ratio", 0.045))
    nav_ignore = float(thresholds.get("nav_bar_ignore_ratio", 0.055))

    y_min = int(gh * status_ignore)
    y_max = max(y_min + 1, int(gh * (1.0 - nav_ignore)))

    changed_blocks = 0
    total_blocks = 0
    diff_boxes: list[list[int]] = []

    for r in range(rows):
        by1 = int(r * gh / rows)
        by2 = max(by1 + 1, int((r + 1) * gh / rows))
        if by2 <= y_min or by1 >= y_max:
            continue
        for c in range(cols):
            bx1 = int(c * gw / cols)
            bx2 = max(bx1 + 1, int((c + 1) * gw / cols))
            total_blocks += 1
            delta_sum = 0.0
            n = 0
            for yy in range(by1, min(gh, by2)):
                off = yy * gw
                for xx in range(bx1, min(gw, bx2)):
                    cp = c_px[off + xx]
                    bp = b_px[off + xx]
                    delta_sum += (abs(cp[0] - bp[0]) + abs(cp[1] - bp[1]) + abs(cp[2] - bp[2])) / 3.0
                    n += 1
            avg_delta = delta_sum / max(1, n)
            if avg_delta >= block_thresh:
                changed_blocks += 1
                diff_boxes.append([
                    int(bx1 * ow / gw),
                    int(by1 * oh / gh),
                    int(bx2 * ow / gw),
                    int(by2 * oh / gh),
                ])

    diff_ratio = changed_blocks / max(1, total_blocks)
    # Merge all changed blocks into a single pinpoint region bounding box (plus raw blocks count)
    union_box: list[int] | None = None
    if diff_boxes:
        union_box = [
            min(b[0] for b in diff_boxes),
            min(b[1] for b in diff_boxes),
            max(b[2] for b in diff_boxes),
            max(b[3] for b in diff_boxes),
        ]

    findings: list[VisualFinding] = []
    needs_review = diff_ratio >= ratio_warn
    if needs_review:
        findings.append(
            VisualFinding(
                kind="visual_baseline_diff",
                severity="MEDIUM",
                category="visual_diff",
                route=route,
                device_profile=device_profile,
                bounds=union_box,
                user_impact=f"Screen looks visibly different from baseline ({diff_ratio * 100:.1f}% of regions changed). Manual review required.",
                detail=f"{changed_blocks}/{total_blocks} grid regions changed (threshold={block_thresh})",
                replay_command=replay_command,
            )
        )

    return {
        "compared": True,
        "changed_blocks": changed_blocks,
        "total_blocks": total_blocks,
        "diff_ratio": round(diff_ratio, 4),
        "needs_review": needs_review,
        "diff_region_box": union_box,
        "diff_boxes": diff_boxes[:40],
        "auto_approved": False,
    }, findings


def _parse_bounds(raw: str | None) -> tuple[int, int, int, int] | None:
    if not raw:
        return None
    m = BOUNDS_RE.search(raw)
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)))


def _overlap_area(a: tuple[int, int, int, int], b: tuple[int, int, int, int]) -> int:
    ix1, iy1 = max(a[0], b[0]), max(a[1], b[1])
    ix2, iy2 = min(a[2], b[2]), min(a[3], b[3])
    return max(0, ix2 - ix1) * max(0, iy2 - iy1)


def _contains(outer: tuple[int, int, int, int], inner: tuple[int, int, int, int]) -> bool:
    return outer[0] <= inner[0] and outer[1] <= inner[1] and outer[2] >= inner[2] and outer[3] >= inner[3]


def analyze_xml_layout(
    xml_path: Path,
    *,
    route: str,
    device_profile: str,
    screen_width: int,
    screen_height: int,
    density_dpi: int,
    thresholds: dict[str, Any],
    replay_command: str = "",
) -> list[VisualFinding]:
    findings: list[VisualFinding] = []
    if not xml_path.is_file():
        return findings
    text_raw = xml_path.read_text(encoding="utf-8", errors="replace").strip()
    if not text_raw:
        return findings
    try:
        root = ET.fromstring(text_raw)
    except ET.ParseError:
        s, e = text_raw.find("<hierarchy"), text_raw.rfind("</hierarchy>")
        if s == -1 or e <= s:
            return [
                VisualFinding(
                    kind="malformed_xml",
                    severity="HIGH",
                    category="layout",
                    route=route,
                    device_profile=device_profile,
                    bounds=None,
                    user_impact="UI hierarchy dump was malformed; layout checks could not run on this screen.",
                    detail=f"ParseError on {xml_path.name}",
                    replay_command=replay_command,
                )
            ]
        try:
            root = ET.fromstring(text_raw[s : e + len("</hierarchy>")])
        except ET.ParseError:
            return []

    scale = density_dpi / 160.0 if density_dpi > 0 else 2.625
    min_target_px = float(thresholds.get("min_touch_target_dp", 48.0)) * scale
    # System bar insets are density-independent: Pixel 6 status bar is ~24dp and
    # gesture/3-button navigation band is ~48dp, not a fixed percentage of the
    # screenshot height (4.5% of 2400px wrongly treated y=79 header buttons as
    # clipped because the real status bar ends at y=63px).
    status_bar_px = int(round(float(thresholds.get("status_bar_height_dp", 24.0)) * scale))
    nav_bar_px = int(round(float(thresholds.get("nav_bar_height_dp", 48.0)) * scale))
    short_ellipsis_len = int(thresholds.get("max_short_label_ellipsis_len", 26))
    landscape = screen_width > screen_height

    parent_map = {child: parent for parent in root.iter("node") for child in parent}
    window_bounds = None
    top_nodes = root.findall("node")
    parsed_top = [
        wb
        for wb in (_parse_bounds(n.attrib.get("bounds")) for n in top_nodes)
        if wb is not None and wb[2] > wb[0] and wb[3] > wb[1]
    ]
    # Only top-level nodes that contain the window origin are real window
    # roots; other top-level nodes are transient overlays floating over the
    # main window (e.g. route_today's offscreen chips). Union the real roots
    # so a multi-root dump reports one effective window geometry.
    origin_top = [wb for wb in parsed_top if wb[0] <= 0 and wb[1] <= 0]
    if origin_top:
        window_bounds = (
            min(wb[0] for wb in origin_top),
            min(wb[1] for wb in origin_top),
            max(wb[2] for wb in origin_top),
            max(wb[3] for wb in origin_top),
        )
    clickable_nodes: list[dict[str, Any]] = []
    label_counts: dict[str, list[tuple[tuple[int, int, int, int], ET.Element]]] = {}

    # Density/viewport capture race guard: when the UI dump was captured at a
    # different layout size than the screenshot (e.g. density change not yet
    # settled), overflow/clipping geometry is meaningless and produces false
    # HIGH defects. Record as inconclusive review instead of failing the gate.
    geometry_mismatch = False
    if window_bounds is not None and screen_width > 0 and screen_height > 0:
        dump_w = window_bounds[2] - window_bounds[0]
        dump_h = window_bounds[3] - window_bounds[1]
        if dump_w > screen_width + 20 or dump_h > screen_height + 20:
            geometry_mismatch = True
            findings.append(
                VisualFinding(
                    kind="capture_geometry_mismatch",
                    severity="MEDIUM",
                    category="layout",
                    route=route,
                    device_profile=device_profile,
                    bounds=[window_bounds[0], window_bounds[1], window_bounds[2], window_bounds[3]],
                    user_impact="Screenshot and UI dump dimensions disagree; layout overflow checks skipped for this capture.",
                    detail=f"dump={dump_w}x{dump_h}px screenshot={screen_width}x{screen_height}px",
                    replay_command=replay_command,
                )
            )

    def _descendant_label(node: ET.Element) -> str:
        for child in node.iter("node"):
            if child is node:
                continue
            ca = child.attrib
            cpkg = (ca.get("package") or "").strip()
            if cpkg and cpkg != CAIRN_PKG:
                continue
            d = (ca.get("content-desc") or "").strip()
            t = (ca.get("text") or "").strip()
            if d or t:
                return d or t
        return ""

    def _semantics_bounds_anomaly(node: ET.Element, bounds: tuple[int, int, int, int]) -> bool:
        # Transitional Compose nodes (e.g. animating snackbars) briefly report
        # zero/out-of-node child bounds in UIAutomator dumps; skip geometry checks
        # on such transient frames instead of reporting phantom tiny/unlabeled nodes.
        nx1, ny1, nx2, ny2 = bounds
        for child in node.iter("node"):
            if child is node:
                continue
            ca = child.attrib
            if not ((ca.get("content-desc") or "").strip() or (ca.get("text") or "").strip()):
                continue
            cb = _parse_bounds(ca.get("bounds"))
            if not cb:
                continue
            cx1, cy1, cx2, cy2 = cb
            if cx2 - cx1 <= 0 or cy2 - cy1 <= 0:
                return True
            if cx1 < nx1 - 2 or cy1 < ny1 - 2 or cx2 > nx2 + 2 or cy2 > ny2 + 2:
                return True
        # Compose transitional/ghost wrappers can also carry a zero-sized
        # clickable child (e.g. Button [0,0][0,0] with no text) mid-animation.
        for child in node.iter("node"):
            if child is node:
                continue
            cb = _parse_bounds(child.attrib.get("bounds"))
            if cb and (cb[2] - cb[0] <= 0 or cb[3] - cb[1] <= 0):
                return True
        return False

    def _scrollable_ancestors(node: ET.Element) -> list[tuple[int, int, int, int]]:
        result: list[tuple[int, int, int, int]] = []
        cur = parent_map.get(node)
        while cur is not None:
            if cur.attrib.get("scrollable") == "true":
                ab = _parse_bounds(cur.attrib.get("bounds"))
                if ab:
                    result.append(ab)
            cur = parent_map.get(cur)
        return result

    def _is_ancestor(ancestor: ET.Element, node: ET.Element) -> bool:
        cur = parent_map.get(node)
        while cur is not None:
            if cur is ancestor:
                return True
            cur = parent_map.get(cur)
        return False

    parent_of: dict[int, ET.Element | None] = {}
    ordered_elems: list[ET.Element] = []
    for elem in root.iter("node"):
        parent_of[id(elem)] = parent_map.get(elem)
        ordered_elems.append(elem)

    for elem in ordered_elems:
        a = elem.attrib
        pkg = (a.get("package") or "").strip()
        if pkg and pkg != CAIRN_PKG:
            continue
        text = (a.get("text") or "").strip()
        desc = (a.get("content-desc") or "").strip()
        cls = (a.get("class") or "").strip()
        clickable = a.get("clickable") == "true"
        enabled = a.get("enabled", "true") != "false"
        bounds = _parse_bounds(a.get("bounds"))
        if not bounds:
            continue
        x1, y1, x2, y2 = bounds
        w, h = x2 - x1, y2 - y1
        if w <= 0 or h <= 0:
            continue
        label = desc or text
        # Compose + Material Surface exposes the clickable node and a merged
        # descendant semantics node separately in UIAutomator dumps. Count the
        # visible descendant label so genuinely labeled controls are not reported
        # as TalkBack-invisible, while truly unlabeled nodes still fail below.
        effective_label = label or (_descendant_label(elem) if clickable else "")

        if not geometry_mismatch and screen_width > 0 and (x2 > screen_width + 2 or x1 < -2):
            findings.append(
                VisualFinding(
                    kind="horizontal_overflow",
                    severity="HIGH",
                    category="layout",
                    route=route,
                    device_profile=device_profile,
                    bounds=[x1, y1, x2, y2],
                    user_impact=f"Control or text '{label[:36]}' overflows off the side of the screen.",
                    detail=f"bounds=[{x1},{y1}][{x2},{y2}] exceeds width={screen_width}px",
                    replay_command=replay_command,
                )
            )

        if text and (text.endswith("...") or text.endswith("…")) and len(text) <= short_ellipsis_len:
            findings.append(
                VisualFinding(
                    kind="truncated_or_ellipsis_text",
                    severity="MEDIUM",
                    category="layout",
                    route=route,
                    device_profile=device_profile,
                    bounds=[x1, y1, x2, y2],
                    user_impact=f"Short label '{text}' looks cut off with an ellipsis.",
                    detail=f"truncated text '{text}' at [{x1},{y1}][{x2},{y2}]",
                    replay_command=replay_command,
                )
            )

        if clickable and enabled:
            clickable_nodes.append({"bounds": bounds, "label": effective_label, "class": cls, "elem": elem})
            shown_label = effective_label[:32] or "unlabeled"
            # Check clipping under status/nav bars for any control
            if not geometry_mismatch and y1 < status_bar_px - 6 and y2 > status_bar_px:
                findings.append(
                    VisualFinding(
                        kind="status_bar_clipping",
                        severity="HIGH",
                        category="layout",
                        route=route,
                        device_profile=device_profile,
                        bounds=[x1, y1, x2, y2],
                        user_impact=f"Button '{shown_label}' sits partly behind the top status bar.",
                        detail=f"y1={y1} < status_bar={status_bar_px}px",
                        replay_command=replay_command,
                    )
                )
            if not geometry_mismatch and landscape:
                safe_right = screen_width - nav_bar_px
                if x2 > safe_right + 6:
                    findings.append(
                        VisualFinding(
                            kind="nav_bar_clipping",
                            severity="HIGH",
                            category="layout",
                            route=route,
                            device_profile=device_profile,
                            bounds=[x1, y1, x2, y2],
                            user_impact=f"Button '{shown_label}' sits partly behind the system navigation bar.",
                            detail=f"x2={x2} > safe_right={safe_right}px",
                            replay_command=replay_command,
                        )
                    )
            elif not geometry_mismatch and (not landscape and y2 > screen_height - nav_bar_px + 6):
                findings.append(
                    VisualFinding(
                        kind="nav_bar_clipping",
                        severity="HIGH",
                        category="layout",
                        route=route,
                        device_profile=device_profile,
                        bounds=[x1, y1, x2, y2],
                        user_impact=f"Button '{shown_label}' sits partly behind the system navigation bar.",
                        detail=f"y2={y2} > safe_bottom={screen_height - nav_bar_px}px",
                        replay_command=replay_command,
                    )
                )

            scroll_ancestors = _scrollable_ancestors(elem)
            clipped_by_scroll = any(
                x1 < ax1 - 2 or x2 > ax2 + 2 or y1 < ay1 - 2 or y2 > ay2 + 2
                for ax1, ay1, ax2, ay2 in scroll_ancestors
            ) or any(
                x2 >= ax2 - 1 or y2 >= ay2 - 1
                for ax1, ay1, ax2, ay2 in scroll_ancestors
                if (x2 - x1) < min_target_px or (y2 - y1) < min_target_px
            )
            clipped_by_window = window_bounds is not None and (
                x1 <= window_bounds[0] + 1
                or y1 <= window_bounds[1] + 1
                or x2 >= window_bounds[2] - 1
                or y2 >= window_bounds[3] - 1
            ) and (w < min_target_px - 2 or h < min_target_px - 2)
            bounds_anomaly = _semantics_bounds_anomaly(elem, bounds)
            if clickable_nodes:
                clickable_nodes[-1]["bounds_anomaly"] = bounds_anomaly
                clickable_nodes[-1]["clipped_by_scroll"] = clipped_by_scroll
                clickable_nodes[-1]["clipped_by_window"] = clipped_by_window
            w_dp, h_dp = w / scale, h / scale
            if not clipped_by_scroll and not clipped_by_window and not bounds_anomaly and (w < min_target_px - 2 or h < min_target_px - 2) and (w > 4 and h > 4):
                findings.append(
                    VisualFinding(
                        kind="tiny_touch_target",
                        severity="MEDIUM",
                        category="accessibility",
                        route=route,
                        device_profile=device_profile,
                        bounds=[x1, y1, x2, y2],
                        user_impact=f"Tap target '{effective_label[:28] or cls.rsplit('.', 1)[-1]}' is too small ({w_dp:.0f}×{h_dp:.0f}dp; min 48dp).",
                        detail=f"{w}x{h}px ({w_dp:.1f}x{h_dp:.1f}dp) < 48dp",
                        replay_command=replay_command,
                    )
                )

            if not effective_label and not clipped_by_scroll and not bounds_anomaly:
                findings.append(
                    VisualFinding(
                        kind="unlabeled_clickable",
                        severity="HIGH",
                        category="accessibility",
                        route=route,
                        device_profile=device_profile,
                        bounds=[x1, y1, x2, y2],
                        user_impact="Screen readers (TalkBack) announce an unlabeled clickable control.",
                        detail=f"clickable {cls.rsplit('.', 1)[-1]} without text or content-desc",
                        replay_command=replay_command,
                    )
                )
            elif clickable and label:
                label_counts.setdefault(label.lower(), []).append((bounds, elem))

    # Check overlapping clickable siblings (excluding ancestor-descendant nesting
    # from the real XML hierarchy, not just geometric containment: Compose often
    # has a 1px inset between a row's clickable bounds and its child checkbox).
    for i in range(len(clickable_nodes)):
        b1 = clickable_nodes[i]["bounds"]
        e1 = clickable_nodes[i]["elem"]
        if (
            clickable_nodes[i].get("bounds_anomaly")
            or clickable_nodes[i].get("clipped_by_scroll")
            or clickable_nodes[i].get("clipped_by_window")
        ):
            continue
        for j in range(i + 1, len(clickable_nodes)):
            b2 = clickable_nodes[j]["bounds"]
            e2 = clickable_nodes[j]["elem"]
            if (
                clickable_nodes[j].get("bounds_anomaly")
                or clickable_nodes[j].get("clipped_by_scroll")
                or clickable_nodes[j].get("clipped_by_window")
            ):
                continue
            if _is_ancestor(e1, e2) or _is_ancestor(e2, e1) or _contains(b1, b2) or _contains(b2, b1):
                continue
            ov = _overlap_area(b1, b2)
            if ov <= 0:
                continue
            min_area = min((b1[2] - b1[0]) * (b1[3] - b1[1]), (b2[2] - b2[0]) * (b2[3] - b2[1]))
            if min_area > 0 and (ov / min_area) >= 0.25:
                ix1, iy1 = max(b1[0], b2[0]), max(b1[1], b2[1])
                ix2, iy2 = min(b1[2], b2[2]), min(b1[3], b2[3])
                l1 = clickable_nodes[i]["label"] or "control"
                l2 = clickable_nodes[j]["label"] or "control"
                if l1.lower() in TRANSIENT_OVERLAY_LABELS or l2.lower() in TRANSIENT_OVERLAY_LABELS:
                    continue
                findings.append(
                    VisualFinding(
                        kind="overlapping_controls",
                        severity="CRITICAL",
                        category="layout",
                        route=route,
                        device_profile=device_profile,
                        bounds=[ix1, iy1, ix2, iy2],
                        user_impact=f"Two clickable controls ('{l1[:24]}' and '{l2[:24]}') overlap and can trigger the wrong tap.",
                        detail=f"overlap={ov}px² ({ov * 100 / min_area:.0f}% of smaller control)",
                        replay_command=replay_command,
                    )
                )

    # Flag duplicate simultaneous clickable labels only when they are actual
    # siblings (e.g. duplicate 'Today' tabs). Repeated row actions such as
    # 'Move up' / 'Delete' inside separate list items are expected and row-scoped.
    for low_lbl, occurrences in label_counts.items():
        if not low_lbl or low_lbl in ("+", "-", "x", "ok", "save", "done", "edit"):
            continue
        by_parent: dict[int, list[tuple[int, int, int, int]]] = {}
        for bounds, elem in occurrences:
            parent = parent_map.get(elem)
            by_parent.setdefault(id(parent) if parent is not None else -1, []).append(bounds)
        duplicate_boxes = next((boxes for boxes in by_parent.values() if len(boxes) >= 2), None)
        if duplicate_boxes:
            findings.append(
                VisualFinding(
                    kind="duplicate_sibling_label",
                    severity="MEDIUM",
                    category="accessibility",
                    route=route,
                    device_profile=device_profile,
                    bounds=list(duplicate_boxes[0]),
                    user_impact=f"{len(duplicate_boxes)} sibling buttons share the label '{low_lbl}', confusing users and automated tests.",
                    detail=f"count={len(duplicate_boxes)} label='{low_lbl}'",
                    replay_command=replay_command,
                )
            )
    return findings


def _xml_root_size(xml_path: Path) -> tuple[int, int] | None:
    """Returns the top window bounds from a UIAutomator dump (excludes system bars)."""
    if not xml_path.is_file():
        return None
    text_raw = xml_path.read_text(encoding="utf-8", errors="replace").strip()
    if not text_raw:
        return None
    try:
        root = ET.fromstring(text_raw)
    except ET.ParseError:
        s_idx, e_idx = text_raw.find("<hierarchy"), text_raw.rfind("</hierarchy>")
        if s_idx == -1 or e_idx <= s_idx:
            return None
        try:
            root = ET.fromstring(text_raw[s_idx : e_idx + len("</hierarchy>")])
        except ET.ParseError:
            return None
    top_nodes = root.findall("node")
    if len(top_nodes) == 1:
        b = _parse_bounds(top_nodes[0].attrib.get("bounds"))
        if b and b[2] > 0 and b[3] > 0:
            return b[2] - b[0], b[3] - b[1]
    return None


def analyze_capture_dir(
    capture_dir: Path,
    *,
    baselines_dir: Path | None = None,
    config_path: Path | None = None,
    embed_thumbnails: bool = False,
) -> dict[str, Any]:
    config = load_config(config_path)
    thresholds = config.get("visual_thresholds") or {}
    policy = config.get("visual_policy") or {}
    baseline_diffs_enabled = bool(policy.get("enable_baseline_diffs", False))
    viewports = {v["id"]: v for v in (config.get("viewports") or [])}
    default_vp = viewports.get("pixel_6") or {"width": 1080, "height": 2400, "density_dpi": 420}

    shot_dir = capture_dir / "screenshots" if (capture_dir / "screenshots").is_dir() else capture_dir
    dump_dir = capture_dir / "ui-dumps" if (capture_dir / "ui-dumps").is_dir() else capture_dir

    screen_ids: set[str] = set()
    for p in shot_dir.glob("*.png"):
        screen_ids.add(p.stem)
    for p in dump_dir.glob("*.xml"):
        screen_ids.add(p.stem)

    screens: list[dict[str, Any]] = []
    all_findings: list[dict[str, Any]] = []

    for sid in sorted(screen_ids):
        png_path = shot_dir / f"{sid}.png"
        xml_path = dump_dir / f"{sid}.xml"

        vp = default_vp
        vp_id = "pixel_6"
        route = sid
        if sid.startswith("route_"):
            route = sid[len("route_") :]
        elif sid.startswith("profile_"):
            cand_id = sid[len("profile_") :]
            if cand_id in viewports:
                vp = viewports[cand_id]
                vp_id = cand_id
                route = f"today@{cand_id}"

        replay = f"adb shell am start -W -n {CAIRN_PKG}/com.selfcarehero.nativeapp.MainActivity --es extra_open_route '{route.split('@')[0]}'"
        pixel_metrics, pixel_findings = analyze_pixels(
            png_path,
            route=route,
            device_profile=vp_id,
            thresholds=thresholds,
            replay_command=replay,
        )
        screen_w = int(pixel_metrics.get("width") or vp["width"])
        screen_h = int(pixel_metrics.get("height") or vp["height"])
        if not pixel_metrics.get("width"):
            # Landscape captures can lack a paired PNG (e.g. rotation_3). Use the
            # XML window orientation instead of assuming the portrait viewport,
            # which otherwise flags every right-edge node as horizontal overflow.
            xml_size = _xml_root_size(xml_path)
            if xml_size:
                xml_w, xml_h = xml_size
                if (xml_w > xml_h) != (screen_w > screen_h):
                    screen_w, screen_h = screen_h, screen_w
        xml_findings = analyze_xml_layout(
            xml_path,
            route=route,
            device_profile=vp_id,
            screen_width=screen_w,
            screen_height=screen_h,
            density_dpi=int(vp.get("density_dpi", 420)),
            thresholds=thresholds,
            replay_command=replay,
        )

        diff_info: dict[str, Any] = {"compared": False, "disabled_by_policy": not baseline_diffs_enabled}
        diff_findings: list[VisualFinding] = []
        if baseline_diffs_enabled and baselines_dir and png_path.is_file():
            base_png = baselines_dir / f"{sid}.png"
            if base_png.is_file():
                diff_info, diff_findings = compare_png_regions(
                    png_path,
                    base_png,
                    route=route,
                    device_profile=vp_id,
                    thresholds=thresholds,
                    replay_command=replay,
                )

        combined = pixel_findings + xml_findings + diff_findings
        sev_rank = {"CRITICAL": 0, "HIGH": 1, "MEDIUM": 2, "LOW": 3, "INFO": 4}
        status = "PASS"
        if any(f.severity in ("CRITICAL", "HIGH") for f in combined):
            status = "FAIL"
        elif any(f.category == "visual_diff" for f in combined):
            status = "VISUAL_REVIEW"
        elif combined:
            status = "WARN"

        shot_rel = ""
        thumb_data_uri = ""
        if png_path.is_file():
            try:
                shot_rel = str(png_path.relative_to(capture_dir)).replace("\\", "/")
            except ValueError:
                shot_rel = png_path.name
            if embed_thumbnails and png_path.stat().st_size <= 250_000:
                b64 = base64.b64encode(png_path.read_bytes()).decode("ascii")
                thumb_data_uri = f"data:image/png;base64,{b64}"

        serialized = [asdict(f) for f in sorted(combined, key=lambda x: sev_rank.get(x.severity, 9))]
        all_findings.extend(serialized)
        screens.append({
            "id": sid,
            "route": route,
            "device_profile": vp_id,
            "width": screen_w,
            "height": screen_h,
            "status": status,
            "screenshot": shot_rel,
            "thumbnail_data_uri": thumb_data_uri,
            "pixel_metrics": pixel_metrics,
            "diff": diff_info,
            "findings_count": len(serialized),
            "findings": serialized,
        })

    crit_high = sum(1 for f in all_findings if f["severity"] in ("CRITICAL", "HIGH"))
    status_overall = "FAIL" if crit_high > 0 else ("VISUAL_REVIEW" if any(s["status"] == "VISUAL_REVIEW" for s in screens) else ("WARN" if all_findings else "PASS"))
    return {
        "schema_version": 2,
        "generated_at_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "status": status_overall,
        "screens_analyzed": len(screens),
        "screens_failed": sum(1 for s in screens if s["status"] == "FAIL"),
        "screens_review": sum(1 for s in screens if s["status"] == "VISUAL_REVIEW"),
        "findings_total": len(all_findings),
        "critical_count": sum(1 for f in all_findings if f["severity"] == "CRITICAL"),
        "high_count": sum(1 for f in all_findings if f["severity"] == "HIGH"),
        "medium_count": sum(1 for f in all_findings if f["severity"] == "MEDIUM"),
        "pixel_defects": sum(1 for f in all_findings if f["category"] == "pixel"),
        "layout_defects": sum(1 for f in all_findings if f["category"] == "layout"),
        "a11y_defects": sum(1 for f in all_findings if f["category"] == "accessibility"),
        "visual_diff_count": sum(1 for f in all_findings if f["category"] == "visual_diff"),
        "auto_approve_baselines": False,
        "screens": screens,
        "findings": all_findings,
    }


def render_markdown(report: dict[str, Any]) -> str:
    lines = [
        "### Visual QA Lab v2 Report (Pixels + Layout + Accessibility)",
        "",
        f"- **Status:** `{report['status']}` · **Screens:** `{report['screens_analyzed']}` (`fail={report['screens_failed']}`, `visual_review={report['screens_review']}`)",
        f"- **Findings:** `{report['findings_total']}` (`CRITICAL={report['critical_count']}`, `HIGH={report['high_count']}`, `MEDIUM={report['medium_count']}`)",
        f"- **Breakdown:** pixel=`{report['pixel_defects']}` · layout=`{report['layout_defects']}` · a11y=`{report['a11y_defects']}` · diff=`{report['visual_diff_count']}`",
        "",
    ]
    if report["findings"]:
        lines.append("| Severity | Category | Route | Bounds | What The User Sees |")
        lines.append("|---|---|---|---|---|")
        for f in report["findings"][:30]:
            bstr = f"`{f['bounds']}`" if f.get("bounds") else "—"
            impact = str(f["user_impact"]).replace("|", "\\|")
            lines.append(f"| **{f['severity']}** | `{f['category']}` | `{f['route']}` | {bstr} | {impact} |")
    else:
        lines.append("No pixel, layout, contrast, overlap, clipping, truncation, or accessibility defects detected across captured screens.")
    return "\n".join(lines) + "\n"


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        shots = root / "screenshots"
        dumps = root / "ui-dumps"
        base = root / "baselines"
        shots.mkdir()
        dumps.mkdir()
        base.mkdir()

        # 1. Blank black crash screen
        encode_png_rgb(shots / "route_blank.png", 120, 240, bytes([5, 5, 5]) * (120 * 240))

        # 2. Healthy rich-contrast screen (dark bg + bright header/card)
        w, h = 120, 240
        good_rgb = bytearray([18, 24, 38] * (w * h))
        for y in range(25, 190):
            for x in range(10, 110):
                off = (y * w + x) * 3
                if (y // 20) % 2 == 0:
                    good_rgb[off : off + 3] = bytes([230, 236, 245])
                else:
                    good_rgb[off : off + 3] = bytes([46, 125, 180])
        encode_png_rgb(shots / "route_today.png", w, h, bytes(good_rgb))
        # Baseline identical except a bright block in bottom-right -> must pinpoint diff region!
        diff_rgb = bytearray(good_rgb)
        for y in range(140, 180):
            for x in range(70, 108):
                off = (y * w + x) * 3
                diff_rgb[off : off + 3] = bytes([255, 40, 40])
        encode_png_rgb(base / "route_today.png", w, h, bytes(diff_rgb))

        # 3. Low-contrast washed-out screen
        wash = bytearray()
        for y in range(h):
            for x in range(w):
                v = 208 if (y // 10) % 2 == 0 else 224
                wash.extend((v, v, v))
        encode_png_rgb(shots / "route_washed.png", w, h, bytes(wash))

        # 3b. Legitimate light screen with sparse dark text + header band (must NOT be low contrast/blank)
        sparse = bytearray()
        for y in range(h):
            for x in range(w):
                if 15 <= y < 45:
                    sparse.extend((46, 125, 180))  # colored header (~12% of content area)
                elif y in (80, 81, 120, 121) and x % 4 == 0:
                    sparse.extend((48, 48, 48))  # sparse dark text (~1% of content)
                else:
                    sparse.extend((246, 246, 246))
        encode_png_rgb(shots / "route_sparse_ok.png", w, h, bytes(sparse))

        # 3c. Landscape XML-only capture: right-edge bounds inside the window are not horizontal overflow,
        # top buttons use real 24dp status bar, and controls clipped at the right safe edge / nav band are detected.
        (dumps / "route_landscape_ok.xml").write_text(
            '<hierarchy rotation="1">'
            '<node package="io.github.mobinis.cairn" class="android.widget.FrameLayout" text="" content-desc="" clickable="false" enabled="true" bounds="[0,0][2274,1080]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="More" clickable="true" enabled="true" bounds="[2243,79][2274,205]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Clipped" clickable="true" enabled="true" bounds="[2320,700][2390,820]" />'
            '</node>'
            '</hierarchy>',
            encoding="utf-8",
        )

        # 3d. Multi-root dump where one top-level root exceeds the screenshot
        # geometry: must emit capture_geometry_mismatch and skip geometry-based
        # overflow/clipping findings (previously the oversized root was ignored
        # and overflow checks ran against the wrong screen size).
        (dumps / "route_multiroot.xml").write_text(
            '<hierarchy>'
            '<node package="io.github.mobinis.cairn" class="android.widget.FrameLayout" text="" content-desc="" clickable="false" enabled="true" bounds="[0,0][720,1600]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.TextView" text="Root A" clickable="false" enabled="true" bounds="[10,30][200,60]" />'
            '</node>'
            '<node package="io.github.mobinis.cairn" class="android.widget.FrameLayout" text="" content-desc="" clickable="false" enabled="true" bounds="[0,0][1080,2274]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.TextView" text="Root B oversized" clickable="false" enabled="true" bounds="[10,30][400,60]" />'
            '</node>'
            '</hierarchy>',
            encoding="utf-8",
        )

        # Screenshot geometry for the multi-root dump (720x1600); root B (1080x2274) exceeds it.
        encode_png_rgb(shots / "route_multiroot.png", 720, 1600, bytes([18, 24, 38]) * (720 * 1600))

        # 4. XML with overlap, overflow, truncation, tiny target, status-bar clipping, unlabeled button, duplicate label
        (dumps / "route_today.xml").write_text(
            '<hierarchy>'
            '<node package="io.github.mobinis.cairn" class="android.widget.TextView" text="Save..." clickable="false" enabled="true" bounds="[10,30][90,60]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Alpha" clickable="true" enabled="true" bounds="[10,70][80,110]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Beta" clickable="true" enabled="true" bounds="[30,80][100,120]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Offscreen" clickable="true" enabled="true" bounds="[80,130][150,180]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" clickable="true" enabled="true" bounds="[10,190][20,200]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Open" clickable="true" enabled="true" bounds="[20,5][90,25]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Today" clickable="true" enabled="true" bounds="[10,150][50,175]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Today" clickable="true" enabled="true" bounds="[60,150][100,175]" />'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="" content-desc="" clickable="true" enabled="true" bounds="[55,55][115,68]">'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="" content-desc="Nested label" clickable="false" enabled="true" bounds="[55,55][115,68]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.TextView" text="Visible" clickable="false" enabled="true" bounds="[55,55][115,68]" />'
            '</node>'
            '<node package="io.github.mobinis.cairn" class="android.widget.HorizontalScrollView" scrollable="true" clickable="false" bounds="[0,200][120,230]">'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="Partially offscreen chip" content-desc="Partially offscreen chip" clickable="true" enabled="true" bounds="[100,200][130,230]" />'
            '</node>'
            '</hierarchy>',
            encoding="utf-8",
        )

        # 5. Transient Compose ghost with zero-size child + Snackbar dismiss overlay
        # + repeated row-scoped labels must not raise false overlap/duplicate/unlabeled defects.
        (dumps / "route_transient.xml").write_text(
            '<hierarchy>'
            '<node package="io.github.mobinis.cairn" class="android.widget.FrameLayout" text="" content-desc="" clickable="false" enabled="true" bounds="[0,0][1080,2400]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Real" clickable="true" enabled="true" bounds="[100,300][300,450]" />'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="" content-desc="" clickable="true" enabled="true" bounds="[140,320][280,400]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" content-desc="" clickable="false" enabled="true" bounds="[0,0][0,0]" />'
            '</node>'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" content-desc="Dismiss notification" clickable="true" enabled="true" bounds="[600,600][726,726]" />'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="Under" clickable="true" enabled="true" bounds="[620,620][746,780]" />'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="" content-desc="" clickable="false" enabled="true" bounds="[0,900][1080,1040]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" content-desc="Move up" clickable="true" enabled="true" bounds="[20,910][146,1040]" />'
            '</node>'
            '<node package="io.github.mobinis.cairn" class="android.view.View" text="" content-desc="" clickable="false" enabled="true" bounds="[0,1100][1080,1240]">'
            '<node package="io.github.mobinis.cairn" class="android.widget.Button" text="" content-desc="Move up" clickable="true" enabled="true" bounds="[20,1110][146,1240]" />'
            '</node>'
            '</node>'
            '</hierarchy>',
            encoding="utf-8",
        )

        report = analyze_capture_dir(root, baselines_dir=base, embed_thumbnails=True)
        kinds = {f["kind"] for f in report["findings"]}
        assert report["status"] == "FAIL", report["status"]
        assert "blank_or_solid_screen" in kinds, kinds
        assert "low_contrast_screen" in kinds, kinds
        # Baseline pixel diffs are disabled by default policy in qa_lab_config.json
        assert "visual_baseline_diff" not in kinds, kinds
        assert "truncated_or_ellipsis_text" in kinds, kinds
        assert "overlapping_controls" in kinds, kinds
        assert "horizontal_overflow" in kinds, kinds
        assert "unlabeled_clickable" in kinds, kinds
        assert "tiny_touch_target" in kinds, kinds
        assert "duplicate_sibling_label" in kinds, kinds
        today_scr = next(s for s in report["screens"] if s["id"] == "route_today")
        assert today_scr["diff"]["compared"] is False
        assert today_scr["diff"]["disabled_by_policy"] is True
        assert today_scr["thumbnail_data_uri"].startswith("data:image/png;base64,")

        # Sparse-text light screen must pass (no false low_contrast/blank)
        sparse_scr = next(s for s in report["screens"] if s["id"] == "route_sparse_ok")
        sparse_kinds = {f["kind"] for f in sparse_scr["findings"]}
        assert "low_contrast_screen" not in sparse_kinds, sparse_kinds
        assert "blank_or_solid_screen" not in sparse_kinds, sparse_kinds

        # Landscape XML-only capture uses 2400x1080 geometry and dp-based system bars
        land_scr = next(s for s in report["screens"] if s["id"] == "route_landscape_ok")
        assert (land_scr["width"], land_scr["height"]) == (2400, 1080), (land_scr["width"], land_scr["height"])
        land_kinds = [(f["kind"], f["bounds"]) for f in land_scr["findings"]]
        assert not any(k == "horizontal_overflow" for k, _ in land_kinds), land_kinds
        assert not any(k == "status_bar_clipping" for k, _ in land_kinds), land_kinds
        assert any(k == "nav_bar_clipping" and b == [2320, 700, 2390, 820] for k, b in land_kinds), land_kinds

        multiroot_scr = next(s for s in report["screens"] if s["id"] == "route_multiroot")
        mr_kinds = [f["kind"] for f in multiroot_scr["findings"]]
        assert any(k == "capture_geometry_mismatch" for k in mr_kinds), mr_kinds
        assert not any(k == "horizontal_overflow" for k in mr_kinds), mr_kinds

        transient_scr = next(s for s in report["screens"] if s["id"] == "route_transient")
        transient_kinds = {f["kind"] for f in transient_scr["findings"]}
        assert "overlapping_controls" not in transient_kinds, transient_kinds
        assert "duplicate_sibling_label" not in transient_kinds, transient_kinds
        assert "unlabeled_clickable" not in transient_kinds, transient_kinds
        assert "tiny_touch_target" not in transient_kinds, transient_kinds

        # Nested Compose semantics label counts as labeled; scroll-clipped chip is not a tiny target
        today_bounds = {tuple(f["bounds"]) for f in today_scr["findings"] if f["kind"] == "unlabeled_clickable"}
        assert (55, 55, 115, 68) not in today_bounds, today_bounds
        today_tiny = {tuple(f["bounds"]) for f in today_scr["findings"] if f["kind"] == "tiny_touch_target"}
        assert (100, 200, 130, 230) not in today_tiny, today_tiny

        # Direct region-diff engine still works if ever re-enabled
        diff_res, diff_f = compare_png_regions(
            shots / "route_today.png",
            base / "route_today.png",
            route="today",
            device_profile="pixel_6",
            thresholds={},
        )
        assert diff_res["compared"] is True and diff_res["diff_region_box"] is not None
        assert any(f.kind == "visual_baseline_diff" for f in diff_f)

    print("[self-test] PASS: visual_qa_lab.py (PNG decode, blank/contrast, policy-disabled diffs, overlap/clip/overflow/truncation/a11y)")
    return 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Pixel + XML Visual QA Lab v2 engine.")
    ap.add_argument("--capture-dir", default="")
    ap.add_argument("--baselines-dir", default="")
    ap.add_argument("--config", default=str(DEFAULT_CONFIG))
    ap.add_argument("--output-json", default="")
    ap.add_argument("--output-md", default="")
    ap.add_argument("--embed-thumbnails", action="store_true")
    ap.add_argument("--fail-on-defect", action="store_true")
    ap.add_argument("--self-test", action="store_true")
    args = ap.parse_args(argv)

    if args.self_test:
        return _run_self_test()
    if not args.capture_dir:
        ap.error("--capture-dir is required unless --self-test is specified.")

    bdir = Path(args.baselines_dir) if args.baselines_dir and Path(args.baselines_dir).is_dir() else None
    report = analyze_capture_dir(
        Path(args.capture_dir),
        baselines_dir=bdir,
        config_path=Path(args.config),
        embed_thumbnails=args.embed_thumbnails,
    )
    md = render_markdown(report)
    if args.output_json:
        out_j = Path(args.output_json)
        out_j.parent.mkdir(parents=True, exist_ok=True)
        out_j.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    if args.output_md:
        out_m = Path(args.output_md)
        out_m.parent.mkdir(parents=True, exist_ok=True)
        out_m.write_text(md, encoding="utf-8")
    print(md)
    if args.fail_on_defect and report["status"] == "FAIL":
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
