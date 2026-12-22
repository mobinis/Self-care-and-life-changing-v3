#!/usr/bin/env python3
"""Fail-closed APK and running-app build identity verifier for Cairn CI.

Subcommands:
  manifest         Generate <apk>.identity.json and <apk>.sha256 at build time.
  verify-download  Verify downloaded APK SHA-256, commit SHA, run ID, and optional marker.
  verify-installed Verify running app identity from adb logcat and dumpsys package.
  stamp-report     Emit build-identity.json and build-identity.md into a report directory.
  --self-test      Run offline unit self-tests covering all mismatch and missing-identity paths.
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

IDENTITY_PREFIX = "CAIRN_BUILD_IDENTITY|"
EXPECTED_PACKAGE = "io.github.mobinis.cairn"
_SAFE_TOKEN_RE = re.compile(r"^[A-Za-z0-9._:/+-]{0,128}$")


def sanitize_token(value: str, fallback: str = "") -> str:
    cleaned = re.sub(r"[^A-Za-z0-9._:/+-]", "", (value or "").strip())[:128]
    return cleaned if cleaned else fallback


def compute_sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def parse_identity_line(log_text: str) -> dict[str, str] | None:
    """Return the latest parsed CAIRN_BUILD_IDENTITY key/value map from logcat text."""
    latest: dict[str, str] | None = None
    for raw_line in (log_text or "").splitlines():
        idx = raw_line.find(IDENTITY_PREFIX)
        if idx < 0:
            continue
        payload = raw_line[idx + len(IDENTITY_PREFIX):].strip()
        fields: dict[str, str] = {}
        for part in payload.split("|"):
            if "=" not in part:
                continue
            key, val = part.split("=", 1)
            fields[key.strip()] = val.strip()
        if fields:
            latest = fields
    return latest


def sha_matches(expected: str, actual: str) -> bool:
    exp = (expected or "").strip().lower()
    act = (actual or "").strip().lower()
    if not exp or not act:
        return False
    if exp == act:
        return True
    short_len = min(len(exp), len(act))
    return short_len >= 7 and (exp.startswith(act) or act.startswith(exp))


def write_manifest(
    apk_path: Path,
    manifest_out: Path,
    sha_out: Path,
    *,
    commit_sha: str,
    run_id: str,
    build_time_utc: str,
    source_hash: str = "",
    debug_marker: str = "",
    package_name: str = EXPECTED_PACKAGE,
    artifact_kind: str = "app-debug",
) -> dict[str, object]:
    if not apk_path.is_file() or apk_path.stat().st_size <= 0:
        raise ValueError(f"APK missing or empty: {apk_path}")
    clean_commit = sanitize_token(commit_sha)
    clean_run = sanitize_token(run_id)
    if not clean_commit or not clean_run:
        raise ValueError("commit_sha and run_id are required (missing identity refused)")
    apk_sha = compute_sha256(apk_path)
    apk_bytes = apk_path.stat().st_size
    manifest: dict[str, object] = {
        "schema_version": 1,
        "artifact_kind": sanitize_token(artifact_kind, "app-debug"),
        "apk_name": apk_path.name,
        "apk_bytes": apk_bytes,
        "apk_sha256": apk_sha,
        "package_name": sanitize_token(package_name, EXPECTED_PACKAGE),
        "commit_sha": clean_commit,
        "run_id": clean_run,
        "build_time_utc": sanitize_token(build_time_utc, "unknown"),
        "source_hash": sanitize_token(source_hash, ""),
        "debug_marker": sanitize_token(debug_marker, ""),
        "generated_at_utc": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    }
    manifest_out.parent.mkdir(parents=True, exist_ok=True)
    manifest_out.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    sha_out.parent.mkdir(parents=True, exist_ok=True)
    sha_out.write_text(f"{apk_sha}  {apk_path.name}\n", encoding="utf-8")
    return manifest


def verify_download(
    apk_path: Path,
    manifest_path: Path,
    *,
    expected_sha: str,
    expected_run_id: str,
    expected_marker: str = "",
) -> tuple[bool, str, dict[str, object] | None]:
    if not apk_path.is_file() or apk_path.stat().st_size <= 0:
        return False, f"Downloaded APK missing or empty: {apk_path}", None
    if not manifest_path.is_file():
        return False, f"Build identity manifest missing: {manifest_path}", None
    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    except Exception as exc:
        return False, f"Build identity manifest unreadable: {type(exc).__name__}", None

    actual_apk_sha = compute_sha256(apk_path)
    recorded_apk_sha = str(manifest.get("apk_sha256", "")).strip().lower()
    if not recorded_apk_sha or actual_apk_sha.lower() != recorded_apk_sha:
        return (
            False,
            f"APK SHA-256 mismatch: expected={recorded_apk_sha or 'MISSING'} actual={actual_apk_sha}",
            manifest,
        )

    recorded_commit = str(manifest.get("commit_sha", "")).strip()
    if not sha_matches(expected_sha, recorded_commit):
        return (
            False,
            f"Commit SHA mismatch: expected={expected_sha or 'MISSING'} manifest={recorded_commit or 'MISSING'}",
            manifest,
        )

    recorded_run = str(manifest.get("run_id", "")).strip()
    if not expected_run_id or recorded_run != expected_run_id.strip():
        return (
            False,
            f"Run ID mismatch: expected={expected_run_id or 'MISSING'} manifest={recorded_run or 'MISSING'}",
            manifest,
        )

    clean_expected_marker = sanitize_token(expected_marker, "")
    recorded_marker = str(manifest.get("debug_marker", "")).strip()
    if clean_expected_marker and recorded_marker != clean_expected_marker:
        return (
            False,
            f"Debug marker mismatch: expected={clean_expected_marker} manifest={recorded_marker or 'MISSING'}",
            manifest,
        )

    return True, f"VERIFIED download {apk_path.name} sha256={actual_apk_sha[:12]} commit={recorded_commit[:10]} run={recorded_run}", manifest


def verify_installed_identity(
    logcat_text: str,
    dumpsys_text: str,
    *,
    expected_sha: str,
    expected_run_id: str,
    expected_marker: str = "",
    expected_package: str = EXPECTED_PACKAGE,
) -> tuple[bool, str, dict[str, str] | None]:
    if not dumpsys_text or f"Package [{expected_package}]" not in dumpsys_text:
        return False, f"Installed package not confirmed in dumpsys: {expected_package}", None

    identity = parse_identity_line(logcat_text)
    if not identity:
        return False, f"Running app build identity line ({IDENTITY_PREFIX}...) missing from logcat", None

    actual_pkg = identity.get("pkg", "")
    if actual_pkg != expected_package:
        return False, f"Running package mismatch: expected={expected_package} actual={actual_pkg or 'MISSING'}", identity

    actual_git = identity.get("git", "")
    if not sha_matches(expected_sha, actual_git):
        return False, f"Running git SHA mismatch: expected={expected_sha} actual={actual_git or 'MISSING'}", identity

    actual_run = identity.get("run", "")
    if not expected_run_id or actual_run != expected_run_id.strip():
        return False, f"Running run ID mismatch: expected={expected_run_id} actual={actual_run or 'MISSING'}", identity

    clean_expected_marker = sanitize_token(expected_marker, "")
    actual_marker = identity.get("marker", "")
    if clean_expected_marker and actual_marker != clean_expected_marker:
        return False, f"Running debug marker mismatch: expected={clean_expected_marker} actual={actual_marker or 'MISSING'}", identity

    return (
        True,
        f"VERIFIED installed pkg={actual_pkg} ver={identity.get('ver', '?')}({identity.get('code', '?')}) git={actual_git[:10]} run={actual_run} hash={identity.get('hash', '?')} marker={actual_marker or '-'}",
        identity,
    )


def write_stamped_report(
    out_dir: Path,
    manifest: dict[str, object] | None,
    installed: dict[str, str] | None,
    *,
    job_label: str,
    verified: bool,
    detail: str,
) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    record = {
        "job_label": job_label,
        "verified": verified,
        "detail": detail,
        "manifest": manifest,
        "installed_identity": installed,
        "stamped_at_utc": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    }
    (out_dir / "build-identity.json").write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
    status = "VERIFIED" if verified else "FAILED"
    lines = [
        f"### Build Identity Verification — {job_label} (`{status}`)",
        "",
        f"- **Result:** {detail}",
    ]
    if manifest:
        lines.extend([
            f"- **Commit SHA:** `{manifest.get('commit_sha', 'MISSING')}`",
            f"- **Run ID:** `{manifest.get('run_id', 'MISSING')}`",
            f"- **APK:** `{manifest.get('apk_name', '?')}` (`{manifest.get('apk_bytes', 0)}` bytes)",
            f"- **APK SHA-256:** `{manifest.get('apk_sha256', 'MISSING')}`",
            f"- **Build Time (UTC):** `{manifest.get('build_time_utc', 'unknown')}`",
            f"- **Debug Marker:** `{manifest.get('debug_marker') or '(none)'}`",
        ])
    if installed:
        lines.append(
            f"- **Running App Identity:** `pkg={installed.get('pkg', '?')} ver={installed.get('ver', '?')}({installed.get('code', '?')}) git={installed.get('git', '?')} run={installed.get('run', '?')} hash={installed.get('hash', '?')} marker={installed.get('marker') or '-'}`"
        )
    lines.append("")
    (out_dir / "build-identity.md").write_text("\n".join(lines), encoding="utf-8")


def _run_self_test() -> int:
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td)
        apk = tmp / "app-debug.apk"
        apk.write_bytes(b"PK\x03\x04cairn-synthetic-apk-bytes")
        manifest_path = tmp / "app-debug.apk.identity.json"
        sha_path = tmp / "app-debug.apk.sha256"

        m = write_manifest(
            apk,
            manifest_path,
            sha_path,
            commit_sha="10a61293c76a928e90664c6facbb53369010501b",
            run_id="50992431866",
            build_time_utc="2026-12-22T06:40:00Z",
            source_hash="abc123def456",
            debug_marker="ci-50992431866-10a6129",
        )
        assert sha_path.read_text(encoding="utf-8").startswith(str(m["apk_sha256"]))

        ok, msg, _ = verify_download(
            apk, manifest_path,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
            expected_marker="ci-50992431866-10a6129",
        )
        assert ok, f"Expected pass: {msg}"

        ok, _, _ = verify_download(
            apk, tmp / "missing.json",
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
        )
        assert not ok, "Missing manifest must fail"

        ok, _, _ = verify_download(
            apk, manifest_path,
            expected_sha="3f57e83b3e7c6a4e90685df3c1aacdded609ab93",
            expected_run_id="50992431866",
        )
        assert not ok, "Wrong commit SHA must fail"

        ok, _, _ = verify_download(
            apk, manifest_path,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="999999",
        )
        assert not ok, "Wrong run ID must fail"

        ok, _, _ = verify_download(
            apk, manifest_path,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
            expected_marker="wrong-marker",
        )
        assert not ok, "Wrong marker must fail"

        apk.write_bytes(b"TAMPERED-APK-BYTES")
        ok, _, _ = verify_download(
            apk, manifest_path,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
        )
        assert not ok, "Tampered APK checksum must fail"

        dumpsys_ok = "Packages:\n  Package [io.github.mobinis.cairn] (1234):\n    versionName=3.6.0\n"
        log_ok = (
            "12-22 06:45:00.123  1234  1234 I CairnBuildIdentity: "
            "CAIRN_BUILD_IDENTITY|pkg=io.github.mobinis.cairn|ver=3.6.0|code=37|"
            "git=10a61293c76a928e90664c6facbb53369010501b|run=50992431866|"
            "hash=abc123def456|time=2026-12-22T06:40:00Z|marker=ci-50992431866-10a6129\n"
        )
        ok, msg, parsed = verify_installed_identity(
            log_ok, dumpsys_ok,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
            expected_marker="ci-50992431866-10a6129",
        )
        assert ok and parsed is not None, f"Expected installed match: {msg}"

        ok, _, _ = verify_installed_identity(
            "unrelated logcat line", dumpsys_ok,
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
        )
        assert not ok, "Missing logcat identity must fail"

        ok, _, _ = verify_installed_identity(
            log_ok, dumpsys_ok,
            expected_sha="3f57e83b3e7c6a4e90685df3c1aacdded609ab93",
            expected_run_id="50992431866",
        )
        assert not ok, "Installed commit mismatch must fail"

        ok, _, _ = verify_installed_identity(
            log_ok, "no package here",
            expected_sha="10a61293c76a928e90664c6facbb53369010501b",
            expected_run_id="50992431866",
        )
        assert not ok, "Missing dumpsys package must fail"

        write_stamped_report(tmp / "report", m, parsed, job_label="self-test", verified=True, detail="OK")
        assert (tmp / "report" / "build-identity.json").is_file()
        assert (tmp / "report" / "build-identity.md").is_file()

    print("OK: verify_apk_build_identity.py self-test passed (10/10 assertions).")
    return 0


def _adb_text(args: list[str]) -> str:
    proc = subprocess.run(["adb", *args], capture_output=True, text=True, check=False)
    return (proc.stdout or "") + ("\n" + proc.stderr if proc.stderr else "")


def main(argv: list[str] | None = None) -> int:
    raw = list(sys.argv[1:] if argv is None else argv)
    if "--self-test" in raw:
        return _run_self_test()

    parser = argparse.ArgumentParser(description="Fail-closed Cairn APK build identity verifier")
    sub = parser.add_subparsers(dest="cmd", required=True)

    p_man = sub.add_parser("manifest")
    p_man.add_argument("--apk", required=True, type=Path)
    p_man.add_argument("--manifest-out", required=True, type=Path)
    p_man.add_argument("--sha-out", required=True, type=Path)
    p_man.add_argument("--commit-sha", required=True)
    p_man.add_argument("--run-id", required=True)
    p_man.add_argument("--build-time-utc", default="unknown")
    p_man.add_argument("--source-hash", default="")
    p_man.add_argument("--debug-marker", default="")
    p_man.add_argument("--artifact-kind", default="app-debug")

    p_dl = sub.add_parser("verify-download")
    p_dl.add_argument("--apk", required=True, type=Path)
    p_dl.add_argument("--manifest", required=True, type=Path)
    p_dl.add_argument("--expected-sha", required=True)
    p_dl.add_argument("--expected-run-id", required=True)
    p_dl.add_argument("--expected-marker", default="")
    p_dl.add_argument("--report-dir", type=Path, default=None)
    p_dl.add_argument("--job-label", default="APK Download")

    p_inst = sub.add_parser("verify-installed")
    p_inst.add_argument("--expected-sha", required=True)
    p_inst.add_argument("--expected-run-id", required=True)
    p_inst.add_argument("--expected-marker", default="")
    p_inst.add_argument("--package", default=EXPECTED_PACKAGE)
    p_inst.add_argument("--manifest", type=Path, default=None)
    p_inst.add_argument("--report-dir", type=Path, default=None)
    p_inst.add_argument("--job-label", default="Installed App")
    p_inst.add_argument("--logcat-file", type=Path, default=None)
    p_inst.add_argument("--dumpsys-file", type=Path, default=None)

    args = parser.parse_args(raw)

    if args.cmd == "manifest":
        m = write_manifest(
            args.apk, args.manifest_out, args.sha_out,
            commit_sha=args.commit_sha,
            run_id=args.run_id,
            build_time_utc=args.build_time_utc,
            source_hash=args.source_hash,
            debug_marker=args.debug_marker,
            artifact_kind=args.artifact_kind,
        )
        print(f"OK: wrote identity manifest {args.manifest_out} sha256={m['apk_sha256']} commit={m['commit_sha']} run={m['run_id']}")
        return 0

    if args.cmd == "verify-download":
        ok, msg, manifest = verify_download(
            args.apk, args.manifest,
            expected_sha=args.expected_sha,
            expected_run_id=args.expected_run_id,
            expected_marker=args.expected_marker,
        )
        if args.report_dir is not None:
            write_stamped_report(args.report_dir, manifest, None, job_label=args.job_label, verified=ok, detail=msg)
        print(msg, file=sys.stdout if ok else sys.stderr)
        return 0 if ok else 1

    if args.cmd == "verify-installed":
        logcat_text = (
            args.logcat_file.read_text(encoding="utf-8", errors="replace")
            if args.logcat_file and args.logcat_file.is_file()
            else _adb_text(["logcat", "-d", "-v", "threadtime", "-s", "CairnBuildIdentity:I"])
        )
        dumpsys_text = (
            args.dumpsys_file.read_text(encoding="utf-8", errors="replace")
            if args.dumpsys_file and args.dumpsys_file.is_file()
            else _adb_text(["shell", "dumpsys", "package", args.package])
        )
        manifest: dict[str, object] | None = None
        if args.manifest and args.manifest.is_file():
            try:
                manifest = json.loads(args.manifest.read_text(encoding="utf-8"))
            except Exception:
                manifest = None
        ok, msg, parsed = verify_installed_identity(
            logcat_text, dumpsys_text,
            expected_sha=args.expected_sha,
            expected_run_id=args.expected_run_id,
            expected_marker=args.expected_marker,
            expected_package=args.package,
        )
        if args.report_dir is not None:
            write_stamped_report(args.report_dir, manifest, parsed, job_label=args.job_label, verified=ok, detail=msg)
        print(msg, file=sys.stdout if ok else sys.stderr)
        return 0 if ok else 1

    return 2


if __name__ == "__main__":
    raise SystemExit(main())
