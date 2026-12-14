import json,sys
for lid in sys.argv[1:]:
    b=json.load(open(f'/workspace/work/moalem2/codes/L/{lid}.json'))['body']
    lines=b.split('\n')
    for i,l in enumerate(lines):
        if not l.startswith('|') and len(l)>220: print('LONG',lid,i,len(l),l[:50])
        if l.startswith('|') and i>0 and lines[i-1].strip()=='' and i>1 and lines[i-2].startswith('|'): pass
    # tables merged check: header row directly after a table row is fine; check cells count consistency
    print(lid,'tables',sum(1 for i,l in enumerate(lines) if l.startswith('|') and (i==0 or not lines[i-1].startswith('|'))),'boxes',sum(1 for i,l in enumerate(lines) if l.startswith('>') and (i==0 or not lines[i-1].startswith('>'))),'len',len(b))
