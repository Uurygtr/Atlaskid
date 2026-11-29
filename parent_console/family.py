"""Local parent settings and daily routines for the PC prototype."""
import hashlib
import hmac
import json
import os
import uuid
from datetime import datetime
import tkinter as tk
from tkinter import ttk, simpledialog, messagebox


class FamilyStore:
    def __init__(self, path):
        self.path = path
        if path.exists():
            self.data = json.loads(path.read_text(encoding="utf-8"))
            if not isinstance(self.data.get("tasks"), list):
                raise ValueError("Invalid family settings")
            self.data.setdefault("math_quizzes", [])
        else:
            self.data = {"password": None, "reminders": True, "tasks": [
                {"id": uuid.uuid4().hex, "title": "Odanı temizle", "time": "17:00", "done": "", "notified": ""},
                {"id": uuid.uuid4().hex, "title": "Ödevlerini yap", "time": "18:00", "done": "", "notified": ""}], "math_quizzes": []}

    def add_math_quiz(self, title, questions, reward):
        title = title.strip()
        if not title or not isinstance(questions, list) or not questions or not 1 <= reward <= 120:
            raise ValueError("Test adı, en az bir soru ve 1–120 dakika ödül gerekli.")
        clean = []
        for question in questions:
            prompt, answer = str(question.get("prompt", "")).strip(), str(question.get("answer", "")).strip()
            if not prompt or not answer or len(prompt) > 300 or len(answer) > 80:
                raise ValueError("Her soruda soru metni ve doğru cevap bulunmalı.")
            clean.append({"prompt": prompt, "answer": answer})
        self.data["math_quizzes"].append({"id": uuid.uuid4().hex, "title": title, "questions": clean, "reward": reward, "status": "draft"})
        self.save()

    def save(self):
        self.path.parent.mkdir(parents=True, exist_ok=True)
        temp = self.path.with_suffix(".tmp")
        temp.write_text(json.dumps(self.data, ensure_ascii=False, indent=2), encoding="utf-8")
        os.replace(temp, self.path)

    def set_password(self, password):
        if len(password) < 8:
            raise ValueError("Şifre en az 8 karakter olmalı.")
        salt = os.urandom(16)
        digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 600000)
        previous = self.data.get("password")
        self.data["password"] = {"salt": salt.hex(), "hash": digest.hex()}
        try:
            self.save()
        except OSError:
            self.data["password"] = previous
            raise

    def verify(self, password):
        stored = self.data.get("password")
        if not stored:
            return False
        digest = hashlib.pbkdf2_hmac("sha256", password.encode(), bytes.fromhex(stored["salt"]), 600000)
        return hmac.compare_digest(digest.hex(), stored["hash"])

    def add(self, title, time):
        title = title.strip()
        if not title or len(title) > 120:
            raise ValueError("Görev adı 1–120 karakter olmalı.")
        try:
            time = datetime.strptime(time.strip(), "%H:%M").strftime("%H:%M")
        except ValueError:
            raise ValueError("Saati 17:30 gibi yazın.") from None
        self.data["tasks"].append({"id": uuid.uuid4().hex, "title": title, "time": time, "done": "", "notified": ""})
        self.save()

    def due(self, now):
        if not self.data["reminders"]:
            return []
        today = now.date().isoformat()
        return [task for task in self.data["tasks"] if task["time"] <= now.strftime("%H:%M") and task["done"] != today and task["notified"] != today]


class FamilyUI:
    def __init__(self, panel, path):
        self.panel = panel
        self.store = FamilyStore(path)
        self.reminder = None
        self.window = None
        self.prompting = False

    def authorize(self):
        if self.prompting:
            return False
        self.prompting = True
        try:
            if not self.store.data.get("password"):
                password = simpledialog.askstring("Ebeveyn şifresi oluştur", "En az 8 karakterlik bir şifre belirleyin:", show="*", parent=self.panel.window)
                if password is None:
                    return False
                repeat = simpledialog.askstring("Şifreyi doğrula", "Şifreyi tekrar yazın:", show="*", parent=self.panel.window)
                if repeat != password:
                    messagebox.showerror("Şifre", "Şifreler eşleşmiyor.", parent=self.panel.window)
                    return False
                try:
                    self.store.set_password(password)
                except (ValueError, OSError) as error:
                    messagebox.showerror("Şifre kaydedilemedi", str(error), parent=self.panel.window)
                    return False
                return True
            password = simpledialog.askstring("Ebeveyn onayı", "Ebeveyn şifresi:", show="*", parent=self.panel.window)
            if password is None:
                return False
            if not self.store.verify(password):
                messagebox.showerror("Ebeveyn onayı", "Şifre doğru değil.", parent=self.panel.window)
                return False
            return True
        finally:
            self.prompting = False

    def recover_password(self, bridge):
        code = simpledialog.askstring("PC şifresini kurtar", "Tablette ebeveyn ayarlarından oluşturduğunuz 8 haneli kurtarma kodu:", parent=self.panel.window)
        if code is None:
            return False
        password = simpledialog.askstring("Yeni PC ebeveyn şifresi", "En az 8 karakterlik yeni şifre:", show="*", parent=self.panel.window)
        if password is None:
            return False
        repeat = simpledialog.askstring("Yeni şifreyi doğrula", "Yeni şifreyi tekrar girin:", show="*", parent=self.panel.window)
        if repeat != password or len(password) < 8:
            messagebox.showerror("Şifre", "Şifreler eşleşmeli ve en az 8 karakter olmalı.", parent=self.panel.window)
            return False
        try:
            bridge.consume_parent_recovery(code.strip())
            self.store.set_password(password)
        except (PermissionError, ValueError, OSError) as error:
            messagebox.showerror("Kurtarma başarısız", str(error), parent=self.panel.window)
            return False
        messagebox.showinfo("Şifre güncellendi", "PC ebeveyn şifreniz güncellendi.", parent=self.panel.window)
        return True

    def open(self):
        if self.window is not None and self.window.winfo_exists():
            self.window.lift()
            return
        self.window = tk.Toplevel(self.panel.window)
        self.window.title("Günlük görevler ve sorumluluklar")
        self.window.geometry("680x510")
        body = ttk.Frame(self.window, padding=20)
        body.pack(fill="both", expand=True)
        ttk.Label(body, text="Her gün küçük bir adım", style="Title.TLabel").pack(anchor="w")
        ttk.Label(body, text="Görevler her gün tekrarlanır. Saatler bilgisayarın yerel saatidir.", wraplength=600).pack(anchor="w", pady=8)
        enabled = tk.BooleanVar(value=self.store.data["reminders"])
        def toggle():
            self.store.data["reminders"] = enabled.get()
            self.persist()
        ttk.Checkbutton(body, text="Günlük hatırlatıcılar açık", variable=enabled, command=toggle).pack(anchor="w")
        listing = tk.Listbox(body, font=("Segoe UI", 11), height=7, exportselection=False)
        listing.pack(fill="both", expand=True, pady=10)
        def refresh():
            listing.delete(0, "end")
            today = datetime.now().date().isoformat()
            for task in self.store.data["tasks"]:
                listing.insert("end", f"{task['time']}   {task['title']}   {'— Tamamlandı' if task['done'] == today else ''}")
        fields = ttk.Frame(body)
        fields.pack(fill="x")
        title = ttk.Entry(fields)
        title.pack(side="left", fill="x", expand=True)
        hour = ttk.Entry(fields, width=8)
        hour.insert(0, "17:00")
        hour.pack(side="left", padx=8)
        def add():
            try:
                self.store.add(title.get(), hour.get())
                title.delete(0, "end")
                refresh()
            except (ValueError, OSError) as error:
                messagebox.showerror("Görev eklenemedi", str(error), parent=self.window)
        ttk.Button(fields, text="Ekle", command=add).pack(side="left")
        def selected(remove=False):
            if not listing.curselection():
                return
            index = listing.curselection()[0]
            if remove:
                self.store.data["tasks"].pop(index)
            else:
                task = self.store.data["tasks"][index]
                today = datetime.now().date().isoformat()
                if hasattr(self.panel.device, "reward"):
                    minutes = simpledialog.askinteger("Görev ödülü", "Görevi tamamladığını onaylıyorsunuz. Ödül (dakika):", parent=self.window, initialvalue=15, minvalue=1, maxvalue=120)
                    if minutes is None:
                        return
                    try:
                        granted = self.panel.device.reward(task["id"] + ":" + today, minutes*60, approved=True)
                    except (OSError, ValueError) as error:
                        messagebox.showerror("Ödül kaydedilemedi", str(error), parent=self.window)
                        return
                    if not granted:
                        messagebox.showinfo("Görev ödülü", "Bu görevin bugünkü ödülü daha önce verildi.", parent=self.window)
                task["done"] = today
                self.panel.refresh()
            self.persist()
            refresh()
        actions = ttk.Frame(body)
        actions.pack(fill="x", pady=10)
        ttk.Button(actions, text="Bugün tamamlandı", command=selected).pack(side="left")
        ttk.Button(actions, text="Seçili görevi kaldır", command=lambda: selected(True)).pack(side="left", padx=8)
        ttk.Button(actions, text="Matematik testi hazırla", command=self.create_math_quiz).pack(side="left", padx=8)
        ttk.Label(body, text="İşiniz bitince bu ebeveyn penceresini kapatın.", style="Sub.TLabel").pack(anchor="w")
        refresh()

    def create_math_quiz(self):
        dialog = tk.Toplevel(self.window); dialog.title("Matematik testi hazırla"); dialog.geometry("620x520")
        body = ttk.Frame(dialog, padding=18); body.pack(fill="both", expand=True)
        ttk.Label(body, text="Çocuğa gönderilecek matematik testi", style="Title.TLabel").pack(anchor="w")
        ttk.Label(body, text="Soruları ve doğru cevapları girin.", style="Sub.TLabel").pack(anchor="w", pady=(3,12))
        title = ttk.Entry(body); title.insert(0, "Bugünün matematik testi"); title.pack(fill="x", pady=4)
        reward = ttk.Spinbox(body, from_=1, to=120, width=8); reward.set(15); reward.pack(anchor="w", pady=4)
        rows = ttk.Frame(body); rows.pack(fill="both", expand=True, pady=8); entries = []
        def add_row():
            row = ttk.Frame(rows); row.pack(fill="x", pady=3); q,a = ttk.Entry(row),ttk.Entry(row,width=14)
            q.pack(side="left",fill="x",expand=True); a.pack(side="left",padx=6); entries.append((q,a))
        for _ in range(3): add_row()
        ttk.Button(body, text="Soru ekle", command=add_row).pack(anchor="w")
        def save_quiz():
            try:
                self.store.add_math_quiz(title.get(), [{"prompt":q.get(),"answer":a.get()} for q,a in entries if q.get().strip() or a.get().strip()], int(reward.get()))
                messagebox.showinfo("Matematik testi", "Test kaydedildi ve gönderim kuyruğuna hazır.", parent=dialog); dialog.destroy()
            except (ValueError,OSError) as error: messagebox.showerror("Test kaydedilemedi", str(error), parent=dialog)
        ttk.Button(body, text="Kaydet ve gönderime hazırla", command=save_quiz, style="Primary.TButton").pack(anchor="e", pady=12)

    def persist(self):
        try:
            self.store.save()
        except OSError:
            self.panel.log_notice.set("Aile ayarları kaydedilemedi; değişiklikler yalnızca bu oturumda.")

    def tick(self):
        if self.reminder is not None and self.reminder.winfo_exists():
            return
        now = datetime.now()
        tasks = self.store.due(now)
        if not tasks:
            return
        self.reminder = tk.Toplevel(self.panel.window)
        self.reminder.title("Küçük bir hatırlatma")
        body = ttk.Frame(self.reminder, padding=24)
        body.pack(fill="both", expand=True)
        ttk.Label(body, text="Şimdi sorumluluk zamanı", font=("Segoe UI", 17, "bold")).pack(anchor="w")
        for task in tasks:
            ttk.Label(body, text="• " + task["title"], wraplength=450).pack(anchor="w", pady=6)
            task["notified"] = now.date().isoformat()
        self.persist()
        ttk.Button(body, text="Tamam, gördüm", command=self.reminder.destroy).pack(pady=10)
