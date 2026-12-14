import json
for lid in ['t_goals_1','t_goals_2','t_goals_3']:
    p=f'../L/{lid}.json'; d=json.load(open(p))
    d['body']=open(f'{lid}.md').read()
    json.dump({"body":d['body'],"codes":d['codes'],"mindmap":d['mindmap']},open(p,'w'),ensure_ascii=False,indent=1)
