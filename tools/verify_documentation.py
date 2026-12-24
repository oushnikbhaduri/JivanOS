#!/usr/bin/env python3
"""Checks the structure of JivanOS documentation. Uses only the standard library.

It checks relative links, Change Record registration, walkthrough attribution and document
versions. It cannot prove that a change was authorized or that a document is correct.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).parents[1]).resolve()
GOVERNED = ("architecture", "decisions", "development", "modules", "reviews", "runbooks", "templates")
UNVERSIONED = {"INDEX.md", "changelog.md"}
METADATA = ("Document Focus", "Authority", "Current Version", "Last Updated", "Associated CR", "Status")
ATTRIBUTION = (
    "Human Requester / Directing Developer",
    "Identity Verification Source",
    "AI Agent / Tool",
    "Implementation Responsibility",
    "Human Reviewer",
    "Acceptance Authority",
)
NEEDS_WALKTHROUGH = {"implemented", "tested", "reviewed", "closed"}

errors: list[str] = []


def fail(path: Path, message: str) -> None:
    errors.append(f"{path.relative_to(ROOT)}: {message}")


def field(text: str, name: str) -> str | None:
    found = re.search(rf"^[>-]\s*\*\*{re.escape(name)}:\*\*[ \t]*(.*?)\s*$", text, re.MULTILINE)
    return found.group(1).strip("` ") if found else None


def check_links(path: Path, text: str) -> None:
    prose = re.sub(r"```.*?```", "", text, flags=re.DOTALL)
    for target in re.findall(r"\[[^\]]+\]\(([^)\s]+)\)", prose):
        if target.startswith("file:"):
            fail(path, f"link points to one computer: {target}")
        elif not re.match(r"[a-z]+:|#", target) and not (path.parent / target.split("#")[0]).exists():
            fail(path, f"broken link: {target}")


def check_imports(path: Path, text: str) -> None:
    for target in re.findall(r"^@(\S+)$", text, re.MULTILINE):
        if not (path.parent / target).is_file():
            fail(path, f"imported file is missing: {target}")


def check_version(path: Path, text: str) -> None:
    for name in METADATA:
        if not field(text, name):
            fail(path, f"missing metadata: {name}")
    history = text.rpartition("## Revision History")[2] if "## Revision History" in text else ""
    rows = re.findall(r"^\|\s*`(v\d+\.\d+\.\d+)`\s*\|\s*(\d{4}-\d\d-\d\d)", history, re.MULTILINE)
    if not rows:
        fail(path, "missing Revision History")
    elif rows[-1] != (field(text, "Current Version"), field(text, "Last Updated")):
        fail(path, "metadata does not match the last Revision History row")


def check_change_records() -> None:
    index = ROOT / "docs/changes/INDEX.md"
    indexed = {}
    for line in index.read_text(encoding="utf-8").splitlines():
        found = re.match(r"\|\s*\[(CR-\d{4}-\d{4})\]", line)
        if found:
            indexed[found.group(1)] = [cell.strip() for cell in line.strip("|").split("|")][4]
    files = {path.name[:12]: path for path in index.parent.glob("CR-*.md")}
    for missing in indexed.keys() - files.keys():
        fail(index, f"{missing} has no file")
    for change_id, path in sorted(files.items()):
        text = path.read_text(encoding="utf-8")
        status = field(text, "Status")
        if field(text, "Change ID") != change_id:
            fail(path, "Change ID does not match the file name")
        if indexed.get(change_id) != status:
            fail(path, f"status is {status!r}, but the index says {indexed.get(change_id)!r}")
        if (status or "").lower() in NEEDS_WALKTHROUGH and "](" not in (field(text, "Walkthrough") or ""):
            fail(path, f"status {status!r} needs a walkthrough link")


def main() -> int:
    skipped = {".git", ".gradle", "build", "node_modules"}
    documents = [p for p in ROOT.rglob("*.md") if not skipped & set(p.relative_to(ROOT).parts)]
    for path in documents:
        text = path.read_text(encoding="utf-8")
        parts = path.relative_to(ROOT).parts
        check_links(path, text)
        check_imports(path, text)
        is_governed = parts == ("sad.md",) or (parts[0] == "docs" and parts[1] in GOVERNED)
        if is_governed and path.name not in UNVERSIONED:
            check_version(path, text)
        if parts[:2] == ("docs", "walkthroughs"):
            for name in ATTRIBUTION:
                if not field(text, name):
                    fail(path, f"missing attribution: {name}")
    check_change_records()

    for error in sorted(errors):
        print(f"ERROR {error}")
    print(f"Checked {len(documents)} documents: {len(errors)} errors")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
