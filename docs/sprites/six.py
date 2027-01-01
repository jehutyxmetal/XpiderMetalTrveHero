import os,sys; sys.path.insert(0,os.path.dirname(__file__))
from lib import *
S=os.path.dirname(__file__); W,H=72,60; K=1.92
a=load('Gemini_Generated_Image(6).jpeg'); side=load('Gemini_Generated_Image_2bf243f5de4850ef.jpeg'); print('side',side.shape)
X=[(30,183),(187,330),(334,477),(481,624),(628,770),(774,917),(921,1064),(1068,1210)]
Y=[(247,385),(434,574),(618,752)]
ORDER=[7,0,1,2,3,4,5,6]
BG=np.array([19,47,78.])
def biggest(m,least=None):
    l,n=nd.label(m); s=nd.sum(m,l,range(1,n+1)); big=int(np.argmax(s))+1
    return l==big if least is None else np.isin(l,[i for i in range(1,n+1) if i==big or s[i-1]>=least])
def cut(c,isLit=False,least=None,isTail=False):
    r,g,b=c[...,0],c[...,1],c[...,2]; lum=c.mean(-1)
    nav=np.abs(c-BG).max(-1)<17; grid=(b-g>28)&(g-r>20)&(b-r>50)&(lum>50)&(lum<175)
    go=nav|grid
    if isLit:
        # the light is yellow over the blue, and over the lines of the grid too
        way=np.array([.73,.68,.1]); way/=np.linalg.norm(way)
        for base in (BG,BG+14,BG+28,BG+45,BG+60):
            d=c-base; t=(d@way).clip(0,110); go|=np.linalg.norm(d-t[...,None]*way,axis=-1)<20
        go&=~((g-r>26)&(r<62)&(lum<115)&(np.abs(c-BG).max(-1)>=17)&~grid)|nav
        x=np.arange(c.shape[1])[None]/K; tail=(x<52)&(g-r>22)&(r<70)
        if isTail: go&=~tail|nav
    o=nd.binary_opening(np.pad(go,3,constant_values=True),np.ones((2,2))); l,n=nd.label(o); back=(l==l[0,0])[3:-3,3:-3]
    front=~back; l,n=nd.label((nav|grid)&~back)
    for i in range(1,n+1):
        h=l==i
        if h.sum()>=60 and np.abs(np.median(c[h],0)-BG).max()<12: front&=~nd.binary_dilation(h,np.ones((3,3)))
    return biggest(nd.binary_opening(front,np.ones((4,4))),least)
def dots(c,k,D=4.33):
    best=None; h,w=k.shape
    for py in np.arange(0,D,.8):
        for px in np.arange(0,D,.8):
            ys=(np.arange(py,h-D,D)+D/2).astype(int); xs=(np.arange(px,w-D,D)+D/2).astype(int)
            st=np.stack([c[np.ix_(ys+i,xs+j)] for i in(-1,0,1) for j in(-1,0,1)]); kk=k[np.ix_(ys,xs)]
            v=st.std(0).mean(-1)[kk].mean()
            if best is None or v<best[0]: best=(v,np.median(st,0),kk)
    return best
out=np.zeros((3*H,8*W,4))
def put(r,at,c,k,D=4.33):
    _,p,al=dots(c,k,D); xs=np.where(al)[1]; cell=out[r*H:r*H+H,at*W:at*W+W]; cell[:]=0
    paint(cell,p,al,(xs.min()+xs.max()+1)//2,H); return int(al.any(1).sum())
for r,(y0,y1) in enumerate(Y):
    for i,(x0,x1) in enumerate(X):
        c=a[int(y0*K):int(y1*K),int(x0*K):int(x1*K)]; at=ORDER[i]
        put(r,at,c,cut(c,at==3,90 if at in (4,5,6) else None,r==0))
Q=side.shape[1]/900
for r,(x0,x1,y0,y1) in ((0,(30,124,257,341)),(2,(764,876,268,337))):
    c=side[int(y0*Q):int(y1*Q),int(x0*Q):int(x1*Q)]; k=cut(c)
    print(r,[(D,round(float(dots(c,k,D)[0]),1)) for D in (3.5,4,4.33,4.6,5,5.33,5.6,6)]); print('tall',put(r,7,c,k,5.0))
for r in range(3):
    clean(out[r*H:r*H+H],32)
    for i in range(8): edges(out[r*H:r*H+H,i*W:i*W+W])
st=np.asarray(Image.open(S+'/states.png')).copy()
for src,row in ((1,46),(0,47),(2,48)): st[row*H:row*H+H]=out[src*H:src*H+H].astype('uint8')
c=st[44*H:45*H,6*W:7*W]; yy,xx=np.mgrid[0:H,0:W]; c[(yy>=44)&(((xx>=38)&(c[...,:3].mean(-1)>105))|(xx>=45))]=0
Image.fromarray(st).save(S+'/pixel_fight.png',optimize=True)
z=Image.new('RGBA',(8*W,5*H),(60,75,100,255)); z.alpha_composite(Image.fromarray(st[44*H:])); z.resize((8*W*3,5*H*3),0).save(S+'/z6.png')
