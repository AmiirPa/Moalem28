import json,sys
def save(lid,body,codes,mm):
    json.dump({"body":body.strip()+"\n","codes":codes,"mindmap":mm},open(f'/workspace/work/moalem2/codes/L/{lid}.json','w'),ensure_ascii=False,indent=1)
    # check tables adjacency
    lines=body.strip().split('\n')
    print(lid,'saved')
