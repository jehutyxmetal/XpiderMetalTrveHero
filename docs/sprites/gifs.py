"""The animations of docs/historia/jefes, from the pictures that jefes.py makes for the game."""
import os,sys; sys.path.insert(0,os.path.dirname(__file__))
from sheets import SHEETS; from PIL import Image
ROOT=os.path.join(os.path.dirname(__file__),'../..'); OUT=ROOT+'/docs/historia/jefes'; os.makedirs(OUT,exist_ok=True)
BACK=(20,16,28,255); SW,SH,AW,AH=112,144,162,118
def save(frames,times,name):
    strip=Image.new('RGB',(frames[0].width,frames[0].height*len(frames)))
    for i,f in enumerate(frames): strip.paste(f.convert('RGB'),(0,i*f.height))
    pal=strip.quantize(128,dither=0); f=[x.convert('RGB').quantize(palette=pal,dither=0) for x in frames]
    f[0].save(f'{OUT}/{name}.gif',save_all=True,append_images=f[1:],duration=times,loop=0,optimize=True)
for key,*_ in SHEETS:
    im=Image.open(ROOT+f'/app/src/main/res/drawable-nodpi/boss_{key}.webp').convert('RGBA')
    one=[]
    for i in range(14):
        z=Image.new('RGBA',(SW,SH+4),BACK); z.alpha_composite(im.crop((i%7*SW,i//7*SH,i%7*SW+SW,i//7*SH+SH)),(0,2)); one.append(z.resize((SW*2,SH*2+8),0))
    save(one,700,key+'-estados')
    all4=[]
    for m in range(4):
        z=Image.new('RGBA',(AW*2+6,AH*2+6),BACK)
        for a in range(4): z.alpha_composite(im.crop((m*AW,SH*2+a*AH,m*AW+AW,SH*2+a*AH+AH)),(a%2*(AW+6),a//2*(AH+6)))
        all4.append(z.resize((z.width*3//2,z.height*3//2),0))
    save(all4,[900,600,1100,900],key+'-ataques')
