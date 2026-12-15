"""Size options of a gate (lead's picture, 2026-12-15).
A = the gate as it is. B_low / B_high = only the height changes, to the fence (3 / 8 blocks). C_low / C_high = scaled evenly to that height.
B keeps the thickness of every part and the size of signs and lettering. C scales every part, and repaints the plain surfaces at 1 px per unit."""
TARGET=dict(low=48.0,high=128.0)
class Size:
    def __init__(self,argv,height):
        self.tag=argv[1] if len(argv)>1 else ''; self.mode,_,self.tier=self.tag.partition('_')
        if self.tag and (self.mode not in('B','C') or self.tier not in TARGET): raise SystemExit('size must be B_low, B_high, C_low or C_high')
        self.k=TARGET[self.tier]/height if self.tag else 1.0
        self.s=self.k if self.mode=='B' else 1.0            # stretch of heights
        self.c=self.k if self.mode=='C' else 1.0            # even scale
        self.H=TARGET[self.tier] if self.mode=='B' else height
    def q(self,y): return y if self.s==1 else round(y*self.s*4)/4
    def cables(self,header,top):
        """Centre heights for the cables above the gate's panels: one for every fence cable that clears the header (heights from the mod's EnumConnectionType:
        low 0.25, 0.75 .. 2.75 blocks, high 0.5, 1.5 .. 7.5). The current size (A) only reaches above the panels beside the high fence, so it takes the high heights."""
        W=[4+8*k for k in range(6)] if self.tier=='low' else [8+16*k for k in range(8)]
        return [w/self.c for w in W if header+.25<w/self.c<top-.25]
    def out(self,name): return f'sizes/{name}_{self.tag}' if self.tag else name
    def scale(self,cubes,groups):
        if self.c==1: return
        for c in cubes:
            for k in('a','b','origin'):
                if c.get(k): c[k]=[v*self.c for v in c[k]]
        for g in groups: groups[g]=[v*self.c for v in groups[g]]
