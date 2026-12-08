#!/usr/bin/env python3
"""Builds the web (iPhone) version into a static site for GitHub Pages.

Usage: python3 tools/build_web.py <download_cache_dir> <assets_dir from prepare_data.py> <site_out_dir> [version]
Uses the same verified data as the Android build, plus the WOFF2 editions of the KFGQPC fonts.
"""
import json, os, shutil, sys, urllib.request, concurrent.futures as cf

RAW = "https://raw.githubusercontent.com/mustafa0x/qpc-fonts/master"


def fetch(url, path):
    if os.path.exists(path) and os.path.getsize(path) > 0:
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    for _ in range(4):
        try:
            with urllib.request.urlopen(url, timeout=60) as r, open(path + ".part", "wb") as f:
                shutil.copyfileobj(r, f)
            os.replace(path + ".part", path)
            return
        except Exception as e:
            err = e
    raise SystemExit(f"ERROR: download failed {url}: {err}")


# QCF word numbering differs from the spaces of the official text in 7 ayahs
_MERGE = {"2:181": {3: 2}, "8:6": {4: 2}, "13:37": {8: 2}, "37:130": {3: 2}}   # word w is n words of the text («بَعۡدَ مَا»، «إِلۡ يَاسِينَ»)
_SPLIT = {"15:7": {2}, "27:20": {5}, "36:22": {2}}                            # second half of «لَّوۡمَا»/«مَالِيَ»/«وَمَالِيَ»


def add_plain_words(data):
    """Each text line gets "f": the plain text of every glyph (the word on its first glyph, "" on waqf marks, ayah
    numbers and second halves). Used when the browser blocks web fonts (iPhone Lockdown Mode), so the page is drawn
    with the phone's own font instead of staying empty."""
    text = json.load(open(os.path.join(data, "text.json"), encoding="utf-8"))

    def words(k):
        ws = [x for x in text[k].split() if x not in ("۞", "۩")]
        out, i, w = [None], 0, 1
        mg, sp = _MERGE.get(k, {}), _SPLIT.get(k, set())
        while i < len(ws):
            if w in sp: out.append(""); w += 1; continue
            n = mg.get(w, 1); out.append(" ".join(ws[i:i + n])); i += n; w += 1
        return out

    cache, seen, got = {}, set(), {}
    for n in range(1, 605):
        path = os.path.join(data, "pages", f"{n}.json")
        lines = json.load(open(path, encoding="utf-8"))
        for l in lines:
            if l["t"] != "x": continue
            f = []
            for s, a, w in l["k"]:
                k = f"{s}:{a}"
                if k not in cache: cache[k] = words(k)
                if w and (k, w) not in seen:
                    seen.add((k, w)); f.append(cache[k][w]); got.setdefault(k, []).append(cache[k][w])
                else: f.append("")
            l["f"] = f
        json.dump(lines, open(path, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    bad = [k for k in text if " ".join(x for x in got.get(k, []) if x) != " ".join(x for x in text[k].split() if x not in ("۞", "۩"))
           or len(cache[k]) - 1 != len(got[k])]
    if bad: raise SystemExit(f"ERROR: plain words do not rebuild the text of {bad[:5]}")
    print("plain words for the no-font fallback: 6236 ayahs rebuilt exactly")


def main():
    D, A, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
    version = sys.argv[4] if len(sys.argv) > 4 else "dev"
    here = os.path.dirname(os.path.abspath(__file__))
    web = os.path.join(here, "..", "web")
    if os.path.exists(OUT): shutil.rmtree(OUT)
    shutil.copytree(web, OUT)
    # service worker cache version
    for f in (os.path.join(OUT, "sw.js"), os.path.join(OUT, "index.html")):
        txt = open(f, encoding="utf-8").read()          # read first: opening for writing truncates the file
        open(f, "w", encoding="utf-8").write(txt.replace("__VERSION__", version))

    # data (only what the web version uses)
    data = os.path.join(OUT, "data")
    os.makedirs(data)
    for f in ["meta.json", "gharib.json", "text.json", "reciters.json", "reading.json", "whatsnew.json", "surahs_info.json", "similar.json", "hajj.json"]:
        shutil.copy(os.path.join(A, f), data)
    for d in ["pages", "tafsir", "muslim", "listen", "learn", "english", "hadith"]:
        shutil.copytree(os.path.join(A, d), os.path.join(data, d))
    add_plain_words(data)
    # hadith search: the plain-letter index and number/verdict per line (the texts are fetched only for the hits)
    sys.path.insert(0, here)
    import hadith_books
    for b, _ in hadith_books.BOOKS:
        lines = open(os.path.join(data, "hadith", f"{b}.txt"), encoding="utf-8").read().rstrip("\n").split("\n")
        rows = [l.split("\t", 3) for l in lines]
        open(os.path.join(data, "hadith", f"{b}.plain"), "w", encoding="utf-8").write(
            "\n".join(hadith_books.norm_with_index(r[3])[0].rstrip() for r in rows))
        open(os.path.join(data, "hadith", f"{b}.meta"), "w", encoding="utf-8").write("\n".join(f"{r[0]}\t{r[1]}" for r in rows))

    # fonts: the QCF V2 page fonts are already WOFF2 (prepared by prepare_data.py); the official Hafs font and the
    # basmala font are compressed here
    fonts = os.path.join(OUT, "fonts"); os.makedirs(fonts)
    from fontTools.ttLib import TTFont
    sys.path.insert(0, here)
    from prepare_data import dehint
    for n in range(1, 605):
        # without the TrueType hinting programs (pages 1–16 carry broken ones; see prepare_data.dehint)
        f = TTFont(f"{D}/fonts2/p{n:03d}.woff2")
        if "gasp" not in f:          # the hinted fonts (pages 1–7, 11–16, 256, 270) are the ones without a gasp table
            dehint(f); f.flavor = "woff2"; f.save(f"{fonts}/p{n}.woff2")
        else:
            shutil.copy(f"{D}/fonts2/p{n:03d}.woff2", f"{fonts}/p{n}.woff2")
    for src, dst in ((f"{D}/fonts2/bsml.ttf", "bsml.woff2"), (f"{D}/fonts2/hafs_v22.ttf", "hafs.woff2")):
        f = TTFont(src); f.flavor = "woff2"; f.save(f"{fonts}/{dst}")
    # fingerprint of the fonts for the service worker (a cached font is replaced only when the fonts change)
    import hashlib
    hsh = hashlib.sha256(b"unhinted-1")
    for n in range(1, 605): hsh.update(open(f"{D}/fonts2/p{n:03d}.woff2", "rb").read())
    for src in (f"{D}/fonts2/bsml.ttf", f"{D}/fonts2/hafs_v22.ttf"): hsh.update(open(src, "rb").read())
    sw = os.path.join(OUT, "sw.js")
    txt = open(sw, encoding="utf-8").read()
    open(sw, "w", encoding="utf-8").write(txt.replace("__FONTS__", hsh.hexdigest()[:16]))

    # files for "download the Mushaf for offline use" (tafsir stays on-demand)
    offline = ["data/reading.json", "data/learn/library.json", "data/learn/tajweed.json", "data/gharib.json", "data/text.json", "data/muslim/azkar.json", "data/muslim/hadith_daily.json", "data/muslim/names.json", "data/similar.json", "data/surahs_info.json", "data/hajj.json"]
    offline += [f"data/pages/{n}.json" for n in range(1, 605)] + [f"fonts/p{n}.woff2" for n in range(1, 605)]
    for f in offline:
        if not os.path.exists(os.path.join(OUT, f)): raise SystemExit(f"ERROR: missing {f}")
    json.dump(offline, open(os.path.join(OUT, "offline.json"), "w"))
    open(os.path.join(OUT, ".nojekyll"), "w").close()

    size = sum(os.path.getsize(os.path.join(r, f)) for r, _, fs in os.walk(OUT) for f in fs)
    print(f"OK: web site in {OUT} ({size / 1e6:.1f} MB)")


if __name__ == "__main__":
    main()
