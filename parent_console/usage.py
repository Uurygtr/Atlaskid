"""Illustrative usage data only; this module does not collect activity."""
import tkinter as tk
from tkinter import ttk

# Fictional session, titles and channels. YouTube minutes are included in web total.
SITES = (
    ("16:00", "16:12", "tr.khanacademy.org", 12),
    ("16:12", "16:22", "youtube.com", 10),
    ("16:22", "16:30", "youtube.com", 8),
    ("16:30", "16:42", "youtube.com", 12),
    ("16:42", "16:50", "tr.wikipedia.org", 8),
)
VIDEOS = (
    ("16:12", "Güneş sistemiyle tanışalım", "Meraklı Gezegen (örnek)", 10),
    ("16:22", "Kesirler: bir pizzayı paylaşmak", "Neşeli Matematik (örnek)", 8),
    ("16:30", "Kağıttan bir yelkenli yapalım", "Minik Atölye (örnek)", 12),
)


def totals():
    return sum(row[3] for row in SITES), sum(row[3] for row in VIDEOS), len({row[2] for row in SITES})


class UsageWindow:
    def __init__(self, parent):
        self.window = tk.Toplevel(parent)
        self.window.title("Atlaskid — Örnek kullanım özeti")
        self.window.geometry("940x650")
        self.window.minsize(720, 540)
        body = ttk.Frame(self.window, padding=24)
        body.pack(fill="both", expand=True)
        ttk.Label(body, text="Küçük bir gün özeti", style="Title.TLabel").pack(anchor="w")
        ttk.Label(body, text="DEMO · Tamamı kurgusal örnek veridir. Gerçek geçmiş okunmuyor.", foreground="#76501D", wraplength=660).pack(anchor="w", pady=(6, 16))
        total, youtube, domains = totals()
        cards = ttk.Frame(body)
        cards.pack(fill="x", pady=(0, 16))
        for title, value, color in (("İnternet kullanımı", f"{total} dk", "#E1EFE7"), ("YouTube izleme", f"{youtube} dk", "#FBE6D9"), ("Ziyaret edilen alan adı", str(domains), "#EEEAF8")):
            card = tk.Frame(cards, bg=color, padx=16, pady=14)
            card.pack(side="left", fill="both", expand=True, padx=4)
            tk.Label(card, text=value, bg=color, fg="#514573", font=("Segoe UI", 25, "bold")).pack(anchor="w")
            tk.Label(card, text=title, bg=color, fg="#514573", font=("Segoe UI", 10)).pack(anchor="w")
        ttk.Label(body, text="Örnek oturum: 16:00–16:50 · YouTube süresi internet toplamına dahildir.", wraplength=660, style="Sub.TLabel").pack(anchor="w", pady=(0, 14))
        tabs = ttk.Notebook(body)
        tabs.pack(fill="both", expand=True)
        self.sites = self.table(tabs, "İnternet geçmişi", ("Başlangıç", "Bitiş", "Alan adı", "Aktif süre"), (85, 85, 330, 100), [(a, b, domain, f"{minutes} dk") for a, b, domain, minutes in SITES])
        self.videos = self.table(tabs, "YouTube içerikleri", ("Başlangıç", "Video başlığı", "Kanal", "İzlenen süre"), (85, 330, 220, 110), [(start, title, channel, f"{minutes} dk") for start, title, channel, minutes in VIDEOS])
        self.games = self.table(tabs, "Oyun geçmişi · DEMO", ("Başlangıç", "Bitiş", "Oyun", "Oynama süresi"), (85, 85, 330, 110), [("17:00", "17:15", "Blok dünyası (örnek)", "15 dk"), ("17:15", "17:25", "Kelime avı (örnek)", "10 dk")])
        ttk.Label(body, text="Oyun toplamı: 25 dk (17:00–17:25) · İnternet oturumundan ayrıdır.", style="Sub.TLabel").pack(anchor="w", pady=8)
        ttk.Label(body, text="YouTube sekmesinde video başlığı, kanal ve izlenen süreyi görebilirsiniz. Başlık ve kanallar örnek olarak üretilmiştir.", wraplength=660, style="Sub.TLabel").pack(anchor="w", pady=(14, 8))
        ttk.Button(body, text="Panele dön", command=self.window.destroy).pack(anchor="e")

    @staticmethod
    def table(tabs, title, columns, widths, rows):
        frame = ttk.Frame(tabs, padding=10)
        tabs.add(frame, text=title)
        frame.columnconfigure(0, weight=1)
        frame.rowconfigure(0, weight=1)
        tree = ttk.Treeview(frame, columns=columns, show="headings", height=7)
        for column, width in zip(columns, widths):
            tree.heading(column, text=column)
            tree.column(column, width=width, minwidth=70, stretch=True)
        vertical = ttk.Scrollbar(frame, orient="vertical", command=tree.yview)
        horizontal = ttk.Scrollbar(frame, orient="horizontal", command=tree.xview)
        tree.configure(yscrollcommand=vertical.set, xscrollcommand=horizontal.set)
        tree.grid(row=0, column=0, sticky="nsew")
        vertical.grid(row=0, column=1, sticky="ns")
        horizontal.grid(row=1, column=0, sticky="ew")
        tree.tag_configure("alternate", background="#F4F1FA")
        for index, row in enumerate(rows):
            tree.insert("", "end", values=row, tags=("alternate",) if index % 2 == 0 else ())
        return tree
