import tkinter as tk
import math
import time

class Core(tk.Canvas):
    def __init__(self,parent):
        super().__init__(parent,height=210,bg='#071522',highlightthickness=0)
        self.interval=40
        self.state='HAZIR'
        self.after(self.interval,self.tick)
    def set_state(self,state):
        self.state=state
    def tick(self):
        self.delete('all')
        x=self.winfo_width()/2
        y=self.winfo_height()/2
        r=min(x,y)*.82
        angle=time.monotonic()*45
        for i in range(5):
            q=r*(.45+i*.13)
            self.create_arc(x-q,y-q,x+q,y+q,start=(angle*(-1 if i%2 else 1)+i*60)%360,extent=265,style='arc',outline='#55dfff' if i%2==0 else '#226c99',width=2+i%2)
        for i in range(48):
            a=i*math.pi/24
            self.create_line(x+r*math.cos(a),y+r*math.sin(a),x+(r+5)*math.cos(a),y+(r+5)*math.sin(a),fill='#226c99')
        self.create_text(x,y,text=self.state,fill='#d4ffff',font=('Segoe UI',12,'bold'))
        self.after(self.interval,self.tick)
