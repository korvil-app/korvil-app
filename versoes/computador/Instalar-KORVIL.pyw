# Instalador KORVIL v46 (Windows) - clique duplo, sem .bat.
# Copia o app para %LOCALAPPDATA%\KORVIL, cria atalho KORVIL (icone corvo)
# na Area de Trabalho e no Menu Iniciar, e abre a janela completa.
import os, shutil, subprocess, sys
from pathlib import Path
origem = Path(__file__).resolve().parent
destino = Path(os.environ.get("LOCALAPPDATA", str(Path.home()))) / "KORVIL"
destino.mkdir(parents=True, exist_ok=True)
for nome in ("korvil-kai-pc.pyw", "korvil.ico", "korvil.png", "korvil-bola.png", "README.md"):
    f = origem / nome
    if f.exists(): shutil.copy2(f, destino / nome)
exe = Path(sys.executable)
if exe.name.lower() == "python.exe" and (exe.parent / "pythonw.exe").exists():
    exe = exe.parent / "pythonw.exe"
alvo = destino / "korvil-kai-pc.pyw"; ico = destino / "korvil.ico"
for d in (Path.home() / "Desktop" / "KORVIL.lnk",
          Path(os.environ.get("APPDATA", "")) / "Microsoft/Windows/Start Menu/Programs/KORVIL.lnk"):
    d.parent.mkdir(parents=True, exist_ok=True)
    ps = (f"$s=(New-Object -ComObject WScript.Shell).CreateShortcut('{d}');"
          f"$s.TargetPath='{exe}';$s.Arguments='\"{alvo}\" --app';"
          f"$s.WorkingDirectory='{destino}';$s.IconLocation='{ico}';"
          f"$s.Description='KORVIL - Kai';$s.Save()")
    subprocess.run(["powershell", "-NoProfile", "-Command", ps], timeout=20,
                   creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
try:
    import tkinter as tk
    r = tk.Tk(); r.title("KORVIL instalado"); r.configure(bg="#050b14"); r.geometry("520x260")
    try: r.iconbitmap(str(ico))
    except Exception: pass
    tk.Label(r, text="✅ KORVIL instalado!", bg="#050b14", fg="#00f5d4",
             font=("Segoe UI", 20, "bold")).pack(pady=(28, 8))
    tk.Label(r, text="Atalho KORVIL criado na Área de Trabalho e no Menu Iniciar.\nClicar nele abre a janela completa do aplicativo.",
             bg="#050b14", fg="white", font=("Segoe UI", 12)).pack(pady=8)
    tk.Button(r, text="Abrir KORVIL agora", bg="#762ed0", fg="white", relief="flat",
              font=("Segoe UI", 13, "bold"), pady=10,
              command=lambda: (subprocess.Popen([str(exe), str(alvo), "--app"]), r.destroy())).pack(fill="x", padx=30, pady=14)
    r.mainloop()
except Exception:
    subprocess.Popen([str(exe), str(alvo), "--app"])
