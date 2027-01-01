import sys; from PIL import Image
import numpy as np
from scipy import ndimage as nd
from cut import load,mask
A=load('Gemini_Generated_Image(2).jpeg'); B=load('Gemini_Generated_Image(4).jpeg')
MA,MB=mask(A),mask(B)
L=[390,485,580,674,770,864,959,1054,1149,1243,1396,1491,1587,1681,1776,1870,1965,2060,2155,2250]
R=[387,476,564,653,741,828,915,1006,1094,1183]
# box of each pose: sheet, left edge, right edge, middle of the body
LEFT=[(0,310,385,349),(0,410,490,452),(0,515,598,557),(0,628,714,664),(0,732,838,771),(1,386,456,422),(1,302,388,347)]
RIGHT=[(0,1146,1219,1181),(0,1246,1322,1285),(0,1348,1430,1391),(0,1461,1552,1498),(0,1568,1665,1606),(1,1222,1288,1255),(1,1136,1219,1179)]
def figure(sheet,x0,x1,bottom,tall,whole):
    a=(A,B)[sheet][bottom-tall:bottom+4,x0:x1]; full=(MA,MB)[sheet][bottom-tall:bottom+4,x0:x1]
    # the blue behind: what has its color and is joined to the border, for the blue clothes to stay
    ref=np.median(a[~full],axis=0); far=np.abs(a-ref).sum(-1)
    near=(far<62)&(a[...,2]-a[...,0]>28)&(a.mean(-1)>52)
    p=np.pad(near,3,constant_values=True); o=nd.binary_opening(p,np.ones((2,2)))
    l,n=nd.label(o); back=l==l[0,0]; back=nd.binary_dilation(back,nd.generate_binary_structure(2,2),mask=p)[3:-3,3:-3]
    # and the holes between an arm and the body, which are all of that same color
    l,n=nd.label(near&~back)
    for i in range(1,n+1):
        h=l==i
        if h.sum()>=8 and np.median(far[h])<20: back|=h
    m=nd.binary_opening(np.pad(~back,2),np.ones((2,2)))[2:-2,2:-2]
    l,n=nd.label(m,np.ones((3,3))); s=nd.sum(m,l,range(1,n+1)); big=int(np.argmax(s))+1
    k=l==big
    if whole:
        for i in range(1,n+1):
            if s[i-1]>=14 and i!=big:
                ys,xs=np.where(l==i)
                if ys.max()<tall-20 and xs.min()>(x1-x0)*.55 and ys.min()>3: k|=l==i
    return a,k
def small(a,k,d=2.0):
    """One dot of the drawing for each one that the template shows: the place of the grid is the one with the cleanest dots."""
    best=None; h,w=k.shape; g=a.mean(-1)
    ys,xs=np.where(k); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1
    for py in (0,1):
        for px in (0,1):
            G=g[y0-0:,:]; 
            sy,sx=(y0-py)%2+0,(x0-px)%2
            q=g[sy:sy+(h-sy)//2*2,sx:sx+(w-sx)//2*2].reshape((h-sy)//2,2,(w-sx)//2,2).transpose(0,2,1,3).reshape((h-sy)//2,(w-sx)//2,4)
            kk=k[sy:sy+(h-sy)//2*2,sx:sx+(w-sx)//2*2].reshape((h-sy)//2,2,(w-sx)//2,2).transpose(0,2,1,3).reshape((h-sy)//2,(w-sx)//2,4)
            v=q.std(-1)[kk.any(-1)].mean()
            if best is None or v<best[0]: best=(v,sy,sx)
    _,sy,sx=best; H,W=(h-sy)//2,(w-sx)//2
    c=a[sy:sy+H*2,sx:sx+W*2].reshape(H,2,W,2,3).transpose(0,2,1,3,4).reshape(H,W,4,3)
    kk=k[sy:sy+H*2,sx:sx+W*2].reshape(H,2,W,2).transpose(0,2,1,3).reshape(H,W,4)
    al=kk.sum(-1)>=2
    lum=c.mean(-1); lum=np.where(kk,lum,1e6); o=np.argsort(lum,-1)
    # the middle ones of the dot, a bit to the dark for the lines to stay whole
    pick=np.take_along_axis(c,o[...,:2,None],2).mean(2)
    n=kk.sum(-1); med=np.where((n>=3)[...,None],np.take_along_axis(c,o[...,1:3,None],2).mean(2),pick)
    line=np.take_along_axis(lum,o,-1)[...,1]<48
    med=np.where(line[...,None],np.take_along_axis(c,o[...,:2,None],2).mean(2),med)
    return med,al,sx
def paint(cell,c,al,mid,foot):
    """In the middle of the cell, with its feet on the floor of it."""
    ys,xs=np.where(al); h,w=cell.shape[:2]; bottom=ys.max()
    for y,x in zip(ys,xs):
        Y,X=foot-1-(bottom-y),w//2+x-mid
        if 0<=Y<h and 0<=X<w: cell[Y,X,:3]=c[y,x]; cell[Y,X,3]=255
        else: global lost; lost+=1
lost=0
INK=np.array([13,10,18])
def clean(row,colors):
    """Few colors for each one, the lines all of the same ink, and a line around what has none."""
    on=row[...,3]>0; p=row[on][:,:3]
    im=Image.fromarray(p.clip(0,255).astype('uint8')[None]); q=np.asarray(im.quantize(colors,method=Image.Quantize.MEDIANCUT,kmeans=3).convert('RGB'))[0].astype(float)
    mid=q.mean(-1,keepdims=True); q=mid+(q-mid)*1.12; q=(q-18)*1.09+10
    q=np.where((q.mean(-1)<36)[:,None],INK,q); row[on,:3]=q.clip(0,255)
def edges(cell):
    on=cell[...,3]>0; e=on&~nd.binary_erosion(np.pad(on,1),nd.generate_binary_structure(2,1))[1:-1,1:-1]
    dark=cell[...,:3].mean(-1)<70; cell[e&dark,:3]=INK
