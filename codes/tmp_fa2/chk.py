import json
for i in [2,3,4,5]:
  b=json.load(open(f'L/p_farsi_{i}.json'))['body'];L=b.split('\n')
  boxes=sum(1 for j,l in enumerate(L) if l.startswith('>') and (j==0 or not L[j-1].startswith('>')))
  bad=[l for l in L if l.startswith('|') and l.count('|')<3]
  print(i,'boxes',boxes,'ascii-quote' if '"' in b else '', bad)
