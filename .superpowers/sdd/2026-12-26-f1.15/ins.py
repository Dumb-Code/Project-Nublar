"""ins.py init|prov <anchor test id> <report agent id> <n>: inserts the n-th (0-based) code block of a report that holds registration (init) or provider (prov) lines after the anchor's statement.
With report '-' the text comes from stdin."""
import sys,re,subprocess
kind,anchor,rep,n=sys.argv[1:5]; n=int(n)
R='/home/user/nublar-wt/int/'; f=R+('common/src/main/java/net/dumbcode/projectnublar/gametest/GameTestInit.java' if kind=='init' else 'neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModGameTestProvider.java')
if rep=='-': txt=sys.stdin.read()
else:
    t=subprocess.check_output(['python','/tmp/claude-0/s/738416263471/scratchpad/last.py',f'/tmp/claude-0/-home-user-Project-Nublar/9fadd499-3eda-5947-a5d3-9f1e0cc5b1d5/tasks/{rep}.output'],text=True)
    bl=[b for b in re.findall(r'```\w*\n(.*?)```',t,re.S) if (('TEST_FUNCTIONS.register' in b) if kind=='init' else re.search(r'^\s*\w*Test\("',b,re.M))]
    txt=bl[n]
ls=[l for l in txt.rstrip('\n').split('\n')]; ind=min(len(l)-len(l.lstrip()) for l in ls if l.strip()); want=8 if kind=='init' else 12
txt='\n'.join((' '*want+l[ind:]) if l.strip() else '' for l in ls)+'\n'
s=open(f).read(); k='"%s"'%anchor; assert s.count(k)==1,(anchor,s.count(k)); i=s.index(k); e=(s.index(';\n',i)+2) if kind=='init' else (s.index('\n',i)+1)
if kind=='prov': assert s[:e].rstrip().endswith('),'),s[i-40:e]
open(f,'w').write(s[:e]+txt+s[e:]); print(kind,txt.count('register(') if kind=='init' else len(ls),'lines after',anchor)
