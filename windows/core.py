import math
import time
import tkinter as tk


class Core(tk.Canvas):
    """Animated CPU-rendered sphere, projected rings and live resource traces."""
    def __init__(self,parent):
        super().__init__(parent,width=300,height=295,bg='#050f1e',highlightthickness=0)
        self.interval=32
        self.state='HAZIR'
        self.changed=time.monotonic()
        self.speaking=False
        self.globe=False
        self.land=[]
        import json
        from pathlib import Path
        dataset=Path(__file__).with_name("earth.json")
        if not dataset.exists():
            dataset=Path(__file__).resolve().parents[1]/"android/app/src/main/assets/earth.json"
        for lon,lat in json.loads(dataset.read_text()):
            a,b=math.radians(lon),math.radians(lat)
            self.land.append((math.sin(a)*math.cos(b),-math.sin(b),math.cos(a)*math.cos(b)))
        self.bind("<Button-1>",lambda e:setattr(self,"globe",not self.globe))
        self.cloud=[]
        self.traces=[[0.0]*28,[0.0]*28]
        for i in range(320):
            a=i*2.39996323
            y=1-(2*i+1)/320
            rim=math.sqrt(1-y*y)
            self.cloud.append((rim*math.cos(a),y,rim*math.sin(a)))
        self.after(self.interval,self.tick)

    def set_state(self,state):
        self.state=state
        self.changed=time.monotonic()

    def measure(self,cpu,ram):
        for series,value in zip(self.traces,(cpu,ram)):
            series.append(value)
            series.pop(0)

    def tick(self):
        if not self.winfo_ismapped():
            self.after(250,self.tick)
            return
        self.delete('all')
        w,h=self.winfo_width(),self.winfo_height()
        x,y=w/2,(h-30)/2
        r=max(1,min(x*.82,y)*.92)
        t=time.monotonic()
        state='KONUŞUYOR' if self.speaking and self.state=='HAZIR' else self.state
        color={'HAZIR':'#60e6ff','DİNLİYOR':'#49fbb8','KONUŞUYOR':'#c8afff','UYANDIRMA':'#49e793'}.get(state,'#ffcb6e')
        for i in range(0,w,32):
            self.create_line(i,0,i,h,fill='#0b1c2c')
        for i in range(0,h,32):
            self.create_line(0,i,w,i,fill='#0b1c2c')
        def box(radius):
            return x-radius,y-radius,x+radius,y+radius
        def point(a,q):
            return x+q*math.cos(a),y+q*math.sin(a)
        if x-r>85:
            for index,series in enumerate(self.traces):
                mid=x+(-1 if index==0 else 1)*(x+r)/2
                pts=[(mid+(i-13.5)*2.4,y+19-v*.32) for i,v in enumerate(series)]
                self.create_line(pts,width=1.5,fill='#56dbf7',smooth=True)
                self.create_text(mid,y-27,text=('CPU','RAM')[index]+f'  {series[-1]:.0f}%',fill='#94d8eb',font=('Consolas',9))
                self.create_line(mid-34,y+23,mid+34,y+23,fill='#1b5b73')
        for i in range(13):
            q=r*(1.0-i*.05)
            self.create_oval(*box(q),fill=f'#0{5+i//3:x}{15+i*3:02x}{30+i*5:02x}',outline='')
        for i in range(120):
            a=i*math.pi/60
            self.create_line(*point(a,r*.95),*point(a,r*(1.035 if i%10==0 else .985)),
                             fill=color if i%5==0 else '#205574',width=2 if i%10==0 else 1)
        for q,n,extent,speed,width,ink in [(.91,3,95,13,3,'#15859f'),(.91,3,26,13,3,color),
                (.85,4,60,-18,1,'#73c9fa'),(.74,20,13,20,3,'#23afd6'),(.51,5,55,-27,2,color)]:
            for i in range(n):
                self.create_arc(*box(r*q),start=(t*speed+i*360/n)%360,extent=extent,style='arc',outline=ink,width=width)
        pulse=(t-self.changed)/.8
        if pulse<1:
            self.create_oval(*box(r*(.4+.6*pulse)),outline=color)
        for band in range(3):
            amplitude=.025 if state=='HAZIR' else .061
            wave=[point(i*math.pi/60,r*(.61+amplitude*math.sin(i*math.pi/10+t*3+band*2))) for i in range(121)]
            self.create_line(wave,fill=(color,'#30749b','#258fd4')[band],smooth=True)
        size=r*(.405+.012*math.sin(t*2))
        for i,fill in enumerate(('#092c62','#063d7d','#025dc3','#057ee1','#0baae7','#25cfea','#61f3ff','#c5ffff','#ffffff')):
            self.create_oval(*box(size*(1-i*.111)),fill=fill,outline='')
        if self.globe:
            size=r*.53
            self.create_oval(*box(size),fill='#061f37',outline=color,width=2)
            for ratio in (-.75,-.5,-.25,0,.25,.5,.75):
                edge=size*math.sqrt(1-ratio**2)
                self.create_line(x-edge,y+size*ratio,x+edge,y+size*ratio,fill='#10394d')
            t=time.time() % 120 * math.pi/60
        si,co=math.sin(t),math.cos(t)
        for u,v,z in (self.land if self.globe else self.cloud)[::2 if self.interval>100 else 1]:
            a,b=u*co-z*si,u*si+z*co
            if b<-.12:
                continue
            xx=x+size*(a*.94-v*.342)
            yy=y+size*(a*.342+v*.94)
            self.create_line(xx,yy,xx+1.7,yy,fill=color if self.globe else '#ddffff' if b>.55 else '#6bcef5',width=2 if self.globe else 1.6)
        for k in range(3):
            angle=t*(.32 if k%2==0 else -.28)+k*math.pi/3
            si,co=math.sin(angle),math.cos(angle)
            coords=[]
            for i in range(65):
                a=i*math.pi/32
                u,v=r*.525*math.cos(a),r*.16*math.sin(a)
                coords.append((x+u*co-v*si,y+u*si+v*co))
            self.create_line(coords,fill='#8df4ff')
            xx,yy=coords[0]
            self.create_oval(xx-2,yy-2,xx+2,yy+2,fill='white',outline='')
        self.create_text(x,h-14,text=state,fill=color,font=('Segoe UI',11,'bold'))
        self.after(self.interval,self.tick)
