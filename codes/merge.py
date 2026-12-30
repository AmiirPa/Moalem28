import json, glob, os, shutil, time
NJ = '/workspace/work/moalem2/Moalem28/app/src/main/assets/notes.json'
os.makedirs('/workspace/work/moalem2/reports/orig', exist_ok=True)
shutil.copy(NJ, '/workspace/work/moalem2/reports/orig/notes.json.%d' % int(time.time()))
n = json.load(open(NJ))
# --- register new lessons (codes/new_lessons.json) into subject lists; idempotent ---
_REG = '/workspace/work/moalem2/codes/new_lessons.json'
if os.path.exists(_REG):
    _have = {l['id'] for s in n for l in s['lessons']}
    _added = []
    for _e in json.load(open(_REG)):
        if _e['id'] in _have:
            continue
        _subj = next((s for s in n if s.get('subjectId') == _e['subject']), None)
        if _subj is None:
            print('REG: unknown subject', _e['subject'], 'for', _e['id']); continue
        _ls = _subj['lessons']
        _pos = next((i + 1 for i, l in enumerate(_ls) if l['id'] == _e.get('after')), len(_ls))
        _ls.insert(_pos, {'id': _e['id'], 'title': _e['title'], 'body': '', 'codes': [], 'mindmap': {}, 'questions': []})
        _have.add(_e['id']); _added.append(_e['id'])
    print('registered new lessons:', _added)
# --- end register ---
idx = {l['id']: l for s in n for l in s['lessons']}
mb = mc = bad = 0
for f in sorted(glob.glob('/workspace/work/moalem2/codes/L/*.json')):
    lid = os.path.basename(f)[:-5]
    if lid not in idx:
        continue
    try:
        d = json.load(open(f))
    except Exception as e:
        print('BAD', f, e); bad += 1; continue
    l = idx[lid]
    b = d.get('body', '')
    if 'جمع‌بندی در یک نگاه' in b:
        l['body'] = b; mb += 1
    if d.get('codes'):
        l['codes'] = d['codes']; mc += 1
    if d.get('mindmap'):
        l['mindmap'] = d['mindmap']
# --- fill practice questions for new lessons (codes/new_questions.json); idempotent: only when list is empty ---
_NQ = '/workspace/work/moalem2/codes/new_questions.json'
if os.path.exists(_NQ):
    _filled = []
    for _lid, _qs in json.load(open(_NQ)).items():
        if _lid in idx and not idx[_lid].get('questions') and _qs:
            idx[_lid]['questions'] = _qs; _filled.append(_lid)
    print('filled questions:', _filled)
# --- end fill questions ---
# --- copy per-lesson study extras (codes/extras/<id>.json, see codes/extras/SCHEMA.md); idempotent: overwrite ---
_EX = '/workspace/work/moalem2/codes/extras'
_ex = 0
for _lid, _l in idx.items():
    _p = f'{_EX}/{_lid}.json'
    if not os.path.exists(_p):
        continue
    _d = json.load(open(_p))
    for _k in ('key_points', 'cloze', 'frequent'):
        _l[_k] = _d.get(_k) or []
    _l['frequent_total'] = int(_d.get('frequent_total') or 0)
    _ex += 1
print('extras merged:', _ex)
# --- end extras ---
json.dump(n, open(NJ, 'w'), ensure_ascii=False, separators=(',', ':'))  # minified (v2.4 perf)
full = sum('جمع‌بندی در یک نگاه' in l.get('body', '') for l in idx.values())
print('merged bodies', mb, 'codes', mc, 'bad', bad, 'full now', full, '/', len(idx))
print('missing full:', [k for k, l in idx.items() if 'جمع‌بندی در یک نگاه' not in l.get('body', '')])
