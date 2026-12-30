# every skin triangle, in 11 poses and both attachments: does any part of it use a see-through pixel?
import re,subprocess,json,os,array,base64,io
from PIL import Image
W='.cache/pteranodon-wing/';h=open(W+'pteranodon-wing-skin.html',encoding='utf-8').read();js=re.search(r'<script>\n(.*)</script>',h,re.S).group(1)
D=json.loads(re.search(r'^const D=(.*);$',h,re.M).group(1))
open(W+'t.js','w',encoding='utf-8').write('let bare=false,elbow=true;\n'+js[:js.index('// ---- WebGL')]+"""
const o=[];for(const at of['Ankle','Body']){attach=at;for(let i=0;i<=10;i++){bare=true;const n=build(i/10,true).length;bare=false;const a=build(i/10,true);for(let k=n;k<a.length;k+=8)o.push(a[k+3]*256,a[k+4]*256)}}
require('fs').writeFileSync(process.argv[2],Buffer.from(new Float32Array(o).buffer))""")
subprocess.run(['node',W+'t.js',W+'t.bin'],check=True);a=array.array('f');a.frombytes(open(W+'t.bin','rb').read());os.remove(W+'t.js');os.remove(W+'t.bin')
for sk in('Male','Female'):
    for src in('skins',):
        im=Image.open(io.BytesIO(base64.b64decode(D[src][sk].split(',')[1]))).convert('RGBA');k=im.width//256;al=im.getchannel('A').load();bad={};n=0
        for i in range(0,len(a),6):
            for p,q,r in((.98,.01,.01),(.01,.98,.01),(.01,.01,.98),(.34,.33,.33),(.49,.49,.02),(.02,.49,.49),(.49,.02,.49)):
                x=p*a[i]+q*a[i+2]+r*a[i+4];y=p*a[i+1]+q*a[i+3]+r*a[i+5];n+=1
                if al[int(x*k),int(y*k)]<128: bad[(int(x),int(y))]=bad.get((int(x),int(y)),0)+1
        print(sk,src,'points',n,'see-through',sum(bad.values()),list(bad.items())[:8])
