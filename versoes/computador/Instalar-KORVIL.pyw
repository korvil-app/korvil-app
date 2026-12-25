# -*- coding: utf-8 -*-
"""
Instalador KORVIL V94 (10.3-korvil, Windows) - vem no pacote do
setup (botao Computador); atualiza POR CIMA da versao anterior,
sem desinstalar e sem baixar programa/arquivo solto: copia so os
arquivos deste pacote. Configuracoes, cofre de chaves e conversa
ficam em %APPDATA%/KORVIL (fora da pasta do programa) e sao
preservados intactos.
Forma certa ao abrir: widget "K-A.I — Evoluções" no superior
direito (sem barras), icone circular do Kai no direito inferior
(clique abre a mesma caixa de chat do celular), bordas neon
azuis so com o aplicativo aberto. Icone KORVIL com logo original
na Area de Trabalho abre o index original unico. Depois de
instalado, o auto-update e pelo manifesto do setup
(versoes/atualizacao.json), sem baixar solto.
"""
import os
import shutil
import subprocess
import sys
import threading
from pathlib import Path

ORIGEM = Path(__file__).resolve().parent
DESTINO = Path(os.environ.get("LOCALAPPDATA", str(Path.home()))) / "KORVIL"
ARQUIVOS = ["korvil-kai-pc.pyw", "Espelhar-Celular-KORVIL.pyw", "Espelhar-Celular-REAL-KORVIL.pyw", "korvil.ico", "korvil.png", "korvil-bola.png"]
INDEX_URL = "https://korvil-app.github.io/korvil-app/app/index.html"  # index original unico, igual APK
VERSAO = "V94 (10.3-korvil)"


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
    esc = lambda p: str(p).replace("'", "''")
    ps = ("$s=(New-Object -ComObject WScript.Shell).CreateShortcut('%s');"
          "$s.TargetPath='%s';$s.Arguments='\"%s\" %s';"
          "$s.WorkingDirectory='%s';"
          % (esc(destino_lnk), esc(pythonw()), esc(alvo), args, esc(DESTINO)))
    if Path(ico).exists():  # logo original do pacote
        ps += "$s.IconLocation='%s';" % esc(ico)
    ps += "$s.Description='%s';$s.Save()" % esc(descricao)
    subprocess.run(["powershell", "-NoProfile", "-Command", ps], timeout=20,
                   creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    return destino_lnk.exists()


def instalar(avisar):
    """avisar(percentual, texto). Copia so o pacote local, por cima.
    Nao toca em %APPDATA%/KORVIL (config/cofre/conversa).
    Retorna (ok_desktop, ok_menu, faltando)."""
    avisar(5, "Preparando a pasta do KORVIL...")
    DESTINO.mkdir(parents=True, exist_ok=True)
    faltando = []
    for i, nome in enumerate(ARQUIVOS):
        avisar(15 + i * 11, "Copiando %s..." % nome)
        f = ORIGEM / nome
        if f.exists() and f.resolve() != (DESTINO / nome).resolve():
            shutil.copy2(f, DESTINO / nome)
        elif not (DESTINO / nome).exists():
            faltando.append(nome)  # nao baixa solto; avisa no fim
    obrigatorios = [n for n in faltando if n.endswith(".pyw")]
    if obrigatorios:
        raise RuntimeError(
            "pacote incompleto (faltou %s); baixe de novo pelo setup, "
            "botao Computador" % ", ".join(obrigatorios))
    # guarda o proprio instalador junto, para reinstalar sem baixar
    try:
        if Path(__file__).resolve() != (DESTINO / "Instalar-KORVIL.pyw").resolve():
            shutil.copy2(Path(__file__).resolve(), DESTINO / "Instalar-KORVIL.pyw")
    except Exception:
        pass
    alvo = DESTINO / "korvil-kai-pc.pyw"
    ico = DESTINO / "korvil.ico"
    avisar(80, "Criando icone KORVIL na Area de Trabalho...")
    ok_desktop = criar_atalho(pasta_area_trabalho() / "KORVIL.lnk", alvo, ico)
    avisar(90, "Criando atalho KORVIL no Menu Iniciar...")
    menu = (Path(os.environ.get("APPDATA", str(Path.home())))
            / "Microsoft/Windows/Start Menu/Programs/KORVIL.lnk")
    ok_menu = criar_atalho(menu, alvo, ico)
    # iniciar com o Windows (sem admin): forma certa ao ligar
    try:
        startup = (Path(os.environ.get("APPDATA", str(Path.home())))
                   / "Microsoft/Windows/Start Menu/Programs/Startup")
        criar_atalho(startup / "KORVIL.lnk", alvo, ico, args="")
    except Exception:
        pass
    # Sem atalhos extras na Area de Trabalho: so o icone KORVIL.
    # Widget/icone do Kai/bordas abrem com o aplicativo.
    avisar(100, "Pronto!")
    return ok_desktop, ok_menu, faltando


def abrir_app():
    alvo = DESTINO / "korvil-kai-pc.pyw"
    subprocess.Popen([str(pythonw()), str(alvo), "--app"],
                     cwd=str(DESTINO))


def janela():
    import tkinter as tk
    from tkinter import ttk

    r = tk.Tk()
    r.title("Instalar KORVIL " + VERSAO)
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
    tk.Label(topo, text=VERSAO, bg="#0b0018", fg="#b79cff",
             font=("Segoe UI", 16, "bold")).pack(side="left", pady=26)

    corpo = tk.Frame(r, bg="#050b14")
    corpo.pack(fill="both", expand=True, padx=36, pady=18)
    tk.Label(corpo,
             text="Clique no botao grande abaixo. O KORVIL instala/atualiza por cima,\n"
                  "sem desinstalar e sem baixar programa solto:\n"
                  "• icone KORVIL (logo original) na Area de Trabalho: abre o index original\n"
                  "• widget K-A.I — Evoluções no superior direito, sem barras\n"
                  "• icone circular do Kai no direito inferior: clique abre o chat do celular\n"
                  "• bordas neon azuis so com o aplicativo aberto; X do chat fecha tudo\n"
                  "• arrastar so o icone do Kai ate o X inferior fecha so o icone\n"
                  "• CEL/PC: PC original; CEL espelho real do celular, senha uma vez\n"
                  "• configuracoes, cofre de chaves e conversa preservados\n"
                  "• auto-update pelo setup (atualizacao.json), celular e PC juntos",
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

    def sucesso(ok_desktop, ok_menu, faltando=()):
        barra.configure(value=100)
        onde = []
        if ok_desktop:
            onde.append("Area de Trabalho")
        if ok_menu:
            onde.append("Menu Iniciar")
        aviso = ("\n⚠ Sem %s no pacote: o icone pode ficar generico; "
                 "atualize pelo setup." % ", ".join(faltando)) if faltando else ""
        status.configure(
            text="✅ INSTALADO %s! Icone KORVIL criado: %s.\n"
                 "Clique no icone KORVIL para abrir o index; widget, icone do "
                 "Kai e bordas aparecem com o aplicativo.%s"
                 % (VERSAO, " e ".join(onde) if onde else "pasta do KORVIL", aviso),
            fg="#00f5d4", font=("Segoe UI", 16, "bold"))
        btn_instalar.configure(text="✅ INSTALADO", state="disabled", bg="#063b3b")
        btn_abrir.pack(fill="x", pady=(12, 0))
        btn_fechar.pack(fill="x", pady=(8, 0))
        r.lift(); r.focus_force()

    def erro(e):
        barra.configure(value=0)
        status.configure(text="❌ Nao instalou: %s\nBaixe o pacote de novo pelo setup (botao Computador) e clique Instalar." % e,
                         fg="#ff7b7b", font=("Segoe UI", 14, "bold"))
        btn_instalar.configure(state="normal", text="⬇  INSTALAR KORVIL AGORA")

    def comecar():
        btn_instalar.configure(state="disabled", text="Instalando...")
        def trabalho():
            try:
                ok_d, ok_m, faltando = instalar(avisar)
                r.after(0, lambda: sucesso(ok_d, ok_m, faltando))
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
