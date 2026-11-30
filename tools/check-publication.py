#!/usr/bin/env python3
"""Offline checks on tracked publication files; never prints matched values."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
FILES = subprocess.check_output(
    ["git", "ls-files", "-z"], cwd=ROOT
).decode().split("\0")[:-1]
errors = []


def fail(path, reason):
    errors.append(f"{path}: {reason}")


patterns = {
    "private key": r"-----BEGIN (?:[A-Z]+ )?PRIVATE KEY-----",
    "service token": r"\b(?:gh[pousr]_[A-Za-z0-9_]{20,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[A-Z0-9]{16}|xox[baprs]-[A-Za-z0-9-]{20,})",
    "embedded URL credentials": r"https?://[^\s/]+:[^\s/]+@",
    "private network address": r"\b(?:192\.168\.\d{1,3}\.\d{1,3}|10\.\d{1,3}\.\d{1,3}\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01])\.\d{1,3}\.\d{1,3})\b",
    "personal filesystem path": r"/(?:home|Users)/[A-Za-z0-9_-]+/",
}
for name in FILES:
    p = Path(name)
    if (p.suffix.lower() in {".apk", ".aab", ".jks", ".keystore", ".pem", ".p12", ".sqlite", ".sqlite3", ".db", ".log"}
            or p.name in {"local.properties", "secrets.properties", ".env", "users.json", "sessions.json"}
            or any(part in {".toolchains", ".gradle", "build", "artifacts", "backups", "uploads", ".forgejo"} for part in p.parts)):
        fail(name, "private or generated file")
    data = (ROOT / p).read_bytes()
    try:
        value = data.decode("utf-8")
    except UnicodeDecodeError:
        if p.suffix not in {".ttf", ".png", ".jar"}:
            fail(name, "unreviewed binary type")
        continue
    for label, pattern in patterns.items():
        if re.search(pattern, value):
            fail(name, label)
    # Validate relative links and image sources in the authored Markdown.
    if p.suffix == ".md":
        links = re.findall(r"!?\[[^\]]*\]\(([^ )]+)(?: [^)]*)?\)", value)
        links += re.findall(r'(?:src|href)="([^"]+)"', value)
        for target in links:
            if urlsplit(target).scheme or target.startswith("#"):
                continue
            destination = (ROOT / p.parent / unquote(target.split("#")[0])).resolve()
            if not destination.is_relative_to(ROOT) or not destination.exists():
                fail(name, "broken or external filesystem link")

gradle = (ROOT / "app/build.gradle.kts").read_text()
config = (ROOT / "app/src/main/java/com/cherry/focusgate/FocusGateConfig.kt").read_text()
if ('?: "https://focusgate.invalid"' not in gradle
        or '?: "academic-example-not-a-secret"' not in gradle
        or 'else ".academic"' not in gradle
        or "System.getenv" in gradle
        or "BuildConfig.FOCUSGATE_API_BASE" not in config):
    fail("app/build.gradle.kts", "unsafe academic defaults")

for item in json.loads((ROOT / "third_party/fonts/provenance.json").read_text()):
    if hashlib.sha256((ROOT / item["file"]).read_bytes()).hexdigest() != item["sha256"]:
        fail(item["file"], "font differs from reviewed upstream binary")
    for suffix in ("OFL.txt", "COPYRIGHT.txt"):
        relative = Path("third_party/fonts") / f'{item["family"]}-{suffix}'
        packaged = ROOT / "app/src/main/assets/licenses" / relative.name
        if not packaged.exists() or packaged.read_bytes() != (ROOT / relative).read_bytes():
            fail(str(relative), "font notice not packaged with app")

wrapper = json.loads((ROOT / "third_party/gradle/provenance.json").read_text())
if hashlib.sha256((ROOT / wrapper["file"]).read_bytes()).hexdigest() != wrapper["sha256"]:
    fail(wrapper["file"], "wrapper differs from reviewed official checksum")

if errors:
    print("Publication checks: FAIL")
    print("\n".join(errors))
    sys.exit(1)
print(f"Publication checks: PASS ({len(FILES)} tracked files; patterns, exclusions, defaults, fonts, local links)")
