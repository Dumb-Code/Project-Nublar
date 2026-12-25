const names=['Building','Test drive','Drift smoke','Boost and slipstream','Jump','Dye','Riders','Key list'];
const intro=[
 'Place the body, fit each wheel, then add the seats to drive. Tap a wheel spot or use Next part. The wrench changes the Jeep’s roof.',
 'W drives. S brakes, then reverses. Steer with A and D. Hold Space in a turn to drift, then release to boost. V changes view. Hold C to look back. L switches the lights.',
 'Hold Space as you steer. Smoke builds as you slide. Release Space to use the charge.',
 'Release a drift to speed up. Follow close behind another Jeep to catch its slipstream.',
 'Drive off the ramp. In the air W lowers the nose and S lifts it. Land flat to keep your speed.',
 'Pick separate colours for the Jeep body and stripes. On the truck, choose which panels take dye.',
 'Try the driver’s seat or turn the view to check headroom. Riders stand on the truck deck.',
 'While you’re parked, the keys appear above the hotbar. Start driving to hide them.'
];
const questions=[
 [['Body height','Rests low','Driving height'],['Wheel order','Where you click','Fixed order'],['Next part','No help','Show a ghost while held'],['Jeep seats','Built into body','Appear with seats item']],
 [['Driver view','Wheel and hands','Wheel only'],['Body movement','Light','Strong','Very soft, off-road'],['Headlights','Light on the road','Light on the road and a faint beam in the air']],
 [['Smoke colour','Always white','Ground colour','White on stone, dust elsewhere'],['Charge signal','Thicker smoke','Smoke and sparks','Flash at each step'],['Tyre marks','None','Fade in 10 seconds']],
 [['Boost','Backfire pops','Blue jet','No fire: dirt and smoke kicked up by the rear wheels'],['Slipstream','Short lines at sides','Lines all around','Sound only (no sound on this page)']],
 [['Touchdown','Dust ring','Dust and shake','Sound only (no sound on this page)'],['Bad landing','Lose speed','Lose speed and spark']],
 [['Truck paint','No dye','All camouflage','Deck and cab panels']],
 [['Jeep riders','Two','Three']],
 []
];
const pick=[[0,0,0,0],[0,1,0],[2,1,1],[0,0],[0,0],[1],[1],[]];
const looks=['Roll bar','Soft top','Open'],letters='ABC';
let cars,car,leader,scene=0,truck=false,look=0,ground=1,paint=[-1,-1,11],first=false,driving=false,eye,stage,
    installed=[],hover=-1,orbit=0,elev=.32,zoom=1,acc=0,hold=true,paused=false;
function button(parent,text,fn,selected,disabled=false){
  const b=document.createElement('button');b.textContent=text;
  if(selected!==undefined)b.setAttribute('aria-pressed',selected);
  b.disabled=disabled;b.onclick=()=>{b.blur();fn()};
  parent.append(b);return b;
}
function summary(){
  return questions.map((rows,i)=>rows.length?names[i]+' — '+rows.map(([label],k)=>label+' '+letters[pick[i][k]]+' — '+rows[k][1+pick[i][k]]).join(', '):'').filter(Boolean)
    .concat(['Body, stripes, truck — '+paint.map(n=>paintNames[n]||'Original').join(', '),settings.map(([name,,,,,unit],i)=>name+' '+(i===2||i===3?'Jeep '+val[i]+', truck '+ +(val[i]*(i===2?1.625:.65)).toFixed(2):val[i])+' '+unit).join(', ')]).join('\n');
}
$('copy').onclick=async()=>{
  const area=$('summary');area.value=summary();
  try{await navigator.clipboard.writeText(area.value);area.hidden=true}
  catch{
    area.hidden=false;area.select();
    if(!document.execCommand('copy'))return;
    area.hidden=true;
  }
  $('copy').textContent='Copied';setTimeout(()=>$('copy').textContent='Copy my picks',1500);
};
function applyBuild(){
  const n=car.wheels.length,complete=installed.length>n;
  const ghost=pick[0][2]&&hold&&!complete;
  const next=(!pick[0][1]&&hover>=0&&!installed.includes(hover))?hover:car.wheels.findIndex((w,i)=>!installed.includes(i));
  car.root.position.y=installed.length||pick[0][0]?0:-car.base;
  car.wheels.forEach((w,i)=>{
    const on=installed.includes(i);
    w.visible=on||!!ghost&&i===next;w.material=on?car.mat:car.ghost;
    w.position.y=(w.radius-car.root.position.y)/car.scale;
    w.marked=!on&&(!pick[0][1]||i===next);
  });
  const visible=complete||!truck&&!pick[0][3];
  car.seat.visible=visible||!!ghost&&next<0;car.seat.material=visible?car.mat:car.ghost;
  return complete?'Ready to drive':next<0?'All wheels on · add seats':
    (installed.length?'Wheels '+installed.length+' / '+n:'Body only')+' · '+(pick[0][1]?'next ':'')+
    (truck?['front left','middle left','rear left','rear right','middle right','front right']:['front left','rear left','front right','rear right'])[next];
}
function addPart(i=-1){
  const w=car.wheels;
  if(installed.length>w.length)return;
  if(installed.length===w.length)installed.push('seats');
  else installed.push(i<0||pick[0][1]?w.findIndex((a,k)=>!installed.includes(k)):i);
  hover=-1;refresh();
}
function changeVehicle(t){
  truck=t;installed=[];hover=-1;first=false;resetDrive();resetView();seek();refresh();
}
function choose(i,k){
  pick[scene][i]=k;
  if(scene===0&&i===3&&truck)changeVehicle(false);
  if(scene===0&&i===0)installed=[];
  if(scene===0&&i===1){installed=[];hover=-1}
  if(scene===0&&i===3&&installed.length>4)installed=[];
  if(scene===1&&i===0){state.showBrake=false;first=true;resetView()}
  if(scene===1&&i===1&&(!state.speed||state.auto))brakeTest();
  if(scene===1&&i===2){night=lights=true;first=false;resetView();orbit=-.74;elev=.36}
  if(scene===2)seek(i===1?1.85:.55);
  if(scene===3)seek(i?3.1:0);
  if(scene===4){bad=!!i;trim=0;seek(2.47)}
  if(scene===5&&!truck)changeVehicle(true);
  if(scene===6&&truck)changeVehicle(false);
  paused=false;refresh();
}
function toggleView(){first=!first;state.showBrake=false;resetView()}
function resetView(){
  orbit=first||scene===1||scene===7?0:[-2.12,0,-.86,-.92,-1.28,-2.23,-2.12,0][scene];
  elev=first||scene===7?-.075:scene===1?.265:scene===4?.19:scene===2?.31:.35;zoom=1;
}
function go(i){
  scene=i;first=driving=paused=false;truck=false;look=scene===6?1:0;
  installed=[];hover=-1;hold=true;seek();resetDrive();resetView();refresh();
}
function refresh(){
  $('summary').hidden=true;
  for(const k of ['scenes','types','actions','choices','sliders'])$(k).replaceChildren();
  names.forEach((s,i)=>button($('scenes'),s,()=>go(i),i===scene));
  $('title').textContent=names[scene];$('intro').textContent=intro[scene];
  if([0,1,3,5,6].includes(scene))['Jeep','FMTV truck'].forEach((s,i)=>button($('types'),s,()=>changeVehicle(!!i),!!i===truck));
  stage=[0,1,2,3,4,0,0,3][scene];stages.forEach((o,i)=>o.visible=i===stage);
  stages[2].road.material.map=tex[groundTypes[ground]];
  stages[2].road.material.color.set(ground===3?color.grass_block_top:0xffffff);
  car=cars[truck?3:look];
  for(const c of [...cars,leader])c.root.visible=c===car;
  leader.root.rotation.y=0;
  shadows[1].visible=leader.root.visible=scene===1||scene===3;
  car.root.position.set(0,0,0);car.root.rotation.set(0,0,0);car.rig.rotation.set(0,0,0);car.spin(0);
  car.wheels.forEach(w=>{w.visible=true;w.material=car.mat;w.position.y=(truck?10.5:look===1?6.25:6.5)/16});
  car.seat.visible=true;car.seat.material=car.mat;
  car.dye(scene===5?paint[truck?2:0]:-1,pick[5][0],scene===5?paint[1]:-1);
  eye=passengers(car,scene===6?(truck?2:2+pick[6][0]):[1,2,3,4,7].includes(scene)?1:0,
    scene===6,first||scene===7);
  rest(car);
  const actions=$('actions'),status=document.createElement('span');status.id='status';actions.append(status);
  const act=(name,fn,on,off)=>button(actions,name,()=>{fn();refresh()},on,off);
  if(scene===0){
    act('Back',()=>{installed.pop();hover=-1},undefined,!installed.length);
    const done=installed.length>car.wheels.length;
    if(done)act('Drive',()=>{scene=1;resetView();resetDrive();seek()});
    else act('Next part',()=>addPart(hover));
    if(pick[0][2]&&!done)act(hold?'Put part away':'Hold part',()=>hold=!hold);
  }
  if(!truck&&[0,1,5,6].includes(scene))act('Wrench · '+looks[look],()=>{
    look=(look+1)%3;
    if(scene===1)state.rear=prev.rear=cars[look].wheels[1].rest.z*car.scale;
  });
  $('meter').hidden=$('touch').hidden=scene!==1;
  if(scene===1){
    starts.forEach((l,i)=>act(l,()=>{resetDrive(i);resetView();seek()},route===i));
    act('Brake test',brakeTest);
    ['Clear','Rain','Snow','Storm'].forEach((name,i)=>act(name,()=>weather=i,weather===i));
    for(const dark of [false,true])act(dark?'Night':'Day',()=>night=lights=dark,dark===night);
    act('Lights · L',()=>lights=!lights,lights);
    act(first?'Outside view · V':'Driver’s view · V',toggleView);
    act('Restart',()=>{resetDrive(route);resetView();seek()});
    const marks=$('bar').querySelectorAll('span');
    marks[0].style.left='11.2%';marks[0].textContent='5.6';
    marks[1].style.left='28.4%';marks[1].textContent='A fast horse · 14.2';
    settings.forEach(([label,v,min,max,step,unit,guess],i)=>{
      const el=document.createElement('label');el.textContent=label+(guess?' *':'');
      const output=document.createElement('output'),range=document.createElement('input');
      Object.assign(range,{type:'range',min,max,step,value:val[i]});
      const factor=truck&&i===2?1.625:truck&&i===3?.65:1;
      range.oninput=()=>{val[i]=+range.value;output.value=+(val[i]*factor).toFixed(2)+' '+unit};
      range.oninput();el.append(output,range);$('sliders').append(el);
    });
  }
  if(scene===2)['Stone road','Dirt','Sand','Grass'].forEach((l,i)=>act(l,()=>{ground=i;seek(.6);paused=false},ground===i));
  if(scene===3)act('Replay',()=>{seek();paused=false});
  if(scene===4)['Nose down','Nose up','Clean landing','Bad landing'].forEach((l,i)=>
    act(l,()=>{trim=[-1,1,0,0][i];bad=i===3;seek(1.1);paused=false},bad?i===3:i===(trim<0?0:trim?1:2)));
  if([2,3,4].includes(scene))act(paused?'Play':'Pause',()=>paused=!paused);
  if(scene===5){
    for(const k of truck?[2]:[0,1]){
      const row=document.createElement('div');row.className='options';row.style.width='100%';
      const label=document.createElement('strong');label.textContent=['Body','Stripes','Truck'][k];row.append(label);
      actions.append(row);
      ['Original',...paintNames].forEach((name,i)=>{
        const b=button(row,name,()=>{paint[k]=i-1;refresh()},paint[k]===i-1);
        if(i)b.style.borderBottom='4px solid #'+dyes[i-1].toString(16).padStart(6,'0');
      });
    }
  }
  if(scene===6)act(first?'Outside view':'Driver’s view',()=>{first=!first;resetView()});
  if(scene===7)act(driving?'Park':'Drive',()=>{driving=!driving;seek()});
  act('Reset view',resetView);
  questions[scene].forEach(([label,...opts],i)=>{
    const row=document.createElement('div'),title=document.createElement('strong'),buttons=document.createElement('div');
    row.className='row';buttons.className='options';title.textContent=label;
    opts.forEach((name,k)=>{
      const btn=button(buttons,'',()=>choose(i,k),pick[scene][i]===k);
      const b=document.createElement('b');b.textContent=letters[k];btn.append(b,name);
    });
    row.append(title,buttons);$('choices').append(row);
  });
  $('note').textContent=[
    'Drag to turn. Scroll or pinch to zoom.',
    'Tap W on touch screens to keep driving. Hold W and S at rest, then release S to launch. Time to top speed measures the run to 95%.',
    'The slide repeats every four seconds.',
    truck?'The left pipe behind the cab is the likely outlet.':'The Jeep has no visible pipe. Its outlet under the left rear bumper is a guess.',
    'Land more than 30° off level and you lose half your speed.',
    'The original paint stays on the wheels, lights and markings.',
    'Use the wrench to switch roofs. Check the view from the driver’s seat.',
    'Drag to look around.'
  ][scene];
  frame(0);
}