import os,sys; sys.path.insert(0,os.path.dirname(__file__))
from PIL import Image; import numpy as np; from scipy import ndimage as nd
S=os.path.dirname(__file__); D=sys.argv[1]
old=np.asarray(Image.open(D+'/pixel_band.png').convert('RGBA'))[:53*56]; folk=np.asarray(Image.open(S+'/pixel_folk.png').convert('RGBA'))
ring_of=old[:56*30]; u,n=np.unique(ring_of[ring_of[...,3]>0],axis=0,return_counts=True); LINE=[v for v in u[np.argsort(-n)[:6]] if v[:3].min()>200][0]
hand=old[:56,240:320]; ys,xs=np.where(hand[...,3]>0); print('hand',ys.min(),ys.max(),xs.min(),xs.max())
skin,c=np.unique(hand[hand[...,3]>0],axis=0,return_counts=True); print(skin.tolist(),c.tolist(),LINE)
new=np.zeros((20*56,320,4),'uint8'); tall=[]
def body(cell):
    l,n=nd.label(cell[...,3]>0,np.ones((3,3))); s=nd.sum(cell[...,3]>0,l,range(1,n+1)); out=cell.copy(); out[l!=int(np.argmax(s))+1]=0; return out
for who in range(20):
    for at,(col,turn) in enumerate(((0,False),(0,True),(11,False))):
        f=body(folk[who*60:who*60+60,col*72:col*72+72]); ys=np.where(f[...,3]>0)[0]; f=f[:,::-1] if turn else f
        cell=np.zeros((56,80,4),'uint8'); cell[:54,4:76]=f[6:60]
        assert ys.min()>=8,(who,ys.min())
        on=cell[...,3]>0; cell[nd.binary_dilation(on,np.ones((3,3)),iterations=2)&~on]=LINE; new[who*56:who*56+56,at*80:at*80+80]=cell
        if at==1: y=np.where(cell[...,3]>0)[0]; tall.append(int(y.max()-y.min()+1))
    # the hand, with the color of the face of each one
    f=folk[who*60:who*60+60,0:72].astype(int); ys,xs=np.where(f[...,3]>0); part=f[(ys.min()+10):(ys.min()+19),30:42].reshape(-1,4); q=part[(part[:,0]-part[:,2]>45)&(part[:,0]>130)]
    tone=np.median(q,0)[:3] if len(q) else np.array([222,160,110]); h=hand.copy(); isl=(h[...,3]>0)&(h[...,0].astype(int)-h[...,2]>30)
    h[isl,:3]=tone.clip(0,255).astype('uint8'); new[who*56:who*56+56,240:320]=h
Image.fromarray(np.concatenate([old,new])).save(D+'/pixel_band.png',optimize=True); print('tall',tall)
z=Image.new('RGBA',(320,20*56),(60,75,100,255)); z.alpha_composite(Image.fromarray(new)); o=Image.new('RGB',(640,560)); o.paste(z.crop((0,0,320,560)),(0,0)); o.paste(z.crop((0,560,320,1120)),(320,0)); o.resize((1280,1120),0).save(S+'/vb.png')
