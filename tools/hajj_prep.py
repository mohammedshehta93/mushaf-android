"""«دليل الحج والعمرة» — OUT/hajj.json. Everything is quoted, nothing is written by hand:

* the rulings and the way of performing umrah, hajj and the visit to Madinah: Ibn Baz, «التحقيق والإيضاح لكثير من
  مسائل الحج والعمرة والزيارة», as printed in his «مجموع فتاوى ومقالات متنوعة» vol. 16 (the whole book, in order);
* the mistakes: Ibn Uthaymeen, «أخطاء يرتكبها بعض الحجاج», as printed in his «مجموع فتاوى ورسائل» vol. 24;
  both from the Shamela texts published by the OpenITI corpus (pinned to one commit), checked against the PDFs the
  project owner sent;
* the virtues, the Prophet's ﷺ supplications and the description of his hajj: hadiths from the six books, verbatim,
  with every grader's ruling (tools/content/hajj.json lists them by book and number);
* the supplications of the Companions and the Successors: al-Albani, «مناسك الحج والعمرة», with his grading
  (transcribed from the scanned book, in tools/content/hajj.json).
"""
import json, os, re, urllib.request
import hadith_books as hb

OPENITI = "https://raw.githubusercontent.com/OpenITI/1425AH/6d71d2af1be5a49f1db3b52cdda15ea11da569de/data/"
BAZ = "1420IbnBaz/1420IbnBaz.MajmucFatawa/1420IbnBaz.MajmucFatawa.Shamela0021537-ara1"
UTH = "1421MuhammadCuthaymin/1421MuhammadCuthaymin.MajmucFatawa/1421MuhammadCuthaymin.MajmucFatawa.Shamela0012293-ara1"
# the author's signature under the first preface, and the basmala line, are not content
BAZ_DROP = {"بسم الله الرحمن الرحيم", "مقدمة", "المؤلف", "عبد العزيز بن عبد الله بن باز", "مفتي عام المملكة العربية السعودية",
            "ورئيس هيئة كبار العلماء", "وإدارة البحوث العلمية والإفتاء"}
UTH_HEADS = ("صعود الصفا والمروة والدعاء فوقهما", "الأخطاء التي تقع من بعض الحجاج")
SRC_BAZ = "ابن باز، «التحقيق والإيضاح لكثير من مسائل الحج والعمرة والزيارة» — مجموع فتاوى ابن باز ج١٦"
SRC_UTH = "ابن عثيمين، «أخطاء يرتكبها بعض الحجاج» — مجموع فتاوى ورسائل ابن عثيمين ج٢٤"

_PAGE = re.compile(r"\s*PageV\d+P(\d+)\s*")
_MS = re.compile(r"\s*\bms\d+\b\s*")
_FN = re.compile(r"\s*\(\d{1,2}\)(?!\))")          # footnote marks; «(21))» is a verse number inside a quoted verse
_END = tuple('.:؟!»")]}')


def _lines(D, rel):
    path = f"{D}/openiti/{os.path.basename(rel)}"
    if not os.path.exists(path) or os.path.getsize(path) < 1_000_000:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        urllib.request.urlretrieve(OPENITI + rel, path)
    return open(path, encoding="utf-8").read().split("\n")


def _clean(s):
    s = _PAGE.sub(" ", s); s = _MS.sub(" ", s); s = _FN.sub("", s)
    s = re.sub(r"\s+([،.:؛؟!)»}])", r"\1", s)
    return re.sub(r"\s+", " ", s).strip()


def extract(lines, start, end, subheads=True, drop=()):
    """The book between the line containing `start` and the line containing `end` (both included):
    [{"h": heading} | {"p": paragraph, "pg": printed page}]."""
    a = next(i for i, l in enumerate(lines) if start in l)
    b = next(i for i in range(a, len(lines)) if end in lines[i])
    out, page, pending, in_head = [], None, None, False
    for i in range(a, b + 1):
        raw = lines[i]
        m = _PAGE.search(raw)
        if raw.startswith("### |"):
            t = _clean(raw[5:])
            if re.fullmatch(r"\d+\s*-", t): pending = t.replace(" ", "") + " "   # numbered mistake: «1- …»
            elif t: out.append({"h": t})
            if m: page = int(m.group(1))
            continue
        if raw.startswith("# "):
            in_head = False
            t = _clean(raw[2:])
            if m and not t: page = int(m.group(1)); continue
            if not t or t == "صفحة فارغة" or t in drop: continue
            prev = out[-1] if out else None
            if prev and "h" in prev and prev["h"] == "فصل" and t.startswith("في"):
                prev["h"] = "فصل " + t; in_head = True          # «فصل» + its title (one or two lines)
            elif prev and "p" in prev and not prev["p"].endswith(_END) and not pending:
                prev["p"] += " " + t                        # a paragraph cut by a page break
            else:
                nxt = lines[i + 1] if i + 1 < len(lines) else ""
                if (subheads and not m and len(t.split()) <= 7 and "،" not in t and not t.endswith(_END) and not t.endswith("،") and nxt.startswith("# ")
                        and not pending and (not prev or "h" in prev or prev["p"].endswith(_END))):
                    out.append({"h": t})                    # a sub-heading («الطواف والأخطاء الفعلية فيه»)
                else:
                    out.append({"p": (pending or "") + t, "pg": page}); pending = None
        elif raw.startswith("~~"):
            t = _clean(raw[2:])
            if t and in_head: out[-1]["h"] += " " + t
            elif t and out and "p" in out[-1]: out[-1]["p"] += " " + t
        if m: page = int(m.group(1))
    return out


def chapters(blocks):
    """Split at the «فصل …» headings: [{"title", "blocks"}]."""
    out = []
    for x in blocks:
        if "h" in x and (x["h"].startswith("فصل") or not out): out.append({"title": x["h"], "blocks": []})
        else: out[-1]["blocks"].append(x)
    return out


def hadith(D, ref):
    """A hadith from the six books, verbatim (or between two anchor phrases), with every grader's ruling."""
    r = hb.find(D, ref)
    t = hb.excerpt(r["t"], ref.get("from"), ref.get("to"))
    src = f"{hb.NAMES[ref['book']]} ({r['n']})"
    if r["g"]: src += " — " + "؛ ".join(f"{a}: {x}" for a, x in r["g"])
    if r.get("note"): src += f" — {r['note']}"
    if r["c"] not in (0, None): raise SystemExit(f"ERROR: hajj guide: {src} is not sahih/hasan")
    out = {"t": t, "src": src}
    if ref.get("title"): out["title"] = ref["title"]
    return out


def _norm(t):
    return hb.norm_with_index(t)[0]


def day_range(blocks, frm, to):
    """The blocks from the paragraph that starts with `frm` up to (not including) the one that starts with `to`."""
    starts = [i for i, x in enumerate(blocks) if "p" in x and _norm(x["p"]).startswith(_norm(frm))]
    if len(starts) != 1: raise SystemExit(f"ERROR: hajj guide: day start {frm!r} found {len(starts)} times")
    i = starts[0]
    if to is None: j = next((k for k in range(i + 1, len(blocks)) if "h" in blocks[k]), len(blocks))
    else:
        ends = [k for k in range(i + 1, len(blocks)) if "p" in blocks[k] and _norm(blocks[k]["p"]).startswith(_norm(to))]
        if len(ends) != 1: raise SystemExit(f"ERROR: hajj guide: day end {to!r} found {len(ends)} times")
        j = ends[0]
    return blocks[i:j]


def build(D, OUT, here):
    spec = json.load(open(f"{here}/content/hajj.json", encoding="utf-8"))
    baz = extract(_lines(D, BAZ), "| التحقيق والإيضاح لكثير من مسائل الحج والعمرة والزيارة على ضوء الكتاب والسنة",
                  "هذا آخر ما أردنا إملاءه", subheads=False, drop=BAZ_DROP)
    uth = extract(_lines(D, UTH), "| الفصل التاسع", "قلوبنا بعد إذ هدانا، وأن يهب لنا منه رحمة إنه هو الوهاب",
                  drop={"ه"})          # a stray letter (a page number misread in the Shamela text)
    for x in uth:                      # two sub-headings that the text runs into one line each
        if "p" in x and x["p"].startswith(UTH_HEADS) and len(x["p"]) < 120: x["h"] = x.pop("p"); x.pop("pg", None)
    uth = [x for x in uth if x.get("h") not in ("الفصل التاسع", "أخطاء يرتكبها بعض الحجاج")]
    if baz and "h" in baz[0]: baz[0]["h"] = "مقدمة المؤلف"
    ch = chapters(baz)
    if len(ch) != 16 or not any("الزيارة" in c["title"] for c in ch):
        raise SystemExit(f"ERROR: hajj guide: Ibn Baz's book has {len(ch)} chapters (16 expected)")
    words = sum(len(x.get("p", "").split()) for x in baz)
    if words < 12000: raise SystemExit(f"ERROR: hajj guide: Ibn Baz's book is too short ({words} words)")
    uwords = sum(len(x.get("p", "").split()) for x in uth)
    if uwords < 4000: raise SystemExit(f"ERROR: hajj guide: Ibn Uthaymeen's text is too short ({uwords} words)")

    def pick(spec_s):
        only, exc = spec_s.get("only"), spec_s.get("except", [])
        out = [c for c in ch if (not only or c["title"].startswith(tuple(only))) and not c["title"].startswith(tuple(exc) or ("\0",))]
        for o in (only or []) + exc:
            if not any(c["title"].startswith(o) for c in ch): raise SystemExit(f"ERROR: hajj guide: no chapter {o!r}")
        return out

    out = {"sections": []}
    used = set()
    for s in spec["sections"]:
        sec = {k: v for k, v in s.items() if k not in ("hadiths", "chapters", "groups", "only", "except", "days")}
        if "hadiths" in s: sec["hadiths"] = [hadith(D, r) for r in s["hadiths"]]
        if "groups" in s:
            sec["groups"] = [{"title": g["title"], **({"note": g["note"]} if g.get("note") else {}),
                              "items": [hadith(D, r) if "book" in r else r for r in g["items"]]} for g in s["groups"]]
        if s.get("chapters") == "baz":
            sec["chapters"] = pick(s); sec["src"] = SRC_BAZ
            for c in sec["chapters"]:
                if c["title"] in used: raise SystemExit(f"ERROR: hajj guide: chapter shown twice: {c['title']}")
                used.add(c["title"])
        elif s.get("chapters") == "uth":
            sec["chapters"] = [{"title": "أخطاء يرتكبها بعض الحجاج", "blocks": uth}]; sec["src"] = SRC_UTH
        if "days" in s:
            sec["days"] = [{"title": d["title"], "blocks": day_range(baz, d["from"], d.get("to"))} for d in s["days"]]
            sec["src"] = SRC_BAZ
        out["sections"].append(sec)
    missing = [c["title"] for c in ch if c["title"] not in used]
    if missing: raise SystemExit(f"ERROR: hajj guide: chapters of Ibn Baz's book not shown: {missing}")
    json.dump(out, open(f"{OUT}/hajj.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("hajj guide: Ibn Baz", len(ch), "chapters,", words, "words · Ibn Uthaymeen", uwords, "words · hadiths",
          sum(len(s.get("hadiths", [])) + sum(1 for g in s.get("groups", []) for i in g["items"]) for s in out["sections"]))
    return out
