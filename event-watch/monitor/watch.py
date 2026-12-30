#!/usr/bin/env python3
"""Fetch permitted public RSS/Atom feeds and log source-level discovery metadata.
This monitor deliberately does not extract or publish exact gathering times,
street addresses, coordinates, participant identities, or movement details.
"""
from __future__ import annotations
import datetime as dt
import hashlib
import json
import os
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "monitor" / "feeds.json"
OUT = ROOT / "data" / "feed_discoveries.json"
MAX_BYTES = 2_000_000
TIMEOUT = 20
HEADERS = {"User-Agent": "IranEventWatch/0.1 (+public-feed-monitor; contact: repository-maintainer)"}

def now():
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat()

def local_name(tag):
    return tag.rsplit("}", 1)[-1].lower()

def text_of(node, names):
    for child in node.iter():
        if local_name(child.tag) in names and child.text:
            return child.text.strip()
    return ""

def entries(root):
    found = []
    for node in root.iter():
        if local_name(node.tag) in ("item", "entry"):
            found.append(node)
    return found

def parse_date(value):
    if not value:
        return None
    try:
        from email.utils import parsedate_to_datetime
        parsed = parsedate_to_datetime(value)
        if parsed.tzinfo is None:
            parsed = parsed.replace(tzinfo=dt.timezone.utc)
        return parsed.astimezone(dt.timezone.utc).replace(microsecond=0).isoformat()
    except Exception:
        try:
            parsed = dt.datetime.fromisoformat(value.replace("Z", "+00:00"))
            if parsed.tzinfo is None:
                parsed = parsed.replace(tzinfo=dt.timezone.utc)
            return parsed.astimezone(dt.timezone.utc).replace(microsecond=0).isoformat()
        except Exception:
            return None

def fetch(url):
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=TIMEOUT) as response:
        data = response.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise ValueError("feed exceeds 2 MB limit")
    return ET.fromstring(data)

def main():
    config = json.loads(CONFIG.read_text(encoding="utf-8"))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    previous = json.loads(OUT.read_text(encoding="utf-8")) if OUT.exists() else {"items": []}
    by_id = {x["id"]: x for x in previous.get("items", [])}
    run_at = now()
    errors = []
    for feed in config.get("feeds", []):
        url = (feed.get("url") or "").strip()
        name = (feed.get("name") or "").strip()
        if not url.startswith("https://") or not name:
            errors.append({"source": name or "unnamed", "error": "Only named HTTPS feeds are accepted"})
            continue
        try:
            root = fetch(url)
            for item in entries(root):
                # RSS links are usually element text; Atom links are usually href attributes.
                link = ""
                for child in item:
                    if local_name(child.tag) == "link":
                        candidate = (child.attrib.get("href") or child.text or "").strip()
                        if candidate:
                            link = candidate
                            break
                if not link:
                    link = text_of(item, {"guid", "id"})
                if not link.startswith("https://"):
                    continue
                published = parse_date(text_of(item, {"pubdate", "published", "updated", "date"}))
                key = hashlib.sha256((name + "|" + link).encode("utf-8")).hexdigest()
                by_id.setdefault(key, {
                    "id": key,
                    "source": name,
                    "source_url": link,
                    "source_published_at": published,
                    "first_seen_at": run_at,
                    "category": "گزارش عمومی؛ نیازمند بررسی انسانی",
                    "review_status": "pending"
                })
        except Exception as exc:
            errors.append({"source": name, "error": str(exc)[:240]})
    result = {
        "generated_at": run_at,
        "monitor_status": "active" if config.get("feeds") else "waiting_for_feed_configuration",
        "feed_count": len(config.get("feeds", [])),
        "notice": "این خروجی فقط کشف لینک منبع است؛ زمان/مکان دقیق فراخوان، هویت افراد و جزئیات عملیاتی استخراج یا نمایش داده نمی‌شود.",
        "items": sorted(by_id.values(), key=lambda x: x.get("first_seen_at", ""), reverse=True),
        "errors": errors
    }
    OUT.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"feeds={len(config.get('feeds', []))} discoveries={len(by_id)} errors={len(errors)}")

if __name__ == "__main__":
    main()
