import sys

if __name__ == "__main__":
    if len(sys.argv)==3 and sys.argv[1]=="--import-data":
        import os
        from pathlib import Path
        import tkinter as tk
        from tkinter import messagebox
        from parent_console.migration import import_family
        window=tk.Tk();window.withdraw()
        try:
            result=import_family(sys.argv[2],Path(os.environ['LOCALAPPDATA'])/'AtlasKid')
            messagebox.showinfo("AtlasKid",f"Aile verileri içe aktarıldı: {result}\nKaynak dosyalar korundu.")
        except Exception as error:
            messagebox.showerror("AtlasKid",f"İçe aktarma tamamlanmadı: {error}")
            sys.exit(1)
        finally:window.destroy()
    else:
        from parent_console.gui import main
        main()
