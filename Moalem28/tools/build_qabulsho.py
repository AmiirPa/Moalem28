#!/usr/bin/env python3
"""
Builds the «اپ‌های قبول شو» section assets: one compact JSON per Qabulsho app in
app/src/main/assets/qabulsho/<id>.json, read by data/Qabulsho.kt.

Input: the unpacked library folder of each app (assets/flutter_assets/assets/library from its APK).
Usage: tools/build_qabulsho.py <libroot>   # libroot/<ap1406|dastgahejraei|amoozegari>/assets/flutter_assets/assets/library

Every chapter/section becomes a "lesson" with: summary blocks, test tips, quick-review items and questions.
Bodies are converted to the FactSheet markup (## header, > callout, ! important, • bullet); LaTeX is turned
into readable plain text. Locks are ignored (all content is shown).
"""
import json, os, re, sys

APPS = [
    ("ap1406", "آموزش و پرورش قبول شو"),
    ("dastgahejraei", "آزمون استخدامی دستگاه‌های اجرایی قبول شو"),
    ("amoozegari", "آموزگاری آموزش و پرورش قبول شو"),
]
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "assets", "qabulsho")

LATEX = [
    (r"\\times", "×"), (r"\\div", "÷"), (r"\\cdot", "·"), (r"\\pm", "±"), (r"\\leq?", "≤"), (r"\\geq?", "≥"),
    (r"\\neq?", "≠"), (r"\\approx", "≈"), (r"\\infty", "∞"), (r"\\cup", "∪"), (r"\\cap", "∩"), (r"\\in(?![a-z])", "∈"),
    (r"\\notin", "∉"), (r"\\subseteq", "⊆"), (r"\\subset", "⊂"), (r"\\emptyset|\\varnothing", "∅"), (r"\\Rightarrow|\\implies", "⇒"),
    (r"\\Leftrightarrow|\\iff", "⇔"), (r"\\rightarrow|\\to(?![a-z])", "→"), (r"\\leftarrow", "←"), (r"\\pi", "π"), (r"\\alpha", "α"),
    (r"\\beta", "β"), (r"\\theta", "θ"), (r"\\Delta", "Δ"), (r"\\sum", "Σ"), (r"\\angle", "∠"), (r"\\degree|\\circ", "°"),
    (r"\\%", "%"), (r"\\,|\\;|\\!|\\quad|\\qquad", " "), (r"\\left|\\right", ""), (r"\\displaystyle|\\text(?:rm|bf)?|\\mathrm|\\operatorname", ""),
    (r"\\ldots|\\dots|\\cdots", "…"), (r"\\{", "{"), (r"\\}", "}"), (r"\\\\", " "),
]

def unlatex(s):
    if "\\" not in s:
        return s
    s = re.sub(r"\\[\(\)\[\]]", "", s)
    for _ in range(4):
        s = re.sub(r"\\[dt]?frac\s*\{([^{}]*)\}\s*\{([^{}]*)\}", r"(\1)/(\2)", s)
        s = re.sub(r"\\sqrt\s*\[([^{}\]]*)\]\s*\{([^{}]*)\}", r"\1√(\2)", s)
        s = re.sub(r"\\sqrt\s*\{([^{}]*)\}", r"√(\1)", s)
        s = re.sub(r"\\(?:overline|bar|vec|hat)\s*\{([^{}]*)\}", r"\1", s)
    for a, b in LATEX:
        s = re.sub(a, b, s)
    s = re.sub(r"\^\{([^{}]*)\}", r"^\1", s)
    s = re.sub(r"_\{([^{}]*)\}", r"_\1", s)
    s = re.sub(r"\((\w)\)/\((\w)\)", r"\1/\2", s)
    s = re.sub(r"\\([A-Za-z]+)", r"\1", s)
    return s

def body(s):
    """Qabulsho lesson markup -> FactSheet markup."""
    if not s:
        return ""
    s = unlatex(str(s)).replace("\r", "")
    out, box = [], None
    for line in s.split("\n"):
        t = line.strip()
        m = re.match(r"^:::\s*(.*)$", t)
        if m:
            label = m.group(1).strip()
            if box is not None and not label:
                box = None
                continue
            box = label or ""
            imp = "مهم" in box or "توجه" in box or "دام" in box
            if box:
                out.append(("! " if imp else "> ") + "**" + box + "**")
            continue
        if t.startswith("#"):
            out.append("## " + t.lstrip("#").strip())
            continue
        if box is not None and t:
            imp = "مهم" in box or "توجه" in box or "دام" in box
            out.append(("! " if imp else "> ") + t.lstrip("•-* ").strip())
            continue
        if t.startswith(("- ", "* ")):
            t = "• " + t[2:]
        out.append(t)
    return "\n".join(out).strip()

def plain(s):
    return unlatex(str(s or "")).strip()

def question(q):
    opts = q.get("options") or []
    ans = -1
    for i, o in enumerate(opts):
        if o.get("id") == q.get("correctOptionId"):
            ans = i
    r = {"q": plain(q.get("prompt")), "o": [plain(o.get("text")) for o in opts], "a": ans}
    if q.get("passage"):
        r["p"] = plain(q["passage"])
    if q.get("explanation"):
        r["e"] = plain(q["explanation"])
    if ans < 0 and q.get("answer"):
        r["e"] = (plain(q["answer"]) + ("\n" + r["e"] if r.get("e") else "")).strip()
    if q.get("testTip"):
        r["t"] = plain(q["testTip"])
    if q.get("year"):
        r["y"] = str(q["year"])
    return r

def quick(item):
    parts = [item.get("descriptiveFormula"), item.get("abFormula"), item.get("body"), item.get("example")]
    return {"t": plain(item.get("title")), "b": body("\n".join(str(p) for p in parts if p))}

def lesson(u, title):
    return {
        "t": plain(title),
        "s": [{"t": plain(x.get("title")), "b": body(x.get("body"))} for x in (u.get("summary") or []) if isinstance(x, dict)],
        "k": [{"t": plain(x.get("title")), "b": body(x.get("body"))} for x in (u.get("testTips") or []) if isinstance(x, dict)],
        "r": [quick(x) for x in (u.get("quickReview") or []) if isinstance(x, dict)],
        "q": [question(q) for q in (u.get("questions") or [])],
    }

# ---- interview: generic JSON -> FactSheet text ----
SKIP_KEYS = {"structured_data", "source_basis", "copyright_note", "important_note", "id", "order", "source_ids", "type", "format", "screen_type", "primary_data_path", "linkedSummaryIds", "tags", "url"}
LABELS = {"question": "سؤال", "answer": "پاسخ پیشنهادی", "sample_answer": "پاسخ نمونه", "tips": "نکته‌ها", "tasks": "کارها",
          "summary": "خلاصه", "description": "توضیح", "action": "اقدام", "time": "زمان", "quote": "نقل‌قول", "takeaway": "نتیجه",
          "scenario": "موقعیت", "good_response": "پاسخ خوب", "avoid": "پرهیز کنید", "key_points": "نکات کلیدی", "steps": "مراحل",
          "mistakes": "اشتباه‌ها", "checklist": "چک‌لیست", "items": "موارد", "category": "دسته", "why": "چرا", "note": "یادداشت",
          "why_asked": "چرا این سؤال را می‌پرسند", "answer_framework": "چارچوب پاسخ", "sample": "نمونه", "red_flags": "اشتباه‌های رایج",
          "follow_up": "سؤال تکمیلی", "follow_ups": "سؤال‌های تکمیلی", "do": "انجام دهید", "dont": "انجام ندهید", "goal": "هدف",
          "duration": "مدت", "week": "هفته", "day": "روز", "lesson": "درس", "grade": "پایه", "role": "نقش", "best_response": "بهترین پاسخ",
          "evaluation": "ارزیابی", "criteria": "معیارها", "example": "مثال", "warning": "هشدار", "required": "الزامی", "optional": "اختیاری"}

QUIET = {"blocks", "text", "items", "content", "sections", "weeks", "questions", "categories", "scenarios"}

def lab(k):
    if k in LABELS:
        return LABELS[k]
    return "" if re.match(r"^[A-Za-z0-9_ ]+$", k) else k.replace("_", " ")

def flat(v, out, depth=0):
    if isinstance(v, str):
        if v.strip():
            out.append(plain(v))
    elif isinstance(v, (int, float)):
        out.append(str(v))
    elif isinstance(v, list):
        for x in v:
            if isinstance(x, (str, int, float)):
                out.append("• " + plain(str(x)))
            else:
                flat(x, out, depth + 1)
                out.append("")
    elif isinstance(v, dict) and isinstance(v.get("columns"), list) and isinstance(v.get("rows"), list):
        if v.get("title"):
            out.append("## " + plain(v["title"]))
        out.append("| " + " | ".join(plain(str(c)) for c in v["columns"]) + " |")
        for r in v["rows"]:
            cells = r if isinstance(r, list) else [r.get(c, "") for c in v["columns"]] if isinstance(r, dict) else [r]
            out.append("| " + " | ".join(plain(str(c)) for c in cells) + " |")
    elif isinstance(v, dict):
        t = v.get("title") or v.get("question") or v.get("name")
        if t and depth > 0:
            out.append("## " + plain(t))
        for k, x in v.items():
            if k in SKIP_KEYS or (x == t and k in ("title", "question", "name")) or x in (None, "", [], {}):
                continue
            if isinstance(x, (str, int, float)) and k in QUIET:
                out.append(plain(str(x)))
            elif isinstance(x, (str, int, float)) and not lab(k):
                out.append(plain(str(x)))
            elif isinstance(x, (str, int, float)):
                out.append(lab(k) + ": " + plain(str(x)) if len(str(x)) < 90 else "**" + lab(k) + "**\n" + plain(str(x)))
            else:
                if k not in QUIET and lab(k):
                    out.append("**" + lab(k) + "**")
                flat(x, out, depth + 1)

def interview(iv):
    res = []
    for s in iv.get("sections") or []:
        out = []
        flat({k: v for k, v in s.items() if k != "title"}, out, 0)
        res.append({"t": plain(s.get("title")), "b": "\n".join(out).strip()})
    for key in ("question_bank", "lesson_plan_lab", "role_play_scenarios", "preparation_plan_30_days", "user_experiences"):
        v = iv.get(key)
        if not isinstance(v, dict):
            continue
        out = []
        flat({k: x for k, x in v.items() if k != "title"}, out, 0)
        res.append({"t": plain(v.get("title") or lab(key)), "b": "\n".join(out).strip()})
    return res

def split_big(items, limit=12000):
    out = []
    for it in items:
        b = it["b"]
        if len(b) <= limit:
            out.append(it); continue
        parts, cur = [], []
        for line in b.split("\n"):
            if line.startswith("## ") and sum(len(x) for x in cur) > 1500:
                parts.append(cur); cur = []
            cur.append(line)
        if cur: parts.append(cur)
        # merge small neighbours up to the limit
        merged, acc = [], []
        for p_ in parts:
            if acc and sum(len(x) for x in acc) + sum(len(x) for x in p_) > limit:
                merged.append(acc); acc = []
            acc = acc + p_
        if acc: merged.append(acc)
        for i, m in enumerate(merged):
            head = next((x[3:] for x in m if x.startswith("## ")), "")
            out.append({"t": it["t"] + " — " + head if head else it["t"], "b": "\n".join(m).strip(), "g": it["t"]})
    return out

def build(libroot, app_id, name):
    L = os.path.join(libroot, app_id, "assets", "flutter_assets", "assets", "library")
    a = json.load(open(os.path.join(L, "app.json"), encoding="utf-8"))
    secs = sorted(a.get("homeSections", []), key=lambda h: h.get("order", 0))
    subs = sorted(a.get("subjects", []), key=lambda s: (s.get("order", 0)))
    groups = []
    total_q = 0
    for h in secs:
        items = []
        for s in subs:
            if s.get("homeSection") != h["id"]:
                continue
            p = os.path.join(L, "subjects", s["id"] + ".json")
            if not os.path.exists(p):
                continue
            d = json.load(open(p, encoding="utf-8"))
            if s["id"] == "english_language" and any(x["id"] == "zaban_kamel" for x in subs):
                continue  # superseded by the full «زبان انگلیسی» subject
            chs = []
            for c in sorted(d.get("chapters", []), key=lambda c: c.get("order", 0)):
                units = c.get("sections") or []
                if units:
                    ls = [lesson(u, u.get("title") or c.get("title")) for u in sorted(units, key=lambda u: u.get("order", 0))]
                else:
                    ls = [lesson(c, c.get("title"))]
                chs.append({"t": plain(c.get("title")), "l": ls})
                total_q += sum(len(l["q"]) for l in ls)
            items.append({"id": s["id"], "t": plain(d.get("title")), "d": plain(d.get("description")),
                          "x": "past" if d.get("kindOfContent") == "previous_exam" else "study", "c": chs})
        if items:
            groups.append({"t": h["title"], "s": items})
    res = {"id": app_id, "name": name, "catalog": a.get("catalogTitle") or name, "groups": groups}
    er = a.get("examResources")
    if isinstance(er, dict) and er.get("items"):
        res["resources"] = {"t": plain(er.get("title")), "i": [dict({"t": plain(i.get("title")), "b": body(i.get("description"))}, **({"s": i["subjectId"]} if i.get("subjectId") else {})) for i in er["items"]]}
    if a.get("interview") and os.path.exists(os.path.join(L, a["interview"])):
        iv = json.load(open(os.path.join(L, a["interview"]), encoding="utf-8"))
        res["interview"] = {"t": plain((iv.get("metadata") or {}).get("title") or "مصاحبه"), "i": split_big(interview(iv))}
    return res, total_q

def main():
    libroot = sys.argv[1]
    os.makedirs(OUT, exist_ok=True)
    for app_id, name in APPS:
        res, n = build(libroot, app_id, name)
        d = os.path.join(OUT, app_id)
        os.makedirs(d, exist_ok=True)
        for f0 in os.listdir(d):
            if f0.endswith(".json"):  # keep the brand images (app.png, logo.png)
                os.remove(os.path.join(d, f0))
        size = 0
        for g in res["groups"]:
            for s in g["s"]:
                body_ = {"id": s["id"], "t": s["t"], "c": s.pop("c")}
                s["n"] = sum(len(l["q"]) for c in body_["c"] for l in c["l"])
                s["nc"] = len(body_["c"])
                with open(os.path.join(d, s["id"] + ".json"), "w", encoding="utf-8") as f:
                    json.dump(body_, f, ensure_ascii=False, separators=(",", ":"))
                size += os.path.getsize(os.path.join(d, s["id"] + ".json"))
        res["n"] = n
        with open(os.path.join(d, "index.json"), "w", encoding="utf-8") as f:
            json.dump(res, f, ensure_ascii=False, separators=(",", ":"))
        subs = sum(len(g["s"]) for g in res["groups"])
        print(f"{app_id}: {subs} subjects, {n} questions, {size//1024} KB + index {os.path.getsize(os.path.join(d,'index.json'))//1024} KB")

if __name__ == "__main__":
    main()
