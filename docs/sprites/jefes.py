"""Cuts the sheets of the bosses: one picture for each, with its 14 states and its 4 attacks of 4 moments.

uv run --with pillow,numpy,scipy python docs/sprites/jefes.py <folder to look at them> [keys]
"""
import os,sys,unicodedata; sys.path.insert(0,os.path.dirname(__file__))
from sheets import *; from PIL import Image; import numpy as np
from scipy import ndimage as nd
ROOT=os.path.join(os.path.dirname(__file__),'../..'); RES=ROOT+'/app/src/main/res/drawable-nodpi/'
SEEN=sys.argv[1]; K=1.152; SW,SH=112,144; AW,AH=162,118
FILES={unicodedata.normalize('NFC',n):n for n in os.listdir(D)}
DARKEST=.55
def cutout(c):
    """What is over the blue, without its shadow on the floor. And whether the drawing fills the cell."""
    h,w=c.shape[:2]; ring=np.ones((h,w),bool); ring[4:-4,4:-4]=False
    r,g,b=c[...,0],c[...,1],c[...,2]; blue=(b-r>22)&(b>g+8)
    if (ring&blue).sum()<ring.sum()*.15: return np.ones((h,w),bool),True
    ref=np.median(c[ring&blue],0); far=np.linalg.norm(c-ref,axis=-1)
    t=ref/np.linalg.norm(ref); along=c@t; off=np.linalg.norm(c-along[...,None]*t,axis=-1); lum=c.mean(-1)
    go=(far<20)|((off<11)&(lum<ref.mean()+12)&(lum>ref.mean()*DARKEST)&(b-r>12))
    # Who is cut by the floor of its cell would be entered from under
    p=np.pad(go,3,constant_values=True); p[-3:,3:-3]=False; o=nd.binary_opening(p,np.ones((3,3))); l,n=nd.label(o); back=(l==l[0,0])[3:-3,3:-3]
    back=nd.binary_dilation(back,np.ones((3,3)),iterations=2,mask=go); k=~back
    l,n=nd.label(go&k)
    for i,q in enumerate(nd.find_objects(l),1):
        m=l[q]==i
        if m.sum()>=24 and np.linalg.norm(np.median(c[q][m],0)-ref)<8 and c[q][m].std(0).mean()<7: k[q]&=~m
    k=nd.binary_opening(k,np.ones((2,2))); l,n=nd.label(k,np.ones((3,3)))
    if n: s=nd.sum(k,l,range(1,n+1)); k=np.isin(l,[i for i in range(1,n+1) if s[i-1]>=12]); l,n=nd.label(k,np.ones((3,3)))
    # Crumbs of the frame
    for i,q in enumerate(nd.find_objects(l),1):
        m=l[q]==i
        if m.sum()<60 and (q[0].start<3 or q[1].start<3 or q[0].stop>h-3 or q[1].stop>w-3): k[q]&=~m
    return k,False
def small(a,k):
    """One dot for each four: the middle ones of them, a bit to the dark for the lines to stay whole."""
    H,W=k.shape[0]//2,k.shape[1]//2
    c=a[:H*2,:W*2].reshape(H,2,W,2,3).transpose(0,2,1,3,4).reshape(H,W,4,3); kk=k[:H*2,:W*2].reshape(H,2,W,2).transpose(0,2,1,3).reshape(H,W,4)
    lum=np.where(kk,c.mean(-1),1e6); o=np.argsort(lum,-1); n=kk.sum(-1)
    dark=np.take_along_axis(c,o[...,:2,None],2).mean(2); mid=np.take_along_axis(c,o[...,1:3,None],2).mean(2)
    line=np.take_along_axis(lum,o,-1)[...,1]<48
    return np.where(((n>=3)&~line)[...,None],mid,dark),n>=2
def cell(a,box,W,H,texts,turned,fixed):
    x0,y0,x1,y1=[int(round(v*K)) for v in box]; c=a[y0:y1,x0:x1].copy()
    k,full=cutout(c)
    if turned:
        c,k=c[:,::-1].copy(),k[:,::-1].copy(); w=x1-x0
        for p,q,r,s in texts:
            if p>=box[0]-2 and r<=box[2]+2 and q>=box[1]-2 and s<=box[3]+2:
                p,q,r,s=[int(round(v*K)) for v in (p,q,r,s)]; l,m=max(0,w-(r-x0)),min(w,w-(p-x0)); q,s=q-y0,s-y0
                c[q:s,l:m]=c[q:s,l:m][:,::-1]; k[q:s,l:m]=k[q:s,l:m][:,::-1]
    col,al=small(c,k); out=np.zeros((H,W,4)); h,w=al.shape
    ys=np.where(al.sum(1)>=2)[0]; low=ys.max()+1 if len(ys) else h
    top=(H-h)//2 if fixed or full else H-low
    for y in range(h):
        Y=y+top
        if 0<=Y<H:
            l=(W-w)//2; u=max(0,-l); v=min(w,W-l)
            out[Y,l+u:l+v,:3]=col[y,u:v]; out[Y,l+u:l+v,3]=al[y,u:v]*255
    return out
def inside(a):
    """What she says in her fury goes over the next drawing: it is moved into her own."""
    x0,y0,x1,y1=[int(v*K) for v in (786,446,893,499)]; said=a[y0:y1,x0:x1].copy(); blue=np.median(a[int(440*K):int(446*K),int(860*K):int(890*K)].reshape(-1,3),0)
    l,n=nd.label(said.mean(-1)>150); big=l==int(np.argmax(nd.sum(l>0,l,range(1,n+1))))+1; k=nd.binary_dilation(nd.binary_fill_holes(big),iterations=3)
    old=nd.binary_dilation(k,iterations=2); a[y0:y1,x0:x1][old]=blue; a[y0:y1,int(846*K):int(850*K)-0][:]=blue
    dx,dy=int(48*K),int(13*K); a[y0-dy:y1-dy,x0-dx:x1-dx][k]=said[k]
def boss(key,f,ry,ax,ay,turned=True):
    a=np.asarray(Image.open(D+FILES[unicodedata.normalize('NFC',f)]).convert('RGB')).astype(float); t=TEXTS.get(key,[]); global DARKEST; DARKEST=.74 if key in ('cobron','uber','izquierda') else .55; m,n=5,7
    if key=='madre': inside(a)
    out=np.zeros((SH*2+AH*4,SW*7,4))
    for r in range(2):
        for i in range(7):
            box=(SX[i]+m,ry[r*2]+n,SX[i+1]-m,ry[r*2+1]-n)
            out[r*SH:r*SH+SH,i*SW:i*SW+SW]=cell(a,box,SW,SH,t,turned,False)
    for r in range(4):
        for i in range(4):
            box=(ax[i]+m,ay[r]+n,ax[i+1]-m,ay[r+1]-n)
            out[SH*2+r*AH:SH*2+r*AH+AH,i*AW:i*AW+AW]=cell(a,box,AW,AH,t,turned and (r,i) not in KEPT.get(key,[]),i==2)
    # Her sheet has words without sense next to the cross
    if key=='madre' and turned: out[SH*2+25:SH*2+115,AW:AW+64]=0
    on=out[...,3]>0; p=Image.fromarray(out[on][:,:3].clip(0,255).astype('uint8')[None]); q=np.asarray(p.quantize(128,method=Image.Quantize.MEDIANCUT,kmeans=2).convert('RGB'))[0]
    out[on,:3]=q
    return Image.fromarray(out.astype('uint8'))
if __name__=='__main__':
    for s in SHEETS:
        if len(sys.argv)>2 and s[0] not in sys.argv[2:]: continue
        im=boss(*s); im.save(RES+f'boss_{s[0]}.webp',lossless=True,quality=100,method=6)
        z=Image.new('RGBA',im.size,(120,150,90,255)); z.alpha_composite(im); z.convert('RGB').save(SEEN+f'/{s[0]}.png')
