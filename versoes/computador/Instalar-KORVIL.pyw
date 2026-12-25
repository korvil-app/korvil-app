# -*- coding: utf-8 -*-
"""
Instalador KORVIL V88 (Windows) - clique duplo neste arquivo.
Janela GRANDE primeiro: botao Instalar, barra de progresso, confirmacao
"INSTALADO" com atalho na Area de Trabalho e Menu Iniciar (icone corvo).
Nada instala escondido e nada abre so as bordas: instalar e visivel,
passo a passo, e no fim abre o aplicativo KORVIL completo.
Depois de instalado, o app se atualiza sozinho pelo GitHub
(versoes/computador), sem baixar de novo.
"""
import base64
import os
import shutil
import subprocess
import sys
import threading
import urllib.request
from pathlib import Path

ORIGEM = Path(__file__).resolve().parent
DESTINO = Path(os.environ.get("LOCALAPPDATA", str(Path.home()))) / "KORVIL"
BASE_REPO = "https://korvil-app.github.io/korvil-app/versoes/computador/"
ARQUIVOS = ["korvil-kai-pc.pyw", "Espelhar-Celular-KORVIL.pyw", "Espelhar-Celular-REAL-KORVIL.pyw", "korvil.ico", "korvil.png", "korvil-bola.png"]
INDEX_URL = "https://korvil-app.github.io/korvil-app/app/index.html"  # V88: index unico igual APK


def pythonw():
    exe = Path(sys.executable)
    if exe.name.lower() == "python.exe" and (exe.parent / "pythonw.exe").exists():
        exe = exe.parent / "pythonw.exe"
    return exe


def pasta_area_trabalho():
    try:
        r = subprocess.run(
            ["powershell", "-NoProfile", "-Command",
             "[Environment]::GetFolderPath('Desktop')"],
            capture_output=True, text=True, timeout=15,
            creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        p = Path(r.stdout.strip())
        if str(p):
            return p
    except Exception:
        pass
    return Path.home() / "Desktop"


def criar_atalho(destino_lnk, alvo, ico, descricao="KORVIL", args="--app"):
    destino_lnk.parent.mkdir(parents=True, exist_ok=True)
    ps = ("$s=(New-Object -ComObject WScript.Shell).CreateShortcut('%s');"
          "$s.TargetPath='%s';$s.Arguments='\"%s\" %s';"
          "$s.WorkingDirectory='%s';$s.IconLocation='%s';"
          "$s.Description='%s';$s.Save()"
          % (destino_lnk, pythonw(), alvo, args, DESTINO, ico, descricao))
    subprocess.run(["powershell", "-NoProfile", "-Command", ps], timeout=20,
                   creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    return destino_lnk.exists()


def baixar(nome):
    """Reserva: se o arquivo nao veio no zip, baixa do repositorio."""
    if nome.endswith(".pyw"):
        url, b64 = BASE_REPO + nome, False
    else:
        url, b64 = BASE_REPO + nome + ".b64", True
    with urllib.request.urlopen(url, timeout=30) as r:
        dados = r.read()
    if b64:
        dados = base64.b64decode(dados)
    (DESTINO / nome).write_bytes(dados)


def instalar(avisar):
    """avisar(percentual, texto). Levanta excecao se algo falhar."""
    avisar(5, "Preparando a pasta do KORVIL...")
    DESTINO.mkdir(parents=True, exist_ok=True)
    for i, nome in enumerate(ARQUIVOS):
        avisar(15 + i * 15, "Copiando %s..." % nome)
        f = ORIGEM / nome
        if f.exists() and f.resolve() != (DESTINO / nome).resolve():
            shutil.copy2(f, DESTINO / nome)
        elif not (DESTINO / nome).exists() and nome.startswith("korvil"):
            baixar(nome)
    # guarda o proprio instalador junto, para reinstalar sem baixar
    try:
        shutil.copy2(Path(__file__).resolve(), DESTINO / "Instalar-KORVIL.pyw")
    except Exception:
        pass
    alvo = DESTINO / "korvil-kai-pc.pyw"
    ico = DESTINO / "korvil.ico"
    if not alvo.exists():
        raise RuntimeError("O programa korvil-kai-pc.pyw nao foi copiado.")
    avisar(80, "Criando atalho KORVIL na Area de Trabalho...")
    ok_desktop = criar_atalho(pasta_area_trabalho() / "KORVIL.lnk", alvo, ico)
    avisar(90, "Criando atalho KORVIL no Menu Iniciar...")
    menu = (Path(os.environ.get("APPDATA", str(Path.home())))
            / "Microsoft/Windows/Start Menu/Programs/KORVIL.lnk")
    ok_menu = criar_atalho(menu, alvo, ico)
    # iniciar com o Windows (sem admin)
    try:
        startup = (Path(os.environ.get("APPDATA", str(Path.home())))
                   / "Microsoft/Windows/Start Menu/Programs/Startup")
        criar_atalho(startup / "KORVIL.lnk", alvo, ico)
    except Exception:
        pass
    # V88: atalhos simples Widget Kai (superior direito) + Configuracoes
    try:
        criar_atalho(pasta_area_trabalho() / "Widget Kai KORVIL.lnk", alvo, ico,
                     "Widget Kai KORVIL - evolucao e tarefas em tempo real", "--widget")
        criar_atalho(pasta_area_trabalho() / "Configuracoes KORVIL.lnk", alvo, ico,
                     "Configuracoes KORVIL/Kai", "--configuracoes")
    except Exception:
        pass
    avisar(100, "Pronto!")
    return ok_desktop, ok_menu


def abrir_app():
    alvo = DESTINO / "korvil-kai-pc.pyw"
    subprocess.Popen([str(pythonw()), str(alvo), "--app"],
                     cwd=str(DESTINO))


def janela():
    import tkinter as tk
    from tkinter import ttk

    r = tk.Tk()
    r.title("Instalar KORVIL")
    r.configure(bg="#050b14")
    r.geometry("900x640")
    r.minsize(760, 560)
    r.attributes("-topmost", True)
    r.after(400, lambda: r.attributes("-topmost", False))
    # centraliza
    r.update_idletasks()
    x = (r.winfo_screenwidth() - 900) // 2
    y = max(0, (r.winfo_screenheight() - 640) // 2)
    r.geometry("900x640+%d+%d" % (x, y))
    ico = ORIGEM / "korvil.ico"
    if ico.exists():
        try:
            r.iconbitmap(str(ico))
        except Exception:
            pass

    topo = tk.Frame(r, bg="#0b0018")
    topo.pack(fill="x")
    img = None
    png = ORIGEM / "korvil.png"
    if png.exists():
        try:
            img = tk.PhotoImage(file=str(png))
            fator = max(1, img.width() // 110)
            if fator > 1:
                img = img.subsample(fator, fator)
            tk.Label(topo, image=img, bg="#0b0018").pack(side="left", padx=18, pady=10)
        except Exception:
            img = None
    tk.Label(topo, text="Instalar KORVIL", bg="#0b0018", fg="#00f5d4",
             font=("Segoe UI", 34, "bold")).pack(side="left", padx=6, pady=18)
    tk.Label(topo, text="V88", bg="#0b0018", fg="#b79cff",
             font=("Segoe UI", 16, "bold")).pack(side="left", pady=26)

    corpo = tk.Frame(r, bg="#050b14")
    corpo.pack(fill="both", expand=True, padx=36, pady=18)
    tk.Label(corpo,
             text="Clique no botao grande abaixo. O KORVIL instala de verdade:\n"
                  "• aplicativo KORVIL (nome/icone KORVIL, nao Kai): abre o index unico igual ao APK\n"
                  "• CEL/PC: PC original; CEL espelho real do celular, senha uma vez pra sempre\n"
                  "• sem animacao/menu duplicado do PC: so a do index/celular\n"
                  "• atalho KORVIL com icone do corvo na Area de Trabalho\n"
                  "• atalho KORVIL no Menu Iniciar e iniciar com o Windows\n"
                  "• widget do Kai no canto superior direito da area de trabalho (evolucao/tarefas tempo real)\n"
                  "• configuracoes KORVIL/Kai configuraveis de verdade no PC\n"
                  "• depois ele se atualiza sozinho pelo GitHub, sem baixar de novo",
             bg="#050b14", fg="#f2ecff", font=("Segoe UI", 15),
             justify="left").pack(anchor="w", pady=(4, 18))

    barra = ttk.Progressbar(corpo, maximum=100, length=800)
    barra.pack(fill="x", pady=(6, 8))
    status = tk.Label(corpo, text="Pronto para instalar.",
                      bg="#050b14", fg="#00f5d4", font=("Segoe UI", 14, "bold"))
    status.pack(anchor="w", pady=(0, 16))

    botoes = tk.Frame(corpo, bg="#050b14")
    botoes.pack(fill="x")

    def avisar(pct, texto):
        r.after(0, lambda: (barra.configure(value=pct),
                            status.configure(text=texto, fg="#00f5d4")))

    def sucesso(ok_desktop, ok_menu):
        barra.configure(value=100)
        onde = []
        if ok_desktop:
            onde.append("Area de Trabalho")
        if ok_menu:
            onde.append("Menu Iniciar")
        status.configure(
            text="✅ INSTALADO! Atalho KORVIL criado: %s.\n"
                 "Clique no atalho KORVIL (icone do corvo) para abrir o aplicativo."
                 % (" e ".join(onde) if onde else "pasta do KORVIL"),
            fg="#00f5d4", font=("Segoe UI", 16, "bold"))
        btn_instalar.configure(text="✅ INSTALADO", state="disabled", bg="#063b3b")
        btn_abrir.pack(fill="x", pady=(12, 0))
        btn_fechar.pack(fill="x", pady=(8, 0))
        r.lift(); r.focus_force()

    def erro(e):
        barra.configure(value=0)
        status.configure(text="❌ Nao instalou: %s\nConfira a internet e clique Instalar de novo." % e,
                         fg="#ff7b7b", font=("Segoe UI", 14, "bold"))
        btn_instalar.configure(state="normal", text="⬇  INSTALAR KORVIL AGORA")

    def comecar():
        btn_instalar.configure(state="disabled", text="Instalando...")
        def trabalho():
            try:
                ok_d, ok_m = instalar(avisar)
                r.after(0, lambda: sucesso(ok_d, ok_m))
            except Exception as e:
                r.after(0, lambda: erro(e))
        threading.Thread(target=trabalho, daemon=True).start()

    btn_instalar = tk.Button(
        botoes, text="⬇  INSTALAR KORVIL AGORA", command=comecar,
        bg="#762ed0", fg="white", activebackground="#8b3dff",
        relief="flat", font=("Segoe UI", 20, "bold"), pady=18, cursor="hand2")
    btn_instalar.pack(fill="x")
    btn_abrir = tk.Button(
        botoes, text="▶  Abrir o aplicativo KORVIL agora",
        command=lambda: (abrir_app(), r.destroy()),
        bg="#00b39b", fg="white", relief="flat",
        font=("Segoe UI", 16, "bold"), pady=14, cursor="hand2")
    btn_fechar = tk.Button(
        botoes, text="Fechar", command=r.destroy,
        bg="#1a0533", fg="#e8e0ff", relief="flat",
        font=("Segoe UI", 13), pady=8, cursor="hand2")
    r.mainloop()


if __name__ == "__main__":
    try:
        janela()
    except Exception:
        # sem janela (tkinter quebrado): instala e abre mesmo assim
        instalar(lambda pct, texto: None)
        abrir_app()
