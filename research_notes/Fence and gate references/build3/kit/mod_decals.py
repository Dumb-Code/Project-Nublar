"""Decals and light colours taken as real pixels from the mod's own art (read-only; nothing is redrawn).
Sources: ProjectNublar-Assets/assets/machines/advanced_power_generator/textures and the mod's fence post texture."""
import os
from PIL import Image
ROOT=os.path.abspath(os.path.join(os.path.dirname(__file__),'..','..','..','..','..'))      # .../Minecraft Modding
APG=os.path.join(ROOT,'ProjectNublar-Assets','assets','machines','advanced_power_generator','textures')
FENCE=os.path.join(ROOT,'Project-Nublar','common','src','main','resources','assets','projectnublar','textures','fence')
_sheet=Image.open(os.path.join(APG,'advanced_power_generator.png')).convert('RGBA')
WARNING_SIGN=_sheet.crop((39,52,55,60))       # 16 x 8 red and white warning sign
DANGER_STRIP=_sheet.crop((146,64,180,71))     # 34 x 7 yellow DANGER strip
def _bright(path,pick):
    im=Image.open(path).convert('RGBA'); best=None
    for p in im.getdata():
        if p[3]>200 and pick(p) and (best is None or sum(p[:3])>sum(best[:3])): best=p
    return best[:3]
RED_LIGHT=_sheet.getpixel((196,57))[:3]      # lit red and green lamps on the generator's control panel
GREEN_LIGHT=_sheet.getpixel((20,56))[:3]     # (the *_red_lights / *_green_lights layers are white masks tinted in code)
LAMP_ORANGE=_bright(os.path.join(FENCE,'low_security_electric_fence_post.png'),lambda p:p[0]>200 and 100<p[1]<190 and p[2]<90)
if __name__=='__main__': print(WARNING_SIGN.size,DANGER_STRIP.size,RED_LIGHT,GREEN_LIGHT,LAMP_ORANGE)

# Lettering in the style of the mod's signs. Glyphs marked "mod" are the exact shapes on the generator's
# HIGH VOLTAGE sign and DANGER strip (3 x 5, V is 5 wide); the others are drawn to match them.
FONT={
 'V':["#...#","#...#",".#.#.",".#.#.","..#.."],   # mod (VOLTAGE)
 'E':["###","#..","##.","#..","###"],             # mod
 'A':[".#.","#.#","###","#.#","#.#"],             # mod
 'L':["#..","#..","#..","#..","###"],             # mod
 'R':["##.","#.#","##.","#.#","#.#"],             # mod (DANGER)
 'H':["#.#","#.#","###","#.#","#.#"],
 'I':["###",".#.",".#.",".#.","###"],
 'C':[".##","#..","#..","#..",".##"],
 'S':[".##","#..",".#.","..#","##."],
 'K':["#.#","#.#","##.","#.#","#.#"],
 'P':["##.","#.#","##.","#..","#.."],
 ' ':["..",]*5,
}
def text_width(s): return sum(len(FONT[c][0])+1 for c in s)-1
def draw_text(px,x,y,s,colour):
    for c in s:
        g=FONT[c]
        for r,row in enumerate(g):
            for i,b in enumerate(row):
                if b=='#': px[x+i,y+r]=colour
        x+=len(g[0])+1
_px=[p[:3] for p in WARNING_SIGN.getdata()]
SIGN_WHITE=max(_px,key=sum); SIGN_RED=WARNING_SIGN.getpixel((0,4))[:3]
