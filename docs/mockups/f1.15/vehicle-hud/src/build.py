"""Run python -B docs/mockups/f1.15/vehicle-hud/src/build.py from the project root.
Uses Pillow and headless Chrome via Playwright. All outputs stay beside src.
"""
import base64
import io
import json
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw
from playwright.sync_api import sync_playwright

src = Path(__file__).resolve().parent
out = src.parent
shots = out / 'shots'
body = Path('.claude/worktrees/f4.3/build/playtest/f4.3/regular/f-body')
art = Path('common/src/main/resources/assets/projectnublar')
jar = Path.home() / '.gradle/caches/fabric-loom/26.2/minecraft-client.jar'


def png(im):
    stream = io.BytesIO()
    im.save(stream, format='PNG')
    return 'data:image/png;base64,' + base64.b64encode(stream.getvalue()).decode()


def frame(sheet, x, y, w, h):
    with Image.open(body / ('f43_seat_' + sheet + '.png')) as im:
        return im.crop((x, y, x+w, y+h)).convert('RGB')


def strip(im, left, top, right, bottom, sample):
    # Extend a clean scanline over the occluded area. No cross-frame samples.
    im.paste(im.crop((left, sample, right, sample+1)).resize(
        (right-left, bottom-top), Image.Resampling.NEAREST), (left, top))


def copy_runs(im, left, right, y, sample, dx=0):
    im.paste(im.crop((left+dx, sample, right+dx, sample+1)), (left, y))


def paint(im, xy, sample):
    ImageDraw.Draw(im).polygon(xy, im.getpixel(sample))


def jeep():
    im = frame('hud', 0, 0, 1280, 720)
    # Key text. Continue the angled pillar through the first line.
    for y in range(423, 439):
        end = 1159 + 438-y
        copy_runs(im, 965, end, y, y, -220)
        copy_runs(im, end, 1254, y, 422, y-422)
    strip(im,965,439,1254,450,451)
    for y, w in [(453,1093), (483,1210), (513,1171), (543,1254)]:
        for row in range(y,y+24):
            copy_runs(im,965,w,row,y+25 if row >= 546 else y-1)
    strip(im,1039,507,1056,510,511)
    # Dismount prompt, hands, old red needle.
    strip(im,426,504,851,517,503)
    strip(im,426,517,851,528,528)
    for row in range(517,528):
        copy_runs(im,510,578,row,528,(row-528)//2)
        copy_runs(im,702,778,row,528,(528-row)//2)
    for y in range(507,532):
        copy_runs(im,838,876,y,533)
    # Restore seat fabric and the tan edge behind the old disc.
    for y in range(582,705):
        copy_runs(im,1143,1266,y,705,round((y-705)*.14))
    paint(im, [(1242,582),(1279,582),(1279,611),(1271,605)], (1279,584))
    return im


def truck(im, x, y):
    # Same geometry in the full frame and camera crop. Trace the two rim diagonals.
    for row in range(504,528):
        h = row-503
        for l,r,offset in [(426,505,0),(505,606,h),(606,677,0),(677,777,-h),(777,855,0)]:
            copy_runs(im,l-x,r-x,row-y,(503 if l in [505,677] or row<513 else 528)-y,offset)
    for row in range(531,544):
        for col in range(756,777):
            if im.getpixel((col-x,row-y)) == (200,40,30):
                im.putpixel((col-x,row-y),im.getpixel((775-x,547-y)))
    if not x:
        for row in range(582,705):
            copy_runs(im,1143,1266,row,row,-128)
    return im


def soft():
    im = frame('jeep',1304,432,640,420)
    strip(im,106,204,532,224,203)
    strip(im,106,224,532,228,228)
    strip(im,280,224,311,228,249)
    strip(im,428,211,532,228,229)
    for y in range(228,246):
        for x in range(280,311):
            if im.getpixel((x,y)) == (200,40,30):
                im.putpixel((x,y),im.getpixel((277 if x<300 else 316,y)))
    return im


def narrow():
    im = Image.open(body/'0023_f43_seat_narrow.png').convert('RGB')
    strip(im,430,232,622,246,231)
    strip(im,430,246,622,250,251)
    strip(im,430,252,520,264,251)
    strip(im,430,264,520,268,269)
    for y in range(272,290):
        copy_runs(im,430,592,y,y,-170)
    strip(im,430,316,623,328,329)
    strip(im,430,292,570,308,308)
    strip(im,430,312,623,316,311)
    strip(im,178,336,461,340,335)
    strip(im,178,340,461,352,352)
    strip(im,451,337,477,355,355)
    for y in range(350,432):
        copy_runs(im,548,630,y,y,-96)
    paint(im,[(548,364),(629,364),(629,387),(548,387)],(547,370))
    paint(im,[(548,350),(629,350),(629,363),(548,363)],(547,351))
    paint(im,[(607,363),(639,360),(639,431),(631,431)],(636,401))
    paint(im,[(607,363),(639,360),(639,375),(613,378)],(639,362))
    return im


def snow_run(key, snow):
    # Third-person driving frames leave open road behind both dials.
    im=Image.open(body/('f43_slip_'+key+'.png')).crop((0,732,1280,1452)).convert('RGB')
    mask=Image.new('L',im.size)
    px,regions=im.load(),mask.load()
    horizon=183 if key=='jeep' else 208
    for y in range(horizon,720):
        for x in range(1280):
            r,g,b=px[x,y]
            if (r>=88 and max(r,g,b)-min(r,g,b)<=10) or (g>90 and g>r+12 and g>b+10):
                regions[x,y]=100
    ImageDraw.floodfill(mask,(0,710),255)
    regions=mask.load()
    tex=snow.load()
    for y in range(horizon,720):
        z=y-horizon+20
        for x in range(1280):
            if regions[x,y]==255:
                px[x,y]=tex[int((x-640)*18/z)%16,int(12500/z)%16][:3]
    return im


def flood(im, still, overlay, underwater, key, snow):
    # Keep the original window borders, mirrors, bonnet, wheel and hands.
    # Sky, grass and neutral road pixels in the openings are the water mask.
    scene=im.copy()
    winter=im.copy()
    small=key=='narrow'
    horizon=173 if small else 257
    scale=1.5 if small else 1
    pixels=scene.load()
    for y in range(horizon,im.height):
        depth=(y-horizon+1)*scale
        for x in range(im.width):
            r,g,b=pixels[x,y]
            if key=='truck' and x<232 and (r,g,b) in ((104,112,117),(115,121,125),(135,139,141),(92,102,109)):continue
            if key=='jeep' and ((x>490 and y>449) or (y>=651 and x>=363)):continue
            if key=='narrow' and ((x>200 and y>285) or (230<=x<=442 and y<246) or (x>=136 and y>=434)):continue
            if key=='truck' and y>441 and x>=310:continue
            road=85<=r<=188 and max(r,g,b)-min(r,g,b)<10
            grass=g>90 and g>r+12 and g>b+10
            sky=b>168 and b>=r+20 and g>=r+10
            if not (road or sky or grass):continue
            u=int(((x-im.width*.5)*scale*6.8)/depth+2)
            v=int(3400/depth)
            if not sky:
                winter.putpixel((x,y),snow.getpixel((u%16,v%16))[:3])
            a=still.getpixel((u%16,v%16))[0]
            f=overlay.getpixel((u%16,v%16))[0]/255
            shade=underwater.getpixel(((u//3)%16,(v//3)%16))
            fog=min(1,depth/145)
            water=(int((.35-.16*fog)*a),int((.67-.18*fog)*a),int((1-.15*fog)*a))
            pixels[x,y]=tuple(round(m*(1-f*.29)+n*f*.29) for m,n in zip(water,shade))
    return scene,winter


def assets():
    roll = frame('jeep',652,0,640,420)
    strip(roll,537,196,559,213,195)
    strip(roll,537,213,559,233,234)
    images = dict(jeep=jeep(), truck=truck(frame('hud',1292,0,1280,720),0,0),
                  roll=roll, soft=soft(), cab=truck(frame('truck',1304,0,640,420),320,300),
                  narrow=narrow())
    # Lossless crops from the approved offline views. Preserve the hand, rim
    # and dash repairs across the old dismount line from the previous mock-up.
    for key, xy, patch in [
        ('jeep', (426, 504), "iVBORw0KGgoAAAANSUhEUgAAAcIAAAAYCAIAAADmqGrvAAADJElEQVR4nO3d0WraUBgH8JNEk0xk0LBKGbVeDWQwBqN3Yun1oLiHaHvdvcYeYewJ5n3nnWPeboOym+0FyuomqZkxM4nJ0HTW6qYm0Zyc5P+7aEPwNKdQ/3zfOWnkSqUSIcSyLOJHsVgkG9Nut2fOFAoF78AwDBIJ0zT9Dtna2iL0ZLNZildPLb9vnPV69vmTd5CXxGiuKGUyAUa9LeyQSNRqNb9D8vl8+OvyDL0JNU2jPQUASJRer7e2GI2zSSnKRNYDQNqsVKJz/E3auo6z6Y4eAIAtQVY6qNA0DdUoAItM/zsNAYhiRAvE7DX1k44eACDu1eik1pvffPR6eQ/Fjv7XOhaDk7pp+/3qisQbR4j7r5Med+4MExRFoT0FiLTmZbIa9WCPHgASsjYacSmKjp45B9VqNBdqtVrRXAjAR4zS7UmnmeOZiNhQAgAWMNDUo6MHgITEKDp6iI9qVKsHAEzeN0rx/i9gYmEUIFbiGKN0vXrxOMxwVVUXv+D1l0GYnw9pcPpEWuk5OAcBH/nx8c37YAMhVIxG3dFvbyd1YbQsjn6jr+Z92hOBONp1OuPvD2lPBFjfYnLnb9Nmw9JS9MO3H95BWdS8PAXw7DqdvxlKzi8uQ/6lLbZ/fBhmOASJ0fQ8iyRkR+8XwhQ8kwAF5v8Z1LKsk5NTXdfvvCIjNJtNGnNjrKMPXCCURQ09fmoFDlBVVcM8KXz/+BArpOuSOTt7OW6jHUKEbledyVBe4CVpyWp3Ym512nQpOuno52HBNIUWB+j5xeXzp1ghZUOm39fdMdse9vt3MpTjOFmSGo0GvemlC8I0JdDCJwxvmpZl2aZpzmTo6HNXZInjqO1BRdzRb/o+pwWl6Ayslibb6hmKjSZWjFLSdd3BYPYZU5IsCbzQaLyjNLFUK4va0d7twwkhGSqKgTo0kW6KTVmWZFmWRl/kXO4eIW73+rrT+Ul7emwIWRT8z9GegzBNhopiVJSNfKgtCtJp9Xqd0IpRboTnecFjGL97um4Ph/ZwSGVOzHX0S63e0Xse7dx+6CuSlHXTAVp6kPM1dmlfH7GBbdOeAomhP5O9Fdj9LZ01AAAAAElFTkSuQmCC"),
        ('truck', (478, 504), "iVBORw0KGgoAAAANSUhEUgAAAUYAAAAeCAIAAADfHyCJAAADxUlEQVR4nO2cPW8aQRCGZ4mRxaeNZEWguAlV/kBSuTFJEyk/122CC1dbWCkshSI5kBXBFSGxgDixUxCZE3Cfu3vH3nI7u6+ojuMOZufZmZ2bhbx++37qjsEwHVYqvdOHpHd/3P1W9k2+LZpqblStVdXcCAA6xFV2r5PjWtJbn74fgmGqH7VKYKRM41mxJsu2snsxxquXPMqIdQAA/x4l//IP787lXrBZqUi82sLpS7yaVZHVO32od5+8kfDOXApcrX91BVI1+TWTe8H6UesJaXPEhZkO3G674bgbQxOBoSdpvCLwwfFsAapULpeV3QsA/lRE4kRm023VbTfpYPLmVSfphIXT96je9U6ayKDEW4RnAHDcebeNMx/Gp2676c2/dDBhnLYwKS8zBWkBnrc+4bgzS7VGPHtiUz03hmqcSJPgSyw++3Ns4ovVy+BLotDngHloO0x+nj1RSzVWpFMNpJdvR+W483y+kVWOosZTjRxpAZ5ZHmClo6jB62r3dlgaO18BizaZtpciD68vxMaenVSHsvjoccYRq1ilMl3U/nw7U4OpRhulR9cXjL4iG5/Ri/KoHvFmfAXqtORXYXEizR2tpPWzFSZR3qxdBKqlCyHSXr7NCNFrnkXy5FC525+cixyxipWI6barqG67kTAEu2bggJFqbEgP84/P9pH1Hh8+ZxBNoHoz6YtTfX52BoVXqXTwDLBIAc+2EUWlgs252UVNitV4orR/VGKzbonrZ0lU29o4l2cprQEEgMSOvt9P0FCNBGn19TAbqwvPMwmttLk+gINqDEiHRiIaonOqb1uq81w/Z+aZMGpmJlAtH2npm6Xzj89kN6obWT9ta+MZ6mGbTqKQ9UT7fGjQH6IBQHeq9Y7S8vLt7F1fqw0ejbg+J5EXYqX6+dsjmeph6SxJUcdqjZGOtbt/0lXWT2I3eEiSeNqy64RIfb4RW0zVl2pdkVZVDxNxHdthIkskzqqxPd4SRJHGai2RVl7fNiFPNlEUI9UaIB36L0GGlb0MKs9827ItpOeVxzSns/fA5Su68hZG+7B2VGuAdCH3Y8SyndOfn+CWZyu/3VTPmxRXrNYJabZlT45r+9hflVS+9jYbWCVqvRnD056fAtCBy96KqxHV2iDNtenl51vYswJOudsja3Oat4uykLnk+Y8uVOuBNNeaN6MpANz/TbWEy51t7sOtF01DU/SVZYoCM6w9x/Mi3anWAGm2HW9GU/9IFIZqK2107/MZLtUvq3dQbBUd6Z9fPjLejR0AS7UVCCvqLaEgEVXBqf4PaHHmiTt7zwQAAAAASUVORK5CYII="),
        ('roll', (543, 213), "iVBORw0KGgoAAAANSUhEUgAAAAkAAAABCAIAAACDoBMqAAAADklEQVR4nGPs7OxkwAEAKfYBnfPAVx0AAAAASUVORK5CYII="),
        ('soft', (106, 204), "iVBORw0KGgoAAAANSUhEUgAAAZgAAAAYCAIAAABInnxuAAABf0lEQVR4nO3csU6DQBzH8T8IpQOdHGvsUAaj7+F7+AK+ly/gA5g4OnRpHNA4OuhA6GCBpi61RlFDj5O7o9/PRLj0+IcmvxzcHd7lxbl8CMJQGjsIgvrJVVWJyO3spUkPWZaJqjxfqP2wKJaiW5IkYlS4yx8HvcqyNFvAmfdotgAb+Np7bJhiAGBpkJFiANwOspu7Z429AUDXQUaKAXA7yEgxAG4HWfcppjxlCaCXflhCYf9Y7D+WUACOKqrVb02v97lan3GLBT3RdCjdWj68+WqLyADAHn6bFOPVGABbgowUA+C0QC3Frq5nm6P1enPged/PbG2bvhrFscKlAUDzy/5P9UT7o6kedgDQcZAdjcfSWptN41ZJ09T4vnFAo0VZtpm4dGMdGRsqAfT86xcA0DGCDIDboulw5yDjuRKAbRiRAdizWUuGY3Z+73g+n4vLBoNInDWZHBuuwDd8fRtwDwCHnfpPpkuwAkEGYJ+CjOdKAHZiRAb01uHJyHQJHXkHBaRf3smh7MMAAAAASUVORK5CYII="),
        ('cab', (158, 204), "iVBORw0KGgoAAAANSUhEUgAAAUYAAAAeCAIAAADfHyCJAAADxUlEQVR4nO2cPW8aQRCGZ4mRxaeNZEWguAlV/kBSuTFJEyk/122CC1dbWCkshSI5kBXBFSGxgDixUxCZE3Cfu3vH3nI7u6+ojuMOZufZmZ2bhbx++37qjsEwHVYqvdOHpHd/3P1W9k2+LZpqblStVdXcCAA6xFV2r5PjWtJbn74fgmGqH7VKYKRM41mxJsu2snsxxquXPMqIdQAA/x4l//IP787lXrBZqUi82sLpS7yaVZHVO32od5+8kfDOXApcrX91BVI1+TWTe8H6UesJaXPEhZkO3G674bgbQxOBoSdpvCLwwfFsAapULpeV3QsA/lRE4kRm023VbTfpYPLmVSfphIXT96je9U6ayKDEW4RnAHDcebeNMx/Gp2676c2/dDBhnLYwKS8zBWkBnrc+4bgzS7VGPHtiUz03hmqcSJPgSyw++3Ns4ovVy+BLotDngHloO0x+nj1RSzVWpFMNpJdvR+W483y+kVWOosZTjRxpAZ5ZHmClo6jB62r3dlgaO18BizaZtpciD68vxMaenVSHsvjoccYRq1ilMl3U/nw7U4OpRhulR9cXjL4iG5/Ri/KoHvFmfAXqtORXYXEizR2tpPWzFSZR3qxdBKqlCyHSXr7NCNFrnkXy5FC525+cixyxipWI6barqG67kTAEu2bggJFqbEgP84/P9pH1Hh8+ZxBNoHoz6YtTfX52BoVXqXTwDLBIAc+2EUWlgs252UVNitV4orR/VGKzbonrZ0lU29o4l2cprQEEgMSOvt9P0FCNBGn19TAbqwvPMwmttLk+gINqDEiHRiIaonOqb1uq81w/Z+aZMGpmJlAtH2npm6Xzj89kN6obWT9ta+MZ6mGbTqKQ9UT7fGjQH6IBQHeq9Y7S8vLt7F1fqw0ejbg+J5EXYqX6+dsjmeph6SxJUcdqjZGOtbt/0lXWT2I3eEiSeNqy64RIfb4RW0zVl2pdkVZVDxNxHdthIkskzqqxPd4SRJHGai2RVl7fNiFPNlEUI9UaIB36L0GGlb0MKs9827ItpOeVxzSns/fA5Su68hZG+7B2VGuAdCH3Y8SyndOfn+CWZyu/3VTPmxRXrNYJabZlT45r+9hflVS+9jYbWCVqvRnD056fAtCBy96KqxHV2iDNtenl51vYswJOudsja3Oat4uykLnk+Y8uVOuBNNeaN6MpANz/TbWEy51t7sOtF01DU/SVZYoCM6w9x/Mi3anWAGm2HW9GU/9IFIZqK2107/MZLtUvq3dQbBUd6Z9fPjLejR0AS7UVCCvqLaEgEVXBqf4PaHHmiTt7zwQAAAAASUVORK5CYII="),
        ('narrow', (178, 336), "iVBORw0KGgoAAAANSUhEUgAAAJsAAAAQCAIAAACOdJrAAAABfElEQVR4nO2YzU7CQBSFz0x/gmhMuiFukJUJ8R3KG5i4xpfA1/B1XMiavoRuXQkuCkN/kk5CjS1pSrAU7XSAsd+imdxM7ixO7j23l/R6Pc45iul2u6jAbDbLzp1OB0AYhqhMFEWldyzLgmgMw8BxQ6W9JFDOhl8rSiglVJ7YDQJpZFMNPfOGvJvGq5UQE91m6XmQBd85H/yNj+kUh4Ak3zh33qVoEQLlTE2UMSYqoXoMbLt6EsdxvrsuT0A9RLVlbjiYjzYFKg3btmtX1DTNup9QgIGIllvio8JnIoE83d/uedN13e3g5O0TwGt0CRWpv+vG6YB2ANyf5Mzom0zlvxfO+XD4kEUdZyL2GYEmun+BlpKKqlix6qPRYxyTxcL1fT8NUY0KH4uOh0nScvP0TaaSqPp8Pg+CtZYAWmctjWoKFKhb7KBqFyuNN31Oo9p4/IJ/Sd9kd9frZdnpohNC2u1zAEEQLL2l58vb0kkuUJRxc3UBIBX1+f1UN95fQQ2HzzMyeMsAAAAASUVORK5CYII="),
    ]:
        images[key].paste(Image.open(io.BytesIO(base64.b64decode(patch))), xy)
    with zipfile.ZipFile(jar) as z:
        for key in ('heart/container','heart/full','food_empty','food_full',
                    'experience_bar_background','experience_bar_progress','hotbar','hotbar_selection'):
            path = 'assets/minecraft/textures/gui/sprites/hud/'+key+'.png'
            images[key.split('/')[-1]] = Image.open(z.open(path)).convert('RGBA')
        images['ascii'] = Image.open(z.open('assets/minecraft/textures/font/ascii.png')).convert('RGBA')
        for key in ('hotbar_offhand_right','hotbar_attack_indicator_background','hotbar_attack_indicator_progress'):
            images[key]=Image.open(z.open('assets/minecraft/textures/gui/sprites/hud/'+key+'.png')).convert('RGBA')
        def water_sprite(path):
            return Image.open(z.open('assets/minecraft/textures/'+path+'.png')).convert('RGBA').crop((0,0,16,16))
        still,overlay,submerged=map(water_sprite,('block/water_still','block/water_overlay','misc/underwater'))
        for k in ('jeep','truck','narrow'):
            images[k+'Water'],images[k+'Snow']=flood(images[k],still,overlay,submerged,k,water_sprite('block/snow'))
        for k in ('truck','jeep'):
            images[k+'Snow']=snow_run(k,water_sprite('block/snow'))
        torch=water_sprite('block/torch')
        images['torch']=torch
        # Restore the area behind the captured torch so the off-hand switch works.
        for y in range(434,480):
            copy_runs(images['narrow'],516,560,y,431)
            copy_runs(images['narrowSnow'],516,560,y,431)
            copy_runs(images['narrowWater'],516,560,y,431)
    images['body']=Image.new('RGB',(2,1))
    # South-facing dashboard cubes identified beside each speed_dial pivot.
    # Their UVs use different logical resolutions despite both PNGs being 512.
    for key,name,group,origin in [('sand','jeep_roll_bar','body',[-10.925,18.28,-5.17]),
                                  ('steel','truck_fmtv','cab',[5,39,-67.8])]:
        model=art/'geckolib/models/entity/vehicle'/(name+'.geo.json')
        geo=json.loads(model.read_bytes())['minecraft:geometry'][0]
        bone=next(b for b in geo['bones'] if b['name']==group)
        face=next(c for c in bone['cubes'] if c['origin']==origin)['uv']['south']
        tex=Image.open(art/'textures/entity/vehicle'/(name+'.png')).convert('RGBA')
        scale=tex.width//geo['description']['texture_width']
        x,y=face['uv']
        w,h=face['uv_size']
        images[key]=tex.crop((x*scale,y*scale,(x+w)*scale,(y+h)*scale))

        if name=='truck_fmtv':
            panel=next(c for c in bone['cubes'] if c['origin']==[-23,37,-68])['uv']['south']
            u,v=panel['uv']
            images['dash']=tex.crop((u,v,u+46,v+8))
            images['body'].putpixel((1,0),tex.getpixel((109,5))[:3])
        else:
            images['body'].putpixel((0,0),tex.getpixel((115,115))[:3])
    return {name:png(im) for name,im in images.items()}


def build():
    html = (src/'layout.html').read_text(encoding='utf-8-sig')
    js = (src/'draw.js').read_text(encoding='utf-8-sig')
    html = html.replace('/*DRAW*/', js).replace('/*ASSETS*/', json.dumps(assets()))
    (out/'index.html').write_text(html,encoding='utf-8')


def verify():
    errors = []
    with sync_playwright() as pw:
        browser = pw.chromium.launch(channel='chrome', headless=True)
        page = browser.new_page(viewport=dict(width=1500,height=980), offline=True)
        page.on('pageerror',lambda e:errors.append(str(e)))
        page.on('request',lambda r:errors.append(r.url) if r.url.startswith('http') else None)
        page.goto((out/'index.html').as_uri())
        page.locator('body.live').wait_for(state='attached',timeout=5000)
        ev = page.evaluate
        assert ev('()=>window.ready'),errors
        ev("""()=>{
            const check=(ok,name)=>{if(!ok)throw Error(name)};
            const a=canvas(1,1);
            for(let v=0;v<2;v++){
              // Printed labels can pass behind a needle. Check the radius
              // on the composite itself, including spring positions.
              for(const small of [false,true]){
                const w=small?60:v?85:80,h=small?60:v?72:80;
                const dial=canvas(w,h),c=ctx(dial);
                const x=small?30:v?36:40,y=small?28:x;
                const radius=small?16:v?23:28;
                for(let i=0;i<=240;i++){
                  const hand=i/240,angle=(v?-135+210*hand:-120+240*hand)*Math.PI/180;
                  const d=readings(v,round(hand*topSpeed[v]*1.25));
                  c.clearRect(0,0,w,h);
                  cluster(c,v,d,small,{hand,boost:hand>.8,gas:true});
                  const px=c.getImageData(0,0,w,h).data;
                  let tip=0;
                  for(let j=0;j<h;j++)for(let k=0;k<w;k++){
                    const index=4*(j*w+k);
                    if(px[index]!==255||px[index+1]!== (v?240:175))continue;
                    if(v&&!small&&Math.hypot(k+.5-68,j+.5-55)<17)continue;
                    tip=Math.max(tip,(k+.5-x)*Math.sin(angle)-(j+.5-y)*Math.cos(angle));
                  }
                  check(Math.abs(radius-tip)<=1.5,'needle radius '+[v,small,i,tip]);
                }
              }
              const layers={water:true,winch:2,length:7,drift:2,song:true};
              check(message(v,false,layers)[0]==='Engine stalled','water first');
              layers.water=false;
              if(!v)check(message(v,false,layers)[0]==='Winch: 7 of 24 blocks','winch');
              layers.winch=0;
              check(message(v,false,layers)[0].endsWith('...'),'song');
              layers.drift=0;
              layers.song=false;check(!message(v,false,layers)[0],'no message');
              for(const [n,g,value] of [[-3,'R',3],[0,'N',0],[28,'D',v?25:28]]){
                const d=readings(v,n);
                check(d.gear===g && d.value===value,'speed and gear');
              }
              for(const z of [1,2,3,4]){
                for(const small of [true,false]){
                  if(small&&z!==2)continue;
                  for(let i=0;i<scenes.length-v;i++){
                    const {left,top,w,h,listTop}=screen(a,v,z,small,false,false,
                      {...scenes[i][2],speed:0,prompt:true});
                    check(left+w===a.width-4*z&&top+h===a.height-(small?28:4)*z,'edges');
                    check(h===z*(small?60:v?72:80)&&w===z*(small?60:v?85:80),'size');
                    check(top+h<=a.height-43*z||left>=a.width/2+95*z,'hotbar and food');
                    check(left>=a.width/2+(width('Press Left Shift to Dismount')/2+4)*z,'prompt');
                    check(!small||top+h<=a.height-27*z,'torch');
                    check(listTop>=0&&listTop+keyLines(v,false).length*10*z<=top-17*z,'keys');
                  }
                }
              }
            }
        }""")
        for w in (320,390,768,1024,1440):
            page.set_viewport_size(dict(width=w,height=880))
            assert ev('()=>document.body.scrollWidth<=innerWidth'),w
        for v,name in enumerate(['jeep','truck']):
            ids = ev('v=>{state.vehicle=v;refresh();return scenes.slice(0,10-v).map(s=>s[0])}',v)
            for i,key in enumerate(ids+['narrow']):
                raw = ev("""([v,i,id])=>{
                    const a=id==='narrow'?canvas(1,1):$(id);
                    if(id==='narrow')preview(a,v,0,true);
                    return a.toDataURL().split(',')[1];
                }""",[v,i,key])
                (shots/(name+'-'+key+'.png')).write_bytes(base64.b64decode(raw))
        raw=ev("()=>sheet().toDataURL().split(',')[1]")
        (shots/'both-6x.png').write_bytes(base64.b64decode(raw))
        browser.close()
    assert not errors,errors
    print('Verified offline HUD at scales 1 through 4 and 320 GUI pixels. Exported 21 views and the 6x sheet.')


if __name__ == '__main__':
    build()
    verify()
