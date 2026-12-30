#!/usr/bin/env python3
"""order_cm.py — order a lesson's mnemonic codes (کدینگ) and mindmap by the lesson's own teaching order.

Usage:  python3 codes/order_cm.py <lesson_id> [...]        (one or more ids)
        python3 codes/order_cm.py --all [--exclude id ...]
        add --dry  to only report (no writes); --audit writes reports/order_cm_audit.json
        (items not found in own body); --report writes reports/order_cm_report.json (default with --all)

Deterministic and idempotent: running twice gives the same files. Never changes wording, never drops items.

Sections.  Every lesson body has exactly two «##» headings («از صفر…» and «اگر فقط ۱۰ دقیقه…»), so the
real teaching sections are the «###» headings.  The section list is: [the text under «## از صفر» before its
first «###»] + every «###» heading in body order.  `sec` = 1-based index into that list (0 = not matched),
`sec_t` = that heading's cleaned text.  Matching prefers the teaching sections; recap sections
(«نکات تستی کامل», «جمع‌بندی در یک نگاه», «اگر فقط ۱۰ دقیقه») are used only when nothing else matches.

Codes: each code is assigned the best-scoring section (heading overlap with title, title phrase in text,
its keys' terms found in the section, title words in the section); codes are stably sorted by
(section, first position of their topic inside it); unmatched codes go to the end in original order and
get sec=0, sec_t="".
Mindmap: top-level branches are scored the same way using the branch text + all its descendants' texts and
stably sorted by position; children of a matched branch (recursively) are reordered by the first position of
their own exact text (word-bounded, >=5 chars) in the teaching sections from the branch's section onward, and
only when EVERY sibling is found (otherwise left as is).  Section pools, in priority: real «###» teaching
sections, then the «از صفر» overview text, then recap sections.
Backups: reports/orig/order_<id>.json written once (never overwritten).
"""
import json, os, re, sys, glob

ROOT = '/workspace/work/moalem2'
LDIR = f'{ROOT}/codes/L'
BDIR = f'{ROOT}/reports/orig'

# ---------------- normalization ----------------
_DIAC = re.compile('[\u064B-\u065F\u0670\u0640]')
_TR = str.maketrans({'ي': 'ی', 'ى': 'ی', 'ك': 'ک', 'ة': 'ه', 'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ؤ': 'و', 'ئ': 'ی',
                     '۰': '0', '۱': '1', '۲': '2', '۳': '3', '۴': '4', '۵': '5', '۶': '6', '۷': '7', '۸': '8', '۹': '9',
                     '٠': '0', '١': '1', '٢': '2', '٣': '3', '٤': '4', '٥': '5', '٦': '6', '٧': '7', '٨': '8', '٩': '9',
                     '\u200c': ' ', '\u200d': ' ', '\u200f': ' ', '\u200e': ' ', '\u00a0': ' '})
_PUNCT = re.compile(r'[^\w\s]|_', re.U)


def norm(s):
    s = _DIAC.sub('', (s or '').translate(_TR)).lower()
    s = _PUNCT.sub(' ', s)
    return re.sub(r'\s+', ' ', s).strip()


STOP = set(norm(w) for w in '''و در به از که با را این آن برای تا یا هم نیز اما است هست بود شود شده می ها های ی ای
 یک دو سه چه چرا چگونه چیست کدام هر همه بر به‌جای بی پس اگر نه ولی را کی کجا وقتی چون ما من او آنها
 درس اصل نکته کلید کد رمز رمزینگ کدینگ مقایسه تقابل یا یعنی کل نوع انواع تا ترتیب فهرست جمله'''.split())


def toks(s):
    out = []
    for w in norm(s).split():
        if w in STOP or (len(w) < 2 and not w.isdigit()):
            continue
        out.append(w)
    return out


def tok_eq(a, b):
    if a == b:
        return True
    if a.isdigit() or b.isdigit():
        return False
    s, l = (a, b) if len(a) <= len(b) else (b, a)
    return len(s) >= 3 and l.startswith(s) and len(l) - len(s) <= 3


def has_tok(t, tokset):
    return t in tokset or any(tok_eq(t, x) for x in tokset)


# ---------------- sections ----------------
RECAP = [norm(x) for x in ('نکات تستی کامل', 'جمع‌بندی در یک نگاه', 'اگر فقط ۱۰ دقیقه وقت داری')]


def clean_heading(h):
    h = re.sub(r'^#+\s*', '', h)
    h = re.sub(r'[*_`]+', '', h)
    return re.sub(r'\s+', ' ', h).strip()


def sections(body):
    """List of dicts: title, start (char offset of section text), text, ntext, tokset, htoks, recap."""
    lines = body.split('\n')
    offs, o = [], 0
    for l in lines:
        offs.append(o); o += len(l) + 1
    secs, cur, in_recap = [], None, False
    for i, l in enumerate(lines):
        if l.startswith('## ') and not l.startswith('### '):
            in_recap = norm(clean_heading(l)).startswith(RECAP[2])
            cur = {'title': clean_heading(l), 'start': offs[i], 'lines': [], 'recap': in_recap, 'h2': True}
            secs.append(cur)
        elif l.startswith('### '):
            t = clean_heading(l)
            cur = {'title': t, 'start': offs[i], 'lines': [], 'h2': False,
                   'recap': in_recap or any(norm(t).startswith(r) for r in RECAP)}
            secs.append(cur)
        elif cur is not None:
            cur['lines'].append(l)
    out = []
    for s in secs:
        txt = '\n'.join(s['lines'])
        if s['h2'] and not txt.strip():
            continue  # a «##» with nothing before its first «###» is not a section of its own
        if s['h2'] and s['recap']:
            # «اگر فقط ۱۰ دقیقه» intro text: keep as recap section
            pass
        s['text'] = txt
        s['ntext'] = ' ' + norm(s['title'] + ' \n ' + txt) + ' '
        s['tokset'] = set(toks(s['title'] + ' ' + txt))
        s['htoks'] = toks(s['title'])
        out.append(s)
    for k, s in enumerate(out, 1):
        s['idx'] = k
    return out


def phrase_pos(ph, ntext, strict=False):
    """Position of normalized phrase ph (word-bounded) in ntext, or -1."""
    ph = norm(ph)
    if len(ph) < 2:
        return -1
    i = ntext.find(' ' + ph + ' ')
    if i < 0 and len(ph) >= 4 and not strict:
        i = ntext.find(' ' + ph)  # allow suffixes (ها/ی/…)
    return i


def score_section(sec, title, terms):
    """Score how well (title, terms) belongs to section sec; returns (score, pos_in_section)."""
    tt = toks(title)
    sc, pos = 0.0, []
    if tt and sec['htoks']:
        ov = sum(1 for t in tt if any(tok_eq(t, h) for h in sec['htoks']))
        sc += 3.0 * ov / len(tt)
    p = phrase_pos(title, sec['ntext'])
    if p >= 0:
        sc += 2.0; pos.append(p)
    if tt:
        sc += 0.5 * sum(1 for t in tt if has_tok(t, sec['tokset'])) / len(tt)
    terms = [x for x in terms if norm(x) and norm(x) != norm(title)]
    if terms:
        hits = 0
        for x in terms:
            q = phrase_pos(x, sec['ntext'])
            if q >= 0:
                hits += 1; pos.append(q)
        sc += 1.5 * hits / len(terms)
    return sc, (min(pos) if pos else 0)


THRESH = 1.0


def locate(secs, title, terms):
    """Return (section, pos_in_section) or (None, None)."""
    best = None
    # pools in priority order: real teaching «###» sections, then the «از صفر» overview text, then recaps
    for pool in ([s for s in secs if not s['recap'] and not s['h2']],
                 [s for s in secs if not s['recap'] and s['h2']],
                 [s for s in secs if s['recap']]):
        for s in pool:
            sc, p = score_section(s, title, terms)
            if sc >= THRESH and (best is None or sc > best[0] + 1e-9):
                best = (sc, s, p)
        if best:
            return best[1], best[2]
    return None, None


# ---------------- codes ----------------
def code_terms(c):
    terms = []
    for kv in c.get('keys') or []:
        if isinstance(kv, list) and len(kv) == 2 and isinstance(kv[1], str):
            terms.append(kv[1])
        elif isinstance(kv, dict) and isinstance(kv.get('term'), str):
            terms.append(kv['term'])
    out = []
    for t in terms:  # split compound terms like «موضوعات = جسم» into their pieces
        parts = [x.strip() for x in re.split(r'[=،,/:؛()«»\-–—]+', t) if len(norm(x)) >= 2]
        out.extend(parts if len(parts) > 1 else [t])
    return out


def order_codes(codes, secs):
    keyed, matched = [], 0
    for i, c in enumerate(codes):
        s, p = locate(secs, c.get('title', ''), code_terms(c))
        c = dict(c)
        if s is None:
            c['sec'], c['sec_t'] = 0, ''
            keyed.append(((1, 0, 0), i, c))
        else:
            matched += 1
            c['sec'], c['sec_t'] = s['idx'], s['title']
            keyed.append(((0, s['idx'], p), i, c))
    keyed.sort(key=lambda x: (x[0], x[1]))
    return [c for _, _, c in keyed], matched


# ---------------- mindmap ----------------
def labels(n):
    yield n.get('t', '')
    for c in n.get('c', []) or []:
        yield from labels(c)


def reorder_children(node, ntext_all):
    ch = node.get('c') or []
    if len(ch) >= 2:
        pos = [phrase_pos(c.get('t', ''), ntext_all, strict=True) if len(norm(c.get('t', ''))) >= 5 else -1
               for c in ch]
        if all(p >= 0 for p in pos):
            node['c'] = [c for _, _, c in sorted(zip(pos, range(len(ch)), ch), key=lambda x: (x[0], x[1]))]
    for c in node.get('c') or []:
        reorder_children(c, ntext_all)


def order_mindmap(mm, secs, body):
    if not mm or not mm.get('c'):
        return mm, 0, 0, []
    mm = json.loads(json.dumps(mm, ensure_ascii=False))
    keyed, matched, unm, sidx = [], 0, [], {}
    for i, b in enumerate(mm['c']):
        desc = list(labels(b))[1:]
        s, p = locate(secs, b.get('t', ''), desc)
        if s is None:
            keyed.append(((1, 0, 0), i, b)); unm.append(b.get('t', ''))
            sidx[id(b)] = None
        else:
            matched += 1
            keyed.append(((0, s['idx'], p), i, b))
            sidx[id(b)] = s['idx']
    keyed.sort(key=lambda x: (x[0], x[1]))
    mm['c'] = [b for _, _, b in keyed]
    for b in mm['c']:
        k = sidx[id(b)]
        if k is None:
            continue  # unmatched branch: leave its children as they are
        # children are searched from the branch's own section onward (teaching sections only)
        txt = ' ' + ' '.join(x['ntext'] for x in secs if not x['recap'] and not x['h2'] and x['idx'] >= k) + ' '
        reorder_children(b, txt)
    return mm, matched, len(mm['c']), unm


# ---------------- driver ----------------
def process(lid, dry=False):
    p = f'{LDIR}/{lid}.json'
    raw = open(p, encoding='utf-8').read()
    d = json.loads(raw)
    body = d.get('body', '')
    secs = sections(body)
    codes = d.get('codes') or []
    new_codes, cm = order_codes(codes, secs)
    new_mm, mmm, mmn, mm_unm = order_mindmap(d.get('mindmap') or {}, secs, body)
    # integrity: same items, same wording
    strip = lambda c: json.dumps({k: v for k, v in c.items() if k not in ('sec', 'sec_t')}, ensure_ascii=False, sort_keys=True)
    assert sorted(map(strip, codes)) == sorted(map(strip, new_codes)), lid
    assert sorted(labels(d.get('mindmap') or {})) == sorted(labels(new_mm)), lid
    code_moved = [strip(c) for c in codes] != [strip(c) for c in new_codes]
    mm_moved = json.dumps(d.get('mindmap') or {}, ensure_ascii=False) != json.dumps(new_mm, ensure_ascii=False)
    nd = dict(d)
    if codes:
        nd['codes'] = new_codes
    if d.get('mindmap'):
        nd['mindmap'] = new_mm
    changed = json.dumps(nd, ensure_ascii=False) != json.dumps(d, ensure_ascii=False)
    if changed and not dry:
        os.makedirs(BDIR, exist_ok=True)
        bp = f'{BDIR}/order_{lid}.json'
        if not os.path.exists(bp):
            open(bp, 'w', encoding='utf-8').write(raw)
        tmp = p + '.tmp'
        json.dump(nd, open(tmp, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
        os.replace(tmp, p)
    return {'id': lid, 'codes': len(codes), 'codes_matched': cm, 'code_moved': code_moved,
            'mm_branches': mmn, 'mm_matched': mmm, 'mm_moved': mm_moved, 'changed': changed,
            'code_unm': [c['title'] for c in new_codes if not c.get('sec')], 'mm_unm': mm_unm}


def main(argv):
    dry = '--dry' in argv
    flags = [a for a in argv if a in ('--audit', '--report')]
    argv = [a for a in argv if a not in ('--dry', '--audit', '--report')]
    excl = set()
    if '--exclude' in argv:
        k = argv.index('--exclude'); excl = set(argv[k + 1:]); argv = argv[:k]
    if '--all' in argv:
        ids = sorted(os.path.basename(f)[:-5] for f in glob.glob(f'{LDIR}/*.json'))
    else:
        ids = argv
    ids = [i for i in ids if i not in excl]
    res = []
    for lid in ids:
        try:
            res.append(process(lid, dry))
        except Exception as e:
            print('ERR', lid, repr(e)); continue
    tc = sum(r['codes'] for r in res); tcm = sum(r['codes_matched'] for r in res)
    tb = sum(r['mm_branches'] for r in res); tbm = sum(r['mm_matched'] for r in res)
    print(f"lessons {len(res)}  written/changed {sum(r['changed'] for r in res)}  "
          f"codes reordered in {sum(r['code_moved'] for r in res)}  mindmap reordered in {sum(r['mm_moved'] for r in res)}")
    print(f"codes matched {tcm}/{tc} ({100*tcm/max(tc,1):.1f}%)   mindmap branches matched {tbm}/{tb} ({100*tbm/max(tb,1):.1f}%)")
    if '--all' in argv or '--report' in flags:
        json.dump(res, open(f'{ROOT}/reports/order_cm_report.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    else:
        for r in res:
            print(f"  {r['id']}: codes {r['codes_matched']}/{r['codes']} mindmap {r['mm_matched']}/{r['mm_branches']}"
                  + (f"  UNMATCHED codes {r['code_unm']}" if r['code_unm'] else '')
                  + (f"  UNMATCHED branches {r['mm_unm']}" if r['mm_unm'] else ''))
    if '--audit' in flags:
        audit(ids)
    return res


def found_in(text, ntext, tokset):
    if phrase_pos(text, ntext) >= 0:
        return True
    tt = toks(text)
    return bool(tt) and sum(1 for t in tt if has_tok(t, tokset)) / len(tt) >= 0.6


def audit(ids):
    """List codes / mindmap leaves whose text is not found in their own lesson body, with other lessons where
    the exact phrase does occur (possible misplaced items). Writes reports/order_cm_audit.json."""
    allb = {}
    for f in glob.glob(f'{LDIR}/*.json'):
        try:
            allb[os.path.basename(f)[:-5]] = ' ' + norm(json.load(open(f, encoding='utf-8')).get('body', '')) + ' '
        except Exception:
            pass
    out = []
    for lid in ids:
        d = json.load(open(f'{LDIR}/{lid}.json', encoding='utf-8'))
        nb = allb.get(lid, ''); ts = set(toks(d.get('body', '')))
        items = [('code', c.get('title', ''), [c.get('title', '')] + code_terms(c)) for c in d.get('codes') or []]
        def leaves(n, path):
            if not n.get('c'):
                yield path + [n.get('t', '')]
            for c in n.get('c') or []:
                yield from leaves(c, path + [n.get('t', '')])
        mm = d.get('mindmap') or {}
        for b in mm.get('c') or []:
            for pth in leaves(b, []):
                items.append(('leaf', ' > '.join(pth), [pth[-1]]))
        for kind, label, texts in items:
            tx = [t for t in texts if t]
            if found_in(tx[0], nb, ts) if tx else True:
                continue
            if len(tx) > 1 and sum(found_in(t, nb, ts) for t in tx[1:]) * 2 >= len(tx) - 1:
                continue  # code: at least half of its key terms are in this lesson's body
            others = sorted(k for k, v in allb.items() if k != lid and any(
                len(norm(t)) >= 5 and phrase_pos(t, v, strict=True) >= 0 for t in texts if t))
            out.append({'lesson': lid, 'kind': kind, 'text': label, 'also_in': others[:8]})
    json.dump(out, open(f'{ROOT}/reports/order_cm_audit.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f"audit: {len(out)} items not found in own body "
          f"({sum(o['kind']=='code' for o in out)} codes, {sum(o['kind']=='leaf' for o in out)} leaves); "
          f"{sum(bool(o['also_in']) for o in out)} of them occur verbatim in another lesson")
    return out


if __name__ == '__main__':
    main(sys.argv[1:])
