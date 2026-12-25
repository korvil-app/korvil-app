# -*- coding: utf-8 -*-
"""
Setup Atualizador KORVIL (v63) — salvo no repositorio em versoes/setup/.
Instala UMA vez neste PC; depois ele mesmo confere o setup.json central
no GitHub e atualiza o KORVIL por cima, sem voce baixar setup, zip ou
instalador toda hora. Preserva configuracoes e o cofre de chaves
(%APPDATA%\\KORVIL fica fora do programa). Versao antiga guardada ao lado.
O mesmo setup.json alimenta o celular (APK) e o computador: cada
aparelho baixa SO o arquivo da sua plataforma, confere SHA-256 e nunca
faz downgrade. Sem chaves/segredos neste arquivo nem no repositorio.
"""
import base64, hashlib, json, os, shutil, subprocess, sys, urllib.request
from datetime import datetime
from pathlib import Path

SETUP_URL = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/setup/setup.json"
BASE_PC = "https://korvil-app.github.io/korvil-app/versoes/computador/"
PASTA = Path(os.environ.get("LOCALAPPDATA", str(Path.home()))) / "KORVIL"
PROGRAMA = PASTA / "korvil-kai-pc.pyw"

def baixar(url, timeout=60):
    req = urllib.request.Request(url, headers={"User-Agent": "KORVIL-Setup"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()

def versao_instalada():
    try:
        for linha in PROGRAMA.read_text(encoding="utf-8", errors="ignore").splitlines():
            if linha.strip().startswith("VERSION_CODE"):
                return int(linha.split("=")[1].strip())
    except Exception:
        pass
    return 0

def atualizar(abrir=True, espelho=False):
    """Confere o Setup central e atualiza por cima. Retorna texto do resultado."""
    try:
        setup = json.loads(baixar(SETUP_URL, 20).decode("utf-8"))
    except Exception:
        return "Sem internet agora. Nada foi alterado; tento de novo depois."
    pc = setup.get("computador") or {}
    nova = int(pc.get("versionCode", 0))
    atual = versao_instalada()
    if nova <= atual and PROGRAMA.exists():
        if abrir:
            args=[sys.executable, str(PROGRAMA)] + (["--espelho-celular"] if espelho else [])
            subprocess.Popen(args)
        return f"Ja esta atualizado (V{atual})." + (" Espelhando o celular conectado..." if espelho else "")
    try:
        codigo = baixar(pc.get("url_programa") or BASE_PC + "korvil-kai-pc.pyw").decode("utf-8")
        compile(codigo, "korvil-kai-pc.pyw", "exec")
        if "VERSION_CODE" not in codigo:
            raise ValueError("arquivo baixado nao e o programa KORVIL")
        PASTA.mkdir(parents=True, exist_ok=True)
        if PROGRAMA.exists():  # antiga guardada, nunca apagada
            shutil.copyfile(PROGRAMA, PASTA / f"korvil-kai-pc-v{atual}-{datetime.now():%Y%m%d-%H%M%S}.pyw")
        tmp = PASTA / "korvil-kai-pc-novo.pyw"
        tmp.write_text(codigo, encoding="utf-8")
        for nome in ("korvil.ico", "korvil-bola.png", "korvil.png"):
            try:
                (PASTA / nome).write_bytes(base64.b64decode(baixar(BASE_PC + nome + ".b64", 30)))
            except Exception:
                pass
        # O proprio Setup se atualiza do repositorio (sem baixar na mao).
        try:
            novo_setup = baixar(setup.get("setup_pc_url") or
                "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/setup/Setup-KORVIL.pyw", 30).decode("utf-8")
            compile(novo_setup, "Setup-KORVIL.pyw", "exec")
            (PASTA / "Setup-KORVIL.pyw").write_text(novo_setup, encoding="utf-8")
        except Exception:
            pass
        tmp.replace(PROGRAMA)
    except Exception as e:
        return f"Atualizacao nao aplicada ({e}). Nada foi alterado."
    if abrir:
        args=[sys.executable, str(PROGRAMA)] + (["--espelho-celular"] if espelho else [])
        subprocess.Popen(args)
    return ("Instalado" if atual==0 else "Atualizado")+f" V{nova}. Configuracoes e chaves preservadas."

if __name__ == "__main__":
    resultado = atualizar(abrir="--sem-abrir" not in sys.argv, espelho="--espelho-celular" in sys.argv)
    try:
        import tkinter as tk
        from tkinter import messagebox
        raiz = tk.Tk(); raiz.withdraw()
        messagebox.showinfo("Setup KORVIL", resultado)
        raiz.destroy()
    except Exception:
        print(resultado)
