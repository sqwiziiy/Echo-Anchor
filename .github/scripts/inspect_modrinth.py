#!/usr/bin/env python3
"""Read-only diagnostic of a Modrinth project and a known version.
No uploads, changes, tokens or download URLs in output.
"""
import json
import os
import urllib.error
import urllib.parse
import urllib.request

project = os.environ.get("MODRINTH_PROJECT_ID", "").strip()
token = os.environ.get("MODRINTH_TOKEN", "")
tag = os.environ.get("RELEASE_TAG", "v2.0.0-beta.5").strip()
if not project or not token:
    raise SystemExit("Set MODRINTH_PROJECT_ID (Actions variable) and MODRINTH_TOKEN (Actions secret)")
if not tag.startswith("v"):
    raise SystemExit("Expected version tag beginning with v")
version = tag[1:]


def fetch(path):
    req = urllib.request.Request(
        "https://api.modrinth.com" + path,
        headers={
            "User-Agent": "sqwiziiy/Echo-Anchor/diagnostics",
            "Authorization": token,
        },
        method="GET",
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            return resp.status, json.loads(resp.read())
    except urllib.error.HTTPError as error:
        # Never output the exception body or request headers, which may contain secrets.
        return error.code, None


status, p = fetch("/v2/project/" + urllib.parse.quote(project, safe=""))
if status != 200 or not isinstance(p, dict):
    raise SystemExit(f"Cannot read configured Modrinth project: HTTP {status}; check project ID and token access")

pid = p.get("id")
slug = p.get("slug")
print("Project:")
print("  ID:", pid)
print("  slug:", slug)
print("  title:", p.get("title"))
print("  project status:", p.get("status"))
print("  project.versions IDs count:", len(p.get("versions") or []))
print("  URL to compare with your screenshot: https://modrinth.com/project/" + str(slug))

for api in ("v2", "v3"):
    path = "/" + api + "/project/" + urllib.parse.quote(str(pid), safe="") + "/version"
    st, versions = fetch(path)
    if st != 200 or not isinstance(versions, list):
        print(f"{api} version list: HTTP {st} (no data)")
        continue
    print(f"{api} version list count: {len(versions)}")
    for v in versions:
        if v.get("version_number") == version or len(versions) <= 5:
            print("  -", v.get("version_number"), "ID:", v.get("id"), "status:", v.get("status"))

st, v = fetch("/v2/project/" + urllib.parse.quote(str(pid), safe="") + "/version/" + urllib.parse.quote(version, safe=""))
if st == 200 and isinstance(v, dict):
    print("Exact version-number lookup: FOUND")
    print("  version:", v.get("version_number"))
    print("  ID:", v.get("id"))
    print("  status:", v.get("status"))
    print("  project ID:", v.get("project_id"))
    print("  attached file count:", len(v.get("files") or []))
    for f in v.get("files") or []:
        print("  file:", f.get("filename"), "size:", f.get("size"), "primary:", f.get("primary"))
    if v.get("project_id") != pid:
        raise SystemExit("ERROR: version belongs to a different project than configured")
    print("  owner-only version URL to try: https://modrinth.com/project/" + str(slug) + "/version/" + str(v.get("id")))
else:
    print("Exact version-number lookup: HTTP", st, "(unavailable or not found)")
    print("A successful create log alone is not enough: inspect this mismatch before uploading again.")
    raise SystemExit(1)
