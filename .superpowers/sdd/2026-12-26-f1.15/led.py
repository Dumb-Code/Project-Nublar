"""led.py <section heading or 'rows'> < text : appends text to a section of the ledger (rows = the task table)."""
import sys,re
p='/home/user/Project-Nublar/docs/superpowers/handoffs/2026-12-27-f1.15-cloud-ledger.md'; s=open(p).read(); t=sys.stdin.read().rstrip('\n'); h=sys.argv[1]
if h=='rows': j=s.index('\n\n## Rulings')
else:
    i=s.index('\n## '+h); m=re.search(r'\n## ',s[i+4:]); j=i+4+m.start() if m else len(s)
    while s[j-1]=='\n': j-=1
s=s[:j]+'\n'+t+s[j:]; open(p,'w').write(s)
