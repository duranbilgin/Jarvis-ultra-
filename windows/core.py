"""A layered polar wave rendered locally. The phone uses the same contour equations."""
from functools import lru_cache
import json
import math
from pathlib import Path
import time
import tkinter as tk
from PIL import Image, ImageDraw, ImageChops, ImageFilter, ImageOps, ImageTk

_INK = '#080f1e'
_SIN = [math.sin(math.pi*i/90) for i in range(180)]
_COS = [math.cos(math.pi*i/90) for i in range(180)]
_BARS = (.033, .094, .157, .082, .13, .059, .03)


@lru_cache(maxsize=1)
def palette(side):
    gradient = Image.new('RGB', (1, 5))
    gradient.putdata([(193,158,255), (110,127,255), (36,211,242), (71,244,210), (217,255,248)])
    gradient = gradient.resize((side, side), Image.Resampling.BICUBIC).rotate(28, resample=Image.Resampling.BILINEAR)
    # Cover corners after rotation with a second, wider strip.
    wide = side*3//2
    gradient = gradient.resize((wide, wide), Image.Resampling.BILINEAR)
    l = (wide-side)//2
    gradient = gradient.crop((l,l,l+side,l+side))
    halo = Image.radial_gradient('L').resize((side, side))
    halo = ImageOps.colorize(halo, '#0d3443', _INK, '#0e2942', midpoint=90, whitepoint=180)
    return gradient, halo


def render(size, t, active, color, land=()):
    # Supersampling keeps the closely spaced wave paths distinct at low DPI.
    side = size*2
    x = side/2
    r = x*.92
    gradient, background = palette(side)
    lines = Image.new('L', (side,side))
    draw = ImageDraw.Draw(lines)
    a,b = math.sin(.78*t),math.cos(.78*t)
    e,f = math.sin(.49*t),math.cos(.49*t)
    g,h = math.sin(-.62*t),math.cos(-.62*t)
    pulse = math.sin(2.2*t)
    motion = (.046*(.44+.22*pulse) if active else .005)+pulse*.014
    terms = []
    for i in range(180):
        j,k,m = i*3%180,i*2%180,i*5%180
        bloom = .674+.077*(b*_SIN[j]+a*_COS[j])+.027*(f*_COS[m]-e*_SIN[m])+motion
        bend = .083+.115*(h*_SIN[k]+g*_COS[k])+.046*_COS[i]
        twist = .061*(g*_SIN[m]-h*_COS[m])
        terms.append((bloom,bend,twist,r*_COS[i],r*_SIN[i]))
    for layer in (*range(1,27),0,27,14):
        u = 2*layer/27-1
        lip = 1-u*u
        points = []
        for bloom,bend,twist,dx,dy in terms:
            q = bloom+bend*u+twist*lip
            points.append((x+q*dx,x+q*dy))
        bright = layer in (0,27,14)
        draw.line(points+[points[0]],fill=255 if bright else int(125+67*u*u),
                  width=3 if bright else (2 if size>300 else 1))
    reduced = max(2,size//4)
    glow = lines.resize((reduced,reduced)).filter(ImageFilter.GaussianBlur(1.6)).resize((side,side))
    light = ImageChops.add(lines,glow)
    result = ImageChops.add(background,ImageChops.multiply(gradient,light.convert('RGB')))
    draw = ImageDraw.Draw(result)
    def box(s):
        return (x-r*s,x-r*s,x+r*s,x+r*s)
    draw.ellipse(box(.983), outline='#24506a')
    for i in range(0,180,2):
        reach = 1.04 if i%10==0 else 1.009
        dx,dy = _COS[i]*r,_SIN[i]*r
        draw.line((x+dx*.996,x+dy*.996,x+dx*reach,x+dy*reach),
                  fill='#579fae' if i%10==0 else '#31607e',width=2)
    for angle in (0,180):
        start = angle-10*t-15
        draw.arc(box(.983),start,start+24,fill=color,width=3)
        start = angle+14*t+42
        draw.arc(box(.942),start,start+15,fill='#c5b6ff',width=2)
    if land:
        co,si = math.cos(t*.12),math.sin(t*.12)
        draw.ellipse(box(.443),fill='#092939',outline=color,width=2)
        for east,north,away in land:
            z = east*si+away*co
            if z<0:
                continue
            east = east*co-away*si
            dx = x+.438*r*(east*.94-north*.342)
            dy = x+.438*r*(east*.342+north*.94)
            s = max(1, r*(.003+.004*z))
            draw.ellipse((dx-s,dy-s,dx+s,dy+s),fill=color)
    else:
        for i,half in enumerate(_BARS):
            extra = math.sin(t*(6 if active else 2)+i*1.3)
            h = r*half*(1+.12*extra+(.47 if active else .08)*(.7+.4*extra))
            dx = x+(i-3)*.057*r
            width = max(1.6, .016*r)
            draw.rounded_rectangle((dx-width,x-h,dx+width,x+h),radius=width,
                                   fill='#e9fffc' if i in (2,3) else '#c2b9ff' if i>4 else color)
    return result.resize((size,size), Image.Resampling.LANCZOS)


class Core(tk.Canvas):
    def __init__(self, parent):
        super().__init__(parent,width=300,height=295,bg=_INK,highlightthickness=0)
        self.state = 'HAZIR'
        self.speaking = self.globe = self.reduced = False
        self.covered = lambda: False
        self.traces = [[0.]*28, [0.]*28]
        self.land = []
        dataset = Path(__file__).with_name('earth.json')
        if not dataset.exists():
            dataset = Path(__file__).resolve().parents[1]/'android/app/src/main/assets/earth.json'
        for lon,lat in json.loads(dataset.read_text(encoding='utf-8')):
            a,b = math.radians(lon),math.radians(lat)
            self.land.append((math.sin(a)*math.cos(b),-math.sin(b),math.cos(a)*math.cos(b)))
        self.bind('<Button-1>',lambda e:setattr(self, 'globe', not self.globe))
        self.after(20,self.tick)

    def motion(self):
        self.reduced = not self.reduced

    def set_state(self,state):
        self.state = state

    def measure(self,cpu,ram):
        for series,value in zip(self.traces,(cpu,ram)):
            series.append(value)
            series.pop(0)

    def tick(self):
        if not self.winfo_ismapped() or self.covered():
            self.after(180,self.tick)
            return
        started = time.monotonic()
        w,h = self.winfo_width(), self.winfo_height()
        self.delete('all')
        side = max(8,min(h-32,w-4,456))
        x,y = w/2,(h-30)/2
        state = 'KONUŞUYOR' if self.speaking and self.state=='HAZIR' else self.state
        color = {'HAZIR':'#68f3d7','DİNLİYOR':'#6df9ff','KONUŞUYOR':'#c5b6ff','UYANDIRMA':'#49e793'}.get(state,'#ffcb6e')
        t = 0 if self.reduced else started
        img = render(side,t,state!='HAZIR',color,self.land if self.globe else ())
        self._photo = ImageTk.PhotoImage(img, master=self)
        self.create_image(x,y,image=self._photo)
        if x-side/2>80:
            for index,series in enumerate(self.traces):
                mid = x+(-1 if index==0 else 1)*(x+side/2)/2
                pts = [(mid+(i-13.5)*2.4,y+19-v*.32) for i,v in enumerate(series)]
                self.create_line(pts,width=1.5,fill=color,smooth=True)
                self.create_text(mid,y-27,text=('CPU','RAM')[index]+f'  {series[-1]:.0f}%',fill='#a8bed6',font=('Consolas',9))
                self.create_line(mid-34,y+23,mid+34,y+23,fill='#284560')
        self.create_text(x,h-14,text=state,fill=color,font=('Segoe UI',11,'bold'))
        target = 500 if self.reduced else 35 if state=='HAZIR' else 20
        self.after(max(5,target-int((time.monotonic()-started)*1000)),self.tick)
