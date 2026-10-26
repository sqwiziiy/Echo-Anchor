#!/usr/bin/env python3
"""Validate release metadata and the single production JAR built by Gradle."""

import hashlib
import json
import os
import re
import subprocess
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
properties = {}
for line in (root / "gradle.properties").read_text(encoding="utf-8").splitlines():
    if line and not line.lstrip().startswith("#") and "=" in line:
        key, value = line.split("=", 1)
        properties[key.strip()] = value.strip()

version = properties.get("mod_version", "")
tag = os.environ["RELEASE_TAG"]
prerelease = os.environ["RELEASE_PRERELEASE"]
release_commit = os.environ["RELEASE_COMMIT"]
if not re.fullmatch(r"\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?", version):
    raise SystemExit("mod_version is missing or malformed")
if tag != f"v{version}":
    raise SystemExit(f"release tag {tag!r} does not match v{version}")
if ("-" in version) != (prerelease == "true"):
    raise SystemExit("GitHub Release prerelease flag does not match the semantic version")
if properties.get("minecraft_version") != "26.3":
    raise SystemExit("Minecraft target must be exactly 26.3 for this release")
if subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=root, text=True).strip() != release_commit:
    raise SystemExit("checked-out tag commit does not match the release event commit")

jar_name = f"EchoAnchor-{version}+mc26.3-fabric.jar"
jar_path = root / "dist" / jar_name
candidates = sorted((root / "dist").glob("*.jar"))
if candidates != [jar_path] or not jar_path.is_file():
    raise SystemExit("dist must contain exactly the current production JAR")

try:
    with zipfile.ZipFile(jar_path) as archive:
        bad_member = archive.testzip()
        if bad_member:
            raise SystemExit(f"invalid archive member: {bad_member}")
        names = archive.namelist()
        if any("mcpfabric" in name.lower() or name.startswith("test-artifacts/") for name in names):
            raise SystemExit("test-only files leaked into the runtime JAR")
        manifest = json.loads(archive.read("fabric.mod.json"))
        expected = {
            "id": "echo_anchor",
            "version": version,
            "license": "GPL-3.0-only",
            "environment": "*",
        }
        for key, value in expected.items():
            if manifest.get(key) != value:
                raise SystemExit(f"fabric.mod.json {key} must be {value!r}")
        dependencies = manifest.get("depends", {})
        if dependencies.get("minecraft") != "26.3" or dependencies.get("java") != ">=25":
            raise SystemExit("JAR must declare Minecraft 26.3 and Java >=25")
        if dependencies.get("fabric-api") != "0.165.0+26.3":
            raise SystemExit("JAR must declare Fabric API 0.165.0+26.3")
        if any("jei" in name.lower() or "mcpfabric" in name.lower() for name in names):
            raise SystemExit("test-only integration payload found in the runtime JAR")
except (OSError, zipfile.BadZipFile, KeyError, json.JSONDecodeError) as error:
    raise SystemExit(f"cannot inspect staged JAR: {error}") from error

digest = hashlib.sha256(jar_path.read_bytes()).hexdigest()
jar_path.with_suffix(jar_path.suffix + ".sha256").write_text(f"{digest}  {jar_name}\n", encoding="ascii")
with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
    output.write(f"jar={jar_path}\nname={jar_name}\nsha256={digest}\n")
print(f"Validated {jar_name} ({jar_path.stat().st_size} bytes), SHA-256 {digest}")
