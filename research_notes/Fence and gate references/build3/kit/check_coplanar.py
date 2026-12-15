"""List pairs of unrotated visible cubes whose outer faces lie in one plane and overlap there (they flicker in game).
Usage: python check_coplanar.py <file.bbmodel> [...]"""
import json,sys
AX='xyz'
for f in sys.argv[1:]:
    E=[e for e in json.load(open(f))['elements'] if e.get('visibility',True) and not any(e.get('rotation') or [0])]
    n=0
    for i,a in enumerate(E):
        for b in E[i+1:]:
            for k in range(3):
                o=[j for j in range(3) if j!=k]
                if not all(min(a['to'][j],b['to'][j])-max(a['from'][j],b['from'][j])>0.01 for j in o): continue
                for s in ('from','to'):
                    if abs(a[s][k]-b[s][k])<1e-4:
                        # same-side faces in one plane, overlapping area: flicker unless one cube hides the face inside itself
                        n+=1
                        if n<=40: print('  ',a['name'],'|',b['name'],'|',AX[k],s,a[s][k])
    print(f,':',n,'coplanar overlapping face pairs')
