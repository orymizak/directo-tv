#!/usr/bin/env python3
"""Comprueba los streams de una lista M3U (misma lógica que StreamChecker.java)."""
import concurrent.futures as cf, re, sys, urllib.request, urllib.parse, json, ssl

UA = "Mozilla/5.0 (Linux; Android TV) IPTV-TV/1.0"
ctx = ssl.create_default_context()

def get(url, headers, limit=65536, rng=False):
    h = {"User-Agent": headers.get("User-Agent", UA)}
    if "Referer" in headers: h["Referer"] = headers["Referer"]
    if rng: h["Range"] = "bytes=0-2047"
    req = urllib.request.Request(url, headers=h)
    with urllib.request.urlopen(req, timeout=8, context=ctx) as r:
        return r.status, r.geturl(), r.headers.get("Content-Type", ""), r.read(limit)

def first_uri(text):
    for l in text.splitlines():
        l = l.strip()
        if l and not l.startswith("#"): return l
    return None

def check(ch):
    url, hdr = ch["url"], ch["hdr"]
    try:
        for depth in range(3):
            st, final, ct, body = get(url, hdr, rng=depth > 0)
            if st not in (200, 206): return "HTTP %d" % st
            txt = body[:65536].decode("utf-8", "ignore")
            if not txt.lstrip().startswith("#EXTM3U"):
                return "ok" if len(body) > 0 else "vacío"
            nxt = first_uri(txt)
            if not nxt: return "playlist vacía"
            url = urllib.parse.urljoin(final, nxt)
        return "ok"
    except urllib.error.HTTPError as e:
        return "HTTP %d" % e.code
    except Exception as e:
        return type(e).__name__

def parse(path):
    out, cur = [], None
    for line in open(path, encoding="utf-8", errors="ignore"):
        line = line.strip()
        if line.startswith("#EXTINF"):
            cur = {"name": line.rsplit(",", 1)[-1], "hdr": {}}
            m = re.search(r'http-user-agent="([^"]*)"', line)
            if m: cur["hdr"]["User-Agent"] = m.group(1)
            m = re.search(r'http-referrer="([^"]*)"', line)
            if m: cur["hdr"]["Referer"] = m.group(1)
        elif line.startswith("#EXTVLCOPT:") and cur is not None:
            k, _, v = line[11:].partition("=")
            if k == "http-user-agent": cur["hdr"]["User-Agent"] = v
            if k in ("http-referrer", "http-referer"): cur["hdr"]["Referer"] = v
        elif line and not line.startswith("#"):
            if cur is None: cur = {"name": line, "hdr": {}}
            cur["url"] = line; out.append(cur); cur = None
    return out

chs = parse(sys.argv[1])
res = {}
with cf.ThreadPoolExecutor(48) as ex:
    for ch, r in zip(chs, ex.map(check, chs)):
        res[ch["url"]] = (ch["name"], r)
ok = sum(1 for _, r in res.values() if r == "ok")
from collections import Counter
print("total=%d ok=%d caidos=%d" % (len(res), ok, len(res) - ok))
print(Counter(r for _, r in res.values() if r != "ok").most_common(12))
geo = [(n, r) for n, r in res.values() if "Geo-blocked" in n]
print("marcados [Geo-blocked]: %d, de ellos ok: %d" % (len(geo), sum(r == "ok" for _, r in geo)))
json.dump(res, open(sys.argv[2], "w"), ensure_ascii=False, indent=0)
