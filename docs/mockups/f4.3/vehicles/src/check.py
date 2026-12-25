"""Run python -B check.py after build.py. Only writes the requested preview PNGs."""
import base64
from pathlib import Path
from playwright.sync_api import sync_playwright

out = Path(__file__).resolve().parent.parent
shots = out/'shots'
errors = []
with sync_playwright() as pw:
    browser = pw.chromium.launch(channel='chrome',headless=True,args=['--enable-unsafe-swiftshader'])
    page = browser.new_page(viewport={'width':1250,'height':940},offline=True,has_touch=True)
    page.on('pageerror',lambda e: errors.append(str(e)))
    page.on('request',lambda r: errors.append(r.url) if r.url.startswith('http') else None)
    page.goto((out/'index.html').as_uri())
    page.wait_for_function('window.ready',timeout=15000)
    ev = page.evaluate
    ev("""()=>{
      window.manual=true;
      window.selectScene=i=>document.querySelectorAll('nav button')[i].click();
      window.clickPick=(i,k)=>document.querySelectorAll('.row')[i].querySelectorAll('button')[k].click();
      window.action=name=>{const b=[...$('actions').querySelectorAll('button')].find(b=>b.textContent.startsWith(name));if(!b)throw Error(name);b.click()};
      window.runTicks=n=>{for(let i=0;i<n;i++)driveTick()};
      window.until=done=>{for(let i=0;i<400;i++){if(done())return;driveTick()}throw Error('Drive timed out')};
      window.playTo=(start,end)=>{
        seek(start);
        for(let t=start;t<end-.0001;t+=.05){demo(.05);drawFX(.05)}
      };
      let seed=12;
      Math.random=()=>((seed=seed*16807%2147483647)/2147483647);
    }""")
    def shot(name,js='',hud=False):
        data=ev("()=>{"+js+";frame(0);return view.toDataURL().split(',')[1]}")
        if hud:
            page.locator('#stage').screenshot(path=shots/(name+'.png'))
        else:
            (shots/(name+'.png')).write_bytes(base64.b64decode(data))
    def choice(i,k):return f'clickPick({i},{k});'
    def scene(i):
        ev(f'selectScene({i})')
        print('Checking',ev('names[scene]'),flush=True)
    scene(0)
    for k in range(2):shot('building-body-'+'AB'[k],choice(0,k))
    for k in range(2):shot('building-order-'+'AB'[k],choice(1,k),True)
    ev('action("Back")')
    for k in range(2):shot('building-help-'+'AB'[k],choice(2,k),True)
    assert ev('car.ghost.opacity>car.ghost.alphaTest')
    ev('clickPick(1,0)')
    page.mouse.click(*ev("""()=>{const p=car.wheels[1].getWorldPosition(V()).project(camera),r=view.getBoundingClientRect();
     return [r.x+r.width*(p.x+1)/2,r.y+r.height*(1-p.y)/2]}"""))
    assert ev('installed[0]===1')
    ev('action("Back")')
    for k in range(2):shot('building-seats-'+'AB'[k],choice(3,k)+'elev=.72')
    for i in range(5):
        shot('building-jeep-'+str(i+1),'action("Next part");elev=.32')
    assert ev('installed.length')==5
    for name in ['soft-top','open']:shot('building-'+name,'action("Wrench")')
    shot('building-truck-body','changeVehicle(true);clickPick(2,0);clickPick(0,0)',True)
    for i in range(7):
        shot('building-truck-'+str(i+1),'action("Next part")')
    assert ev('installed.length')==7
    from PIL import Image
    from io import BytesIO
    def row(name,frames,columns=4):
        frames=[Image.open(BytesIO(base64.b64decode(f))).convert('RGB') for f in frames]
        w=frames[0].width if name.startswith(('driver-','wipers','drift-smoke','drift-night')) else 480
        h=round(w*frames[0].height/frames[0].width)
        sheet=Image.new('RGB',(columns*w,((len(frames)+columns-1)//columns)*h))
        for i,im in enumerate(frames):
            sheet.paste(im.resize((w-2,h-2)),(w*(i%columns),h*(i//columns)))
        sheet.save(shots/(name+'.png'))
    def series(name,steps,columns=4):
        row(name,[ev("()=>{"+step+";frame(0);return view.toDataURL().split(',')[1]}") for step in steps],columns)
    scene(1)
    shot('drive',hud=True)
    page.screenshot(path=shots/'drive-controls.png',full_page=True)
    ev("""window.lap=(heavy,slide=0,capture=false,inside=false)=>{
     changeVehicle(heavy);resetDrive();if(inside){toggleView();refresh()}let s=state,progress=0,w=0,limit=0,frames=[],last=0,drift=0;
     for(let n=0;n<1100;n++){
      let best=Infinity,at=progress;
      for(let i=progress;i<=progress+6;i++){
        const p=roadPoint(i),d=Math.hypot(s.x-p.x,s.z-p.z);
        if(d<best){best=d;at=i}
      }
      progress=at;limit=Math.max(limit,best);
      if(progress>=path.length)return {seconds:n/20,limit,w:w/n,frames,drift};
      const look=heavy?11:10,p=roadPoint(at+look);
      const angle=wrap(Math.atan2(s.x-p.x,s.z-p.z)-s.heading);
      const turn=Math.atan2(2*s.base*Math.sin(angle),look);
      const grip=heavy?11:20,cap=Math.min(34*rad,Math.atan2(grip*s.base,s.speed**2));
      const demand=turn/cap;
      const bend=at>=145&&at<=213;
      let goal=heavy?18:26;
      if(bend)goal=heavy?12.4:17;
      if(at>237&&at<346)goal=heavy?15:21;
      if(at>393)goal=heavy?17:24;
      const pressed=slide===1&&at>159&&at<199||slide===2&&at>401&&at<475;
      const cmd=pressed?(slide===1||demand<-.68||!s.drift?-1:0):Math.abs(demand)<.035?0:Math.abs(demand-s.lock)<.13?0:Math.sign(demand-s.lock);
      input('KeyA',cmd>0);input('KeyD',cmd<0);
      input('Space',pressed);
      input('KeyW',pressed||s.speed<=goal);input('KeyS',!pressed&&s.speed>goal+.6);
      if(keys.has('KeyW'))w++;driveTick();
      drift=Math.max(drift,Math.abs(s.slip/rad));
      if(n%2===0)drawFX(.1);
      if(capture&&capture.length&&at>=capture[0]){capture.shift();acc=.049;frame(0);frames.push(view.toDataURL().split(',')[1])}
      if(n%100===99)last=[at,s.x,s.z,s.msg];
     }
     return {last,progress,limit,drift};
    }""")
    for heavy,tag in enumerate(['jeep','truck']):
        m=ev("""heavy=>{
         changeVehicle(heavy);
         const top=val[+heavy],s=state,results={base:s.base};
         // Isolate the controller on stone so a long turn cannot run onto grass.
         const step=()=>controls(s,{...s},0);
         for(const key of ['KeyA','KeyD']){
           input(key,true);runTicks(60);
           results[key]=s.yaw;input(key,false);runTicks(4);
         }
         input('KeyW',true);
         for(let n=1;n<250;n++){
           step();
           if(s.speed>=14&&!results.to14)results.to14=n/20;
           if(s.speed>=top*.95&&!results.to95)results.to95=n/20;
         }
         for(const v of [5,top]){
           s.speed=v;s.lock=0;input('KeyA',true);
           let first=s.yaw;
           for(let n=0;n<60;n++){
             if(v===5)s.speed=top*Math.tanh(Math.atanh(5/top)-Math.atanh(.95)*(heavy?1.00001:1.012)*.05/(heavy?6.5:4));
             step();
             if(n===1&&s.yaw===first)throw Error('slow steering');
           }
           results['diameter'+v]=2*s.base/Math.tan(s.steer);
         }
         results.steer=s.speed/top;
         const straight={...s},turning={...s};
         input('KeyW',false);
         for(let i=0;i<60;i++){
           input('KeyA',false);controls(straight,{...straight},0);
           input('KeyA',true);controls(turning,{...turning},0);
         }
         if(Math.abs(straight.speed-turning.speed)>.001||Math.abs(top-straight.speed-9)>.001)throw Error('coasting');
         input('KeyW',true);
         input('Space',true);
         for(let n=0;n<40;n++)step();
         results.drift=s.speed/top;results.angle=s.slip/rad;
         input('Space',false);input('KeyA',false);
         for(let n=0;n<6;n++)step();
         if(s.boost!==25||s.timer!==40||Math.abs(s.slip)>.001)throw Error('release');
         brakeTest();let pos;
         for(let n=0;n<280;n++){
           driveTick();
           if(state.auto===2&&!pos)pos=state.z;
           if(!state.auto)break;
         }
         if(state.speed)throw Error('brake test');
         results.stop=pos-state.z;
         return results;
        }""",bool(heavy))
        print(tag,m,flush=True)
        assert m['KeyA']==m['KeyD']==0 and m['steer']>=.92 and m['drift']>=.81
        assert m['to95']==[4,6.5][heavy] and (heavy or m['to14']==1.3)
        assert abs(m['stop']-[16.9,12.46][heavy])<.02 and m['angle']<=38.01
        # Verify the same timings through the live field from Start.
        times=ev("""heavy=>{
          changeVehicle(heavy);input('KeyW',true);let time14;
          for(let n=1;n<=160;n++){
            driveTick();
            if(!time14&&state.speed>=14)time14=n/20;
            if(state.speed>=val[+heavy]*.95)return [time14,n/20];
          }
        }""",bool(heavy))
        assert times==[m['to14'],m['to95']],times
        for mode,name,steps,inside in [
            (0,'lap-'+tag,[20,90,155,186,230,278,328,377,400,425,462,494],0),
            (0,'driver-'+tag+'-curve',[155,171,187,204],1),
            (1,'hairpin-'+tag,[153,169,185,202],0),
            (2,'drift-curve-'+tag,[402,416,442,465],0)]:
            result=ev(f'lap(!!{heavy},{mode},{steps},!!{inside})')
            frames=result.pop('frames',[])
            print(name,result,flush=True)
            assert result['limit']<9 and result['w']>.5 and len(frames)==len(steps)
            row(name,frames)
            if name=='lap-jeep':
                normal=ev('lap(false,0,[153,169,185,202])')['frames']
            if name=='hairpin-jeep':row('hairpin',normal+frames)
            if name=='drift-curve-jeep':row('drift-curve',frames)
        ev(f'changeVehicle(!!{heavy})')
        series('idle-'+tag,["orbit=-2.5;elev=.24;acc=.049","input('KeyA',true);runTicks(60)","input('KeyA',false);input('KeyD',true);runTicks(60)","input('KeyD',false);runTicks(4)"])
        assert ev("state.x===0&&state.z===80&&state.yaw===0")
        series('reverse-'+tag,["input('KeyS',true);runTicks(19)","input('KeyD',true);runTicks(10)","runTicks(12)","runTicks(10)"])
        assert ev("state.speed<0&&state.yaw>0")
        for k in range(3):
            series('brake-'+tag+'-'+'ABC'[k],[choice(1,k)+"brakeTest();runTicks(12);acc=.049",
                'until(()=>state.auto!==1)','runTicks(8)','until(()=>state.auto!==2);runTicks(6)'])
        ev('pick[1][1]=1')
        for i,label in enumerate(['start','ramp','hairpin','slope','dirt','sand','follow']):
            shot('drive-'+tag+'-'+label,f"action(starts[{i}]);input('KeyW',true);runTicks(35);acc=.049")
        assert ev("state.boost===15")
        for k in range(2):shot('driver-'+tag+'-'+'AB'[k],choice(0,k))
        ev("clickPick(0,0)")
        page.keyboard.down('c')
        shot('look-back-'+tag)
        page.keyboard.up('c')
        page.keyboard.press('v')
        assert ev('!first')
        series('ramp-'+tag,["action('Ramp');input('KeyW',true);orbit=-1.49;elev=.18;acc=.049;until(()=>state.z<=-13)",
            "until(()=>state.air)","input('KeyW',false);runTicks(9)","until(()=>!state.air);runTicks(2)"])
        series('launch-'+tag,["resetDrive();resetView();input('KeyW',true);input('KeyS',true);for(let i=0;i<17;i++){driveTick();drawFX(.05)}",
             "input('KeyS',false);driveTick();acc=.049","runTicks(3);drawFX(.15)","runTicks(4);drawFX(.2)"])
        assert ev('state.boost===25')
    collisions=ev("""()=>{
     const rows=[];
     for(let h of [false,true])for(let kind of ['wall','tree','slant']){
       changeVehicle(h);const s=state;
       s.yaw=s.heading=s.chase=Math.PI;
       s.x=-14;s.z=-44;
       if(kind==='tree'){s.x=treeTrunks[0][0];s.z=treeTrunks[0][1]-14}
       if(kind==='slant'){s.yaw=s.heading=s.chase-=.32;s.x=-8}
       input('KeyW',true);
       for(let i=0;i<100&&!s.msg;i++)driveTick();
       const hit=[h,kind,s.msg,s.speed,prev.speed,s.x,s.z];
       input('KeyW',false);input('KeyS',true);runTicks(40);
       rows.push([...hit,s.speed,s.z]);
     }
     return rows;
    }""")
    for heavy,kind,msg,after,before,x,z,reverse,back in collisions:
        assert reverse<0 and back<z
        assert 0<after<before if kind=='slant' else after==0
    # Three rendered frames for each physics step. Test both ways over the lip,
    # including the underside, overhangs and the edges between cuboid vertices.
    paths=ev("""()=>{
      const results=[];
      for(const heavy of [false,true])for(const lane of [1,3])for(const held of lane===3?[true]:[true,false]){
        changeVehicle(heavy);resetDrive(lane);input('KeyW',true);
        let last=0,peak=0,excess=0,body=0,tyre=0,lip=0,air=0,landed=false;
        // Survey the rendered meshes. Independent of cached contact data.
        const q=V(),b=V();
        for(let n=0;n<210;n++){
          if(!held&&state.air)input('KeyW',false);
          driveTick();
          if(state.air)air++;
          if(prev.air&&!state.air)landed=true;
          for(const t of [1/3,2/3,1]){
            drivePose(t);car.root.updateMatrixWorld(true);
            const y=car.root.position.y,dy=Math.abs(y-last);last=y;
            peak=Math.max(peak,dy);excess=Math.max(excess,dy-Math.abs(state.vy)/3);
            if(state.z>-10)continue;
            for(const part of [...car.wheels,car.shell]){
              const a=part.geometry.attributes.position,m=part.matrixWorld;
              let hit=0;
              for(let j=0;j<a.count;j++){
                q.fromBufferAttribute(a,j).applyMatrix4(m);
                const h=lane===1&&q.z< -22?Math.max(0,2*(q.z+23)):height(q.x,q.z);
                hit=Math.max(hit,h-q.y);
                if(h>0)lip=Math.max(lip,h-q.y);
                for(const edge of [-22,-38]){
                  if(lane===1&&edge===-38)continue;
                  for(const k of [1,2]){
                    b.fromBufferAttribute(a,j^k).applyMatrix4(m);
                    const u=(edge-q.z)/(b.z-q.z);
                    if(u>0&&u<1){
                      const depth=2-mix(q.y,b.y,u);
                      hit=Math.max(hit,depth);lip=Math.max(lip,depth);
                    }
                  }
                }
              }
              if(part===car.shell)body=Math.max(body,hit);else tyre=Math.max(tyre,hit);
            }
          }
          if(state.z<-56&&(lane===3||landed))break;
        }
        results.push({heavy,lane,held,peak,excess,tyre,body,lip,air,landed});
        clearFX();
      }
      return results;
    }""")
    for result in paths:
        print('Road',result,flush=True)
        assert result['excess']<=.25 and max(result['tyre'],result['body'],result['lip'])<.0001
        if result['lane']==1:
            assert result['air'] and result['landed']

    # Sample the original blade corners in coordinates parallel to the windscreen.
    sweep=ev("""()=>{
     let result=[];
     for(let c of cars){
       const tilt=(c.truck?20.5:27)*rad,glass=c.truck?34:[100,91,87][c.j];
       let left=Infinity,right=-Infinity,top=-Infinity,front=-Infinity,low=Infinity;
       for(let k=0;k<=60;k++){
         c.wipe(k/60);
         for(let b of c.blades){
           b.updateMatrix();
           for(let n=0;n<24;n++){
             const v=V().fromBufferAttribute(b.geometry.attributes.position,n).applyMatrix4(b.matrix);
             if(b.arm){b.arm.updateMatrix();v.applyMatrix4(b.arm.matrix)}
             v.applyAxisAngle(V(1,0,0),-tilt).multiplyScalar(16);
             left=Math.min(left,v.x);right=Math.max(right,v.x);
             top=Math.max(top,v.y);low=Math.min(low,v.y);front=Math.max(front,v.z);
           }
         }
       }
       c.wipe(0);
       let frame=bake([models[c.j][1][glass]],512);frame.scale(16,16,16).rotateX(-tilt);frame.computeBoundingBox();
       result.push({left,right,low,top,front,glass:frame.boundingBox});
     }
     return result;
    }""")
    for j,b in enumerate(sweep):
        pane=b['glass']
        assert b['front']<pane['min']['z']-(.32 if j==3 else .5)
        print('Wiper blade on the glass',{k:round(b[k],2) for k in ('left','right','low','top')},{k:[round(pane[k][a],2) for a in 'xy'] for k in ('min','max')})
        assert pane['min']['x']<b['left']<b['right']<pane['max']['x'] and b['top']<pane['max']['y'] and (j<3 or b['low']>pane['min']['y'])
    durations=ev("""()=>{
      go(1);const cycles=[];
      for(weather of [1,2,3]){
        let frames=0;stroke=period=0;
        do{environment(1/60);frames++}while(stroke>1e-7&&frames<120);
        cycles.push(frames/60);
      }
      weather=1;environment(.42);weather=0;environment(.18);
      if(stroke<.5)throw Error('early park');
      environment(.5);if(period||stroke)throw Error('late park');
      return cycles;
    }""")
    assert durations==[1.1,1.8,.7]
    print('Wiper cycles',durations,flush=True)
    # The truck's seat base is adjacent to the rim in element order.
    assert ev("""()=>{const c=cars[3];c.wheel.geometry.computeBoundingSphere();
        return c.wheel.geometry.boundingSphere.radius<.32&&models[3][1][173][0]==='seat'}""")
    for heavy,tag in enumerate(['jeep','truck']):
        metrics=ev("""heavy=>{
          changeVehicle(heavy);first=true;resetView();refresh();
          const gl=renderer.getContext(),w=view.width,h=view.height;
          let lean=0,motion=0,arms=0,mirror=0,previous;
          function image(){
            frame(0);
            const data=new Uint8Array(w*h*4);
            gl.readPixels(0,0,w,h,gl.RGBA,gl.UNSIGNED_BYTE,data);
            return data;
          }
          function dashboard(){
            const p=car.wheel.getWorldPosition(V()).project(camera);
            if(previous)motion=Math.max(motion,Math.hypot((p.x-previous.x)*w/2,(p.y-previous.y)*h/2));
            else previous=p;
            const right=V(1,0,0).applyQuaternion(camera.quaternion);
            lean=Math.max(lean,Math.abs(Math.asin(right.y)/rad));
          }
          if(!heavy){
            const g=bake([models[0][1][134]],256),box=new T.Box3();
            for(let n=0;n<24;n++)box.expandByPoint(car.body.localToWorld(V().fromBufferAttribute(g.attributes.position,n)).project(camera));
            const span=box.getSize(V());mirror=100*span.x*span.y/4;g.dispose();
          }
          input('KeyW',true);runTicks(45);acc=.049;
          for(const ticks of [0,1,1,2,3,6,6]){
            if(ticks)input('KeyD',true);runTicks(ticks);
            pick[1][0]=1;const off=image();
            pick[1][0]=0;const on=image();dashboard();
            let n=0;
            for(let i=0;i<off.length;i+=4)if(off[i]!==on[i]||off[i+1]!==on[i+1]||off[i+2]!==on[i+2])n++;
            arms=Math.max(arms,100*n/(w*h));
          }
          return {lean,motion,arms,mirror};
        }""",bool(heavy))
        print('Cockpit',tag,metrics,flush=True)
        assert metrics['arms']<=12 and metrics['mirror']<=6 and metrics['lean']<=2 and metrics['motion']<.01
        ev(f"changeVehicle(!!{heavy});action('Day');action('Start');toggleView();refresh();input('KeyW',true);runTicks(46);acc=.049")
        shot('driver-'+tag,"input('KeyD',true);runTicks(6)")
        ev("input('KeyD',false);runTicks(5)")
        for condition in ['Rain','Snow','Storm','Night']:
            shot(condition.lower()+'-driver-'+tag,f"action('Clear');action('{condition}');stroke=.28;skyTime=1.74")
        shot('night-rain-'+tag,"action('Rain');stroke=.25")
        ev("action('Clear');stroke=period=0;toggleView();refresh()")
        shot('night-front-'+tag,'orbit=-2.63;elev=.21;zoom=.92')
        shot('night-tail-'+tag,'orbit=-.4;elev=.2;zoom=.87')
        shot('night-braking-'+tag,"input('KeyW',false);input('KeyS',true);runTicks(6)")
        shot('night-reverse-'+tag,"until(()=>state.speed<0)")
        ev("action('Day');action('Rain');orbit=3.14;elev=.24;zoom=truck?.66:.73")
        series('wipers-outside-'+tag,["stroke="+str(v) for v in [0,.22,.5]],3)
        if not heavy:
            shot('soft-top-rain',"action('Wrench');orbit=-2.32;zoom=1")
            shot('soft-top-driver',"action('Driver');stroke=.25")
            ev("action('Wrench');action('Wrench')")
        ev("action('Clear');stroke=period=0")
    ev("go(1);action('Rain');action('Driver')")
    series('wipers',['stroke='+str(v) for v in [0,.26,.5,.75]],4)
    ev("action('Outside');action('Night');input('KeyW',true);runTicks(48);acc=.049")
    for k in range(2):
        shot('headlights-'+'AB'[k],choice(2,k)+'zoom=1.28')
    ev("clickPick(2,0);action('Clear');orbit=-.47;elev=.45;zoom=1.25")
    shot('night-outside')
    page.keyboard.press('l')
    assert ev('!lights')
    shot('night-off')
    page.keyboard.press('l')
    assert ev('lights')
    shot('night-follow',"action('Follow');input('KeyW',true);runTicks(42);orbit=-.43;acc=.049")
    shot('night-ramp',"action('Ramp');input('KeyW',true);runTicks(69);orbit=-.65;zoom=1.3;acc=.049")
    for label in ['Rain','Snow','Storm']:
        shot(label.lower()+'-outside',"action('Day');action('Start');action('"+label+"');input('KeyW',true);runTicks(51);orbit=-.7;acc=.049;stroke=.28")
    ev("action('Clear');stroke=period=0")
    # Generate the full smoke trail tick by tick, updating all particle ages.
    for label in ['Day','Night']:
        ev("go(1);action('"+label+"');brakeTest();input('KeyW',true);runTicks(85);input('KeyA',true);input('Space',true);orbit=-1.25;elev=.38;zoom=1.5;acc=.049")
        steps=["for(let n=0;n<17;n++){driveTick();drawFX(.05)}" for _ in range(4)]
        series('drift-smoke' if label=='Day' else 'drift-night',steps)
        print('Live dust',label,ev('dustCount'),flush=True)
        assert ev('dustCount>40&&dustCount<=300&&marks.length>0')
        assert ev("()=>{for(let i=0;i<31;i++)drawFX(.05);return dustCount===0}")
    ev("action('Day');action('Clear');resetView()")
    for lane in ['Dirt','Sand']:
        shot('dust-'+lane.lower(),f"action('{lane}');input('KeyW',true);for(let i=0;i<53;i++){{driveTick();drawFX(.05)}}orbit=1.22;zoom=1.35")
    assert ev("""()=>{
        changeVehicle(true);input('KeyW',true);input('KeyS',true);
        runTicks(100);return dustCount===300;
    }""")
    timing=ev("""()=>{
     go(1);
     const gl=renderer.getContext(),days=[],nights=[],pixel=new Uint8Array(4);
     // Drain the GPU queue after every frame. Interleave identical runs.
     for(let i of [0,1,1,0,1,0,0,1]){
       night=lights=!!i;weather=i;resetDrive();clearFX();input('KeyW',true);runTicks(37);
       let t;
       for(let j=-12;j<60;j++){
         if(j===0)t=performance.now();
         frame(1/60);
         gl.readPixels(0,0,1,1,gl.RGBA,gl.UNSIGNED_BYTE,pixel);
       }
       (i?nights:days).push((performance.now()-t)/60);
     }
     const mid=a=>{a.sort((a,b)=>a-b);return (a[1]+a[2])/2};
     const day=mid(days),wet=mid(nights);
     night=lights=false;weather=0;
     return {day,wet,ratio:wet/day,width:view.width,height:view.height};
    }""")
    print('Frame ms',timing,flush=True)
    assert timing['ratio']<1.5
    assert ev("questions.every((rows,i)=>rows.every((r,k)=>summary().includes(r[1+pick[i][k]])))")
    scene(2)
    for i,(name,count) in enumerate([('colour',3),('charge',3),('marks',2)]):
        for k in range(count):
            shot('drift-'+name+'-'+'ABC'[k],choice(i,k)+'playTo(.2,2.1)')
    for name in ['Stone','Dirt','Sand','Grass']:shot('drift-'+name.lower(),f'action("{name}");playTo(.1,1.25)')
    shot('drift','action("Dirt");clickPick(1,1);playTo(.05,2.45)')
    scene(3)
    for k in range(3):
        series('boost-'+'ABC'[k],[choice(0,k)+'seek();demo(0);demo(.02);drawFX(.02)',
          *[f'demo({delta});drawFX({delta})' for delta in [.05,.03,.07,.04,.04,.03,.07]]])
        shot('slipstream-'+'ABC'[k],choice(1,k)+'playTo(3,3.65)')
    shot('boost-truck','changeVehicle(true);clickPick(0,0);playTo(0,.1)')
    scene(4)
    for name in ['Nose down','Nose up','Clean landing','Bad landing']:
        series('jump-'+name.lower().replace(' ','-'),[f'action("{name}");seek(1.48)','seek(2.18)','playTo(2.5,2.8)','playTo(2.5,3.05)'])
    for i,name in enumerate(['landing','bad']):
        for k in range(3-i):shot('jump-'+name+'-'+'ABC'[k],choice(i,k)+'playTo(2.5,2.85)')
    scene(5)
    for k in [0,1,2]:
        if k==2:ev("changeVehicle(true)")
        for n in range(17):
            ev(f"document.querySelectorAll('#actions .options')[{k%2}].querySelectorAll('button')[{n}].click()")
            assert ev(f'paint[{k}]')==n-1
        if k==0:ev('paint[0]=11')
        if k==1:ev('paint[1]=4')
        if k==2:ev('paint[2]=1')
        shot(['dye-body','dye-stripes','dye-truck'][k],'refresh()')
    for k in range(3):shot('dye-truck-'+'ABC'[k],choice(0,k))
    ev("changeVehicle(false)")
    page.screenshot(path=shots/'dye-controls.png',full_page=True)
    scene(6)
    shot('riders')
    print("Front and rear clearance",ev("""()=>car.riders.children.map(person=>{
       const attr=person.geometry.attributes.position;
       let outside=0;
       for(let i=0;i<attr.count;i++){
         const p=person.localToWorld(V().fromBufferAttribute(attr,i));
         if(p.y<17.75*1.4/16)outside=Math.max(outside,Math.abs(p.x));
       }
       if(outside>10.95*1.4/16)throw Error('door contact');
       // The wide default skin has a transparent hat layer.
       const room=30.35*1.4/16-person.getWorldPosition(V()).y-20*.9375/16;
       if(room<=0)throw Error('head through canvas');
       return room;
    })"""))
    ev('action("Wrench")')
    for k in range(2):shot('riders-jeep-'+'AB'[k],choice(0,k)+'elev=.68')
    for k in range(2):
        shot('riders-roof-'+'AB'[k],choice(0,k)+'look=1;resetView();refresh()')
        shot('riders-driver-'+'AB'[k],'action("Driver")')
        ev('action("Outside")')
    ev("changeVehicle(true)")
    assert ev("car.riders.children.length===4")
    shot('riders-truck','orbit=-.75;elev=.59')
    shot('riders-truck-driver','action("Driver")')
    scene(7)
    shot('key-list',hud=True)
    shot('key-list-driving','action("Drive");seek(1)',True)
    assert ev('summary().includes("Steering sharpness")&&summary().includes("Driver view A")')
    assert ev("""async()=>{let copied;Object.defineProperty(navigator,'clipboard',{value:{writeText:async value=>{copied=value}}});
      await $('copy').onclick();return copied===summary()}""")
    assert ev("document.scripts.length===1&&!document.scripts[0].src")
    page.set_viewport_size({'width':390,'height':844})
    for i in range(8):
        ev(f'selectScene({i});frame(0)')
        assert ev('document.documentElement.scrollWidth<=390')
        if i==1:
            page.locator('[data-key="KeyW"]').tap()
            assert ev('throttle')
            touch=page.context.new_cdp_session(page)
            touch.send('Emulation.setTouchEmulationEnabled',{'enabled':True,'maxTouchPoints':3})
            points=ev("""()=>['KeyA','Space'].map((key,id)=>{
                const rect=document.querySelector('[data-key='+key+']').getBoundingClientRect();
                return {x:rect.x+10,y:rect.y+10,id};
            })""")
            touch.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':points})
            ev('runTicks(42);frame(0)')
            assert ev('state.charge>=20')
            page.screenshot(path=shots/'drive-phone-drift.png')
            touch.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]})
            assert ev('()=>{driveTick();return state.boost===25}')
            page.locator('[data-key="KeyW"]').tap()
            assert ev('!throttle')
            ev('go(1)')
        if i in [0,1,7]:page.screenshot(path=shots/(['building','drive','','','','','','key-list'][i]+'-phone.png'))
    # Hard braking marks the road under every wheel; gentle braking does not.
    scene(1)
    for truck in ('false','true'):
        n=ev("""()=>{changeVehicle(%s);const top=val[+truck],out=[];
          for(const share of [.9,.4]){resetDrive();clearFX();state.x=-50;state.z=200;state.heading=state.yaw=0;state.speed=top*share;prev={...state};
            keys.add('KeyS');for(let i=0;i<80&&state.speed>0;i++)driveTick();keys.clear();out.push(marks.length/car.wheels.length)}
          return out}"""%truck)
        print('Brake mark pieces per wheel, fast and slow',n)
        assert n[0]>10 and n[1]==0
    ev('changeVehicle(false)')
    shot('brake-marks',"resetDrive();clearFX();state.x=-50;state.z=200;state.heading=state.yaw=0;state.speed=25;prev={...state};keys.add('KeyS');for(let i=0;i<80&&state.speed>0;i++)driveTick();keys.clear();first=false;resetView();orbit=-.5;elev=.45;zoom=1.5;acc=.049")
    # A car that leaves a ramp over its side lands on its wheels and obeys the brake.
    scene(1)
    for truck in ('false','true'):
        ticks=ev("""()=>{changeVehicle(%s);resetDrive(1);const s=state;s.x=-12;s.z=-12;s.heading=s.yaw=.6;s.speed=16;prev={...s};
          keys.add('KeyW');let air=0,worst=0,bank=0;
          for(let i=0;i<160;i++){driveTick();if(state.air){air++;bank=Math.max(bank,Math.abs(state.bank))}else{worst=Math.max(worst,air);air=0}}
          worst=Math.max(worst,air);keys.clear();keys.add('KeyS');for(let i=0;i<60&&state.speed>0;i++)driveTick();
          const ok=state.speed<=0&&!state.air&&Math.abs(state.bank)<.01;keys.clear();return [worst,bank,ok]}"""%truck)
        print('Side landing: air ticks, largest tilt, stopped level',ticks)
        assert ticks[0]<100 and ticks[1]>.2 and ticks[2]
    browser.close()
    assert not errors,errors
    print('Offline checks passed')