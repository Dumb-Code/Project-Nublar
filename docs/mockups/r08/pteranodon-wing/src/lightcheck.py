import re,subprocess
h=open('.cache/pteranodon-wing/pteranodon-wing-skin.html',encoding='utf-8').read()
js=re.search(r'<script>\n(.*)</script>',h,re.S).group(1);f='.cache/pteranodon-wing/t.js'
open(f,'w',encoding='utf-8').write('let bare=false,elbow=true;\n'+js[:js.index('// ---- WebGL')]+"""
for(let i=0;i<=10;i++){const a=build(i/10,true);bare=true;const n0=build(i/10,true).length;bare=false;const v=new Set();for(let k=n0+5;k<a.length;k+=8)v.add(lit([a[k],a[k+1],a[k+2]]).toFixed(3));
console.log((i/10).toFixed(1),'light values on the skin',[...v].join(' '),'NaN',a.some(Number.isNaN))}""")
print(subprocess.run(['node',f],capture_output=True,text=True).stdout[:3000]);import os;os.remove(f)
