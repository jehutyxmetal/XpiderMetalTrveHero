from PIL import Image
import numpy as np
from scipy import ndimage as nd
import os
D=os.path.expanduser('~/Downloads/')
def load(n): return np.asarray(Image.open(D+n).convert('RGB')).astype(float)
def mask(a):
    """What is not the blue behind."""
    r,g,b=a[...,0],a[...,1],a[...,2]
    bg=nd.median_filter(a[::4,::4],size=(25,25,1)); 
    bg=np.repeat(np.repeat(bg,4,0),4,1)[:a.shape[0],:a.shape[1]]
    blue=(b-r>35)&(b>70)&(g>40)&(np.abs(a-bg).sum(-1)<75)
    return ~blue
def comps(a,box,least=250):
    """Figures in a box: (x0,y0,x1,y1,mask)"""
    x0,y0,x1,y1=box; m=mask(a[max(y0-60,0):y1+60,max(x0-60,0):x1+60]); oy,ox=min(y0,60),min(x0,60)
    m=m[oy:oy+y1-y0,ox:ox+x1-x0]
    m=nd.binary_opening(m,np.ones((2,2)))
    l,n=nd.label(m,np.ones((3,3))); out=[]
    for i,s in enumerate(nd.find_objects(l),1):
        k=l[s]==i
        if k.sum()>=least: out.append((s[1].start+x0,s[0].start+y0,s[1].stop+x0,s[0].stop+y0,k))
    return out
if __name__=='__main__':
    for n,b in (('Gemini_Generated_Image(2).jpeg',(290,240,860,2300)),('Gemini_Generated_Image(2).jpeg',(1120,240,1690,2300)),('Gemini_Generated_Image(4).jpeg',(290,300,850,2300)),('Gemini_Generated_Image(4).jpeg',(1120,240,1690,2300))):
        c=comps(load(n),b); print(n,b,len(c)); 
        c.sort(key=lambda t:(t[3],t[0])); rows=[]
        for t in c:
            if rows and abs(rows[-1][0][3]-t[3])<22: rows[-1].append(t)
            else: rows.append([t])
        for r in rows: print(r[0][3],[(t[0],t[2]-t[0],t[3]-t[1]) for t in sorted(r,key=lambda t:t[0])])
