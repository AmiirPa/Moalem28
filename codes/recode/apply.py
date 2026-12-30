#!/usr/bin/env python3
"""Apply recode overlays (out_*.json codes, mm_*.json mindmaps) to codes/L.
Idempotent: backs up each lesson once to reports/orig/recode_<id>.json and
always re-applies from the overlay. Then runs order_cm.py and val2.py on touched ids.
Usage: python3 codes/recode/apply.py [--dry] [ids...]   (no ids = all in overlays)"""
import json, glob, os, sys, subprocess, shutil
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
L = os.path.join(ROOT, 'codes', 'L')
RC = os.path.join(ROOT, 'codes', 'recode')
ORIG = os.path.join(ROOT, 'reports', 'orig')
args = [a for a in sys.argv[1:] if not a.startswith('--')]
dry = '--dry' in sys.argv

codes, mms = {}, {}
for f in sorted(glob.glob(os.path.join(RC, 'out_*.json'))):
    for k, v in json.load(open(f)).items():
        codes[k] = v
for f in sorted(glob.glob(os.path.join(RC, 'mm_*.json'))):
    for k, v in json.load(open(f)).items():
        mms[k] = v.get('mindmap', v) if isinstance(v, dict) else v

ids = sorted(set(codes) | set(mms))
if args:
    ids = [i for i in ids if i in args]
REQ = ('title', 'code', 'explain')
touched, bad = [], []
for i in ids:
    p = os.path.join(L, i + '.json')
    if not os.path.exists(p):
        bad.append((i, 'no lesson')); continue
    d = json.load(open(p))
    if i in codes:
        cl = codes[i]
        if not isinstance(cl, list) or not cl or any(not all(c.get(r) for r in REQ) for c in cl):
            bad.append((i, 'bad codes')); continue
        for c in cl:
            c.setdefault('kind', 'تصویرسازی'); c.setdefault('keys', []); c.setdefault('emoji', '💡')
            c.pop('sec', None); c.pop('sec_t', None)
        d['codes'] = cl
    if i in mms and isinstance(mms[i], dict) and mms[i].get('t'):
        d['mindmap'] = mms[i]
    if dry:
        touched.append(i); continue
    b = os.path.join(ORIG, 'recode_%s.json' % i)
    if not os.path.exists(b):
        os.makedirs(ORIG, exist_ok=True); shutil.copy(p, b)
    json.dump(d, open(p, 'w'), ensure_ascii=False, indent=1)
    touched.append(i)

print('applied', len(touched), 'bad', bad)
if touched and not dry:
    oc = os.path.join(ROOT, 'codes', 'order_cm.py')
    for k in range(0, len(touched), 50):
        chunk = touched[k:k + 50]
        if os.path.exists(oc):
            subprocess.run([sys.executable, oc] + chunk, cwd=ROOT, stdout=subprocess.DEVNULL)
        r = subprocess.run([sys.executable, os.path.join(ROOT, 'codes', 'val2.py')] + chunk,
                           cwd=ROOT, capture_output=True, text=True)
        fails = [l for l in r.stdout.splitlines() if 'OK' not in l and l.strip()]
        if fails or r.returncode:
            print('val2 issues:', fails[:20], r.stderr[-500:])
    print('order+val2 done')
