"""Windows desktop interface for J.A.R.V.I.S. Uses only Python's standard library."""
from __future__ import annotations

import json
import os
import ctypes
import tempfile
import subprocess
import sys
import threading
import time
import tkinter as tk
from tkinter import messagebox
from urllib.error import URLError, HTTPError
from urllib.request import Request, urlopen
from pathlib import Path

from jarvis_core import local_reply, parse_timer, format_duration
from home_guardian import HomeGuardian

BG = "#07111f"
PANEL = "#0d1b2c"
CYAN = "#38d9ff"
TEXT = "#e7f5ff"
MUTED = "#8aa7bd"


class JarvisDesktop:
    def __init__(self, root: tk.Tk):
        self.root = root
        self.root.title("J.A.R.V.I.S. — Created by Kingsley")
        self.root.geometry("980x700")
        self.root.minsize(760, 560)
        self.root.configure(bg=BG)
        self.config_dir = Path(os.getenv("APPDATA", str(Path.home()))) / "Kingsley" / "JARVIS"
        self.config_dir.mkdir(parents=True, exist_ok=True)
        self.settings_path = self.config_dir / "desktop.json"
        self.api_base = self.load_api_base()
        self.guardian_autostart = self.load_guardian_autostart()
        self.home_guardian = HomeGuardian(self.guardian_event, self.guardian_status_update)
        self.busy = False
        self.timer_job = None
        self.timer_end = 0.0
        self.timer_label = "Countdown"
        self.build_ui()
        self.animate_orb()
        self.refresh_api_status()
        self.root.protocol("WM_DELETE_WINDOW", self.close)
        if self.guardian_autostart:
            self.root.after(2200, lambda: self.start_home_guardian(confirm=False))

    def load_api_base(self):
        try:
            return json.loads(self.settings_path.read_text(encoding="utf-8")).get(
                "api_base", "http://127.0.0.1:8000/api"
            ).rstrip("/")
        except (OSError, ValueError, AttributeError):
            return "http://127.0.0.1:8000/api"

    def save_api_base(self):
        settings = self.load_settings()
        settings["api_base"] = self.api_base
        settings["home_guardian_autostart"] = self.guardian_autostart
        self.settings_path.write_text(json.dumps(settings, indent=2), encoding="utf-8")

    def load_settings(self):
        try:
            value = json.loads(self.settings_path.read_text(encoding="utf-8"))
            return value if isinstance(value, dict) else {}
        except (OSError, ValueError):
            return {}

    def load_guardian_autostart(self):
        return bool(self.load_settings().get("home_guardian_autostart", False))

    def save_guardian_autostart(self):
        settings = self.load_settings()
        settings["api_base"] = self.api_base
        settings["home_guardian_autostart"] = self.guardian_autostart
        self.settings_path.write_text(json.dumps(settings, indent=2), encoding="utf-8")

    def build_ui(self):
        header = tk.Frame(self.root, bg=BG)
        header.pack(fill="x", padx=24, pady=(18, 8))
        tk.Label(header, text="J.A.R.V.I.S.", fg=TEXT, bg=BG,
                 font=("Segoe UI", 22, "bold")).pack(side="left")
        tk.Label(header, text="CREATED BY KINGSLEY  •  WINDOWS EDITION",
                 fg=CYAN, bg=BG, font=("Segoe UI", 9, "bold")).pack(side="left", padx=16, pady=(10, 0))
        self.status = tk.Label(header, text="● LOCAL SYSTEM", fg=CYAN, bg=BG,
                               font=("Segoe UI", 9, "bold"))
        self.status.pack(side="right", pady=8)

        main = tk.Frame(self.root, bg=BG)
        main.pack(fill="both", expand=True, padx=24, pady=8)
        left = tk.Frame(main, bg=BG, width=280)
        left.pack(side="left", fill="y", padx=(0, 18))
        left.pack_propagate(False)
        self.orb = tk.Canvas(left, width=260, height=270, bg=BG, highlightthickness=0)
        self.orb.pack(pady=(20, 8))
        tk.Label(left, text="LOCAL-FIRST INTELLIGENCE", fg=CYAN, bg=BG,
                 font=("Segoe UI", 9, "bold")).pack(pady=4)
        tk.Label(left, text="Online when available. Useful when not.",
                 fg=MUTED, bg=BG, font=("Segoe UI", 9)).pack()
        tk.Label(left, text="COUNTDOWN", fg=MUTED, bg=BG,
                 font=("Segoe UI", 9, "bold")).pack(pady=(28, 5))
        self.timer_display = tk.Label(left, text="--:--:--", fg=TEXT, bg=BG,
                                      font=("Consolas", 24, "bold"))
        self.timer_display.pack()
        self.timer_name = tk.Label(left, text="No active timer", fg=MUTED, bg=BG,
                                   font=("Segoe UI", 9))
        self.timer_name.pack(pady=4)

        right = tk.Frame(main, bg=PANEL, highlightbackground="#173750", highlightthickness=1)
        right.pack(side="left", fill="both", expand=True)
        self.transcript = tk.Text(right, bg=PANEL, fg=TEXT, insertbackground=CYAN,
                                  relief="flat", wrap="word", font=("Segoe UI", 10),
                                  padx=16, pady=14, state="disabled")
        self.transcript.pack(fill="both", expand=True, padx=2, pady=2)
        self.transcript.tag_configure("you", foreground=CYAN, spacing1=10, font=("Segoe UI", 10, "bold"))
        self.transcript.tag_configure("jarvis", foreground=TEXT, spacing1=6)
        self.transcript.tag_configure("system", foreground=MUTED, spacing1=8)

        controls = tk.Frame(self.root, bg=BG)
        controls.pack(fill="x", padx=24, pady=(8, 8))
        self.entry = tk.Entry(controls, bg=PANEL, fg=TEXT, insertbackground=CYAN,
                              relief="flat", font=("Segoe UI", 11))
        self.entry.pack(side="left", fill="x", expand=True, ipady=13, padx=(0, 8))
        self.entry.bind("<Return>", lambda _event: self.send_message())
        tk.Button(controls, text="SEND", command=self.send_message, bg="#123d56",
                  fg=TEXT, activebackground=CYAN, relief="flat", padx=20, pady=10).pack(side="right")
        tk.Button(controls, text="MIC", command=self.listen, bg=PANEL, fg=CYAN,
                  activebackground="#173750", relief="flat", padx=16, pady=10).pack(side="right", padx=8)

        guardian_bar = tk.Frame(self.root, bg=BG)
        guardian_bar.pack(fill="x", padx=24, pady=(0, 6))
        tk.Button(guardian_bar, text="START HOME GUARDIAN", command=self.start_home_guardian,
                  bg="#123d56", fg=TEXT, activebackground=CYAN, relief="flat",
                  padx=12, pady=8).pack(side="left")
        tk.Button(guardian_bar, text="STOP", command=self.stop_home_guardian,
                  bg=PANEL, fg="#ff9b9b", activebackground="#4a2028", relief="flat",
                  padx=12, pady=8).pack(side="left", padx=(6, 0))
        self.guardian_auto_button = tk.Button(
            guardian_bar, text=self.guardian_autostart_label(), command=self.toggle_guardian_autostart,
            bg=PANEL, fg=CYAN, activebackground="#173750", relief="flat", padx=12, pady=8
        )
        self.guardian_auto_button.pack(side="left", padx=8)
        self.guardian_status = tk.Label(
            guardian_bar, text="HOME GUARDIAN OFF", fg=MUTED, bg=BG,
            font=("Segoe UI", 8, "bold")
        )
        self.guardian_status.pack(side="right")

        footer = tk.Frame(self.root, bg=BG)
        footer.pack(fill="x", padx=24, pady=(0, 16))
        tk.Button(footer, text="API SETTINGS", command=self.api_settings, bg=BG, fg=MUTED,
                  relief="flat").pack(side="left")
        tk.Button(footer, text="CHECK CONNECTION", command=self.refresh_api_status,
                  bg=BG, fg=MUTED, relief="flat").pack(side="left", padx=12)
        tk.Label(footer, text="Offline commands: help • time • date • arithmetic • timers",
                 fg=MUTED, bg=BG, font=("Segoe UI", 8)).pack(side="right")
        self.add_line("J.A.R.V.I.S.", "Desktop interface initialised. Local systems are ready. How may I assist?", "jarvis")

    def guardian_autostart_label(self):
        return "AUTO-START: ON" if self.guardian_autostart else "AUTO-START: OFF"

    def guardian_status_update(self, status):
        self.root.after(0, lambda: self.guardian_status.configure(
            text=status, fg=CYAN if "MONITORING" in status else MUTED
        ))

    def guardian_event(self, message):
        def show_alert():
            self.add_line("HOME GUARDIAN ALERT", message, "system")
            self.root.bell()
            self.guardian_status.configure(text="POSSIBLE LOUD-SOUND EVENT", fg="#ffcc66")
        self.root.after(0, show_alert)

    def start_home_guardian(self, confirm=True):
        if self.home_guardian.running:
            return
        if confirm:
            approved = messagebox.askyesno(
                "Enable Home Guardian",
                "Before enabling, make sure everyone in the household and visitors "
                "have been informed. Home Guardian analyses microphone loudness locally "
                "only; it does not record, transcribe, identify speakers, or upload audio. "
                "Loud TV, music, or appliances may also trigger an alert. Continue?"
            )
            if not approved:
                return
        try:
            self.home_guardian.start()
            self.add_line(
                "SYSTEM",
                "Home Guardian is active. Only local sound levels are analysed; "
                "no conversation audio is stored or sent.",
                "system",
            )
        except RuntimeError as exc:
            messagebox.showerror("Home Guardian unavailable", str(exc))

    def stop_home_guardian(self):
        self.home_guardian.stop()
        self.add_line("SYSTEM", "Home Guardian microphone monitoring stopped.", "system")

    def toggle_guardian_autostart(self):
        if self.guardian_autostart:
            self.guardian_autostart = False
            try:
                import winreg
                key = winreg.OpenKey(
                    winreg.HKEY_CURRENT_USER,
                    r"Software\Microsoft\Windows\CurrentVersion\Run",
                    0, winreg.KEY_SET_VALUE,
                )
                with key:
                    try:
                        winreg.DeleteValue(key, "JARVISHomeGuardian")
                    except FileNotFoundError:
                        pass
            except (ImportError, OSError):
                messagebox.showerror("Auto-start", "Could not remove the Windows sign-in startup entry.")
                self.guardian_autostart = True
                return
            self.save_guardian_autostart()
            self.guardian_auto_button.configure(text=self.guardian_autostart_label())
            return

        approved = messagebox.askyesno(
            "Home Guardian auto-start",
            "Enable J.A.R.V.I.S. to open visibly when you sign in to Windows and start "
            "Home Guardian automatically? Only do this after informing everyone who may "
            "be in the monitored area. The app window and monitoring indicator remain visible."
        )
        if not approved:
            return
        try:
            import winreg
            if getattr(sys, "frozen", False):
                command = '"{}"'.format(sys.executable)
            else:
                command = '"{}" "{}"'.format(sys.executable, str(Path(__file__).resolve()))
            key = winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Run",
                0, winreg.KEY_SET_VALUE,
            )
            with key:
                winreg.SetValueEx(key, "JARVISHomeGuardian", 0, winreg.REG_SZ, command)
        except (ImportError, OSError) as exc:
            messagebox.showerror("Auto-start unavailable", str(exc))
            return
        self.guardian_autostart = True
        self.save_guardian_autostart()
        self.guardian_auto_button.configure(text=self.guardian_autostart_label())
        if not self.home_guardian.running:
            self.start_home_guardian(confirm=False)

    def add_line(self, speaker, message, tag):
        self.transcript.configure(state="normal")
        self.transcript.insert("end", f"{speaker}\n{message}\n\n", tag)
        self.transcript.configure(state="disabled")
        self.transcript.see("end")

    def animate_orb(self):
        self.orb.delete("all")
        phase = int(time.time() * 3) % 10
        glow = 4 + phase
        self.orb.create_oval(38-glow/2, 38-glow/2, 222+glow/2, 222+glow/2,
                             outline="#123d56", width=2)
        self.orb.create_oval(48, 48, 212, 212, outline="#167da4", width=3)
        self.orb.create_oval(62, 62, 198, 198, outline="#245a7b", width=2)
        self.orb.create_arc(48, 48, 212, 212, start=(phase*36), extent=105,
                            style="arc", outline=CYAN, width=4)
        self.orb.create_arc(62, 62, 198, 198, start=(phase*36+180), extent=95,
                            style="arc", outline="#6aa8ff", width=3)
        self.orb.create_oval(91, 91, 169, 169, fill="#0b3652", outline=CYAN, width=2)
        self.orb.create_oval(108, 108, 152, 152, fill="#1a9fc9", outline="#a4efff", width=2)
        self.orb.create_oval(120, 120, 140, 140, fill="#d8fbff", outline="")
        self.orb.create_text(130, 244, text="CORE ONLINE", fill=CYAN, font=("Consolas", 9, "bold"))
        self.root.after(120, self.animate_orb)

    def send_message(self):
        message = self.entry.get().strip()
        if not message or self.busy:
            return
        self.entry.delete(0, "end")
        self.add_line("YOU", message, "you")
        timer = parse_timer(message)
        if timer:
            self.start_timer(*timer)
            self.reply(f"Timer set for {format_duration(timer[0])}. I shall keep an eye on it.")
            return
        answer = local_reply(message)
        if answer is not None:
            self.reply(answer)
            return
        self.busy = True
        self.status.configure(text="● THINKING", fg="#ffcc66")
        threading.Thread(target=self.call_backend, args=(message,), daemon=True).start()

    def call_backend(self, message):
        try:
            body = json.dumps({"message": message}).encode("utf-8")
            request = Request(self.api_base + "/chat", data=body,
                              headers={"Content-Type": "application/json"}, method="POST")
            with urlopen(request, timeout=35) as response:
                data = json.loads(response.read().decode("utf-8"))
            answer = data.get("message", "The service returned an empty response.")
            mode = data.get("status", "online")
            self.root.after(0, lambda: self.finish_reply(answer, mode))
        except (URLError, HTTPError, TimeoutError, ValueError, OSError) as exc:
            fallback = ("The local API is unavailable, so I remain in offline mode. "
                        "I can still handle greetings, help, time, date, arithmetic and timers. "
                        "Even a highly capable assistant occasionally meets a router with commitment issues.")
            self.root.after(0, lambda: self.finish_reply(fallback, "offline"))
        except Exception:
            self.root.after(0, lambda: self.finish_reply("An unexpected local error occurred. No system command was executed.", "offline"))

    def finish_reply(self, answer, mode):
        self.busy = False
        self.status.configure(text="● " + ("ONLINE AI" if mode == "completed" else "LOCAL SYSTEM"),
                              fg=CYAN)
        self.reply(answer, use_fish=(mode == "completed"))

    def reply(self, answer, use_fish=False):
        self.add_line("J.A.R.V.I.S.", answer, "jarvis")
        self.speak(answer, use_fish=use_fish)

    def speak(self, text, use_fish=False):
        safe_text = text[:1800]
        if use_fish:
            def fish_audio():
                audio_path = None
                alias = "jarvis_voice"
                try:
                    body = json.dumps({"text": safe_text}).encode("utf-8")
                    request = Request(self.api_base + "/voice/speech", data=body,
                                      headers={"Content-Type": "application/json"}, method="POST")
                    with urlopen(request, timeout=50) as response:
                        audio_bytes = response.read()
                    if not audio_bytes:
                        raise ValueError("Empty Fish Audio response")
                    handle = tempfile.NamedTemporaryFile(prefix="jarvis-", suffix=".mp3", delete=False)
                    audio_path = handle.name
                    with handle:
                        handle.write(audio_bytes)
                    winmm = ctypes.windll.winmm
                    command = f'open "{audio_path}" type mpegvideo alias {alias}'
                    if winmm.mciSendStringW(command, None, 0, None) != 0:
                        raise RuntimeError("Windows could not open the generated MP3")
                    try:
                        if winmm.mciSendStringW(f"play {alias} wait", None, 0, None) != 0:
                            raise RuntimeError("Windows could not play the generated MP3")
                    finally:
                        winmm.mciSendStringW(f"close {alias}", None, 0, None)
                except Exception:
                    if audio_path:
                        try:
                            os.unlink(audio_path)
                        except OSError:
                            pass
                    self.speak_sapi(safe_text)
                    return
                finally:
                    if audio_path:
                        try:
                            os.unlink(audio_path)
                        except OSError:
                            pass
            threading.Thread(target=fish_audio, daemon=True).start()
            return
        self.speak_sapi(safe_text)

    def speak_sapi(self, safe_text):
        # Built-in Windows UK English speech is the offline fallback; no credentials or shell text interpolation.
        script = (
            "Add-Type -AssemblyName System.Speech; "
            "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            "$s.SelectVoiceByHints([System.Speech.Synthesis.VoiceGender]::NotSet,"
            "[System.Speech.Synthesis.VoiceAge]::NotSet,0,[Globalization.CultureInfo]::GetCultureInfo('en-GB')); "
            "$s.Speak([Console]::In.ReadToEnd())"
        )
        def run():
            try:
                subprocess.run(["powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script],
                               input=safe_text, text=True, stdout=subprocess.DEVNULL,
                               stderr=subprocess.DEVNULL, timeout=30, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            except (OSError, subprocess.SubprocessError):
                pass
        threading.Thread(target=run, daemon=True).start()

    def listen(self):
        self.status.configure(text="● LISTENING", fg="#ffcc66")
        script = (
            "Add-Type -AssemblyName System.Speech; "
            "$r=New-Object System.Speech.Recognition.SpeechRecognitionEngine("
            "[Globalization.CultureInfo]::GetCultureInfo('en-GB')); "
            "$r.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar)); "
            "$r.SetInputToDefaultAudioDevice(); "
            "$x=$r.Recognize([TimeSpan]::FromSeconds(8)); "
            "if($x){[Console]::Write($x.Text)}"
        )
        def run():
            try:
                result = subprocess.run(["powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script],
                                        capture_output=True, text=True, timeout=14,
                                        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
                spoken = result.stdout.strip()
                self.root.after(0, lambda: self.accept_speech(spoken))
            except (OSError, subprocess.SubprocessError):
                self.root.after(0, lambda: self.accept_speech(""))
        threading.Thread(target=run, daemon=True).start()

    def accept_speech(self, spoken):
        self.status.configure(text="● LOCAL SYSTEM", fg=CYAN)
        if spoken:
            self.entry.delete(0, "end")
            self.entry.insert(0, spoken)
            self.send_message()
        else:
            self.add_line("SYSTEM", "No speech was recognised. Check your microphone and Windows speech-language settings.", "system")

    def start_timer(self, seconds, label):
        if self.timer_job:
            self.root.after_cancel(self.timer_job)
        self.timer_end = time.monotonic() + seconds
        self.timer_label = label
        self.timer_name.configure(text=label)
        self.tick_timer()

    def tick_timer(self):
        remaining = max(0, int(self.timer_end - time.monotonic() + 0.999))
        self.timer_display.configure(text=format_duration(remaining))
        if remaining:
            self.timer_job = self.root.after(250, self.tick_timer)
        else:
            self.timer_job = None
            self.timer_name.configure(text="Timer complete")
            self.root.bell()
            self.add_line("J.A.R.V.I.S.", f"Your timer, {self.timer_label}, has finished.", "jarvis")

    def refresh_api_status(self):
        def check():
            try:
                with urlopen(self.api_base + "/health", timeout=3) as response:
                    data = json.loads(response.read().decode("utf-8"))
                self.root.after(0, lambda: self.status.configure(text="● API CONNECTED", fg=CYAN))
            except Exception:
                self.root.after(0, lambda: self.status.configure(text="● LOCAL / OFFLINE", fg=MUTED))
        threading.Thread(target=check, daemon=True).start()

    def api_settings(self):
        value = tk.simpledialog.askstring("J.A.R.V.I.S. API", "Local API base URL:",
                                          initialvalue=self.api_base, parent=self.root)
        if value and value.strip().startswith(("http://127.0.0.1", "http://localhost", "https://")):
            self.api_base = value.strip().rstrip("/")
            self.save_api_base()
            self.refresh_api_status()
        elif value:
            messagebox.showwarning("Local-first security", "Use localhost for this development build. Remote PC/phone pairing is not implemented yet.")

    def close(self):
        if self.timer_job:
            self.root.after_cancel(self.timer_job)
        self.home_guardian.stop()
        self.root.destroy()


def main():
    root = tk.Tk()
    app = JarvisDesktop(root)
    root.mainloop()


if __name__ == "__main__":
    import tkinter.simpledialog
    main()
