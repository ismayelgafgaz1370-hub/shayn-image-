#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ASSET_DIR="$ROOT/app/src/main/assets/knowledge-books"
MANIFEST="$ROOT/knowledge/open_knowledge_sources.json"

mkdir -p "$ASSET_DIR"
python3 - "$MANIFEST" "$ASSET_DIR" <<'PY'
import json, os, sys, urllib.request, hashlib

manifest, out = sys.argv[1], sys.argv[2]
with open(manifest, encoding="utf-8") as f:
    sources = json.load(f)

for item in sources:
    path = os.path.join(out, item["file"])
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path) and os.path.getsize(path) > 1024:
        print("exists:", item["title"])
        continue
    print("downloading:", item["title"])
    req = urllib.request.Request(item["url"], headers={"User-Agent": "ShaynKnowledgeBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=180) as r, open(path, "wb") as w:
        while True:
            chunk = r.read(1024 * 1024)
            if not chunk:
                break
            w.write(chunk)
    size = os.path.getsize(path)
    if size < 1024:
        raise RuntimeError(f"Downloaded file is unexpectedly small: {item['title']} ({size} bytes)")
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    print("ok:", item["title"], size, h.hexdigest())
PY
