"""Build the Windows app icon from the original Yankı waveform."""
import math
from pathlib import Path
from PIL import Image, ImageDraw

def draw():
    scale = 10
    picture = Image.new('RGBA',(108*scale,108*scale))
    g = ImageDraw.Draw(picture)
    g.rounded_rectangle((0,0,picture.width-1,picture.height-1), radius=260, fill='#080f1e')
    g.ellipse((89,89,991,991),fill='#0c2135')
    for layer, color, width in ((-1,'#9ba3ff',32),(1,'#68f3d7',39)):
        line=[]
        for i in range(181):
            a=math.pi*i/90
            r=375+24*math.sin(a*3)+layer*(38*math.sin(a*2)+14*math.cos(a*5))
            line.append((540+r*math.cos(a),540+r*math.sin(a)))
        g.line(line,fill=color,width=width,joint='curve')
    for i,half in enumerate((5,12,21,11,17,8,4)):
        x=540+77*(i-3)
        g.rounded_rectangle((x-23,540-10*half,x+23,540+10*half),radius=23,fill='#a5fff1' if i<4 else '#c5b6ff')
    return picture

if __name__=='__main__':
    folder=Path('build')
    folder.mkdir(exist_ok=True)
    icon=draw()
    icon.save(folder/'yanki.ico',sizes=[(i,i) for i in (16,24,32,48,64,128,256)])
