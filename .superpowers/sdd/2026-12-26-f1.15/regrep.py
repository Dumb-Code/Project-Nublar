"""regrep.py <anchor id> <title> <agent id> [skip,skip]: puts the registration lines of an agent's final report into int: functions, clock environments and entries, after the anchor's lines."""
import re,subprocess,glob,sys
anchor,title,agent=sys.argv[1:4]; skip=set(sys.argv[4].split(',')) if len(sys.argv)>4 else set()
S='/tmp/claude-0/s/738416263471/scratchpad/'; R='/home/user/nublar-wt/int/'
t=subprocess.check_output(['python3',S+'last.py',glob.glob(f'/tmp/claude-0/-home-user-Project-Nublar/*/tasks/{agent}.output')[0]],text=True)
reg=[r for r in re.findall(r'TEST_FUNCTIONS\.register\(\s*"(\w+)",\s*\(\) ->\s*(\w+::\w+)\)',t) if r[0] not in skip]
prov=[(l,n) for l,n in re.findall(r'(\w+Test\("(\w+)", [^\n]*?\d\)),',t) if n not in skip and n in {a for a,_ in reg}]
env=[n for n in re.findall(r'environment\("(\w+)"\)',t) if n in {a for a,_ in reg}]
assert len(reg)==len(prov),(len(reg),len(prov))
p=R+'common/src/main/java/net/dumbcode/projectnublar/gametest/GameTestInit.java'; s=open(p).read()
k=f'"{anchor}"'; assert s.count(k)==1; e=s.index(';\n',s.index(k))+2
s=s[:e]+(f'        // {title}\n' if title else '')+''.join(f'        TEST_FUNCTIONS.register("{a}",\n                () -> {b});\n' for a,b in reg)+s[e:]; open(p,'w').write(s)
p=R+'neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModGameTestProvider.java'; s=open(p).read()
if env:
    k=f'                    environment("{anchor}"),\n'; assert s.count(k)==1; s=s.replace(k,k+''.join(f'                    environment("{n}"),\n' for n in env))
m=[x for x in re.finditer(r'\n {12}\w+Test\("'+anchor+r'"[^\n]*\),\n',s)]; assert len(m)==1,len(m)
s=s[:m[0].end()]+''.join(f'            {l},\n' for l,_ in prov)+s[m[0].end():]; open(p,'w').write(s)
print(len(reg),'functions',len(env),'environments',len(prov),'entries')
