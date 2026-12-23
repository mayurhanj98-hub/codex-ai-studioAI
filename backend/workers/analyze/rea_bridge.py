"""Bridge to REA — https://github.com/morluto/rea (MIT).

REA ("Reverse Engineer Anything") is a Node CLI + MCP server. It runs inside
the analysis worker container, never on the phone: it needs Node 22+ and a JVM
(jadx / apktool) to do anything useful.

Why we use it
-------------
Our own `apk_reader.py` covers manifest + permissions + tech detection with
aapt2 and jadx. REA adds the pieces we would otherwise hand-roll badly:

  * APK signature verification (v1/v2/v3, cert digests, in-process, no device)
  * jadx-backed Java/Kotlin probe with structured evidence
  * apktool decode with a stable output contract
  * Android manifest component details (activities/services/receivers/providers)
  * native inventory (.so / ABI) and mapping-file handling

Command names verified against the repo docs (v7.0.0)
-----------------------------------------------------
  rea inspect-apk-signature <apk>      -> docs/apk-signature.md
  rea inspect-artifact app <apk>       -> docs examples
  rea decompile ...                    -> docs examples
  rea doctor --json                    -> docs examples

The CLI does evolve. `capabilities()` runs `rea --help` style probing and
tells you which verbs this installed build actually exposes, so the worker
degrades instead of crashing.
"""

from __future__ import annotations

import json
import shutil
import subprocess
from dataclasses import dataclass
from pathlib import Path

REA_BIN = "rea"
DEFAULT_TIMEOUT = 600


class ReaUnavailable(RuntimeError):
    """REA is not installed in this container."""


@dataclass
class ReaResult:
    ok: bool
    data: dict | None = None
    error: str | None = None
    raw: str = ""


def is_available() -> bool:
    return shutil.which(REA_BIN) is not None


def version() -> str | None:
    if not is_available():
        return None
    try:
        out = subprocess.run(
            [REA_BIN, "--version"], capture_output=True, text=True, timeout=30, check=False
        )
        return (out.stdout or out.stderr).strip().splitlines()[0] if out.stdout or out.stderr else None
    except (subprocess.TimeoutExpired, OSError):
        return None


def _run(args: list[str], timeout: int = DEFAULT_TIMEOUT) -> ReaResult:
    """Run a rea subcommand with --json and parse it. Never raises on failure."""
    if not is_available():
        return ReaResult(ok=False, error="rea not installed in this worker image")

    cmd = [REA_BIN, *args, "--json"]
    try:
        proc = subprocess.run(
            cmd, capture_output=True, text=True, timeout=timeout, check=False
        )
    except subprocess.TimeoutExpired:
        return ReaResult(ok=False, error=f"timeout after {timeout}s: {' '.join(args)}")
    except OSError as exc:
        return ReaResult(ok=False, error=f"spawn failed: {exc}")

    raw = (proc.stdout or "").strip()
    if not raw:
        return ReaResult(ok=False, error=(proc.stderr or "no output").strip()[:400], raw="")

    try:
        data = json.loads(raw)
    except json.JSONDecodeError:
        # Some verbs stream NDJSON; keep the last complete object.
        data = None
        for line in reversed(raw.splitlines()):
            line = line.strip()
            if line.startswith("{"):
                try:
                    data = json.loads(line)
                    break
                except json.JSONDecodeError:
                    continue
        if data is None:
            return ReaResult(ok=False, error="output was not JSON", raw=raw[:400])

    if proc.returncode != 0:
        return ReaResult(ok=False, data=data, error=(proc.stderr or "").strip()[:400], raw=raw)
    return ReaResult(ok=True, data=data, raw=raw)


def apk_signature(apk: Path) -> ReaResult:
    """Who signed this APK, under which schemes, do the digests match."""
    return _run(["inspect-apk-signature", str(apk)])


def inspect_app(apk: Path) -> ReaResult:
    """Manifest components, permissions, native inventory."""
    return _run(["inspect-artifact", "app", str(apk)])


def decompile(apk: Path, out_dir: Path) -> ReaResult:
    """apktool/jadx decode with REA's output contract.

    NOTE: `decompile` takes more flags in v7 than we use here. Run
    `rea decompile --help` in the image once and pin the flags you need —
    this call is intentionally minimal so it keeps working across versions.
    """
    out_dir.mkdir(parents=True, exist_ok=True)
    return _run(["decompile", str(apk), "--output", str(out_dir)])


def capabilities() -> dict:
    """What this installed REA build can actually do."""
    if not is_available():
        return {"available": False, "version": None, "commands": []}

    commands: list[str] = []
    try:
        proc = subprocess.run(
            [REA_BIN, "--help"], capture_output=True, text=True, timeout=30, check=False
        )
        text = (proc.stdout or "") + (proc.stderr or "")
        for line in text.splitlines():
            line = line.strip()
            if line and not line.startswith("-") and len(line.split()) <= 3:
                commands.append(line.split()[0])
    except (subprocess.TimeoutExpired, OSError):
        pass

    return {
        "available": True,
        "version": version(),
        "commands": sorted(set(commands))[:80],
    }


def merge_into_report(report: dict, apk: Path) -> dict:
    """Add REA evidence to our own report, keeping the verified/inferred split."""
    verified = report.setdefault("confidence", {}).setdefault("verified", 0)

    sig = apk_signature(apk)
    if sig.ok and sig.data:
        report["signature"] = sig.data
        verified += 1
    else:
        report.setdefault("warnings", []).append(
            {"code": "REA_SIGNATURE_UNAVAILABLE", "severity": "info", "detail": sig.error}
        )

    app = inspect_app(apk)
    if app.ok and app.data:
        report["reaApp"] = app.data
        verified += 1
    else:
        report.setdefault("warnings", []).append(
            {"code": "REA_INSPECT_UNAVAILABLE", "severity": "info", "detail": app.error}
        )

    report["confidence"]["verified"] = verified
    report["engine"] = report.get("engine", {})
    report["engine"]["rea"] = version()
    return report


if __name__ == "__main__":
    import sys

    print(json.dumps(capabilities(), indent=2))
    if len(sys.argv) > 1:
        print(json.dumps(merge_into_report({}, Path(sys.argv[1])), indent=2)[:2000])
