"""last.py <agent output>: the final report of a subagent (its hand-back, else the last text)."""
import json,sys
rep=None; txt=None
for l in open(sys.argv[1]):
    try: d=json.loads(l)
    except Exception: continue
    m=d.get('message') or {}
    if m.get('role')!='assistant': continue
    for c in m.get('content') or []:
        if isinstance(c,dict):
            if c.get('type')=='tool_use' and c.get('name')=='SubagentHandback': rep=c['input']
            if c.get('type')=='text': txt=c['text']
print(d.get('timestamp')); print(max((str(v) for v in rep.values()),key=len) if rep else txt)
