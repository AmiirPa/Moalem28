import json,sys;q=json.load(open('queue.json'));ch=json.load(open('chunks.json'))
k=int(sys.argv[1]) if len(sys.argv)>1 else 1
for _ in range(k):
  if not q: break
  i=q.pop(0);print(f'full-{i:02d}',' '.join(ch[i]))
json.dump(q,open('queue.json','w'));print('left',len(q))
