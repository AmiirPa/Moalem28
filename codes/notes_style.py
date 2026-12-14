#!/usr/bin/env python3
"""Restyle the subject / domain info strings as FactSheet markup (format only, no wording changes).

  content.json  domains[].description, domains[].subjects[].note   (already line-structured: add a
                «سهم در آزمون» header where a sheet has sections, ==highlight== the points / question count,
                **bold** the official source names)
  notes.json    [].summary  (the dense one-paragraph subject intro shown on «درسنامه …»): split into
                sentences, group them under headers, turn enumerations / colon lists into bullets,
                ==highlight== the question count and **bold** the book names in the sources section.

Backs up both files to reports/orig/<name>.<ts> first. For every string it checks that the words
(markup, bullets, header marks and punctuation removed) are exactly the original words plus the words
of the few inserted section headers, and reports any difference (and then writes nothing).
Usage: python3 codes/notes_style.py [--dry]
"""
import json, os, re, shutil, sys, time
from collections import Counter

ROOT = '/workspace/work/moalem2'
A = f'{ROOT}/Moalem28/app/src/main/assets'
CJ, NJ = f'{A}/content.json', f'{A}/notes.json'
ORIG = f'{ROOT}/reports/orig'
DRY = '--dry' in sys.argv

FA_D = '۰۱۲۳۴۵۶۷۸۹'
NUM = f'[{FA_D}0-9][{FA_D}0-9٫/.]*'

# ---------------------------------------------------------------- verification
def strip_markup(s):
    out = []
    for line in s.split('\n'):
        t = line.strip()
        t = re.sub(r'^#+\s*', '', t)
        t = re.sub(r'^[-•*]\s+', '', t)
        t = re.sub(r'^[>!]+\s*', '', t)
        out.append(t)
    s = '\n'.join(out)
    s = re.sub(r'(?<![*=_])(\*\*|==|__)(?![*=_])', '', s)
    return s

def words(s):
    return re.findall(r'[^\s.،؛:()«»\-–—*=_#>!|,;؟?…"\'/]+', strip_markup(s))

def check(orig, new, inserted):
    a, b = Counter(words(orig)), Counter(words(new))
    ins = Counter(w for h in inserted for w in words(h))
    missing = a - b
    extra = b - a - ins
    return missing, extra

# ---------------------------------------------------------------- helpers
def depth_split(s, seps):
    """Split s at any of seps that is outside (), «» and **…**."""
    parts, cur, d, i, bold = [], '', 0, 0, False
    while i < len(s):
        if s.startswith('**', i):
            bold = not bold; cur += '**'; i += 2; continue
        ch = s[i]
        if ch in '(«': d += 1
        elif ch in ')»': d = max(0, d - 1)
        hit = None
        if d == 0 and not bold:
            for sp in seps:
                if s.startswith(sp, i):
                    hit = sp; break
        if hit:
            parts.append(cur + hit.rstrip()); cur = ''; i += len(hit); continue
        cur += ch; i += 1
    if cur.strip(): parts.append(cur)
    return [p.strip() for p in parts if p.strip()]

def sentences(text):
    text = re.sub(r'\s+', ' ', text.strip())
    # a sentence ends at «. » outside brackets (not after a digit like «۱.»)
    out, cur, d = [], '', 0
    for i, ch in enumerate(text):
        cur += ch
        if ch in '(«': d += 1
        elif ch in ')»': d = max(0, d - 1)
        if ch == '.' and d == 0 and (i + 1 == len(text) or text[i + 1] == ' '):
            prev = text[i - 1] if i else ''
            if not (prev.isdigit() or prev in FA_D):
                out.append(cur.strip()); cur = ''
    if cur.strip(): out.append(cur.strip())
    return out

def clean_item(p):
    p = p.strip()
    p = re.sub(r'[،؛,;]$', '', p).strip()
    if p.endswith('.') and not p.endswith('..'): p = p[:-1].rstrip()
    return p

def colon_at(s):
    """Index of a top-level ': ' within the first 45 chars, else -1."""
    d = 0
    for i, ch in enumerate(s[:46]):
        if ch in '(«': d += 1
        elif ch in ')»': d = max(0, d - 1)
        elif ch == ':' and d == 0 and i + 1 < len(s) and s[i + 1] == ' ':
            return i
    return -1

IMPER = re.compile(r'(کن|بده|باش|بگذار|بساز|بفهم|بخوان|بنویس|بسپار|کنید|بدهید)$')

def strat_split(rest):
    """Steps of a strategy: at «؛», else at «، » only right after an imperative verb."""
    if '؛' in rest:
        p = depth_split(rest, ['؛ '])
        if len(p) >= 2: return p
    parts, cur = [], ''
    for piece in depth_split(rest, ['، ']):
        cur = (cur + ' ' + piece) if cur else piece
        if IMPER.search(re.sub(r'[،.\s]+$', '', cur)):
            parts.append(cur); cur = ''
    if cur: parts.append(cur)
    return parts if len(parts) >= 2 else []

def list_split(rest):
    """Comma list items; a «quoted» item right after a «quoted» one stays with it."""
    out = []
    for p in depth_split(rest, ['، ']):
        if out and p.startswith('«') and re.sub(r'[،\s]+$', '', out[-1]).endswith('»'):
            out[-1] = out[-1] + ' ' + p
        else:
            out.append(p)
    if len(out) < 3 or sum(map(len, out)) / len(out) > 70: return []
    return out

def colon_any(s):
    d = 0
    for i, ch in enumerate(s):
        if ch in '(«': d += 1
        elif ch in ')»': d = max(0, d - 1)
        elif ch == ':' and d == 0 and i + 1 < len(s) and s[i + 1] == ' ':
            return i
    return -1

ENUM = re.compile(rf'(?:\(\s*[{FA_D}1-9]\s*\)|(?<![{FA_D}\w])[{FA_D}1-9]\))\s')

# ---------------------------------------------------------------- notes.json summaries
SEC_ORDER = ['share', 'src', 'topics', 'strat', 'lessons']
SEC_TITLE = {
    'share': 'سهم در آزمون',
    'src': 'منابع',
    'topics': 'سؤال‌ها از کجا می‌آیند',
    'strat': 'راهبرد مطالعه',
    'lessons': 'درس‌های این درسنامه',
}
STRAT = re.compile(r'^راهبرد|حفظ کن|مرور کن|بخوان\b|بنویس|بساز|تمرین کن|بفهم|جدول کن|تطبیق بده|تفکیک کن|توصیه|پیشنهاد می')
LESS = re.compile(rf'(^|\s)(درس|درس‌های|دو درس|سه درس) ?([{FA_D}]+|پایانی)|درس‌های افزوده|این درسنامه|درسنامه بر اساس|فصل‌به‌فصل')
TOPIC = re.compile(r'بیشتر|بیشترین|پرتکرار|محور سؤال|سؤال‌ها|پرسش‌ها|سؤال‌های|شکل‌ها|جنس')
SRC = re.compile(r'منبع|منابع|کتاب')
SHARE = re.compile(r'سؤال دارد|سؤال داشت|امتیاز|وزن دارد|سهم')

def classify(i, s):
    if i == 0 and 'سؤال' in s: return 'share'
    if STRAT.search(s): return 'strat'
    if LESS.search(s): return 'lessons'
    if i <= 2 and SHARE.search(s) and not TOPIC.search(s.split('؛')[0][:60]): return 'share'
    if TOPIC.search(s): return 'topics'
    if SRC.search(s): return 'src'
    return None

def hl_count(s):
    # ==حدود ۱۲ سؤال== / ==۱۲ سؤال== / ==دوازده سؤال== / ==۴۵ امتیاز== (first of each in the sentence)
    pat = re.compile(rf'((?:حدود|در مجموع|جمعاً)\s+)?(?:{NUM}(?:\s+تا\s+{NUM})?|دوازده|ده|هشت)\s+(سؤال|امتیاز)(?!‌)')
    done = set()
    def r(m):
        k = m.group(2)
        if k in done: return m.group(0)
        done.add(k)
        return '==' + m.group(0) + '=='
    return pat.sub(r, s)

def bold_titles(s, limit):
    out, i, n, inbold = '', 0, 0, False
    while i < len(s):
        if s.startswith('**', i):
            inbold = not inbold; out += '**'; i += 2; continue
        if s[i] == '«' and not inbold and n < limit:
            j = s.find('»', i)
            if j > 0:
                out += '**' + s[i:j + 1] + '**'; i = j + 1; n += 1; continue
        out += s[i]; i += 1
    return out

def render_sentence(s, sec, lines):
    """Append FactSheet lines for one sentence; returns a label if the sentence is «label: list»."""
    c = colon_at(s)
    label = s[:c].strip() if c > 0 else ''
    rest = s[c + 1:].strip() if c > 0 else ''
    short_label = label and len(label) <= 32 and len(label.split()) <= 5 and not re.search('[.؛]', label)
    # enumerations (۱) … (۲) …
    ms = list(ENUM.finditer(s))
    if len(ms) >= 2:
        lead = s[:ms[0].start()].strip()
        items = [s[m.start():(ms[k + 1].start() if k + 1 < len(ms) else len(s))] for k, m in enumerate(ms)]
        if lead: lines.append(lead)
        lines += ['- ' + clean_item(x) for x in items]
        return
    if short_label and rest:
        parts = strat_split(rest) if sec == 'strat' else (depth_split(rest, ['؛ ']) if '؛' in rest else [])
        if len(parts) < 2 and sec != 'strat':
            parts = list_split(rest)
        if parts:
            lines.append(label + ':')
            lines += ['- ' + clean_item(x) for x in parts]
        else:
            lines.append(label + ': ' + rest)
        return
    c2 = c if c > 0 else colon_any(s)
    if c2 > 0 and s[c2 + 1:].strip():
        parts = strat_split(s[c2 + 1:].strip()) if sec == 'strat' else list_split(s[c2 + 1:].strip())
        if parts:
            lines.append(s[:c2 + 1].strip())
            lines += ['- ' + clean_item(x) for x in parts]
            return
    if sec == 'strat':
        parts = strat_split(s)
        if parts:
            lines += ['- ' + clean_item(x) for x in parts]
            return
    if len(s) > 220 and '؛' in s:
        for p in depth_split(s, ['؛ ']):
            lines.append(p)
        return
    lines.append(s)

def style_summary(text):
    if not text.strip() or '\n' in text.strip():
        return text, []
    sents = sentences(text)
    cls, prev = [], 'share'
    for i, s in enumerate(sents):
        c = classify(i, s) or prev
        cls.append(c); prev = c
    groups = {k: [] for k in SEC_ORDER}
    for s, c in zip(sents, cls):
        groups[c].append(s)
    out, inserted = [], []
    for k in SEC_ORDER:
        g = groups[k]
        if not g: continue
        # emphasis
        if k == 'share':
            g = [hl_count(x) for x in g]
        if k == 'src':
            g = [bold_titles(x, 3) for x in g]
        if k == 'share' and SRC.search(' '.join(g)) and not groups['src']:
            # only «titles» right after «کتاب» are book names here
            g = [re.sub(r'(کتاب(?:‌های)?\s+)(«[^»]+»)(?!\*)', r'\1**\2**', x) for x in g]
        title = SEC_TITLE[k]
        # a leading «label: …» sentence that names the section becomes the header itself
        first = g[0]
        c = colon_at(first)
        lab = first[:c].strip() if c > 0 else ''
        use_label = lab and len(lab) <= 32 and len(lab.split()) <= 4 and k in ('strat', 'src', 'topics') \
            and re.search(r'راهبرد|منابع|منبع|محور', lab)
        if use_label:
            out.append('## ' + lab)
            rest = first[c + 1:].strip()
            body = []
            parts = strat_split(rest) if k == 'strat' else (depth_split(rest, ['؛ ']) if '؛' in rest else [])
            if len(parts) < 2 and k != 'strat':
                parts = list_split(rest)
            if parts: body += ['- ' + clean_item(x) for x in parts]
            else: render_sentence(rest, k, body)
            out += body
            g = g[1:]
        else:
            out.append('## ' + title); inserted.append(title)
        for s in g:
            render_sentence(s, k, out)
    return '\n'.join(out), inserted

# ---------------------------------------------------------------- content.json strings
def style_content(text, is_domain):
    if not text.strip(): return text, []
    lines = text.split('\n')
    inserted = []
    out = []
    sec = ''
    for ln in lines:
        t = ln.strip()
        if t.startswith('##'):
            sec = t
            out.append(ln); continue
        m = re.match(r'^(امتیاز ۱۴۰۴|سهم در کل|تعداد سؤال)\s*:\s*(.+)$', t)
        if m and '==' not in t:
            out.append(f'{m.group(1)}: =={m.group(2)}=='); continue
        m = re.match(r'^(منبع رسمی|کتاب رسمی)\s*:\s*(.+)$', t)
        if m and '**' not in t:
            out.append(f'{m.group(1)}: ' + bold_titles(m.group(2), 1)); continue
        if ('منابع رسمی' in sec or sec.strip('# ').startswith('منبع')) and re.match(r'^[-•] ', t) and '**' not in t:
            out.append('- **' + t[2:].strip() + '**'); continue
        out.append(ln)
    # sheets with sections open with a «سهم در آزمون» header over the leading fact rows
    has_sections = any(l.strip().startswith('##') for l in out)
    if has_sections and out and not out[0].strip().startswith('##') and re.match(r'^[^:]{1,40}:\s*\S', out[0].strip()):
        out.insert(0, '## سهم در آزمون'); inserted.append('سهم در آزمون')
    return '\n'.join(out), inserted

# ---------------------------------------------------------------- main
def main():
    ts = int(time.time())
    os.makedirs(ORIG, exist_ok=True)
    c = json.load(open(CJ))
    n = json.load(open(NJ))
    report, bad = [], 0
    for d in c['domains']:
        for obj, key, dom in [(d, 'description', True)] + [(s, 'note', False) for s in d['subjects']]:
            o = obj.get(key, '')
            if '==' in o:  # already styled
                continue
            new, ins = style_content(o, dom)
            miss, extra = check(o, new, ins)
            if miss or extra:
                bad += 1; report.append(f'DIFF content {obj["id"]}.{key} missing={dict(miss)} extra={dict(extra)}')
            obj[key] = new
            report.append(f'ok content {obj["id"]}.{key} {len(o)}->{len(new)} headers+{len(ins)}')
    for s in n:
        o = s.get('summary', '')
        new, ins = style_summary(o)
        miss, extra = check(o, new, ins)
        if miss or extra:
            bad += 1; report.append(f'DIFF summary {s["subjectId"]} missing={dict(miss)} extra={dict(extra)}')
        s['summary'] = new
        report.append(f'ok summary {s["subjectId"]} {len(o)}->{len(new)} lines={new.count(chr(10)) + 1} headers+{len(ins)}')
    print('\n'.join(report))
    print('DIFFS', bad)
    if DRY or bad:
        print('not written' + (' (dry run)' if DRY else ''))
        json.dump({'content': {d['id']: [d['description']] + [x['note'] for x in d['subjects']] for d in c['domains']},
                   'summary': {s['subjectId']: s['summary'] for s in n}},
                  open(f'{ROOT}/reports/notes_style_preview.json', 'w'), ensure_ascii=False, indent=1)
        return 1 if bad else 0
    shutil.copy(CJ, f'{ORIG}/content.json.{ts}')
    shutil.copy(NJ, f'{ORIG}/notes.json.{ts}')
    # re-read notes.json right before writing so a concurrent lesson merge is not lost; only summaries change
    n2 = json.load(open(NJ))
    summ = {s['subjectId']: s['summary'] for s in n}
    for s in n2:
        if s['subjectId'] in summ: s['summary'] = summ[s['subjectId']]
    json.dump(n2, open(NJ, 'w'), ensure_ascii=False, separators=(',', ':'))
    raw = open(CJ).read()
    indent = 1 if raw.startswith('{\n ') and not raw.startswith('{\n  ') else (2 if raw.startswith('{\n  ') else None)
    json.dump(c, open(CJ, 'w'), ensure_ascii=False, indent=indent, separators=(',', ':') if indent is None else None)
    print('written; backups', f'{ORIG}/content.json.{ts}', f'{ORIG}/notes.json.{ts}')
    return 0

if __name__ == '__main__':
    sys.exit(main())
