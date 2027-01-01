import os,sys; sys.path.insert(0,os.path.dirname(__file__))
from lib import *; import lib
S=os.path.dirname(__file__); W,H=72,60; K=1.152
WARM=np.array([.73,.68,.1]); WARM/=np.linalg.norm(WARM); RED=np.array([.93,.33,.15]); RED/=np.linalg.norm(RED)
def cutout(c,glow=None,least=10,only=False,edge=2):
    """What is over the blue. glow: the color of the light that is not of the figure"""
    h,w=c.shape[:2]; ring=np.ones((h,w),bool); ring[6:-6,6:-6]=False
    r,g,b=c[...,0],c[...,1],c[...,2]; blue=(b-r>25)&(b>g+12)
    ref=np.median(c[ring&blue],0) if (ring&blue).sum()>30 else np.array([20,55,100.])
    far=np.linalg.norm(c-ref,axis=-1); go=(far<34)|(blue&(far<48)&(c.mean(-1)>ref.mean()-12))
    if glow is not None:
        d=c-ref; t=(d@glow).clip(0,170); go|=(np.linalg.norm(d-t[...,None]*glow,axis=-1)<34)&(c.mean(-1)>38)
    o=nd.binary_opening(np.pad(go,3,constant_values=True),np.ones((2,2))); l,n=nd.label(o); back=(l==l[0,0])[3:-3,3:-3]
    k=nd.binary_opening(~back,np.ones((2,2)))
    l,n=nd.label(go&~back)
    for i in range(1,n+1):
        q=l==i
        if q.sum()>=16 and np.linalg.norm(np.median(c[q],0)-ref)<16: k&=~q
    l,n=nd.label(k,np.ones((3,3))); s=nd.sum(k,l,range(1,n+1))
    # the one in the middle, and the marks that are whole
    best=max(range(1,n+1),key=lambda i:s[i-1]); keep=l==best
    if not only:
        for i in range(1,n+1):
            if i==best or s[i-1]<least: continue
            ys,xs=np.where(l==i)
            if xs.min()>=edge and xs.max()<w-edge and ys.min()>=edge: keep|=l==i
    return keep,l==best
def place(out,row,at,c,k,body,big=True):
    col,al,sx=small(c,k); 
    xs=np.where(body)[1]; mid=int(round(((np.percentile(xs,4)+np.percentile(xs,96))/2-sx)/2))
    paint(out[row*H:row*H+H,at*W:at*W+W],col,al,mid,H)
# ---- the twenty new ones
a=load('Gemini_Generated_Image(11).jpeg')
CX=[316,397,479,560,642,724,819,907,989,1070,1155,1239,1343,1449]
folk=np.zeros((20*H,13*W,4))
for who in range(20):
    y0=282+79.7*who if who<10 else 1158+78.75*(who-10); hh=79.7 if who<10 else 78.75
    for at in range(13):
        c=a[int((y0+3)*K):int((y0+hh-2)*K),int((CX[at]+3)*K):int((CX[at+1]-2)*K)]
        glow=WARM if at==12 else None
        k,body=cutout(c,glow,only=at in (0,1,2,10,12)); place(folk,who,at,c,k,body)
    row=folk[who*H:who*H+H]; clean(row,36)
    for at in range(13): edges(row[:,at*W:at*W+W])
Image.fromarray(folk.astype('uint8')).save(S+'/pixel_folk.png',optimize=True); print('lost',lib.lost)
def show(im,name,cols,k=1):
    im=Image.fromarray(im.astype('uint8')); z=Image.new('RGBA',im.size,(60,75,100,255)); z.alpha_composite(im); z=z.convert('RGB'); rows=im.height//H; half=(rows+1)//2
    o=Image.new('RGB',(im.width*2,half*H)); o.paste(z.crop((0,0,im.width,half*H)),(0,0)); o.paste(z.crop((0,half*H,im.width,rows*H)),(im.width,0)); o.resize((o.width*k,o.height*k),0).save(S+'/'+name)
show(folk,'vf.png',13)
# ---- the states of the ones that were already there
b=load('Gemini_Generated_Image(10).jpeg')
LX=[271,318,365,416,467,508,550,594,640,702]; RX=[992,1039,1085,1138,1186,1227,1270,1313,1357,1416]
states=np.zeros((30*H,10*W,4))
for who in range(30):
    X=LX if who<20 else RX
    y1=(341+82.3*who if who<10 else 1213+82.1*(who-10)) if who<20 else 338+76.3*(who-20)
    strip=b[int((y1-74)*K):int((y1+4)*K)]
    for at,x in enumerate(X):
        lo=(X[at-1]+x)/2-4 if at else x-30; hi=(X[at+1]+x)/2+4 if at<9 else x+38
        if at==4: lo,hi=x-28,x+26
        c=strip[:,int(lo*K):int(hi*K)]
        k,body=cutout(c,None,edge=3); place(states,who,at,c,k,body)
    row=states[who*H:who*H+H]; clean(row,30)
    for at in range(10): edges(row[:,at*W:at*W+W])
Image.fromarray(states.astype('uint8')).save(S+'/pixel_states.png',optimize=True); show(states,'vs.png',10)
