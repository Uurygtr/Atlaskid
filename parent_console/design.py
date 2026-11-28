"""Small native drawing helpers for the Atlaskid desktop theme."""
import tkinter as tk


class Card(tk.Canvas):
    def __init__(self, parent, color="#FFFFFF", padding=20, **kwargs):
        super().__init__(parent, bg="#FAF9F7", highlightthickness=0, **kwargs)
        self.color = color
        self.padding = padding
        self.content = tk.Frame(self, bg=color)
        self.item = self.create_window(padding, padding, anchor="nw", window=self.content)
        self.bind("<Configure>", self.layout)

    def layout(self, event=None):
        w, h = self.winfo_width(), self.winfo_height()
        self.delete("shell")
        self.rounded(3, 5, w-2, h-1, "#F0EDF2")
        self.rounded(1, 1, w-4, h-5, self.color)
        self.tag_lower("shell")
        self.itemconfigure(self.item, width=max(1,w-self.padding*2), height=max(1,h-self.padding*2-4))

    def rounded(self, x1,y1,x2,y2,fill):
        r=16
        points=[x1+r,y1,x2-r,y1,x2,y1,x2,y1+r,x2,y2-r,x2,y2,x2-r,y2,x1+r,y2,x1,y2,x1,y2-r,x1,y1+r,x1,y1]
        self.create_polygon(points,smooth=True,splinesteps=20,fill=fill,outline="#ECE8F1",tags="shell")


def icon(parent, kind, bg="#EEE8FC", fg="#7961C0"):
    c=tk.Canvas(parent,width=38,height=38,bg="#FFFFFF",highlightthickness=0)
    c.create_oval(1,1,37,37,fill=bg,outline="")
    if kind == "pin":
        c.create_oval(12,8,26,23,outline=fg,width=2)
        c.create_line(12,19,19,30,26,19,fill=fg,width=2)
        c.create_oval(17,12,21,16,outline=fg,width=2)
    elif kind == "power":
        c.create_arc(10,10,28,29,start=130,extent=280,style="arc",outline=fg,width=2)
        c.create_line(19,7,19,20,fill=fg,width=2)
    elif kind == "child":
        c.create_oval(16,7,23,14,outline=fg,width=2)
        c.create_arc(11,16,28,34,start=0,extent=180,style="arc",outline=fg,width=2)
        c.create_line(16,30,16,24,23,24,23,30,fill=fg,width=2)
    elif kind == "stop":
        c.create_rectangle(12,11,26,27,outline=fg,width=2)
    else:
        for y in (11,19,27):
            c.create_oval(9,y-1,11,y+1,fill=fg,outline="")
            c.create_line(16,y,28,y,fill=fg,width=2)
    return c
