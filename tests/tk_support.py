"""One Tk interpreter per test process; windows are isolated Toplevels."""
import tkinter as tk
_root=None
def root():
    global _root
    if _root is None:_root=tk.Tk();_root.withdraw()
    return _root
def close():
    global _root
    if _root is not None:_root.destroy();_root=None
