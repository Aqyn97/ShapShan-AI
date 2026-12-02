#!/usr/bin/env python3
"""Synthetic Open Library-shaped responses. For deterministic verification only."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs
import json
from pathlib import Path
MUSIC = json.loads(Path(__file__).with_name("music-fixtures.json").read_text())

WORK = {"key": "/works/OL1W", "title": "Fixture Book", "first_publish_date": "2001", "authors": [{"author": {"key": "/authors/OL2A"}}]}
EDITION = {"key": "/books/OL3M", "title": "Fixture Edition", "publish_date": "2002", "works": [{"key": "/works/OL1W"}], "languages": [{"key": "/languages/eng"}], "publishers": ["Synthetic Press"], "isbn_10": ["0306406152"], "isbn_13": ["9780306406157"]}
class Fixture(BaseHTTPRequestHandler):
    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path == "/ws/2/recording":
            query = parse_qs(parsed.query).get("query", [""])[0]
            if "empty" in query:
                result = {"count": 0, "recordings": []}
            elif "unavailable" in query:
                self.send_response(503); self.send_header("Retry-After", "1"); self.end_headers(); return
            else: result = MUSIC["search"]
        elif parsed.path == "/ws/2/recording/" + MUSIC["recording"]["id"]: result = MUSIC["recording"]
        elif parsed.path == "/ws/2/recording/" + MUSIC["cover"]["id"]: result = MUSIC["cover"]
        elif parsed.path == "/ws/2/release/" + MUSIC["release1"]["id"]: result = MUSIC["release1"]
        elif parsed.path == "/ws/2/release/" + MUSIC["release2"]["id"]: result = MUSIC["release2"]
        elif parsed.path == "/search.json":
            query = parse_qs(parsed.query)
            if query.get("title") == ["empty"]:
                result = {"numFound": 0, "docs": []}
            else:
                result = {"numFound": 1, "docs": [{"key": "/works/OL1W", "title": "Fixture Book", "author_name": ["Fixture Author"], "first_publish_year": 2001, "edition_count": 1}]}
        elif parsed.path == "/works/OL1W.json": result = WORK
        elif parsed.path == "/works/OL45804W.json": result = {"key":"/works/OL45804W","title":"AI Fixture Book"}
        elif parsed.path == "/authors/OL2A.json": result = {"key": "/authors/OL2A", "name": "Fixture Author"}
        elif parsed.path in ("/isbn/9780306406157.json", "/books/OL3M.json"): result = EDITION
        else:
            self.send_response(404); self.end_headers(); return
        payload = json.dumps(result).encode()
        self.send_response(200); self.send_header("Content-Type", "application/json"); self.send_header("Content-Length", str(len(payload))); self.end_headers(); self.wfile.write(payload)
    def log_message(self, *_): pass
if __name__ == "__main__": ThreadingHTTPServer(("127.0.0.1", 18082), Fixture).serve_forever()
