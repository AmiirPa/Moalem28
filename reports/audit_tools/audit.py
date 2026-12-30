#!/usr/bin/env python3
"""READ-ONLY content audit of codes/L/*.json. Writes reports/audit_tools/raw.json"""
import json, glob, os, re, statistics, collections
ROOT = '/workspace/work/moalem2'
L = sorted(glob.glob(f'{ROOT}/codes/L/*.json'))
notes = json.load(open(f'{ROOT}/Moalem28/app/src/main/assets/notes.json'))
TITLE = {}; SUBJ_OF = {}; SUBJ_TITLE = {}
for s in notes:
    SUBJ_TITLE[s['subjectId']] = s['title']
    for l in s['lessons']:
        TITLE[l['id']] = l.get('title', ''); SUBJ_OF[l['id']] = s['subjectId']

def norm(t):
    t = t.replace('\u200c', ' ').replace('ي', 'ی').replace('ك', 'ک').replace('ـ', '')
    t = re.sub(r'[\u064B-\u0652\u0670]', '', t)
    return t

STOP = set('و در به از که با را این آن برای یا تا هر یک دو سه بر است هست شد شود کند می ها های اول دوم سوم'.split())
def toks(t):
    return [w for w in re.findall(r'[\w]+', norm(t)) if len(w) >= 3 and w not in STOP]

FA_DIG = str.maketrans('0123456789', '۰۱۲۳۴۵۶۷۸۹')

def defect(lst, typ, sev, ev, line=None):
    d = {'type': typ, 'severity': sev, 'evidence': ev[:220]}
    if line is not None: d['line'] = line
    lst.append(d)

ARTIFACT = re.compile(r'(?<![\u0600-\u06FF])(اسالم|کالس|اصالح|اطالع|انقالب|اخالق|تالش|سالمت|مالک‌ها|بالفاصله|الیه‌های)')
PRES = re.compile(r'[\uFB50-\uFDFF\uFE70-\uFEFF]')
MOJI = re.compile(r'(\ufffd|Ã.|Ø.|Ù.|â€)')

res = {}
for f in L:
    lid = os.path.basename(f)[:-5]
    d = json.load(open(f))
    body = d.get('body', '') or ''
    codes = d.get('codes') or []
    mm = d.get('mindmap') or {}
    subj = SUBJ_OF.get(lid) or re.sub(r'_(x?\d+)$', '', lid)
    lines = body.split('\n')
    D = []
    # ---------- metrics ----------
    heads = [(i, l) for i, l in enumerate(lines) if re.match(r'^#{2,4} ', l)]
    # tables
    tables = []; cur = None
    for i, l in enumerate(lines):
        if l.strip().startswith('|'):
            if cur is None: cur = {'start': i, 'rows': []}
            cur['rows'].append((i, l))
        else:
            if cur: tables.append(cur); cur = None
    if cur: tables.append(cur)
    def section_lines(pat):
        out = []; on = False
        for i, l in enumerate(lines):
            if re.match(r'^#{2,4} ', l):
                on = bool(re.search(pat, l))
                continue
            if on: out.append(l)
        return out
    tip_lines = section_lines(r'نکات تستی')
    tip_rows = max(0, sum(1 for l in tip_lines if l.strip().startswith('|')) - 1)
    trap_lines = section_lines(r'دام')
    trap_n = sum(1 for l in trap_lines if l.strip().startswith(('|', '-', '*')) or re.match(r'^\s*[\d۰-۹]+[.)]', l))
    trap_inline = len(re.findall(r'دام|تله', body))
    has_zero = any('از صفر' in l for _, l in heads)
    has_10min = any('۱۰ دقیقه' in l for _, l in heads)
    # mindmap
    leaves = []; nodes = 0; labels = []
    def walk(n, depth=0):
        global nodes
        if not isinstance(n, dict): return
        labels.append(n.get('t', ''))
        ch = n.get('c') or []
        if not ch and depth > 0: leaves.append(n.get('t', ''))
        for c in ch: walk(c, depth + 1)
    walk(mm)
    m = {
        'chars': len(body), 'words': len(body.split()), 'sections': len(heads), 'tables': len(tables),
        'table_rows': sum(len(t['rows']) for t in tables), 'tip_rows': tip_rows, 'trap_items': trap_n,
        'trap_mentions': trap_inline, 'codes': len(codes), 'mm_nodes': len(labels), 'mm_leaves': len(leaves),
        'mm_branches': len(mm.get('c') or []) if isinstance(mm, dict) else 0,
        'has_from_zero': has_zero, 'has_10min': has_10min,
    }
    # ---------- hedges / placeholders ----------
    HEDGES = [
        (r'\(تأیید نشده\)', 'hedge_unverified', 'high'),
        (r'جزئیات تأیید نشده', 'hedge_unverified', 'high'),
        (r'(?<!\()تأیید نشد(?:ه)?(?!\))', 'hedge_unverified_text', 'med'),
        (r'یافت نشد', 'hedge_not_found', 'high'),
        (r'برداشت درسنامه', 'hedge_inference', 'med'),
        (r'با منبع چک شود', 'hedge_check_source', 'high'),
        (r'\bTODO\b|\bTBD\b|\bFIXME\b|XXX|placeholder|lorem', 'placeholder', 'high'),
        (r'\[(?:متن|توضیح|اینجا|تکمیل)[^\]]*\]|<(?:متن|توضیح|نام|عدد)[^>]{0,20}>|\{\{|\}\}', 'placeholder', 'high'),
        (r'(تکمیل شود|بعداً اضافه|در دست تکمیل|نامشخص است|اطلاعی در دست نیست)', 'placeholder', 'high'),
        (r'(?:ممکن است|احتمالاً) (?:اشتباه|نادرست)', 'hedge_unsure', 'med'),
        (r'(منابع اختلاف دارند|منابع متفاوت|برخی منابع)', 'hedge_conflicting_sources', 'low'),
        (r'به نقل از خلاصه‌های آزمون', 'secondary_source_label', 'low'),
        (r'(متن|کتاب|ترجمه|منبع|کلید رسمی)[^.|\n]{0,40}(در دسترس نبود|در دست نبود|به دست نیامد)', 'source_not_available', 'high'),
        (r'(iranarze|kdarsi|blogfa|blogsky|\.blog\.ir|sabzlearn|nasimdanesh|tezpad)', 'secondary_web_source', 'low'),
    ]
    for i, l in enumerate(lines):
        for pat, typ, sev in HEDGES:
            for mt in re.finditer(pat, l):
                if typ == 'hedge_unverified_text' and re.search(r'\(تأیید نشده\)|جزئیات تأیید نشده', l):
                    continue
                defect(D, typ, sev, l.strip(), i + 1)
        if 'طبق کلید' in l:
            if not re.search(r'(سؤال|سوال|پرسش|تست)\s*[\d۰-۹]', l) and not re.search(r'۱۳[۸۹][۰-۹]|۱۴۰[۰-۹]|13[89]\d|140\d', l):
                defect(D, 'hedge_key_unsourced', 'med', l.strip(), i + 1)
        # ellipsis
        for mt in re.finditer(r'\.\.\.|…', l):
            s = l[max(0, mt.start() - 40): mt.end() + 20]
            inquote = l.rfind('«', 0, mt.start()) > l.rfind('»', 0, mt.start())
            cell_end = re.match(r'\s*\|', l[mt.end():]) is not None or l[mt.end():].strip() == ''
            if inquote:
                continue  # quoted abridgement, legit
            if re.search(r'(\sو|،)\s*$', l[:mt.start()]) or re.search(r'[.…]{4,}', l):
                continue  # 'و…' = etc., or fill-in dots
            if re.search(r'[A-Za-z]\s*$', l[:mt.start()]) and subj == 'g_eng':
                continue
            sus = cell_end and subj not in ('g_fa', 'p_farsi', 'g_eng')
            defect(D, 'ellipsis_suspicious' if sus else 'ellipsis', 'med' if sus else 'low', s.strip(), i + 1)
        # truncated sentence
        st = l.strip()
        if st and not st.startswith(('|', '#', '>', '-', '*', '!')) and len(st) > 25:
            nxt = lines[i + 1].strip() if i + 1 < len(lines) else ''
            if re.search(r'(\s(و|که|از|به|در|با|را|یا|تا|اگر|چون)|،)$', st) and not nxt.startswith(('|', '-', '*')):
                defect(D, 'truncated_sentence', 'high', st[-120:], i + 1)
        if st.startswith('|'):
            cells = [c.strip() for c in st.strip('|').split('|')]
            for c in cells:
                if subj not in ('g_eng', 'g_fa', 'p_farsi') and re.search(r'\s(و|که|را)$', c) and len(c) > 10:
                    defect(D, 'truncated_cell', 'med', c[-100:], i + 1)
        # markdown
        if not st.startswith('|') and st.count('**') % 2 == 1:
            defect(D, 'broken_markdown_bold', 'med', st[:150], i + 1)
        if st.count('==') % 2 == 1:
            defect(D, 'broken_markdown_highlight', 'med', st[:150], i + 1)
        if re.match(r'^#{1,6}[^#\s]', st):
            defect(D, 'broken_heading', 'med', st[:100], i + 1)
        if '```' in st or re.search(r'\\n|\\u200c|&nbsp;|&amp;', st):
            defect(D, 'markup_leak', 'med', st[:150], i + 1)
        # language / encoding
        if MOJI.search(l): defect(D, 'mojibake', 'high', l.strip()[:150], i + 1)
        if PRES.search(l): defect(D, 'presentation_forms', 'med', l.strip()[:150], i + 1)
        am = ARTIFACT.search(l)
        if am: defect(D, 'pdftotext_artifact', 'high', f'«{am.group(0)}» in: ' + l.strip()[:140], i + 1)
        if subj not in ('g_eng',):
            for mt in re.finditer(r"(?:[A-Za-z][A-Za-z'’\-]*[ ,;:]+){6,}[A-Za-z]+", l):
                seg = mt.group(0)
                # skip content in parentheses (glossary) for ICT / psych
                pre = l[:mt.start()]
                if pre.count('(') > pre.count(')') and len(seg.split()) < 9:
                    continue
                defect(D, 'english_untranslated', 'low' if subj in ('g_ict', 'c_theory', 'c_psychopath', 'c_psychometric') else 'med', seg[:150], i + 1)
    # ---------- tables ----------
    for t in tables:
        rows = t['rows']; s = t['start']
        ncell = [len(r[1].strip().strip('|').split('|')) for r in rows]
        if len(set(ncell)) > 1:
            bad = [(r[0] + 1, n) for r, n in zip(rows, ncell) if n != max(set(ncell), key=ncell.count)]
            defect(D, 'table_cell_count_mismatch', 'high', f'table@L{s+1}: cells {sorted(set(ncell))}; odd rows {bad[:5]}', s + 1)
        if max(ncell) < 2:
            defect(D, 'table_single_column', 'high', rows[0][1][:120], s + 1)
        for ln, r in rows:
            st = r.strip()
            if not st.endswith('|'):
                defect(D, 'table_row_unclosed', 'med', st[-100:], ln + 1)
            cells = [c.strip() for c in st.strip('|').split('|')]
            if any(c in ('', '؟', '...', '…') for c in cells):
                defect(D, 'table_empty_cell', 'high', st[:150], ln + 1)
            elif any(c in ('-', '—', '–') for c in cells):
                defect(D, 'table_dash_cell', 'low', st[:150], ln + 1)
            for c in cells:
                if len(c) > 160:
                    defect(D, 'table_cell_too_long', 'low', f'{len(c)} chars: ' + c[:80], ln + 1)
        if s > 0 and lines[s - 1].strip() != '':
            defect(D, 'table_no_blank_before', 'med', lines[s - 1][:100], s + 1)
        e = rows[-1][0]
        if e + 1 < len(lines) and lines[e + 1].strip() != '':
            defect(D, 'table_no_blank_after', 'med', lines[e + 1][:100], e + 2)
        if len(rows) <= 1:
            defect(D, 'table_header_only', 'high', rows[0][1][:120], s + 1)
    # empty sections
    for k, (i, h) in enumerate(heads):
        j = heads[k + 1][0] if k + 1 < len(heads) else len(lines)
        content = '\n'.join(lines[i + 1:j]).strip()
        if len(content) < 40:
            defect(D, 'empty_or_stub_section', 'high', f'{h} → «{content[:60]}»', i + 1)
    # duplicate paragraphs / table rows inside lesson
    seen = {}
    for i, l in enumerate(lines):
        key = re.sub(r'\s+', ' ', norm(l.strip()))
        if len(key) < 45: continue
        if key in seen:
            defect(D, 'duplicate_paragraph', 'med', f'L{seen[key]+1} & L{i+1}: ' + l.strip()[:120], i + 1)
        else:
            seen[key] = i
    dup_heads = collections.Counter(norm(h).strip() for _, h in heads)
    for h, c in dup_heads.items():
        if c > 1: defect(D, 'duplicate_heading', 'med', f'{h} ×{c}')
    # required sections
    if not any('نکات تستی' in h for _, h in heads): defect(D, 'missing_tips_section', 'high', '')
    if not any('جمع‌بندی' in h for _, h in heads): defect(D, 'missing_summary_section', 'high', '')
    if not any('دام' in h for _, h in heads): defect(D, 'missing_traps_section', 'low', f'{trap_inline} inline mentions of دام/تله')
    if not has_zero: defect(D, 'missing_from_zero_section', 'low', 'no «از صفر» beginner section (present in 285/411)')
    if not has_10min: defect(D, 'missing_10min_section', 'low', 'no «اگر فقط ۱۰ دقیقه» section')
    # ---------- codes ----------
    if len(codes) == 0: defect(D, 'codes_missing', 'high', '0 codes')
    elif len(codes) < 3: defect(D, 'codes_few', 'med', f'{len(codes)} codes')
    btxt = norm(body)
    for k, c in enumerate(codes):
        for fld in ('title', 'code', 'explain', 'kind', 'keys'):
            v = c.get(fld)
            if v in (None, '', [], {}):
                defect(D, 'code_empty_field', 'high', f'code#{k+1} «{c.get("title","")[:40]}» field {fld} empty')
        if len(str(c.get('code', ''))) < 15 and c.get('code'):
            defect(D, 'code_too_short', 'med', f'code#{k+1}: {c.get("code")}')
        if len(str(c.get('explain', ''))) < 30 and c.get('explain'):
            defect(D, 'code_explain_short', 'med', f'code#{k+1}: {c.get("explain")}')
        ctext = norm(str(c.get('code', '')))
        for kk in c.get('keys') or []:
            cue = kk[0] if isinstance(kk, list) and kk else (kk.get('cue') if isinstance(kk, dict) else str(kk))
            if cue and norm(cue) not in ctext:
                defect(D, 'code_cue_not_in_code', 'low', f'code#{k+1} cue «{cue}» not in «{c.get("code","")[:60]}»')
            if isinstance(kk, list) and (len(kk) < 2 or not str(kk[1]).strip()):
                defect(D, 'code_key_no_meaning', 'med', f'code#{k+1} cue «{cue}» has no meaning')
        if re.fullmatch(r'[«»"\s]*[\u0600-\u06FF](?:[\u0600-\u06FF]?\s*[-–]?\s*){1,6}[«»"\s]*', str(c.get('code', ''))):
            defect(D, 'code_bare_acronym', 'med', f'code#{k+1}: {c.get("code")}')
    # ---------- mindmap ----------
    if not mm or not labels: defect(D, 'mindmap_missing', 'high', '')
    else:
        if m['mm_nodes'] < 10: defect(D, 'mindmap_small', 'med', f"{m['mm_nodes']} nodes")
        if not (3 <= m['mm_branches'] <= 7): defect(D, 'mindmap_branches_out_of_range', 'low', f"{m['mm_branches']} branches")
        lc = collections.Counter(norm(x).strip() for x in labels)
        for x, c in lc.items():
            if c > 1 and x: defect(D, 'mindmap_duplicate_label', 'med', f'«{x}» ×{c}')
        for x in labels:
            if not str(x).strip(): defect(D, 'mindmap_empty_label', 'high', '')
        btok = set(toks(body))
        for lf in leaves:
            tk = toks(lf)
            if not tk: continue
            hit = sum(1 for w in tk if w in btok)
            if hit / len(tk) < 0.5:
                defect(D, 'mindmap_leaf_not_in_body', 'med', f'leaf «{lf}» ({hit}/{len(tk)} words found in body)')
    res[lid] = {'id': lid, 'subject': subj, 'title': TITLE.get(lid, ''), 'metrics': m, 'defects': D}

json.dump(res, open(f'{ROOT}/reports/audit_tools/raw.json', 'w'), ensure_ascii=False, indent=1)
C = collections.Counter(d['type'] for r in res.values() for d in r['defects'])
for k, v in C.most_common(): print(v, k)
print(len(res))
