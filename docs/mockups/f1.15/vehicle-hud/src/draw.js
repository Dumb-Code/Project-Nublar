const $ = id => document.getElementById(id);
const art = {}, glyphs = {}, round = Math.round;
const state={vehicle:0,speed:14,scale:3,gas:true,lights:false,brake:false,drift:0,winch:0,length:7,water:false,radio:false,boost:false,burnout:false,slip:false,night:false,snow:false,reduced:false,offhand:false,prompt:false};
const names=['Jeep','Truck'];
const topSpeed = [28,20];
const ink='#101010', white='#f8f8f8', red='#c8281e';
const paint = [
  {face:'#191919', trim:'#b5a688', lip:'#d3c6a9', shade:'#785130', shell:'#373737',
   accent:'#d1ba60', stripe:'#9e2523', cool:'#9ed2d5', off:'#978567', texture:'sand'},
  {face:'#191919', trim:'#3f5056', lip:'#acb9c1', shade:'#212b2f', shell:'#354349',
   accent:'#e1a82f', stripe:'#c37b18', cool:'#c5f8f3', off:'#808080', texture:'steel'}
];
function canvas(w,h){
  const a=document.createElement('canvas');a.width=w;a.height=h;return a;
}
function ctx(a){const c=a.getContext('2d');c.imageSmoothingEnabled=false;return c}
function box(c,x,y,w,h,col){c.fillStyle=col;c.fillRect(round(x),round(y),w,h)}
function font(){
  // Read the actual alpha bits and trim each 8x8 cell at its last ink column.
  const c=ctx(canvas(128,128));c.drawImage(art.ascii,0,0);
  for(let k=32;k<=126;k++){
    const pixels=c.getImageData(k%16*8,Math.floor(k/16)*8,8,8).data;
    const dots=[];let w=0;
    for(let p=0;p<64;p++)if(pixels[p*4+3]){
      dots.push([p%8,p>>3]);w=Math.max(w,p%8+1);
    }
    glyphs[String.fromCharCode(k)]={dots,w:w||3};
  }
}
function width(str,b=false){return [...String(str)].reduce((n,ch)=>n+glyphs[ch].w+1+Number(b),-1)}
function type(c,str,x,y,col=white,s=1,b=false,align='center',shadow=true){
  str=String(str);
  if(align==='center')x-=Math.floor(width(str,b)*s/2);
  if(align==='right')x-=width(str,b)*s;
  if(shadow){
    const shade='#'+col.slice(1).match(/../g).map(a=>(parseInt(a,16)>>2).toString(16).padStart(2,'0')).join('');
    type(c,str,x+s,y+s,shade,s,b,'left',false);
  }
  for(const ch of str){
    for(const [dx,dy] of glyphs[ch].dots)box(c,x+dx*s,y+dy*s,s*(b?2:1),s,col);
    x+=(glyphs[ch].w+1+Number(b))*s;
  }
}
function line(c,x,y,X,Y,col,t=1){
  const n=Math.max(Math.abs(x-X),Math.abs(y-Y),1);
  for(let i=0;i<=n;i++)box(c,x+(X-x)*i/n,y+(Y-y)*i/n,t,t,col);
}
function disc(c,x,y,r,col){
  for(let dy=-r;dy<=r;dy++){
    const dx=Math.floor(Math.sqrt((r+.35)**2-dy*dy));
    box(c,x-dx,y+dy,2*dx+1,1,col);
  }
}
function polar(x,y,r,degrees){
  const a=degrees*Math.PI/180;
  return [round(x+r*Math.sin(a)),round(y-r*Math.cos(a))];
}
const symbols = {
  lights:['.....####..','###..#...#.','.....#....#','###..#....#','.....#....#','###..#...#.','.....####..'],
  brake:['..#.###.#..','.#..#..#.#.','#...#..#..#','#...###...#','#...#.....#','.#..#....#.','..#.#...#..'],
  drift:['....#####..','...#.....#.','..#########','..##....##.','...#....#..','.##...##...','..##...##..'],
  winch:['.#.......#.','.#########.','.#.......#.','.....#.....','.....##....','...#..#....','....##.....'],
  water:['.....#.....','....###....','...#####...','...#####...','....###....','.#...#...#.','..###.###..'],
  radio:['.....#####.','.....#...#.','.....#...#.','.....#..##.','....##.###.','...###.....','....#......']
};

function icon(c,k,x,y,col){
  symbols[k].forEach((row,j)=>[...row].forEach((a,i)=>{if(a==='#')box(c,x+i,y+j,1,1,col)}));
}
function readings(v,speed=state.speed,s=state){
 const max=topSpeed[v],raw=s.water?0:Math.max(-Math.floor(max/3),Math.min(max*1.25,speed));
 const value=Math.abs(raw),f=Math.min(1,value/max);

 return {p:paint[v],f,gear:raw<0?'R':raw>0?'D':'N',max,value,unit:'b/s'};
}
Object.assign(symbols,{
 boost:['.....##....','....##.....','...##......','..#######..','.....###...','....##.....','...##......'],
 burnout:['.....#.....','..#..##....','..##.###.#.','.#########.','.###..####.','..##...##..','...#####...'],
 slip:['..#...#....','...#...#...','....#...#..','.....#...#.','....#...#..','...#...#...','..#...#....'],
 gas:['..#####....','.#.#.#.#...','.#.#.#.#...','.#.#.#.#...','..#####....','....##.....','....##.....'],
 night:['....##.....','...##......','..##.......','..##.......','..###....#.','...#######.','.....###...'],
 snow:['.....#.....','..#..#..#..','...#.#.#...','.#########.','...#.#.#...','..#..#..#..','.....#.....'],
 reduced:['.##.....##.','..##...##..','...##.##...','....###....','...##.##...','..##...##..','.##.....##.'],
 offhand:['#########..','#.......#..','#.....#.#..','#....#..#..','#...#...#..','#.......#..','#########..'],
 prompt:['...#####...','...#...#...','...#...#...','####...####','.##.....##.','..#######..','...........']
});
const valueInk='#ffffff',cyan='#62f5ff',amber='#ffcc58',fault='#ff6b6b';
const trim=['#e2e2e2','#b9d9dd'];
const engraving={
 lights:[0,28,402,17,401,17,402,28,0],
 brake:[68,130,313,293,313,289,289,130,68],
 drift:[124,130,511,387,130,136,68,136,68],
 winch:[257,511,257,16,16,24,68,68,56]
};
function message(v,small,s){
 if(s.water)return [small?'Stalled':'Engine stalled',fault,true];
 if(!v&&s.winch)return [small?s.length+'/24 b':'Winch: '+s.length+(s.length<10?' of ':'/')+'24 blocks',valueInk];
 if(s.song){
   let title='Precipice - Aaron Cherof',lim=small?54:110;
   if(width(title)>lim){
     while(width(title+'...')>lim)title=title.slice(0,-1);
     title=title.trimEnd()+'...';
   }
   return [title,valueInk];
 }
 return ['',valueInk];
}
function sweep(c,x,y,r,ratio,p,tilt,lean,light=false){
  const cos=Math.cos(tilt*Math.PI/180);
  function at(length,a){
    const dy=-length*Math.cos(a)*cos;
    return [round(x+length*Math.sin(a)+lean*dy),round(y+dy)];
  }
  const n=r<17?10:12;
  for(let i=0;i<=n;i++){
    const a=Math.PI*(i/n-.5);
    const start=at(r-(i%(n/2)?2:4),a),end=at(r,a);
    line(c,start[0]+1,start[1]+1,end[0]+1,end[1]+1,ink);
    line(c,...start,...end,i===n?p.accent:white);
  }
  const tip=at(r-3,Math.PI*(ratio-.5));
  line(c,x,y,...tip,ink,2);
  line(c,x,y,...tip,light?'#ff6b51':'#ff8060');
  disc(c,x,y,2,ink);disc(c,x,y,1,p.lip);
}
function dashLamp(c,k,x,y,p,grey=false){
  const col=state[k]?(k==='lights'?p.cool:k==='brake'?'#ff8564':p.accent):grey?'#292929':p.off;
  icon(c,k,x+1,y+1,grey&&!state[k]?'#a1a1a1':ink);icon(c,k,x,y,col);
  if(state[k])box(c,x+1,y+8,9,1,col);
}
function cockpit(c,v,frame,d){
  const {p,f,gear:g,unit,value}=d;
  c.save();
  if(v){
    if(frame!=='cab')c.translate(320,300);
    const rpm=state.water?0:round((700+2100*(.25*Number(state.gas)+.15*f)/.4)/10)*10;
    // Two separate exposed triangles per painted face, divided by the wheel.
    sweep(c,201,223,13,f,p,15,-.055,true);
    sweep(c,441,223,13,rpm/3000,p,15,.055,true);
    type(c,value,252,265,white,1,true);
    type(c,unit,251,275,white);
    type(c,rpm,389,266,white);
    type(c,'rpm',389,276,white);
    type(c,g,320,247,p.accent,2,true);
    dashLamp(c,'lights',305,269,p);
    dashLamp(c,'brake',324,269,p);
  }else if(frame==='soft'){
    sweep(c,282,242,16,f,p,12.5,-.03);
    type(c,value,286,248,white,1,true);
    type(c,unit,360,229,p.cool);
    type(c,g,352,240,p.accent,1,true);
    ['lights','brake','winch'].forEach((k,i)=>dashLamp(c,k,172+i*14,211,p));
  }else{
    const small=frame==='narrow';
    const [cx,cy]=small?[474,334]:frame==='roll'?[554,222]:[871,501];
    sweep(c,cx-(small?0:4),cy,small?15:18,f,p,12.5,.047,true);
    if(small){
      type(c,value,cx-4,cy+4,white,1,true);
      type(c,g,cx+13,cy+4,p.accent,1,true);
    }else{
      type(c,value,cx-17,cy+6,white,1,true);
      type(c,unit,cx+8,cy+6,white);
      type(c,g,cx+26,cy+6,p.accent,1,true);
      type(c,'0',cx-30,cy-8,white);
      type(c,d.max,cx+24,cy-9,white);
    }
    ['lights','brake','winch'].forEach((k,i)=>dashLamp(c,k,cx-20+i*14,cy+(small?19:22),p,true));
  }
  c.restore();
}

// Aliased, half-pixel-centred circles. All rasterization is at GUI resolution.
const paper='#ffffff', gold='#ffcc79', mint='#c3ffce', cream='#fff0bd';
const hot='#ff7654', carbon='#090e12', active='#ffca57';
function disk(c,x,y,r,col){
 for(let j=-r;j<r;j++){
   const n=round(Math.sqrt(r*r-(j+.5)**2));
   box(c,x-n,y+j,2*n,1,col);
 }
}
function sector(c,x,y,r,t,start,end,col){
 for(let j=-r;j<r;j++)for(let i=-r;i<r;i++){
   const u=i+.5,v=j+.5,d=u*u+v*v;
   if(d>=r*r||d<(r-t)**2)continue;
   let a=Math.atan2(u,-v)*180/Math.PI;
   if(a<start)a+=360;
   if(a<=end)box(c,x+i,y+j,1,1,col);
 }
}
function tick(c,x,y,r,a,n,col,bold=false){
 const q=a*Math.PI/180,dx=Math.sin(q),dy=-Math.cos(q);
 for(let i=0;i<n;i++){
   const l=r-i/Math.max(Math.abs(dx),Math.abs(dy));
   const X=x+Math.floor(dx*l),Y=y+Math.floor(dy*l);
   box(c,X,Y,1,1,col);
   if(bold){
     if(Math.abs(dy)>Math.abs(dx))box(c,X+Math.sign(dy),Y,1,1,col);
     else box(c,X,Y-Math.sign(dx),1,1,col);
   }
 }
}
// All angles are clockwise from the top. Pixel centres sit at half integers.
function direction(a){
 const t=a*Math.PI/180;
 return [Math.sin(t),-Math.cos(t)];
}
// Keep the ink area of each rotated stamp constant on the pixel grid.
function scaleMark(c,x,y,r,angle,major,col,len=major?5:3){
 const [dx,dy]=direction(angle),mid=r-len/2;
 const dots=[];
 for(let j=-4;j<=4;j++)for(let i=-4;i<=4;i++){
   const u=Math.floor(mid*dx)+i+.5,v=Math.floor(mid*dy)+j+.5;
   const along=Math.abs(u*dx+v*dy-mid),across=Math.abs(u*dy-v*dx);
   const distance=Math.max(along*2/len,across*(major?1:2));
   dots.push({u,v,distance});
 }
 dots.sort((a,b)=>a.distance-b.distance);
 for(const {u,v} of dots.slice(0,major?2*len:3))box(c,x+u-.5,y+v-.5,1,1,col);
}
function pointer(c,x,y,r,angle,truck=false,small=false){
 const [dx,dy]=direction(angle),hub=small?2:3;
 const colour=truck?cream:hot,shade=truck?'#ad874f':'#b94020';
 const pixels=[];
 const extent=Math.max(Math.abs(dx),Math.abs(dy));
 // The centre stroke ends at a constant radius. Two facets narrow toward it.
 const tail=small?0:hub+4;
 for(let i=-round(tail*extent);i<round(r*extent);i++){
   const h=(i+.5)/extent,u=Math.floor(dx*h),v=Math.floor(dy*h);
   const horizontal=Math.abs(dx)>Math.abs(dy);
   const X=x+u,Y=y+v;
   if(h<r*.8)pixels.push([X+(horizontal?0:1),Y+(horizontal?1:0),shade]);
   if(h<r*.45)pixels.push([X-(horizontal?0:1),Y-(horizontal?1:0),colour]);
   pixels.push([X,Y,truck?cream:'#ffaf72']);
 }
 for(const [X,Y] of pixels)box(c,X-1,Y-1,3,3,carbon);
 for(const [X,Y,col] of pixels)box(c,X,Y,1,1,col);
 disk(c,x,y,hub,truck?cream:'#a12e16');
 if(!truck){disk(c,x,y,2,hot);box(c,x-1,y-2,2,1,'#ffe1ab')}
 else box(c,x-1,y-1,2,2,'#646259');
}
function revs(d,s){
 return s.water?0:Math.min(1,(.25*Number(s.gas||s.burnout)+.15*d.f)/.4);
}
function speedAngle(d,s){
 const f=s.hand??d.value/(d.max*1.25);
 return d.max===20?-135+210*f:-120+240*f;
}
function badge(c,x,y,d,s,col){
 const r=9+Math.min(x===10?1:2,s.pop||0);
 disk(c,x,y,r,carbon);disk(c,x,y,r-1,col);disk(c,x,y,r-2,carbon);
 type(c,d.gear,x,y-4,paper,1,true,'center',false);
}
// Leave a full dark pixel inside each steel lamp frame.
const squareIcons={
 lights:['000110','110101','000101','110101','000101','110110'],
 brake: ['011110','010010','010010','011110','010000','010000'],
 drift: ['011110','100001','111111','010010','100001','010010']
};
function glyphLamp(c,k,x,y,s,truck){
 const level=Number(s[k]||0);
 const col=!level?'#54615e':k==='lights'?(truck?'#8bffac':gold):k==='drift'&&level===1?paper:active;
 if(truck){
   box(c,x-5,y-5,10,10,'#65706f');box(c,x-5,y-5,10,1,'#b4bbbb');
   box(c,x-4,y-4,8,8,'#101818');
   squareIcons[k].forEach((row,j)=>[...row].forEach((b,i)=>{
     if(b==='1')box(c,x-3+i,y-3+j,1,1,col);
   }));
   if(level===2&&k==='drift')box(c,x-1,y,2,1,col);
   return;
 }else disk(c,x,y,7,'#080e12ed');
 engraving[k].forEach((bits,j)=>{
   for(let i=0;i<9;i++)if(bits&(256>>i))box(c,x-4+i,y-4+j,1,1,col);
 });
 if(level===2&&k==='drift')box(c,x-2,y-1,4,1,col);
 if(level===2&&k==='winch'){box(c,x-3,y-1,1,2,col);box(c,x+3,y-1,1,2,col)}
}
function band(c,x,y,r,truck,s){
 const bright=s.boost||s.drift===2;
 const start=truck?33:72,end=truck?75:120;
 const depth=bright&&!truck?4:2;
 sector(c,x,y,r+1,depth+2,start,end,carbon);
 sector(c,x,y,r,depth,start,end,truck?(bright?'#ffdb6e':'#efb254'):(bright?'#ff9860':hot));
 if(bright)sector(c,x,y,r,1,start,end,'#fff3c4');
}
function jeep(c,d,s){
 const x=40,y=40,lit=s.lights?gold:paper;
 disk(c,x,y,40,'#010305b0');
 sector(c,x,y,40,2,-120,120,'#080c0f');
 sector(c,x,y,39,1,-120,120,lit);
 for(let n=0;n<=28;n+=2){
   const a=-120+n*240/35,major=n%10===0;
   if(n===10||n===20){
     // Five two-pixel strokes, turned to follow the two different slopes.
     const stamp=n===10?[[12,18],[13,19],[14,19],[15,20],[16,21]]:
                        [[49,6],[49,7],[49,8],[48,9],[48,10]];
     for(const [X,Y] of stamp)box(c,X,Y,n===10?1:2,n===10?2:1,lit);
   }else scaleMark(c,x,y,35,a,major,lit);
 }
 band(c,x,y,37,false,s);
 for(const [label,X,Y] of [['0',18,47],['10',23,20],['20',47,14]]){
   type(c,label,X,Y,lit,1,false,'center',false);
 }
 pointer(c,x,y,28,speedAngle(d,s));
 // The speed and leading zero have equal fixed advances.
 const digits=String(d.value).padStart(2,'0');
 type(c,digits[0],34,49,d.value<10?'#c1c9d1':paper,2,false,'center',false);
 type(c,digits[1],46,49,paper,2,false,'center',false);
 type(c,'b/s',40,65,lit,1,false,'center',false);
 const count=18,filled=round(count*revs(d,s));
 for(let i=0;i<count;i++){
   const a=208-i*4.3;
   tick(c,x,y,38.5,a,3,carbon,true);
   if(i>=count-3)sector(c,x,y,40,5,a-2,a+2,carbon);
   tick(c,x,y,38.5,a,3,i<filled?(i>=count-3?'#ff7065':paper):i>=count-3?'#b14341':'#61686e');
 }
 badge(c,11,69,d,s,lit);
 const points=[[7,8],[18,-2],[32,-7],[47,-7]];
 let n=0;
 for(const k of ['lights','brake','drift','winch'])if(s[k]){
   const [X,Y]=points[n++];glyphLamp(c,k,X,Y,s,false);
 }
 return n>2?14:n>1?9:0;
}
function bezel(c,x,y,r){
 disk(c,x,y,r,'#303a40');
 sector(c,x,y,r,1,-135,45,'#879399');
 sector(c,x,y,r-1,1,-135,45,'#bec7c9');
 sector(c,x,y,r-1,1,45,225,'#455055');
 disk(c,x,y,r-2,'#06090a');
 disk(c,x,y,r-3,'#151d20');
}
function gearWindow(c,x,y,d,s,lit){
 box(c,x-6,y-5,12,11,s.pop?lit:'#475459');
 box(c,x-5,y-4,10,9,carbon);
 type(c,d.gear,x,y-3,lit,1,true,'center',false);
}
function truckSpeed(c,d,s,mini){
 const x=mini?30:36,y=mini?28:x,r=mini?23:30,lit=s.lights?mint:paper;
 bezel(c,x,x,x);
 band(c,x,y,r+2,true,s);
 for(let n=0;n<=24;n+=2)
   scaleMark(c,x,y,n>=20?r-1:r,-135+n*210/25,n%10===0,lit,n===20?4:n%10===0?5:3);
 if(!mini){
   for(const [n,u,v] of [['0',17,44],['10',21,22],['20',46,20]])
     type(c,n,u,v,lit,1,false,'center',false);
 }
 const top=mini?37:44;
 box(c,x-13,top,26,16,'#050909');
 type(c,'b/s',mini?46:x,mini?29:60,lit,1,false,'center',false);
 pointer(c,x,y,r-7,speedAngle(d,s),true);
 type(c,d.value,x,top+1,lit,2,false,'center',false);
 if(mini)gearWindow(c,53,49,d,s,lit);
}
function truck(c,d,s){
 truckSpeed(c,d,s,false);
 const x=68,y=55,lit=s.lights?mint:paper;
 // Only cut the clearance into the larger dial. The pair stays 85 x 72.
 c.save();c.beginPath();c.rect(0,0,72,72);c.clip();
 disk(c,x,y,18,'#040709');c.restore();
 bezel(c,x,y,17);
 for(const [a,b,col] of [[-110,25,'#91f6ac'],[28,72,active],[75,110,'#ff7461']])
    sector(c,x,y,13,2,a,b,col);
 for(let i=0;i<=8;i++)tick(c,x,y,9,-100+i*25,1,lit);
 pointer(c,x,y-1,7,-98+196*(s.tach??revs(d,s)),true,true);
 gearWindow(c,x,y+7,d,s,lit);
 for(const [i,k] of ['lights','brake','drift'].entries())glyphLamp(c,k,79,5+11*i,s,true);
 return 0;
}
function mini(c,v,d,s){
 if(v){truckSpeed(c,d,s,true);return 0}
 const x=30,y=30,lit=s.lights?gold:paper;
 disk(c,x,y,30,'#010305b8');sector(c,x,y,29,1,-120,120,lit);
 for(let n=0;n<=d.max;n+=2)scaleMark(c,x,y-2,23,-120+n*192/d.max,n%10===0,lit);
 band(c,x,y-2,25,false,s);
 pointer(c,x,y-2,16,speedAngle(d,s));
 type(c,d.value,x+1,y+6,paper,2,false,'center',false);
 badge(c,10,50,d,s,lit);
 box(c,x-10,50,20,10,carbon);type(c,'b/s',x,52,lit,1,false,'center',false);
 return 0;
}
function cluster(c,v,d,small,s){
 const w=small?60:v?85:80;
 const rise=small?mini(c,v,d,s):v?truck(c,d,s):jeep(c,d,s);
 const [msg,color,warning]=message(v,small,s);
 if(!msg)return;
 const len=width(msg)+(warning?12:0)+8,Y=-rise-17;
 box(c,w-len,Y,len,13,carbon);
 if(warning){
   const X=w-len+4;
   for(let i=0;i<7;i++)box(c,X+4-Math.floor(i*2/3),Y+3+i,1+Math.floor(i*2/3)*2,1,fault);
   box(c,X+4,Y+5,1,2,ink);box(c,X+4,Y+8,1,1,ink);
 }
 type(c,msg,w-4,Y+3,color,1,false,'right',false);
}

// Keep the key list transparent, including over white terrain.
function overlayText(c,str,x,y,align='left'){
 for(const [i,j] of [[0,-1],[1,0],[0,1],[-1,0]])
    type(c,str,x+i,y+j,'#171b21',1,false,align,false);
 type(c,str,x,y,paper,1,false,align);
}
function screen(a,v,z,narrow=false,park=false,passenger=false,s=state){
 const key=narrow&&!v?'narrow':v?'truck':'jeep',im=art[key+(!park&&s.water?'Water':!park&&s.snow?'Snow':'')],d=readings(v,park?0:s.speed,s);
 const scale=z===4?2:1;
 const W=narrow?640:1280*scale,H=narrow?480:720*scale;
 if(a.width!==W||a.height!==H){a.width=W;a.height=H}
 const c=ctx(a);
 c.save();c.scale(scale,scale);
 if(narrow&&v){c.scale(2/3,2/3);c.translate(-160,0)}
 c.drawImage(im,0,0);
 if(key!=='narrow'&&!(s.snow&&!s.water&&!park)&&(z!==3||narrow))c.drawImage(im,363,600,549,51,363,600,549,120);
 c.restore();
 const outside=s.snow&&!s.water&&!park&&key!=='narrow';
 if(s.night&&!park){
   box(c,0,0,W,H,'#02091cb0');
   if(key==='narrow')c.drawImage(im,136,434,368,46,136,434,368,46);
   else if(z===3&&!narrow&&!outside)c.drawImage(im,363,651,549,69,363,651,549,69);
 }
 const X=a.width/2,w=narrow?60:v?85:80,h=narrow?60:v?72:80;
 const left=a.width-(4+w)*z,top=a.height-(h+(narrow?28:4))*z;
 if(!passenger){
   const gauge=canvas(124,120),g=ctx(gauge);
   g.translate(124-w,40);cluster(g,v,d,narrow,s);
   c.drawImage(gauge,left-(124-w)*z,top-40*z,124*z,120*z);
 }
 c.save();c.translate(X,a.height);c.scale(z,z);
 if(key!=='narrow'&&(outside||z!==3||narrow)){
   c.drawImage(art.hotbar,-91,-22);c.drawImage(art.hotbar_selection,-92,-23);
 }
 c.drawImage(art.experience_bar_background,-91,-29);
 c.drawImage(art.experience_bar_progress,0,0,68,5,-91,-29,68,5);
 for(let i=0;i<10;i++){
   c.drawImage(art.container,-91+i*8,-39);c.drawImage(art.full,-91+i*8,-39);
   c.drawImage(art.food_empty,82-i*8,-39);c.drawImage(art.food_full,82-i*8,-39);
 }
 if(s.offhand&&!park){
   // 26.2 Hud.extractItemHotbar, off hand on the right.
   c.drawImage(art.hotbar_offhand_right,91,-23);
   c.drawImage(art.torch,101,-19);
   c.drawImage(art.hotbar_attack_indicator_background,-113,-20);
   c.drawImage(art.hotbar_attack_indicator_progress,0,5,18,13,-113,-15,18,13);
 }
 if(s.prompt&&!park)overlayText(c,'Press Left Shift to Dismount',-1,-72,'center');
 const lines=keyLines(v,passenger),Y=-122-lines.length*10;
 if(park||d.value===0){
   const x=narrow?-152:Math.floor(X/z)-114;
   lines.forEach((l,i)=>overlayText(c,l,x,Y+i*10));
 }
 c.restore();return {listTop:a.height+Y*z,left,top,w:w*z,h:h*z};
}
const scenes=[
 ['driving','Daylight',{}],
 ['night','Night driving',{lights:true,night:true}],
 ['boost','Boost',{boost:true}],
 ['drift','Full drift charge',{drift:2}],
 ['handbrake','Handbrake at rest',{brake:true,speed:0,gas:false}],
 ['stalled','Engine stalled in deep water',{water:true,speed:0,gas:false}],
 ['song','Long song title',{song:true}],
 ['offhand','Off-hand slot and attack indicator',{offhand:true}],
 ['snow','Snow',{snow:true}],
 ['winch','Winch pulling',{winch:2,length:7,speed:3}]
];
function preview(a,v,i,narrow=false){
 const s={speed:14,gas:true,...scenes[i][2]};
 if(s.boost)s.speed=[31,23][v];
 return screen(a,v,narrow?2:3,narrow,false,false,s);
}
function sheet(){
 const a=canvas(216,222),c=ctx(a);
 box(c,0,0,216,222,'#1e262b');
 for(let j=0;j<2;j++){
   const X=12+j*104;
   if(j)box(c,108,0,108,222,'#0b1019');
   type(c,j?'Night':'Day',X+41,8,paper);
   for(const v of [0,1]){
     const s={speed:14,lights:!!j,gas:true};
     c.save();c.translate(X+(v?0:2),v?136:28);
     cluster(c,v,readings(v,14,s),false,s);c.restore();
   }
 }
 const big=canvas(a.width*6,a.height*6);
 ctx(big).drawImage(a,0,0,big.width,big.height);
 return big;
}

// Digits and lamps update synchronously. Only the painted hands follow
// this damped step response. A gear change gives the badge one pulse.
let drive={v:-1,angle:0,goal:0,since:0,gear:'',pulse:-500,frame:0};
function liveViews(){
 const {vehicle:v,scale:z}=state,now=performance.now(),d=readings(v);
 const goal=d.value/(d.max*1.25),rpm=revs(d,state);
 if(v!==drive.v||state.reduced){
   Object.assign(drive,{v,rpm,tach:rpm,startRPM:rpm,angle:goal,from:goal,goal,gear:d.gear,pulse:-500,since:-500});
 }
 if(goal!==drive.goal||rpm!==drive.rpm){
   Object.assign(drive,{from:drive.angle,goal,startRPM:drive.tach,rpm,since:now});
 }
 if(d.gear!==drive.gear){drive.gear=d.gear;drive.pulse=now}
 const t=now-drive.since,p=now-drive.pulse;
 const k=t*.025;
 const gain=t<230?Math.exp(-k)*(Math.cos(k)+Math.sin(k)):0;
 drive.angle=goal+(drive.from-goal)*gain;
 drive.tach=rpm+(drive.startRPM-rpm)*gain;
 const s={...state,tach:Math.max(0,Math.min(1,drive.tach)),hand:Math.max(0,Math.min(1,drive.angle)),pop:p<160?round(Math.sin(Math.PI*p/160)*2):0};
 for(const [id,scale] of [['hero',z],['other',z===4?3:4],['small',2]]){
   screen($(id),v,scale,id==='small',false,false,s);
   caption(id,names[v]+' / '+(id==='small'?'320 GUI pixels':$(id).width+' x '+$(id).height+' / GUI '+scale));
 }
 if(dialog.open)zoom();
 cancelAnimationFrame(drive.frame);
 if(!state.reduced&&(t<230||p<160))drive.frame=requestAnimationFrame(liveViews);
}

function keyLines(v,passenger){
  return [...(passenger?[]:['Handbrake [Space]','Horn [H]']),
    'Lights [J]',...(!passenger&&!v?['Winch [R]']:[]),...(!v?['Soft Top [Y]']:[]),
    'Change Seat [Z]','Look Back [C]','Get Out [Left Shift]'];
}
function inside(a,v,key){
  const im=art[key];a.width=im.width;a.height=im.height;
  const c=ctx(a);c.drawImage(im,0,0);cockpit(c,v,key,readings(v));
}
function parked(a,v,passenger){
  const full=canvas(1280,720);
  const z=state.scale;
  const {listTop}=screen(full,v,z,false,true,passenger);
  // Isolate the list. The full parked composition also shows at zero on the slider.
  a.width=120*z;a.height=(keyLines(v,passenger).length*10+11)*z;
  const x=full.width-a.width,y=listTop-6*z;
  ctx(a).drawImage(full,x,y,a.width,a.height,0,0,a.width,a.height);
}

// The page labels also use the jar pixels. Native controls keep their accessible names.
function label(el,str,s=2,b=false){
  const col=getComputedStyle(el).color;
  const a=canvas((width(str,b)+1)*s,9*s);
  type(ctx(a),str,0,0,col,s,b,'left',false);
  a.setAttribute('aria-hidden','true');
  el.setAttribute('aria-label',str);el.replaceChildren(a);
}
function choice(id,aria,values,field,initial=0){
  const group=field==='scale'?$('scales'):document.createElement('div');
  group.className='choice';group.setAttribute('role','group');group.setAttribute('aria-label',aria);
  if(field!=='scale')$(id).append(group);
  values.forEach((s,i)=>{
    const el=document.createElement('button');group.append(el);
    el.dataset.value=i+initial;el.dataset.field=field;el.dataset.title=s;
    el.onclick=()=>{if(field==="vehicle"&&state.vehicle!==i&&!state.water)state.speed=state.boost?[31,23][i]:state.speed;state[field]=i+initial;refresh()};
  });
}
function figure(id,parent){
  const f=document.createElement('figure'),a=canvas(1,1);a.id=id;
  f.append(a,document.createElement('figcaption'));$(parent).append(f);
}
function caption(id,s){
  const target=$(id).nextElementSibling;
  if(target.getAttribute('aria-label')!==s)label(target,s,width(s)+1>target.clientWidth/2?1:2);
  $(id).setAttribute('aria-label',s.replace(/\.$/,'')+'. Enlarge image');
}
const dialog=document.querySelector('dialog');
let zoomed;
function zoom(){
  const a=dialog.querySelector('canvas');
  const k=['roll','soft','cab'].includes(zoomed.id)?2:1;
  a.width=zoomed.width*k;a.height=zoomed.height*k;
  ctx(a).drawImage(zoomed,0,0,a.width,a.height);
}
function controls(){
 for(const el of document.querySelectorAll('h1,h2,#speedTitle,#reverse,#scales span,#examples,#revs,.legend')){
   label(el,el.textContent,el.matches('h1,h2')?3:2,el.matches('h1,h2'));
 }
 choice('settings','Vehicle',names,'vehicle');

 choice('scales','GUI scale',['1','2','3','4'],'scale',1);
 for(const [key,id] of [['speed','range'],['length','length']])
   $(id).oninput=e=>{state[key]=Number(e.target.value);refresh()};
 choice('charge','Drift charge',['Off','Small','Full'],'drift');
 choice('hook','Winch',['Off','Hook','Pull'],'winch');
 for(const [k,s] of Object.entries({gas:'Gas',lights:'Lights',brake:'Handbrake',boost:'Boost',burnout:'Burnout',slip:'Slipstream',radio:'Song',night:'Night',snow:'Snow',reduced:'Reduced motion',offhand:'Off-hand',water:'Deep water',prompt:'Dismount'})){
   const el=document.createElement('button');
   el.dataset.key=k;el.dataset.title=s;
   el.onclick=()=>{
     state[k]=!state[k];
     if(k==='night')state.lights=state.night;
     if(k==='radio'){
       clearTimeout(songTimer);state.song=state.radio;
       if(state.radio)songTimer=setTimeout(()=>{state.song=false;refresh()},4000);
     }
     if(state[k]&&k==='burnout'){state.slip=false;state.gas=true;state.speed=0;state.water=false}
     if(state[k]&&k==='slip'){state.burnout=false;state.speed=topSpeed[state.vehicle];state.water=false}
     if(k==='boost'){state.speed=state.boost?[31,23][state.vehicle]:topSpeed[state.vehicle];state.gas=true;state.water=false;state.brake=false}
     if(state[k]&&k==='brake'){state.speed=0;state.gas=false}
     refresh();
   };
   $('switches').append(el);
 }
 scenes.forEach(([id])=>figure(id,'states'));
 figure('both','comparison');
 const enlarged=sheet();
 $('both').width=enlarged.width;$('both').height=enlarged.height;
 ctx($('both')).drawImage(enlarged,0,0);
 caption('both','Jeep and truck / 6x');
 for(const k of ['other','small'])figure(k,'samples');
 for(const k of ['roll','soft','cab'])figure(k,'inside');
 for(let i=0;i<4;i++)figure('keys'+i,'keys');
for(const el of document.querySelectorAll('figure>canvas')){
    el.tabIndex=0;el.setAttribute('role','button');
    el.onclick=()=>{zoomed=el;zoom();dialog.showModal();const dash=['roll','soft','cab'].includes(el.id);
      dialog.scrollLeft=dash&&el.id!=='roll'?(dialog.scrollWidth-dialog.clientWidth)/2:dialog.scrollWidth;
      dialog.scrollTop=dash?(dialog.scrollHeight-dialog.clientHeight)/2:dialog.scrollHeight};
    el.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();el.click()}};
  }
  dialog.onclick=()=>dialog.close();
  const resize=new ResizeObserver(entries=>{
    for(const {target} of entries){
      const s=target.getAttribute('aria-label');
      if(s)label(target,s,width(s)+1>target.clientWidth/2?1:2);
    }
  });
  document.querySelectorAll('figcaption').forEach(el=>resize.observe(el));
}
let songTimer,shown=-1;
function refresh(){
 const {vehicle:v,scale:z}=state, max=topSpeed[v]*1.25,min=-Math.floor(topSpeed[v]/3);
 state.speed=state.water?0:Math.max(min,Math.min(max,state.speed));
 state.boost=state.speed>topSpeed[v];$('range').disabled=state.water;
 $('tow').hidden=$('examples').hidden=!!v;
 Object.assign($('range'),{min,max,value:state.speed});
 const d=readings(v);
 label($('value'),d.gear+'  '+d.value+' '+d.unit,2,true);
 label($('limit'),d.max+' b/s');
 label($('distance'),state.length+' / 24 b');
 for(const el of document.querySelectorAll('button')){
   const {key,field,value,title}=el.dataset;
   const active=key?state[key]:state[field]===Number(value);
   el.setAttribute('aria-pressed',active);
   label(el,title,2,active&&!key);
   if(key){
     const a=canvas(11,7);icon(ctx(a),key,0,0,active?d.p.accent:d.p.off);el.prepend(a);
   }
 }
 liveViews();
 if(v!==shown){
   shown=v;
   scenes.forEach(([id,str],i)=>{
     const hidden=v===1&&id==='winch';
     $(id).parentElement.hidden=hidden;
     if(!hidden){preview($(id),v,i);caption(id,names[v]+' / '+str)}
   });
 }
 for(const [i,key] of ['roll','soft','cab'].entries()){
    inside($(key),Number(i===2),key);
    caption(key,['Roll bar','Soft top','Truck'][i]+" / Artist's dash. Live "+(i===2?'speed, gear, lamps. RPM is an example.':'dial, gear, lamps'));
  }
  for(let i=0;i<4;i++){
    const veh=i%2, passenger=i>1;
    parked($('keys'+i),veh,passenger);
    caption('keys'+i,names[veh]+(passenger?' passenger':' driver')+' / GUI scale '+z);
  }
  if(dialog.open)zoom();
}
async function start(){
  await Promise.all(Object.entries(data).map(async ([key,url])=>{
    const image=new Image();image.src=url;await image.decode();art[key]=image;
  }));
  state.reduced=matchMedia('(prefers-reduced-motion: reduce)').matches;
  font();controls();document.body.classList.add('live');refresh();window.ready=true;
}
start();
