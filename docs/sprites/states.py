import os,sys; sys.path.insert(0,os.path.dirname(__file__))
from lib import *; import lib
S=os.path.dirname(__file__)
W,H=72,60
NAMES=['down','hurt','kneel','pray','surprised','scared','fury','stand']
L4=[(302,388,347),(386,456,422),(458,533,496),(534,612,573),(612,692,645),(692,772,727),(764,862,798)]
R4=[(1136,1219,1179),(1222,1288,1255),(1290,1364,1327),(1364,1440,1402),(1440,1520,1476),(1518,1600,1554),(1592,1680,1630)]
AN=[1311,1371,1436,1505,1566,1688,1749,1812,1874,1937,1999,2060,2124,2188,2251]
out=np.zeros((49*H,8*W,4))
def put(row,at,x0,x1,b,mid,tall,whole=False):
    a,k=figure(1,x0,x1,b+1,tall,whole); c,al,sx=small(a,k)
    xs=np.where(al)[1]; m=(mid-x0-sx)//2 if mid else (xs.min()+xs.max()+1)//2
    paint(out[row*H:row*H+H,at*W:at*W+W],c,al,m,H)
for who in range(30):
    b=L[who] if who<20 else R[who-20]
    for at,(x0,x1,mid) in enumerate(L4 if who<20 else R4):
        put(who,at,x0,x1,b,mid,90 if who<20 else 86,at==6)
for i,b in enumerate(AN):
    for at,(x0,x1,mid) in enumerate(R4): put(30+i,at,x0-4,x1+4,b,None,60)
for who in range(45):
    row=out[who*H:who*H+H]; clean(row,26 if who<30 else 20)
    for at in range(7): edges(row[:,at*W:at*W+W])
Image.fromarray(out.astype('uint8')).save(S+'/states.png'); print('lost',lib.lost)
z=Image.new('RGBA',(8*W,49*H),(60,75,100,255)); z.alpha_composite(Image.fromarray(out.astype('uint8')))
o=Image.new('RGB',(3*8*W,16*H)); 
for i in range(3): o.paste(z.crop((0,i*16*H,8*W,(i+1)*16*H)),(i*8*W,0))
o.save(S+'/v.png')
