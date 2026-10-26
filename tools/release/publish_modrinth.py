#!/usr/bin/env python3
"""Create one unlisted Modrinth version, refusing public-state or hash mismatches."""

import hashlib
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

API = "https://api.modrinth.com/v2"


def api_request(url: str, token: str, method: str = "GET", data: bytes | None = None, content_type: str = "application/json"):
    headers = {"User-Agent": "sqwiziiy/echo-anchor/2.0.0-beta.5 (release automation)", "Authorization": token}
    if data is not None:
        headers["Content-Type"] = content_type
    request = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as error:
        body = error.read(1600).decode(errors="replace")
        if error.code == 404:
            return 404, body.encode()
        raise RuntimeError(f"Modrinth API request failed ({error.code}): {body}") from error


def main() -> None:
    project_id = os.environ.get("MODRINTH_PROJECT_ID", "").strip()
    token = os.environ.get("MODRINTH_TOKEN", "")
    if not project_id or not token:
        print("Modrinth upload skipped: MODRINTH_PROJECT_ID and MODRINTH_TOKEN are not both configured.")
        return
    tag = os.environ["RELEASE_TAG"]
    version = tag.removeprefix("v")
    jar = Path(os.environ["RELEASE_JAR"])
    payload = jar.read_bytes()
    sha512 = hashlib.sha512(payload).hexdigest()

    status, data = api_request(f"{API}/project/{urllib.parse.quote(project_id, safe='')}", token)
    if status != 200:
        raise RuntimeError("configured Modrinth project could not be read")
    project = json.loads(data)
    if project.get("status") != "unlisted":
        raise RuntimeError("Modrinth project is not unlisted; refusing to publish or change its visibility")

    lookup = f"{API}/project/{urllib.parse.quote(project_id, safe='')}/version/{urllib.parse.quote(version, safe='')}"
    status, data = api_request(lookup, token)
    if status == 200:
        existing = json.loads(data)
        hashes = [file.get("hashes", {}).get("sha512") for file in existing.get("files", [])]
        if sha512 in hashes:
            print(f"Modrinth already has identical version {version}; skipping duplicate upload.")
            return
        raise RuntimeError(f"Modrinth version {version} already exists with different bytes; refusing replacement")

    metadata = {
        "name": f"Echo Anchor {version}",
        "version_number": version,
        "changelog": f"See https://github.com/sqwiziiy/echo-anchor/releases/tag/{tag}",
        "dependencies": [{"project_id": "P7dR8mSH", "dependency_type": "required"}],
        "game_versions": ["26.3"],
        "version_type": "beta" if "-" in version else "release",
        "loaders": ["fabric"],
        "featured": False,
        "status": "unlisted",
        "requested_status": "unlisted",
        "project_id": project_id,
        "file_parts": ["primary"],
        "primary_file": "primary",
        "environment": "client_and_server",
    }
    boundary = "----EchoAnchor" + uuid.uuid4().hex
    chunks = []

    def field(name: str, content_type: str, body: bytes, filename: str | None = None) -> None:
        disposition = f'form-data; name="{name}"'
        if filename:
            disposition += f'; filename="{filename}"'
        chunks.extend((f"--{boundary}\r\nContent-Disposition: {disposition}\r\nContent-Type: {content_type}\r\n\r\n".encode(), body, b"\r\n"))

    field("data", "application/json", json.dumps(metadata, separators=(",", ":")).encode())
    field("primary", "application/java-archive", payload, jar.name)
    chunks.append(f"--{boundary}--\r\n".encode())
    status, result = api_request(f"{API}/version", token, "POST", b"".join(chunks), f"multipart/form-data; boundary={boundary}")
    if status != 200:
        raise RuntimeError(f"Modrinth rejected unlisted version creation: {result[:1200].decode(errors='replace')}")
    created = json.loads(result)
    if created.get("status") != "unlisted" or created.get("version_number") != version:
        raise RuntimeError("Modrinth did not confirm the requested unlisted version")
    print(f"Created unlisted Modrinth version {version}: https://modrinth.com/mod/{project_id}/version/{created['id']}")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Modrinth upload failed: {error}", file=sys.stderr)
        raise SystemExit(1)
