#!/usr/bin/env python3
"""build_extras.py — per-lesson study extras: key points, cloze (fill-in-the-blank), frequent past questions.

Usage:  python3 codes/extras/build_extras.py            (all lessons in codes/L)
        python3 codes/extras/build_extras.py <id> ...   (some lessons; frequent-matching still uses the whole subject)
        add --report to write reports/extras_report.json (match scores, for auditing)

Deterministic and idempotent: same inputs -> byte-identical codes/extras/<id>.json.  Reads only
codes/L/<id>.json (body), Moalem28/app/src/main/assets/past.json and notes.json (titles only, read-only).
Everything written is copied from the lesson body or past.json; nothing is invented.
Section numbering (`sec`) is the one in codes/order_cm.py (1 = «از صفر» overview, then every «###» in body order).
See codes/extras/SCHEMA.md for the output format.
"""
import json, os, re, sys, glob, math
from collections import Counter, defaultdict

ROOT = '/workspace/work/moalem2'
sys.path.insert(0, f'{ROOT}/codes')
import order_cm as OC  # noqa: E402  (norm, toks, sections, locate)

LDIR = f'{ROOT}/codes/L'
OUT = f'{ROOT}/codes/extras'
PAST = f'{ROOT}/Moalem28/app/src/main/assets/past.json'
NOTES = f'{ROOT}/Moalem28/app/src/main/assets/notes.json'
norm, toks = OC.norm, OC.toks

KP_MIN, KP_TARGET, KP_MAX = 8, 10, 12
CZ_MIN, CZ_TARGET, CZ_MAX = 10, 12, 15
FQ_MAX = 10
# frequent-question link thresholds (calibrated by manual review, see SCHEMA.md / report)
FQ_MIN_SCORE = 0.22      # idf-weighted coverage of the question by the best lesson
FQ_MIN_MARGIN = 0.08     # best minus second-best lesson coverage
FQ_MIN_ANS = 0.5         # coverage of the correct option's terms by the best lesson (when a key exists)
DUP_SIM = 0.55           # two questions on the same concept (stem + correct option cosine)
DUP_SIM_SAME_ANS = 0.28  # ... or this similar and the same (non-trivial) correct option


FLAGS = ('چک شود', 'تأیید نشده', 'تایید نشده')


def flagged(t):
    return any(f in (t or '') for f in FLAGS)


def clean_explain(t):
    t = re.sub(r'\s*[(（][^()（）]*(?:' + '|'.join(FLAGS) + r')[^()（）]*[)）]', '', t or '').strip()
    return '' if flagged(t) else t


def clean_md(s):
    s = re.sub(r'\*\*|__|`', '', s)
    s = re.sub(r'^\s*(?:[-*]|\d+[.)])\s+', '', s)
    s = re.sub(r'^\s*>\s*', '', s)
    return re.sub(r'\s+', ' ', s).strip()


# ---------------- light Persian stemming for matching ----------------
SUFF = ('هایی', 'ترین', 'های', 'ها', 'تر', 'ات', 'ان', 'ی')


def stem(w):
    if w.isdigit():
        return w
    for s in SUFF:
        if w.endswith(s) and len(w) - len(s) >= 3:
            return w[:-len(s)]
    return w


def feats(text):
    ts = [stem(t) for t in toks(text)]
    f = Counter(ts)
    f.update(a + '_' + b for a, b in zip(ts, ts[1:]))
    return f


# ---------------- body parsing ----------------
def line_table(body):
    """[(offset, line)] for every line."""
    out, o = [], 0
    for l in body.split('\n'):
        out.append((o, l)); o += len(l) + 1
    return out


def sec_at(secs, off):
    k = 1
    for s in secs:
        if s['start'] <= off:
            k = s['idx']
        else:
            break
    return k


def table_after(body, heading_re):
    """Rows (list of cells) of the first table under the first heading matching heading_re; header row returned separately."""
    m = re.search(r'^###\s*' + heading_re + r'[^\n]*\n(.*?)(?=^##|\Z)', body, re.S | re.M)
    if not m:
        return None, [], -1
    rows = []
    for l in m.group(1).split('\n'):
        if l.strip().startswith('|'):
            cells = [c.strip() for c in l.strip().strip('|').split('|')]
            if all(re.fullmatch(r':?-{2,}:?', c) for c in cells if c):
                continue
            rows.append(cells)
    if not rows:
        return None, [], m.start()
    return rows[0], rows[1:], m.start()


def emphasis_text(body):
    """Text the lesson itself marks as most important: «اگر فقط ۱۰ دقیقه», «جمع‌بندی در یک نگاه», «> نکته تستی»."""
    parts = []
    m = re.search(r'^## اگر فقط[^\n]*\n(.*?)(?=^### |\Z)', body, re.S | re.M)
    if m:
        parts.append(m.group(1))
    m = re.search(r'^### جمع‌بندی در یک نگاه[^\n]*\n(.*?)(?=^##|\Z)', body, re.S | re.M)
    if m:
        parts.append(m.group(1))
    parts += [l for l in body.split('\n') if l.startswith('>')]
    return '\n'.join(parts)


def jacc(a, b):
    return len(a & b) / max(1, len(a | b))


# ---------------- key points ----------------
def key_points(body, secs, emph_set, past_set):
    hdr, rows, _ = table_after(body, 'نکات تستی کامل')
    thdr, trows, _ = table_after(body, 'دام‌های رایج')
    cands = []
    for kind, hh, rr in (('point', hdr, rows), ('trap', thdr, trows)):
        if not rr:
            continue
        is_trap_col = kind == 'trap' and hh and norm(hh[0]).startswith(norm('دام'))
        for i, r in enumerate(rr):
            if len(r) < 2 or not clean_md(r[0]) or not clean_md(r[1]):
                continue
            title, text = clean_md(r[0]), clean_md(' | '.join(r[1:]))
            full = f'{title}: {text}'
            if flagged(full):
                continue
            ts = set(stem(t) for t in toks(full))
            if not ts:
                continue
            sc = len(ts & emph_set) / len(ts)               # stressed again in the lesson's own recap
            sc += 0.8 * (len(ts & past_set) / len(ts))      # touched by past exam questions of this lesson
            if norm(title) and (' ' + norm(title) + ' ') in emph_set_text[0]:
                sc += 0.3
            if len(full) > 170:
                sc -= 0.25 + (len(full) - 170) / 400
            if kind == 'trap':
                sc += 0.15
            s, p = OC.locate(secs, title, [x for x in re.split(r'[؛،;,]', text) if len(norm(x)) >= 3][:6])
            sec = s['idx'] if s else 0
            cands.append({'kind': 'trap' if is_trap_col else ('trap_q' if kind == 'trap' else 'point'),
                          'title': title, 'text': text, 'sec': sec, '_pos': (s['start'] + (p or 0)) if s else 10 ** 9,
                          '_sc': sc, '_ts': ts, '_i': (0 if kind == 'point' else 1, i)})
    # greedy pick: score, minus repetition of section / near-duplicate content
    chosen, per_sec, ntrap = [], Counter(), 0
    pool = sorted(cands, key=lambda c: (-c['_sc'], c['_i']))
    while pool and len(chosen) < KP_TARGET:
        best, bv = None, None
        for c in pool:
            v = c['_sc'] - 0.25 * per_sec[c['sec']]
            if any(jacc(c['_ts'], x['_ts']) > 0.45 for x in chosen):
                v -= 1.0
            if c['kind'] != 'point' and ntrap >= 3:
                v -= 1.0
            if bv is None or v > bv + 1e-12:
                best, bv = c, v
        pool.remove(best); chosen.append(best); per_sec[best['sec']] += 1
        ntrap += best['kind'] != 'point'
    chosen.sort(key=lambda c: (c['sec'] if c['sec'] else 10 ** 6, c['_pos'], c['_i']))
    out = []
    for c in chosen:
        d = {'kind': 'trap' if c['kind'] != 'point' else 'point', 'title': c['title'], 'text': c['text'],
             'sec': c['sec']}
        out.append(d)
    return out


emph_set_text = ['']  # normalized emphasis text of the current lesson (set per lesson)

# ---------------- cloze ----------------
GENERIC = set(norm(w) for w in '''نه نیست است همه فقط هر دو هم یک نیز درست نادرست غلط بله خیر مثال نکته اول دوم سوم
 همیشه هرگز کمتر بیشتر مهم‌ترین مهم بالا پایین'''.split())
RECAP_T = [norm(x) for x in ('نکات تستی کامل', 'جمع‌بندی در یک نگاه', 'اگر فقط ۱۰ دقیقه', 'دام‌های رایج')]
FA_DIG = str.maketrans('0123456789', '۰۱۲۳۴۵۶۷۸۹')
YEAR = re.compile(r'^[۱1][۲-۴2-49][۰-۹0-9]{2}$')


def clause_of(sent, ans):
    """Shortest natural clause (split on ؛ / . / :) of sent containing ans, when sent is long."""
    if len(sent) <= 200:
        return sent
    parts = re.split(r'(?<=[؛.!؟])\s+', sent)
    for p in parts:
        if ans in p and 25 <= len(p) <= 220:
            return p.strip()
    return None


def bold_spans(raw):
    return [m.group(1) for m in re.finditer(r'\*\*([^*\n]+?)\*\*', raw)]


NUM = re.compile(r'(?<![\w/٫.,])[0-9۰-۹]+(?:[٫.][0-9۰-۹]+)?(?:\s?[٪%])?(?![\w/٫.,])')  # \w: no number glued to a letter (Q1, 5M)

PAIRS = (('«', '»'), ('(', ')'), ('[', ']'), ('{', '}'), ('“', '”'))
DANGLING = set(norm(w) for w in 'و یا را از به در که با تا بر'.split())
LESSON_ID = re.compile(r'\b[a-z]_[a-z]+(?:_\d+)+\b')


def junk_blank(text, ans):
    """True for a blank a learner cannot fill fairly: glued to a letter or digit (Q____, غیر____ی, ____اند),
    an answer with unbalanced brackets/quotes (bold span cut mid-bracket), a one-character answer, an answer ending
    in a dangling conjunction/preposition, a stray underscore (English gap «_») or an internal lesson id in the text."""
    i = text.find('____')
    if i < 0 or text.count('____') != 1:
        return True
    pre, post = text[:i], text[i + 4:]
    if (pre and re.match(r'\w', pre[-1])) or (post and re.match(r'\w', post[0])):
        return True
    a = ans.strip()
    if len(a) < 2:
        return True
    if any(a.count(o) != a.count(c) for o, c in PAIRS) or a.count('"') % 2:
        return True
    words = a.split()
    if len(words) > 1 and norm(words[-1]) in DANGLING:
        return True
    if '_' in pre + post or LESSON_ID.search(text):
        return True
    return False


def number_cands(body, secs, recap_secs, have):
    """Fallback blanks: plain numbers in teaching prose (used only when bold blanks are too few)."""
    out = []
    for off, raw in line_table(body):
        st = raw.strip()
        if not st or st.startswith('#') or st.startswith('|'):
            continue
        sec = sec_at(secs, off) if secs and off >= secs[0]['start'] else 1
        if sec in recap_secs:
            continue
        sent = clean_md(raw)
        if flagged(sent) or len(sent) > 200:
            continue
        for m in NUM.finditer(sent):
            ans = m.group(0)
            if off in have or sent.count(ans) != 1 or len(sent) - len(ans) < 20:
                continue
            if m.start() < 3 or sent[max(0, m.start() - 1)] == '(' or sent[m.end():m.end() + 1] == ')':
                continue  # a bare number at the start or alone in brackets is not a meaningful blank
            if junk_blank(sent.replace(ans, '____', 1), ans):
                continue
            out.append({'text': sent.replace(ans, '____', 1), 'answer': ans,
                        'hint': 'سال' if YEAR.match(norm(ans)) else 'عدد', 'sec': sec,
                        '_sc': -1.0, '_off': off, '_na': norm(ans), '_line': off})
            break  # one per line
    return out


def cloze_items(body, secs, emph_norm, past_norm):
    recap_secs = {s['idx'] for s in secs if s['recap'] or any(norm(s['title']).startswith(r) for r in RECAP_T)}
    cands = []
    for off, raw in line_table(body):
        st = raw.strip()
        if not st or st.startswith('#') or st.startswith('|'):
            continue
        sec = sec_at(secs, off)
        if off >= (secs[0]['start'] if secs else 0) and sec in recap_secs:
            continue
        if off < (secs[0]['start'] if secs else 0):
            sec = 1
        sent = clean_md(raw)
        if flagged(sent):
            continue
        is_tip = st.startswith('>')
        seen_ans = set()
        for b in bold_spans(raw):
            ans = b.strip().strip('«»"\'():،؛.,').strip()
            if ans.endswith(':') or b.strip().endswith(':') or b.strip().endswith('：'):
                continue
            if not (2 <= len(ans) <= 40) or len(ans.split()) > 5 or norm(ans) in GENERIC or not norm(ans):
                continue
            if ans in seen_ans:
                continue
            seen_ans.add(ans)
            text_src = clause_of(sent, ans)
            if not text_src or text_src.count(ans) != 1:
                continue
            if len(text_src) - len(ans) < 20:  # the rest of the sentence must give context
                continue
            if junk_blank(text_src.replace(ans, '____', 1), ans):
                continue
            na = norm(ans)
            sc = 0.0
            digit = bool(re.search(r'[0-9۰-۹]', ans))
            if digit:
                sc += 1.5
            if re.search(r'[A-Za-z]', ans) and not re.search(r'[\u0600-\u06FF]', ans):
                sc -= 0.8
            if is_tip:
                sc += 1.0
            if (' ' + na + ' ') in emph_norm:
                sc += 1.0
            if (' ' + na + ' ') in past_norm:
                sc += 1.2
            nw = len(ans.split())
            sc += 0.4 if nw <= 3 else 0.0
            if sent.startswith(b.strip()) or text_src.startswith(ans):
                sc -= 0.2  # leading labels are weaker blanks
            if YEAR.match(OC.norm(ans).replace(' ', '')):
                hint = 'سال'
            elif digit and re.fullmatch(r'[0-9۰-۹/.,٫\- ]+', ans):
                hint = 'عدد'
            else:
                hint = (f'{nw} کلمه'.translate(FA_DIG)) if nw > 1 else ''
            cands.append({'text': text_src.replace(ans, '____', 1), 'answer': ans, 'hint': hint, 'sec': sec,
                          '_sc': sc, '_off': off, '_na': na, '_line': off})
    if len({c['_line'] for c in cands}) < CZ_MIN:
        cands += number_cands(body, secs, recap_secs, {c['_line'] for c in cands})
    chosen, per_sec, used_ans, used_line = [], Counter(), set(), Counter()
    max_per_line = 1 if len({c['_line'] for c in cands}) >= CZ_MIN else 2
    pool = sorted(cands, key=lambda c: (-c['_sc'], c['_off'], c['answer']))
    while pool and len(chosen) < CZ_TARGET:
        pool = [c for c in pool if used_line[c['_line']] < max_per_line]
        if not pool:
            break
        best, bv = None, None
        for c in pool:
            v = c['_sc'] - 0.35 * per_sec[c['sec']] - 5.0 * used_line[c['_line']]
            if c['_na'] in used_ans:
                v -= 3
            if bv is None or v > bv + 1e-12:
                best, bv = c, v
        pool.remove(best)
        if best['_na'] in used_ans and len(chosen) >= CZ_MIN:
            continue
        chosen.append(best); per_sec[best['sec']] += 1; used_ans.add(best['_na']); used_line[best['_line']] += 1
    chosen.sort(key=lambda c: (c['_off'], c['text']))
    out = []
    for c in chosen:
        d = {'text': c['text'], 'answer': c['answer']}
        if c['hint']:
            d['hint'] = c['hint']
        d['sec'] = c['sec']
        out.append(d)
    return out


# ---------------- frequent past questions ----------------
def qtext(q, with_opts=True):
    parts = [q.get('q') or '']
    if with_opts:
        parts += q.get('options') or []
    a = q.get('answer', -1)
    if isinstance(a, int) and 0 <= a < len(q.get('options') or []):
        parts.append(q['options'][a])  # correct option counts twice
    return ' '.join(parts)


def vec(f, idf):
    v = {t: (1 + math.log(c)) * idf.get(t, 0) for t, c in f.items() if idf.get(t, 0) > 0}
    n = math.sqrt(sum(x * x for x in v.values())) or 1
    return {t: x / n for t, x in v.items()}


def cos(a, b):
    if len(a) > len(b):
        a, b = b, a
    return sum(x * b.get(t, 0) for t, x in a.items())


def match_frequent(lessons_by_subj, bodies, titles, past):
    """Link each past question (same subjectId) to the single best lesson of its subject.
    Score = idf-weighted coverage: share of the question's (stem + options + correct option) terms and bigrams,
    weighted by idf over the subject's lessons, that occur in the lesson (title + body).  Accept when the best
    lesson is clearly ahead of the runner-up and the correct option's own terms are mostly in that lesson.
    -> ({lesson_id: [ {exam, q, score} ]}, report rows)"""
    qs_by_subj = defaultdict(list)
    for e in past:
        for q in e['questions']:
            if q.get('subjectId'):
                qs_by_subj[q['subjectId']].append((e, q))
    links, report = defaultdict(list), []
    for subj, lids in sorted(lessons_by_subj.items()):
        if subj not in qs_by_subj or len(lids) < 2:
            continue
        lset = {l: set(feats(titles.get(l, '') + '\n' + bodies[l]).keys()) for l in lids}
        df = Counter()
        for st in lset.values():
            df.update(st)
        N = len(lids)

        def idf(t):
            return math.log((N + 1) / (df.get(t, 0) + 0.5))
        for e, q in qs_by_subj[subj]:
            qf = feats(qtext(q))
            tot = sum(idf(t) for t in qf)
            if not tot:
                continue
            sc = sorted(((sum(idf(t) for t in qf if t in lset[l]) / tot, l) for l in lids), key=lambda x: (-x[0], x[1]))
            (s1, l1), (s2, l2) = sc[0], sc[1]
            a = q.get('answer', -1)
            opts = q.get('options') or []
            acov = None
            if isinstance(a, int) and 0 <= a < len(opts):
                af = [t for t in feats(opts[a]) if '_' not in t]
                at = sum(idf(t) for t in af)
                if at:
                    acov = sum(idf(t) for t in af if t in lset[l1]) / at
            ok = s1 >= FQ_MIN_SCORE and s1 - s2 >= FQ_MIN_MARGIN and (acov is None or acov >= FQ_MIN_ANS)
            report.append({'exam_id': e['id'], 'n': q['n'], 'subj': subj, 'best': l1, 's1': round(s1, 3),
                           'second': l2, 's2': round(s2, 3), 'acov': None if acov is None else round(acov, 2),
                           'ok': ok, 'q': (q.get('q') or '')[:120]})
            if ok:
                links[l1].append({'exam': e, 'q': q, 'score': s1})
    return links, report


TRIVIAL_ANS = set(norm(x) for x in ('هیچ‌کدام', 'همه موارد', 'همه موارد فوق', 'هر سه مورد', 'هر دو مورد',
                                     'موارد الف و ب', 'الف و ب', 'گزینه ۱ و ۲'))


def ans_toks(q):
    a = q.get('answer', -1)
    opts = q.get('options') or []
    if not (isinstance(a, int) and 0 <= a < len(opts)) or norm(opts[a]) in TRIVIAL_ANS:
        return set()
    ts = set(stem(t) for t in toks(opts[a]))
    return ts if any(len(t) >= 3 and not t.isdigit() for t in ts) else set()


def same_answer(q1, q2):
    a, b = ans_toks(q1), ans_toks(q2)
    return bool(a and b) and jacc(a, b) >= 0.8


def group_frequent(items):
    if not items:
        return []
    # similarity on stem + correct option, idf over the matched set
    fs = [feats(qtext(it['q'], with_opts=False)) for it in items]
    df = Counter()
    for f in fs:
        df.update(f.keys())
    N = len(fs)
    idf = {t: math.log((N + 1) / (d + 0.5)) + 1.0 for t, d in df.items()}
    vs = [vec(f, idf) for f in fs]
    par = list(range(N))

    def find(x):
        while par[x] != x:
            par[x] = par[par[x]]; x = par[x]
        return x
    for i in range(N):
        for j in range(i + 1, N):
            exact = norm(items[i]['q'].get('q')) == norm(items[j]['q'].get('q')) and norm(items[i]['q'].get('q'))
            sim = cos(vs[i], vs[j])
            if exact or sim >= DUP_SIM or (sim >= DUP_SIM_SAME_ANS and same_answer(items[i]['q'], items[j]['q'])):
                par[find(i)] = find(j)
    groups = defaultdict(list)
    for i in range(N):
        groups[find(i)].append(items[i])
    out = []
    for g in groups.values():
        g.sort(key=lambda it: (-it['exam'].get('sortKey', 0), it['exam']['id'], it['q']['n']))
        rep = g[0]
        e, q = rep['exam'], rep['q']
        d = {'exam_id': e['id'], 'exam': e.get('exam', ''), 'year': e.get('year', ''), 'n': q['n'],
             'q': q.get('q', ''), 'options': q.get('options', []), 'answer': q.get('answer', -1),
             'keyType': e.get('keyType', '')}
        for k in ('explain', 'img', 'pimg'):
            v = clean_explain(q.get(k)) if k == 'explain' else q.get(k)
            if v:
                d[k] = v
        d['times'] = len({it['exam'].get('year', '') for it in g})   # distinct exam sittings (year labels)
        d['booklets'] = len(g)                                        # all occurrences incl. parallel booklets
        d['seen'] = [{'exam_id': it['exam']['id'], 'year': it['exam'].get('year', ''), 'n': it['q']['n']} for it in g]
        d['_sk'] = e.get('sortKey', 0)
        d['_score'] = max(it['score'] for it in g)
        out.append(d)
    out.sort(key=lambda d: (-d['times'], -d['_sk'], -d['_score'], d['exam_id'], d['n']))
    out = out[:FQ_MAX]
    for d in out:
        d.pop('_sk'); d.pop('_score')
    return out


# ---------------- main ----------------
def main(argv):
    rep_flag = '--report' in argv
    only = [a for a in argv if not a.startswith('--')]
    os.makedirs(OUT, exist_ok=True)
    titles = {}
    try:
        for s in json.load(open(NOTES)):
            for l in s['lessons']:
                titles[l['id']] = l.get('title', '')
    except Exception as ex:
        print('WARN notes.json titles unavailable:', ex)
    bodies = {}
    for f in sorted(glob.glob(f'{LDIR}/*.json')):
        lid = os.path.basename(f)[:-5]
        bodies[lid] = json.load(open(f)).get('body', '') or ''
    by_subj = defaultdict(list)
    for lid in sorted(bodies):
        by_subj[lid.rsplit('_', 1)[0]].append(lid)
    past = json.load(open(PAST))
    links, report = match_frequent(by_subj, bodies, titles, past)
    stats = Counter()
    for lid in sorted(bodies):
        if only and lid not in only:
            continue
        body = bodies[lid]
        secs = OC.sections(body)
        freq = group_frequent(links.get(lid, []))
        past_txt = ' '.join(qtext(it['q']) for it in links.get(lid, []))
        past_set = set(stem(t) for t in toks(past_txt))
        past_norm = ' ' + norm(past_txt) + ' '
        et = emphasis_text(body)
        emph_set = set(stem(t) for t in toks(et))
        emph_set_text[0] = ' ' + norm(et) + ' '
        kp = key_points(body, secs, emph_set, past_set)
        cz = cloze_items(body, secs, emph_set_text[0], past_norm)
        d = {'id': lid, 'key_points': kp, 'cloze': cz, 'frequent': freq, 'frequent_total': len(links.get(lid, []))}
        s = json.dumps(d, ensure_ascii=False, indent=1) + '\n'
        p = f'{OUT}/{lid}.json'
        if not os.path.exists(p) or open(p).read() != s:
            open(p, 'w').write(s)
            stats['written'] += 1
        stats['lessons'] += 1
        stats['kp'] += len(kp); stats['cz'] += len(cz)
        stats['with_freq'] += bool(freq); stats['freq_groups'] += len(freq)
        stats['kp<8'] += len(kp) < KP_MIN; stats['cz<10'] += len(cz) < CZ_MIN
    if rep_flag:
        os.makedirs(f'{ROOT}/reports', exist_ok=True)
        json.dump(report, open(f'{ROOT}/reports/extras_report.json', 'w'), ensure_ascii=False, indent=0)
    n = max(1, stats['lessons'])
    print(dict(stats), 'avg_kp %.2f avg_cz %.2f' % (stats['kp'] / n, stats['cz'] / n),
          'linked_questions', sum(r['ok'] for r in report), '/', len(report))


if __name__ == '__main__':
    main(sys.argv[1:])
