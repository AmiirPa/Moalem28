import json, re, glob, os, sys, collections
sys.path.insert(0, os.path.dirname(__file__))
from syllabus import S
def norm(t):
    t = t.replace('\u200c', ' ').replace('ي', 'ی').replace('ك', 'ک').replace('ـ', '')
    return re.sub(r'[\u064B-\u0652\u0670]', '', t)
ROOT = '/workspace/work/moalem2'
raw = json.load(open(f'{ROOT}/reports/audit_tools/raw.json'))
bodies = {os.path.basename(f)[:-5]: json.load(open(f))['body'] for f in glob.glob(f'{ROOT}/codes/L/*.json')}
FA = str.maketrans('۰۱۲۳۴۵۶۷۸۹', '0123456789'); EN = str.maketrans('0123456789', '۰۱۲۳۴۵۶۷۸۹')
bysub = collections.defaultdict(list)
for lid, r in raw.items(): bysub[r['subject']].append(lid)
cov = {}
for subj, items in S.items():
    lids = sorted(bysub.get(subj, []))
    out = []
    for ref, topic, pat in items:
        rx = re.compile(pat, re.I)
        hits = {}; inhead = []
        for lid in lids:
            b = norm(bodies[lid]); t = norm(raw[lid]['title'])
            n = len(rx.findall(b))
            if n: hits[lid] = n
            heads = '\n'.join(l for l in b.split('\n') if l.startswith('#'))
            if rx.search(t) or rx.search(heads): inhead.append(lid)
        tot = sum(hits.values())
        status = 'covered' if (inhead or tot >= 3) else ('partial' if tot else 'missing')
        out.append({'ref': ref, 'topic': topic, 'status': status, 'mentions': tot, 'lessons': sorted(hits, key=lambda k: -hits[k])[:5], 'in_title_or_heading': inhead[:5]})
    cov[subj] = out
# ---- range claims in lesson titles ----
UNIT = {'اصول': 'اصل', 'اصل': 'اصل', 'مواد': 'ماده', 'ماده': 'ماده', 'جلسه': 'جلسه', 'جلسات': 'جلسه', 'گفتار': 'گفتار',
        'فصل': 'فصل', 'فصل‌های': 'فصل', 'هدف‌های عملیاتی': 'هدف', 'هدف عملیاتی': 'هدف'}
range_def = collections.defaultdict(list)
for lid, r in raw.items():
    t = r['title']
    for m in re.finditer(r'(اصول|اصل|مواد|ماده|جلسات|جلسه|گفتار|فصل‌های|فصل|هدف‌های عملیاتی)\s*([۰-۹0-9]+)\s*(?:تا|–|-)\s*([۰-۹0-9]+)', t):
        u = UNIT[m.group(1)]; a = int(m.group(2).translate(FA)); bnum = int(m.group(3).translate(FA))
        if bnum - a > 200 or bnum <= a: continue
        body = norm(bodies[lid]).translate(FA)
        miss = []
        for k in range(a, bnum + 1):
            if u == 'هدف':
                ok = re.search(rf'(هدف( عملیاتی)?|^\|)\s*{k}\b', body, re.M)
            elif u == 'اصل':
                ok = re.search(rf'(اصل|اصول)[^\n|]{{0,25}}\b{k}\b', body) or re.search(rf'^\|[^|\n]*\b{k}\b[^|\n]*\|', body, re.M)
            elif u == 'ماده':
                ok = re.search(rf'(ماده|مواد|م\.)[^\n|]{{0,20}}\b{k}\b', body) or re.search(rf'^\|[^|\n]*\b{k}\b[^|\n]*\|', body, re.M)
            else:
                ok = re.search(rf'{u}(های)?\s*{k}\b', body) or re.search(rf'{u}\s*(ی)?\s*{["","اول","دوم","سوم","چهارم","پنجم","ششم","هفتم","هشتم","نهم","دهم","یازدهم","دوازدهم","سیزدهم","چهاردهم","پانزدهم","شانزدهم"][k] if k<17 else "XX"}', body)
            if not ok: miss.append(k)
        if miss:
            range_def[lid].append({'claim': m.group(0), 'unit': u, 'missing': [str(x).translate(EN) for x in miss], 'n_missing': len(miss), 'n_total': bnum - a + 1})
    for m in re.finditer(r'\(([۰-۹0-9]+) درس\)', t):
        n = int(m.group(1).translate(FA)); body = norm(bodies[lid]).translate(FA)
        miss = [k for k in range(1, n + 1) if not re.search(rf'درس\s*{k}\b|^\|\s*{k}\s*[|.:]', body, re.M)]
        if miss: range_def[lid].append({'claim': m.group(0), 'unit': 'درس', 'missing': [str(x).translate(EN) for x in miss], 'n_missing': len(miss), 'n_total': n})
json.dump({'coverage': cov, 'range_claims': range_def}, open(f'{ROOT}/reports/audit_tools/coverage.json', 'w'), ensure_ascii=False, indent=1)
for s, o in cov.items():
    c = collections.Counter(x['status'] for x in o)
    print(s, dict(c), '| missing:', '; '.join(x['topic'] for x in o if x['status'] == 'missing'), '| partial:', '; '.join(x['topic'] for x in o if x['status'] == 'partial'))
print('---range')
for lid, v in range_def.items(): print(lid, raw[lid]['title'][:60], v)
