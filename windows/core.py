import tkinter as tk
import math
import time


class Core(tk.Canvas):
    def __init__(self, parent):
        super().__init__(parent, width=300, height=295, bg='#06111f', highlightthickness=0)
        self.interval=40
        self.state='HAZIR'
        self.after(self.interval,self.tick)

    def set_state(self,state):
        self.state=state

    def tick(self):
        if not self.winfo_ismapped():
            self.after(200,self.tick)
            return
        self.delete('all')
        w,h=self.winfo_width(),self.winfo_height()
        x,y=w/2,(h-27)/2
        r=max(1,min(x,y)*.95)
        angle=time.monotonic()*18
        color={'HAZIR':'#5fe6ff','DİNLİYOR':'#49e793','UYANDIRMA':'#49e793'}.get(self.state,'#ffcb6e')
        for i in range(0,w,32):
            self.create_line(i,0,i,h,fill='#0b2031')
        for i in range(0,h,32):
            self.create_line(0,i,w,i,fill='#0b2031')
        for i in range(6):
            q=r*(.33+i*.116)
            self.create_oval(x-q,y-q,x+q,y+q,outline='#20ccea' if i in (1,4) else '#185575',width=2)
            self.create_arc(x-q,y-q,x+q,y+q,start=(angle*(-1 if i%2 else 1)+i*60)%360,
                            extent=45,style='arc',outline=color,width=2)
        def point(i, radius):
            return (x+radius*math.cos(i),y+radius*math.sin(i))
        for i in range(72):
            a=i*math.pi/36
            self.create_line(*point(a,r*.94),*point(a,r*(1 if i%6==0 else .98)),fill=color)
        if r>68:
            self.create_polygon([point(i*math.pi/3,r*.29) for i in range(6)],
                                fill='#0a2132',outline=color,width=2)
            self.create_text(x,y,text='JARVIS',fill='white',font=('Segoe UI',max(7,int(r/12)),'bold'))
        self.create_text(x,h-14,text=self.state,fill=color,font=('Segoe UI',11,'bold'))
        self.after(self.interval,self.tick)
