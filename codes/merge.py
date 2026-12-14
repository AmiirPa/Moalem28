import json, glob, os, shutil, time
NJ = '/workspace/work/moalem2/Moalem28/app/src/main/assets/notes.json'
os.makedirs('/workspace/work/moalem2/reports/orig', exist_ok=True)
shutil.copy(NJ, '/workspace/work/moalem2/reports/orig/notes.json.%d' % int(time.time()))
n = json.load(open(NJ))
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
json.dump(n, open(NJ, 'w'), ensure_ascii=False, separators=(',', ':'))  # minified (v2.4 perf)
full = sum('جمع‌بندی در یک نگاه' in l.get('body', '') for l in idx.values())
print('merged bodies', mb, 'codes', mc, 'bad', bad, 'full now', full, '/', len(idx))
print('missing full:', [k for k, l in idx.items() if 'جمع‌بندی در یک نگاه' not in l.get('body', '')])
