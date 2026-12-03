#!/usr/bin/env python3
"""Publish the release JAR as an unlisted version on a configured Modrinth project."""

import hashlib
import json
import os
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

api = "https://api.modrinth.com/v2"
project_id = os.environ.get("MODRINTH_PROJECT_ID", "").strip()
token = os.environ.get("MODRINTH_TOKEN", "")
if not project_id and not token:
    print("Modrinth upload skipped: set both MODRINTH_PROJECT_ID and MODRINTH_TOKEN.")
    raise SystemExit(0)
if not project_id:
    raise SystemExit("MODRINTH_TOKEN configured but MODRINTH_PROJECT_ID missing; set the ID or slug of your existing unlisted Modrinth project")
if not token:
    raise SystemExit("MODRINTH_PROJECT_ID configured but MODRINTH_TOKEN missing; set the VERSION_CREATE-scoped token as an Actions secret")

tag = os.environ["RELEASE_TAG"]
version = tag.removeprefix("v")
jar = Path(os.environ["RELEASE_JAR"])
payload = jar.read_bytes()
sha512 = hashlib.sha512(payload).hexdigest()


def request(url, method="GET", data=None, content_type="application/json"):
    headers = {
        "User-Agent": "sqwiziiy/Echo-Anchor/release-automation",
        "Authorization": token,
    }
    if data is not None:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=60) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as error:
        if error.code == 404:
            return 404, error.read()
        raise RuntimeError(f"Modrinth API request failed ({error.code})") from error


status, data = request(f"{api}/project/{urllib.parse.quote(project_id, safe='')}")
if status != 200:
    raise SystemExit("configured Modrinth project could not be read")
project = json.loads(data)
project_status = project.get("status", "unknown")
if project_status == "unlisted":
    # An already-approved unlisted project can receive an unlisted version.
    version_status = "unlisted"
elif project_status in ("draft", "processing", "private"):
    # New projects may not be published yet. Upload the JAR as a draft version,
    # leaving project visibility, approval and moderation completely untouched.
    version_status = "draft"
    print(f"Modrinth project status is {project_status}; creating a draft version (not publicly available).")
else:
    raise SystemExit(
        f"Modrinth project status is {project_status!r}; expected draft, processing, private, "
        "or unlisted. No version uploaded or visibility changed."
    )
actual_project_id = project.get("id")
if not actual_project_id:
    raise SystemExit("Modrinth API returned no canonical project ID")

version_url = f"{api}/project/{urllib.parse.quote(project_id, safe='')}/version/{urllib.parse.quote(version, safe='')}"
status, data = request(version_url)
if status == 200:
    existing = json.loads(data)
    hashes = [file.get("hashes", {}).get("sha512") for file in existing.get("files", [])]
    if sha512 in hashes:
        print(f"Modrinth already has identical version {version}; skipping duplicate upload.")
        raise SystemExit(0)
    raise SystemExit(f"Modrinth version {version} exists with different bytes; refusing replacement")

metadata = {
    "name": f"Echo Anchor {version}",
    "version_number": version,
    "changelog": f"See https://github.com/sqwiziiy/Echo-Anchor/releases/tag/{tag}",
    "dependencies": [{"project_id": "P7dR8mSH", "dependency_type": "required"}],
    "game_versions": ["26.3"],
    "version_type": "beta" if "-" in version else "release",
    "loaders": ["fabric"],
    "featured": False,
    "status": version_status,
    "requested_status": version_status,
    "project_id": actual_project_id,
    "file_parts": ["primary"],
    "primary_file": "primary",
    "environment": "client_and_server",
}
boundary = "----EchoAnchor" + uuid.uuid4().hex
chunks = []


def field(name, content_type, body, filename=None):
    disposition = f'form-data; name="{name}"'
    if filename:
        disposition += f'; filename="{filename}"'
    chunks.extend((
        f"--{boundary}\r\nContent-Disposition: {disposition}\r\nContent-Type: {content_type}\r\n\r\n".encode(),
        body,
        b"\r\n",
    ))


field("data", "application/json", json.dumps(metadata, separators=(",", ":")).encode())
field("primary", "application/java-archive", payload, jar.name)
chunks.append(f"--{boundary}--\r\n".encode())
status, data = request(f"{api}/version", "POST", b"".join(chunks), f"multipart/form-data; boundary={boundary}")
if status != 200:
    raise SystemExit("Modrinth rejected unlisted version creation")
created = json.loads(data)
if created.get("status") != version_status or created.get("version_number") != version:
    raise SystemExit(f"Modrinth did not confirm requested {version_status} version")
print(f"Created {version_status} Modrinth version {version}. Project remains {project_status}.")
