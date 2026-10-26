#!/usr/bin/env python3
"""Validate a release tag against project metadata and the single staged runtime JAR."""

import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def fail(message: str) -> "NoReturn":
    print(f"release validation failed: {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--tag", required=True)
    parser.add_argument("--prerelease", required=True, choices=("true", "false"))
    parser.add_argument("--commit")
    args = parser.parse_args()

    properties = {}
    for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if line and not line.lstrip().startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            properties[key.strip()] = value.strip()
    version = properties.get("mod_version")
    if not version or not re.fullmatch(r"\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?", version):
        fail("mod_version is missing or malformed")
    if args.tag != f"v{version}":
        fail(f"tag {args.tag!r} does not match v{version}")
    if args.commit:
        checked_out = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
        if checked_out != args.commit:
            fail("checked-out tag commit does not match the release event commit")
    if ("-" in version) != (args.prerelease == "true"):
        fail("GitHub Release prerelease flag does not match the semantic version")
    if properties.get("minecraft_version") != "26.3":
        fail("Minecraft target must be exactly 26.3 for this release")

    jar_name = f"EchoAnchor-{version}+mc26.3-fabric.jar"
    jar_path = ROOT / "dist" / jar_name
    candidates = sorted((ROOT / "dist").glob("*.jar"))
    if candidates != [jar_path] or not jar_path.is_file():
        fail("dist must contain exactly the current runtime JAR and no other top-level JAR")

    try:
        with zipfile.ZipFile(jar_path) as jar:
            bad_member = jar.testzip()
            if bad_member:
                fail(f"invalid archive member: {bad_member}")
            if any("mcpfabric" in name.lower() or name.startswith("test-artifacts/") for name in jar.namelist()):
                fail("test-only files leaked into the runtime JAR")
            manifest = json.loads(jar.read("fabric.mod.json"))
    except (OSError, zipfile.BadZipFile, KeyError, json.JSONDecodeError) as error:
        fail(f"cannot inspect staged JAR: {error}")
    expected = {
        "id": "echo_anchor",
        "version": version,
        "license": "GPL-3.0-only",
        "environment": "*",
    }
    for key, value in expected.items():
        if manifest.get(key) != value:
            fail(f"fabric.mod.json {key} must be {value!r}")
    dependencies = manifest.get("depends", {})
    if dependencies.get("minecraft") != "26.3" or dependencies.get("java") != ">=25":
        fail("JAR must declare Minecraft 26.3 and Java >=25")
    if dependencies.get("fabric-api") != "0.165.0+26.3":
        fail("JAR must retain required Fabric API 0.165.0+26.3")
    if any("jei" in name.lower() or "mcpfabric" in name.lower() for name in jar.namelist()):
        fail("test-only integration payload found in the runtime JAR")

    digest = hashlib.sha256(jar_path.read_bytes()).hexdigest()
    checksum_path = jar_path.with_suffix(jar_path.suffix + ".sha256")
    checksum_path.write_text(f"{digest}  {jar_name}\n", encoding="ascii")
    output = os.environ.get("GITHUB_OUTPUT")
    if output:
        with open(output, "a", encoding="utf-8") as stream:
            stream.write(f"jar={jar_path}\nname={jar_name}\nsha256={digest}\n")
    print(f"Validated {jar_name} ({jar_path.stat().st_size} bytes), SHA-256 {digest}")


if __name__ == "__main__":
    main()
