import json,sys
q=json.load(open('tips_queue.json'));ch=json.load(open('tips_chunks.json'))
n=int(sys.argv[1]);out=q[:n];json.dump(q[n:],open('tips_queue.json','w'))
for i in out: print(f"tips-{i:02d}",' '.join(ch[i]))
