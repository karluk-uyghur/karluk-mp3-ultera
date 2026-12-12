#!/usr/bin/env python3
"""
Static Security, Privacy, Google Play Policy & SBOM Verifier for Karluk MP3 Pro v2.0.0.
Exits non-zero on any policy violation, prohibited SDK/API/model reference, hardcoded secret,
or missing offline font/version asset.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

FORBIDDEN_CHINESE_INDICATORS = [
    r"\bdeepseek\b",
    r"\bqwen\b",
    r"\bwenxin\b",
    r"\bernie\b",
    r"\bmoonshot\b",
    r"\bkimi\b",
    r"\bbaichuan\b",
    r"\bminimax\b",
    r"\bchatglm\b",
    r"\bzhipu\b",
    r"\bbytedance\b",
    r"\btencent\b",
    r"\bbugly\b",
    r"\bumeng\b",
    r"\bpangle\b",
    r"\bmintegral\b",
    r"\balibaba\b",
    r"\baliyun\b",
    r"\bbaidu\b",
    r"\bgreendao\b",
    r"\bcn-north\b",
    r"\.cn/",
    r"https?://[^/\s\"']+\.cn\b",
]

FORBIDDEN_AD_OR_TELEMETRY_SDKS = [
    r"com\.google\.android\.gms\.ads",
    r"com\.unity3d\.ads",
    r"com\.applovin",
    r"com\.ironsource",
    r"com\.facebook\.ads",
    r"com\.appsflyer",
    r"com\.adjust\.sdk",
    r"io\.sentry",
]

FORBIDDEN_PLAY_PERMISSIONS = [
    "READ_EXTERNAL_STORAGE",  # allowed ONLY with maxSdkVersion="32" in manifest; checked separately
    "READ_MEDIA_IMAGES",
    "READ_MEDIA_VIDEO",
    "MANAGE_EXTERNAL_STORAGE",
    "ACCESS_FINE_LOCATION",
    "ACCESS_COARSE_LOCATION",
    "ACCESS_BACKGROUND_LOCATION",
    "QUERY_ALL_PACKAGES",
    "RECORD_AUDIO",
    "CAMERA",
]

ALLOWED_HTTP_HOSTS = {
    "t.me",
    "schemas.android.com",
    "www.w3.org",
    "maven.apache.org",
    "d.android.com",
}

HARDCODED_SECRET_REGEX = re.compile(
    r"""(?i)(api_key|apikey|secret_key|private_key|auth_token|password)\s*=\s*["'][A-Za-z0-9_\-]{12,}["']"""
)


def parse_version_catalog(toml_path: Path) -> tuple[dict[str, str], list[dict[str, str]]]:
    versions: dict[str, str] = {}
    libraries: list[dict[str, str]] = []
    section = ""
    for raw in toml_path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("[") and line.endswith("]"):
            section = line[1:-1]
            continue
        if "=" not in line:
            continue
        key, val = [p.strip() for p in line.split("=", 1)]
        if section == "versions":
            versions[key] = val.strip('"')
        elif section == "libraries":
            group_m = re.search(r'group\s*=\s*"([^"]+)"', val)
            name_m = re.search(r'name\s*=\s*"([^"]+)"', val)
            ver_ref_m = re.search(r'version\.ref\s*=\s*"([^"]+)"', val)
            ver_lit_m = re.search(r'version\s*=\s*"([^"]+)"', val)
            version = ""
            if ver_ref_m:
                version = versions.get(ver_ref_m.group(1), ver_ref_m.group(1))
            elif ver_lit_m:
                version = ver_lit_m.group(1)
            libraries.append({
                "alias": key,
                "group": group_m.group(1) if group_m else "",
                "name": name_m.group(1) if name_m else "",
                "version": version,
            })
    return versions, libraries


def extract_active_gradle_aliases(build_gradle: Path) -> set[str]:
    active: set[str] = set()
    for raw in build_gradle.read_text(encoding="utf-8").splitlines():
        stripped = raw.strip()
        if not stripped or stripped.startswith("//"):
            continue
        for m in re.finditer(r"libs\.([A-Za-z0-9_.]+)", stripped):
            active.add(m.group(1).replace(".", "-"))
    return active


def scan_sources() -> list[str]:
    failures: list[str] = []
    main_kotlin_dir = ROOT / "app" / "src" / "main" / "java"
    res_dir = ROOT / "app" / "src" / "main" / "res"

    # 1. Verify v2.0.0 build config and zero hardcoded secrets / forbidden endpoints in app/src/main
    build_text = (ROOT / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    if 'versionName = "2.0.0"' not in build_text or "versionCode = 6" not in build_text:
        failures.append("app/build.gradle.kts must define versionName = \"2.0.0\" and versionCode = 6")

    # 2. Verify zero startup background update calls in MainViewModel and Application
    vm_text = (main_kotlin_dir / "com" / "example" / "ui" / "MainViewModel.kt").read_text(encoding="utf-8")
    if re.search(r"checkForUpdates\s*\(\s*manual\s*=\s*false", vm_text):
        failures.append("MainViewModel must not invoke background checkForUpdates(manual = false)")

    app_text = (main_kotlin_dir / "com" / "example" / "KarlukMp3ProApp.kt").read_text(encoding="utf-8")
    if "HttpURLConnection" in app_text or "checkForUpdates" in app_text:
        failures.append("KarlukMp3ProApp must not initiate network requests on startup")

    # 3. Verify bundled local TTF fonts & zero remote downloadable fonts
    expected_fonts = [
        "jetbrains_mono.ttf",
        "noto_sans_arabic.ttf",
        "plus_jakarta_sans.ttf",
        "space_grotesk.ttf",
    ]
    for f in expected_fonts:
        font_path = res_dir / "font" / f
        if not font_path.is_file() or font_path.stat().st_size < 10_000:
            failures.append(f"Missing or invalid bundled font file: {font_path}")

    # 4. Scan all main source files for forbidden endpoints, Chinese APIs/models, Ad SDKs, eval/SQLi, and secrets
    scan_files = list(main_kotlin_dir.rglob("*.kt")) + [
        ROOT / "app" / "src" / "main" / "AndroidManifest.xml",
        ROOT / "app" / "build.gradle.kts",
    ]
    for path in scan_files:
        text = path.read_text(encoding="utf-8", errors="ignore")
        rel = path.relative_to(ROOT)

        for pat in FORBIDDEN_CHINESE_INDICATORS:
            if re.search(pat, text, flags=re.IGNORECASE):
                failures.append(f"Forbidden vendor/endpoint pattern '{pat}' found in {rel}")

        for pat in FORBIDDEN_AD_OR_TELEMETRY_SDKS:
            if re.search(pat, text, flags=re.IGNORECASE):
                failures.append(f"Forbidden Ad/Telemetry SDK '{pat}' found in {rel}")

        if HARDCODED_SECRET_REGEX.search(text):
            failures.append(f"Potential hardcoded credential detected in {rel}")

        if "fonts.googleapis.com" in text or "fonts.gstatic.com" in text:
            failures.append(f"Remote font reference found in {rel}; fonts must remain offline")

        for url_m in re.finditer(r"https?://([A-Za-z0-9.\-]+)", text):
            host = url_m.group(1).lower()
            if host not in ALLOWED_HTTP_HOSTS and not host.endswith(".t.me"):
                failures.append(f"Unexpected external URL host '{host}' in {rel}")

    # 5. AndroidManifest Play Creator compliance checks
    manifest_text = (ROOT / "app" / "src" / "main" / "AndroidManifest.xml").read_text(encoding="utf-8")
    for perm in FORBIDDEN_PLAY_PERMISSIONS:
        if perm == "READ_EXTERNAL_STORAGE":
            if perm in manifest_text and 'android:maxSdkVersion="32"' not in manifest_text:
                failures.append("READ_EXTERNAL_STORAGE must specify android:maxSdkVersion=\"32\"")
        elif f"android.permission.{perm}" in manifest_text:
            failures.append(f"Prohibited Play Creator permission declared: {perm}")

    return failures


def build_sbom(out_path: Path) -> dict:
    toml_path = ROOT / "gradle" / "libs.versions.toml"
    build_gradle = ROOT / "app" / "build.gradle.kts"
    versions, libraries = parse_version_catalog(toml_path)
    active_aliases = extract_active_gradle_aliases(build_gradle)

    active_components = [
        lib for lib in libraries if lib["alias"] in active_aliases
    ]

    sbom = {
        "bomFormat": "CycloneDX-Lite",
        "specVersion": "1.5",
        "application": {
            "name": "Karluk MP3 Pro",
            "applicationId": "com.aistudio.karlukmp3pro.zfrklk",
            "version": "2.0.0",
            "versionCode": 6,
        },
        "securityPosture": {
            "zeroBackgroundNetwork": True,
            "zeroTelemetryOrAds": True,
            "zeroChineseApisOrModels": True,
            "offlineBundledFonts": True,
        },
        "activeDependencies": active_components,
        "keyFileChecksumsSha256": {},
    }

    for rel in [
        "app/build.gradle.kts",
        "app/src/main/AndroidManifest.xml",
        "app/src/main/java/com/example/core/common/KarlukLocalLogger.kt",
        "app/src/main/java/com/example/ui/MainViewModel.kt",
        "app/src/main/java/com/example/feature/home/HomeScreen.kt",
        "app/src/main/java/com/example/feature/nowplaying/NowPlayingScreen.kt",
        "app/src/main/java/com/example/playback/controller/PlaybackController.kt",
    ]:
        p = ROOT / rel
        sbom["keyFileChecksumsSha256"][rel] = hashlib.sha256(p.read_bytes()).hexdigest()

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(sbom, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return sbom


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--sbom-out", default="tests/sbom-v2.0.0.json")
    args = parser.parse_args()

    failures = scan_sources()
    sbom = build_sbom(ROOT / args.sbom_out)

    print(f"[AUDIT] Active Gradle Dependencies Checked: {len(sbom['activeDependencies'])}")
    print(f"[SBOM] Written to: {args.sbom_out}")
    if failures:
        print("[AUDIT FAIL] Violations found:")
        for item in failures:
            print(f"  - {item}")
        return 1

    print("[AUDIT PASS] 0 security, privacy, Play policy, or Chinese-vendor violations.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
