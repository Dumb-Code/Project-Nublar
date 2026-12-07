"""Check reference records and optionally probe their public links."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from http.client import HTTPException
import json
from pathlib import Path
import subprocess
import tempfile
import time
from urllib.error import HTTPError
from urllib.parse import urlsplit
from urllib.request import Request, urlopen

from records import ROOT, is_youtube, read_records

CACHE = ROOT / ".cache/anim-refs/url_status.json"


def probe(url):
    try:
        if is_youtube(urlsplit(url).hostname or ""):
            result = subprocess.run(
                ["yt-dlp", "--simulate", "--no-playlist", "--quiet", "--no-warnings", "--", url],
                capture_output=True, text=True, errors="replace", timeout=45)
            if result.returncode:
                return " ".join(result.stderr.splitlines()) or f"yt-dlp exited {result.returncode}"
        else:
            headers = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                                     "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36"}
            for method in ("HEAD", "GET"):
                try:
                    with urlopen(Request(url, headers=headers, method=method), timeout=12):
                        break
                except HTTPError as exc:
                    exc.close()
                    if method == "GET":
                        raise
        return ""
    except (OSError, HTTPException, ValueError, subprocess.TimeoutExpired) as exc:
        return " ".join(str(exc).splitlines())


def check_urls(urls, path=CACHE):
    try:
        cache = json.loads(path.read_text(encoding="utf-8"))
    except (FileNotFoundError, ValueError):
        cache = {}
    now = time.time()
    pending = [url for url in sorted(urls) if now - cache.get(url, {}).get("at", 0) >= 86400]
    with ThreadPoolExecutor(max_workers=3) as pool:
        for url, error in zip(pending, pool.map(probe, pending)):
            cache[url] = {"at": now, "error": error}
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(mode="w", dir=path.parent, encoding="utf-8", delete=False) as temp:
        json.dump(cache, temp, indent=2, sort_keys=True)
    Path(temp.name).replace(path)
    return {url: cache[url]["error"] for url in urls if cache[url]["error"]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--urls", action="store_true")
    args = parser.parse_args()
    urls = set()
    records, faults = read_records(urls=urls)
    if args.urls:
        for url, error in sorted(check_urls(urls).items()):
            faults.append(f"{url}: {error}")
    for fault in faults:
        print(fault)
    summary = f"{len(records)} valid records, {len(faults)} faults"
    if args.urls:
        summary += f", {len(urls)} unique URLs checked (including cached results)"
    print(summary)
    return int(bool(faults))


if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    raise SystemExit(main())
