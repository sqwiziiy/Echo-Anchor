#!/usr/bin/env python3
"""Attach the staged JAR and checksum to an existing GitHub Release, idempotently."""

import hashlib
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path


def main() -> None:
    repo = os.environ["GITHUB_REPOSITORY"]
    tag = os.environ["RELEASE_TAG"]
    token = os.environ["GITHUB_TOKEN"]
    jar_path = Path(os.environ["RELEASE_JAR"])
    files = [jar_path, jar_path.with_suffix(jar_path.suffix + ".sha256")]

    def request(url: str, method: str = "GET", body: bytes | None = None, content_type: str = "application/vnd.github+json", accept: str = "application/vnd.github+json"):
        headers = {
            "Accept": accept,
            "Authorization": f"Bearer {token}",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "EchoAnchor-release-automation",
        }
        if body is not None:
            headers["Content-Type"] = content_type
        req = urllib.request.Request(url, data=body, method=method, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=45) as response:
                return response.status, response.read(), response.headers
        except urllib.error.HTTPError as error:
            if error.code == 404:
                return 404, error.read(), error.headers
            raise RuntimeError(f"GitHub API request failed ({error.code}): {error.read(1200).decode(errors='replace')}") from error

    api = "https://api.github.com"
    status, data, _ = request(f"{api}/repos/{repo}/releases/tags/{urllib.parse.quote(tag, safe='')}")
    if status == 404:
        raise RuntimeError(f"published release for tag {tag} was not found")
    release = json.loads(data)
    if release.get("draft"):
        raise RuntimeError("refusing to attach assets to a draft release")
    if release.get("tag_name") != tag:
        raise RuntimeError("release tag mismatch")

    assets = release.get("assets", [])
    for path in files:
        payload = path.read_bytes()
        sha256 = hashlib.sha256(payload).hexdigest()
        existing = next((asset for asset in assets if asset["name"] == path.name), None)
        if existing:
            remote_digest = existing.get("digest") or ""
            if remote_digest == f"sha256:{sha256}":
                print(f"GitHub release asset already matches: {path.name}")
                continue
            if not remote_digest:
                _, remote_payload, _ = request(existing["url"], accept="application/octet-stream")
                remote_digest = "sha256:" + hashlib.sha256(remote_payload).hexdigest()
            if remote_digest != f"sha256:{sha256}":
                raise RuntimeError(f"release already has {path.name} with different bytes; refusing overwrite")
            print(f"GitHub release asset already matches: {path.name}")
            continue

        upload_url = release["upload_url"].split("{", 1)[0]
        url = upload_url + "?name=" + urllib.parse.quote(path.name)
        result_status, _, _ = request(url, "POST", payload, "application/octet-stream")
        if result_status not in (200, 201):
            raise RuntimeError(f"unexpected upload response {result_status} for {path.name}")
        print(f"Attached {path.name} (sha256:{sha256})")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"release asset upload failed: {error}", file=sys.stderr)
        raise SystemExit(1)
