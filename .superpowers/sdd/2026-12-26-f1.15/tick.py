"""tick.py <repo> <1|2|3> <heading prefix, e.g. '### T6:'> [n,n,...]: ticks the boxes of a task section (all, or only the numbered ones, 1-based, 0 counts T-steps as listed)."""
import sys,re
repo,part,head=sys.argv[1:4]; only=set(map(int,sys.argv[4].split(','))) if len(sys.argv)>4 else None
f={'1':'part-1-lab-eggs-machines','2':'part-2-dinosaurs','3':'part-3-vehicles'}[part]
p=f'{repo}/docs/superpowers/plans/2026-12-26-f1.15-{f}.md'; s=open(p).read()
i=s.index('\n'+head)+1; lvl=len(head.split(' ')[0]); m=re.search(r'\n#{1,%d} '%lvl,s[i+5:]); e=i+5+m.start() if m else len(s)
n=0
def r(m):
    global n; n+=1
    return '- [x]' if only is None or n in only else m.group(0)
s=s[:i]+re.sub(r'- \[[ x]\]',r,s[i:e])+s[e:]; open(p,'w').write(s); print(head,n,'boxes')
