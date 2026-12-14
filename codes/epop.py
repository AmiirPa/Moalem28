import json,sys
q=json.load(open('/workspace/work/moalem2/codes/enrich_queue.json'))
n=int(sys.argv[1]);out,q=q[:n],q[n:]
json.dump(q,open('/workspace/work/moalem2/codes/enrich_queue.json','w'))
for x in out: print(x['h'],' '.join(x['ids']))
