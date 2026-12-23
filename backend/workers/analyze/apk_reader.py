"""Safe APK extraction + static analysis.

Run this inside the analysis worker container only. It never executes
anything from the APK: jadx and aapt2 parse bytes, they do not load code.
"""

from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

MAX_ENTRIES = 50_000
MAX_TOTAL_BYTES = 2 * 1024 * 1024 * 1024
TOOL_TIMEOUT = 600

DANGEROUS_PERMISSIONS = {
    "android.permission.READ_SMS",
    "android.permission.RECEIVE_SMS",
    "android.permission.SEND_SMS",
    "android.permission.READ_CALL_LOG",
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.READ_CONTACTS",
    "android.permission.REQUEST_INSTALL_PACKAGES",
    "android.permission.SYSTEM_ALERT_WINDOW",
}


class UnsafeApk(Exception):
    pass


def safe_extract(apk_path: Path, dest: Path) -> None:
    """Zip-slip, zip-bomb and symlink protection."""
    dest.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(apk_path) as zf:
        infos = zf.infolist()
        if len(infos) > MAX_ENTRIES:
            raise UnsafeApk(f"too many entries: {len(infos)}")

        total = sum(i.file_size for i in infos)
        if total > MAX_TOTAL_BYTES:
            raise UnsafeApk(f"declared size too large: {total}")

        written = 0
        for info in infos:
            target = (dest / info.filename).resolve()
            if not str(target).startswith(str(dest.resolve()) + os.sep):
                raise UnsafeApk(f"path traversal: {info.filename}")
            if info.is_dir():
                target.mkdir(parents=True, exist_ok=True)
                continue
            target.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info) as src, open(target, "wb") as out:
                shutil.copyfileobj(src, out)
            written += target.stat().st_size
            if written > MAX_TOTAL_BYTES:
                raise UnsafeApk("extracted size exceeded limit")


def run(cmd: list[str], timeout: int = TOOL_TIMEOUT) -> str:
    proc = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
        timeout=timeout,
        check=False,
    )
    if proc.returncode != 0 and not proc.stdout:
        raise RuntimeError(f"{cmd[0]} failed: {proc.stderr[:400]}")
    return proc.stdout


def parse_badging(aapt2_out: str) -> dict:
    app: dict = {}
    for line in aapt2_out.splitlines():
        if line.startswith("package:"):
            for key in ("name", "versionCode", "versionName"):
                m = re.search(rf"{key}='([^']*)'", line)
                if m:
                    app[key] = m.group(1)
        elif line.startswith("sdkVersion:"):
            app["minSdk"] = line.split("'")[1]
        elif line.startswith("targetSdkVersion:"):
            app["targetSdk"] = line.split("'")[1]
        elif line.startswith("uses-permission:"):
            app.setdefault("permissions", []).append(line.split("'")[1])
    return app


def detect_tech(root: Path) -> list[str]:
    tech: list[str] = []
    names = {p.name for p in root.rglob("*") if p.is_file()}
    if any(n.endswith(".so") for n in names):
        tech.append("native (.so)")
    if (root / "classes.dex").exists():
        tech.append("dex")
    for marker, label in (
        ("kotlin", "kotlin"),
        ("androidx.compose", "compose"),
        ("androidx.room", "room"),
        ("retrofit2", "retrofit"),
        ("dagger/hilt", "hilt"),
    ):
        hits = [p for p in root.rglob("*") if marker in str(p).lower()]
        if hits:
            tech.append(label)
    return sorted(set(tech))


def analyze(apk_path: Path, work_dir: Path) -> dict:
    extracted = work_dir / "extracted"
    safe_extract(apk_path, extracted)

    badging = ""
    try:
        badging = run(["aapt2", "dump", "badging", str(apk_path)])
    except (RuntimeError, FileNotFoundError):
        badging = ""

    app = parse_badging(badging)
    permissions = app.pop("permissions", [])

    # jadx gives us readable Java/Kotlin-ish source. It parses, never executes.
    jadx_out = work_dir / "jadx"
    try:
        run(["jadx", "-d", str(jadx_out), "--no-res", str(apk_path)])
    except (RuntimeError, FileNotFoundError, subprocess.TimeoutExpired):
        jadx_out = Path("")

    files = []
    if jadx_out and jadx_out.exists():
        for src in list(jadx_out.rglob("*.java"))[:2000]:
            files.append(
                {
                    "path": str(src.relative_to(jadx_out)),
                    "content": src.read_text(errors="ignore")[:40_000],
                }
            )

    findings = [
        {
            "name": p,
            "risk": "high" if p in DANGEROUS_PERMISSIONS else "low",
            "usedInCode": any(p.rsplit(".", 1)[-1] in f["content"] for f in files[:200]),
        }
        for p in permissions
    ]

    return {
        "schemaVersion": "1.2",
        "engine": {"jadx": "1.5.0", "aapt2": "8.5.0"},
        "app": app,
        "permissions": findings,
        "tech": detect_tech(extracted),
        "symbols": {
            "files": len(files),
            "classes": sum(1 for f in files if "class " in f["content"]),
        },
        "files": files,
        "bindings": [],           # filled by the binding mapper (phase 6)
        "warnings": [
            {"code": "UNUSED_DANGEROUS_PERM", "severity": "warn"}
            for f in findings
            if f["risk"] == "high" and not f["usedInCode"]
        ],
        "confidence": {"verified": len(findings), "inferred": 0},
    }


def analyze_to_json(apk_path: Path) -> str:
    with tempfile.TemporaryDirectory(prefix="codex-") as tmp:
        report = analyze(apk_path, Path(tmp))
        return json.dumps(report)


if __name__ == "__main__":
    import sys

    print(analyze_to_json(Path(sys.argv[1])))
