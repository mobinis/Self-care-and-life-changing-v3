#!/usr/bin/env python3
"""Deterministic integrity check for installed Android agent skills and check-in docs.

This script verifies file presence, YAML frontmatter, license retention, absence of
pack wrapper artifacts, and local Markdown links. It does NOT execute AI agent skills.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SKILLS_ROOT = ROOT / ".agents" / "skills"

EXPECTED_SKILLS = [
    "android/skills/devtools/android-cli/SKILL.md",
    "android/skills/jetpack-compose/adaptive/SKILL.md",
    "android/skills/performance/r8-analyzer/SKILL.md",
    "android/skills/system/edge-to-edge/SKILL.md",
    "android/skills/testing/testing-setup/SKILL.md",
    "chrisbanes/skills/skills/compose-component-design/SKILL.md",
    "chrisbanes/skills/skills/compose-focus-navigation/SKILL.md",
    "chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md",
    "chrisbanes/skills/skills/simplify-changes/SKILL.md",
    "liuyi0808/android-review/skills/security-audit/SKILL.md",
    "skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md",
    "skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md",
    "cairn/coroutines-stateflow-safety/SKILL.md",
    "cairn/compose-performance-stability/SKILL.md",
    "cairn/mobile-ai-agent-harness/SKILL.md",
    "cairn/defensive-security-bug-hunt/SKILL.md",
]

EXPECTED_LICENSES = [
    "android/skills/LICENSE.txt",
    "chrisbanes/skills/LICENSE",
    "liuyi0808/android-review/LICENSE",
    "skydoves/android-testing-skills/LICENSE",
]

REQUIRED_DOCS = [
    ROOT / "AGENTS.md",
    SKILLS_ROOT / "README.md",
    ROOT / ".github" / "pull_request_template.md",
]

MD_LINK_RE = re.compile(r"\[[^\]]+\]\(([^)]+)\)")


def check_no_wrapper(path: Path, text: str, errors: list[str]) -> None:
    rel = path.relative_to(ROOT)
    if "<!-- BEGIN_FILE" in text or "<!-- END_FILE" in text:
        errors.append(f"{rel}: contains pack BEGIN_FILE/END_FILE marker")
    if text.startswith("## File:"):
        errors.append(f"{rel}: starts with pack wrapper heading '## File:'")
    if text.startswith("Source: https://raw.githubusercontent.com/"):
        errors.append(f"{rel}: starts with pack wrapper 'Source:' label")


def check_frontmatter(path: Path, text: str, errors: list[str]) -> None:
    rel = path.relative_to(ROOT)
    if not text.startswith("---\n"):
        errors.append(f"{rel}: missing opening YAML frontmatter delimiter '---'")
        return
    end_idx = text.find("\n---\n", 4)
    if end_idx == -1:
        errors.append(f"{rel}: missing closing YAML frontmatter delimiter '---'")
        return
    fm = text[4:end_idx]
    if not re.search(r"^name:\s*\S+", fm, re.M):
        errors.append(f"{rel}: missing 'name:' field in YAML frontmatter")
    if not re.search(r"^description:\s*\S+", fm, re.M):
        errors.append(f"{rel}: missing 'description:' field in YAML frontmatter")


def check_local_links(doc_path: Path, errors: list[str]) -> None:
    text = doc_path.read_text(encoding="utf-8")
    for raw_target in MD_LINK_RE.findall(text):
        target = raw_target.strip().split("#", 1)[0]
        if not target or target.startswith(("http://", "https://", "mailto:")):
            continue
        resolved = (doc_path.parent / target).resolve()
        if not resolved.exists():
            errors.append(
                f"{doc_path.relative_to(ROOT)}: broken local link '{raw_target}'"
            )


def main() -> int:
    errors: list[str] = []

    for rel in EXPECTED_SKILLS:
        path = SKILLS_ROOT / rel
        if not path.is_file():
            errors.append(f"Missing skill file: .agents/skills/{rel}")
            continue
        text = path.read_text(encoding="utf-8")
        if not text.strip():
            errors.append(f"Empty skill file: .agents/skills/{rel}")
            continue
        check_no_wrapper(path, text, errors)
        check_frontmatter(path, text, errors)

    for rel in EXPECTED_LICENSES:
        path = SKILLS_ROOT / rel
        if not path.is_file():
            errors.append(f"Missing license file: .agents/skills/{rel}")
            continue
        text = path.read_text(encoding="utf-8")
        if len(text.strip()) < 200:
            errors.append(f"License file unexpectedly short: .agents/skills/{rel}")
            continue
        check_no_wrapper(path, text, errors)

    for doc in REQUIRED_DOCS:
        if not doc.is_file():
            errors.append(f"Missing required doc: {doc.relative_to(ROOT)}")
            continue
        check_local_links(doc, errors)

    if errors:
        print("Agent skills integrity check FAILED:", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        return 1

    print(
        f"OK: verified {len(EXPECTED_SKILLS)} skill files, "
        f"{len(EXPECTED_LICENSES)} license files, and {len(REQUIRED_DOCS)} workflow docs."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
