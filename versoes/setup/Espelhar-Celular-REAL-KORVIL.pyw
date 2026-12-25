#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""KORVIL V81 - ESPELHO REAL do celular no PC, tela do celular APAGADA.

Visualizador real (nao e gravacao nem visual falso): usa ADB por Wi-Fi +
scrcpy oficial com --turn-screen-off. O PC mostra a tela nativa real do
celular e mexer aqui (mouse/teclado) faz real no celular, com a tela
fisica dele desligada/normal. So mostra no celular se desbloquear pelo
PC (Alt+P liga a tela, teclado digita o PIN) ou desbloqueio fisico.

Sem instalar: este arquivo e portatil. Na primeira vez ele baixa o
scrcpy oficial (Genymobile/scrcpy, que ja traz o adb) pra uma pasta
portatil em %LOCALAPPDATA%\\KORVIL\\scrcpy - sem instalador, sem atalho,
sem iniciar com o Windows, sem abrir sozinho. Fechou, acabou.

Passo unico no celular (1 vez, fica pareado/salvo): ligar Depuracao
Wi-Fi e parear com codigo. Depois e so abrir e ESPELHAR REAL.
Mesmo Wi-Fi nos dois. Sem root.
"""
import json, os, re, shutil, subprocess, sys, threading, urllib.request, zipfile
import tkinter as tk
from tkinter import messagebox

VERSAO = 81
API_SCRCPY = "https://api.github.com/repos/Genymobile/scrcpy/releases/latest"

def pasta_portatil():
    base = os.environ.get("LOCALAPPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "scrcpy")

def caminho_salvo():
    base = os.environ.get("APPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "espelho-real.json")

def ler_salvo():
    try:
        with open(caminho_salvo(), encoding="utf-8") as f: return json.load(f)
    except Exception: return {}

def salvar(ip, porta):
    try:
        os.makedirs(os.path.dirname(caminho_salvo()), exist_ok=True)
        with open(caminho_salvo(), "w", encoding="utf-8") as f:
            json.dump({"ip": ip, "porta": porta, "versao": VERSAO}, f)
    except Exception: pass

def achar_ferramentas():
    """Procura scrcpy.exe+adb.exe: junto deste arquivo, pasta portatil, PATH."""
    aqui = os.path.dirname(os.path.abspath(__file__)) if "__file__" in globals() else os.getcwd()
    candidatos = [aqui, os.path.join(aqui, "scrcpy"), pasta_portatil()]
    if os.path.isdir(pasta_portatil()):
        for nome in os.listdir(pasta_portatil()):
            candidatos.append(os.path.join(pasta_portatil(), nome))
    for pasta in candidatos:
        s = os.path.join(pasta, "scrcpy.exe"); a = os.path.join(pasta, "adb.exe")
        if os.path.isfile(s) and os.path.isfile(a): return s, a
    s, a = shutil.which("scrcpy"), shutil.which("adb")
    if s and a: return s, a
    return None, None

def baixar_scrcpy(log):
    """Baixa o scrcpy oficial Windows (portatil) do GitHub. Sem instalar."""
    log("Baixando espelho real oficial (scrcpy) — só na primeira vez…")
    req = urllib.request.Request(API_SCRCPY, headers={"User-Agent": "KORVIL-V81"})
    with urllib.request.urlopen(req, timeout=60) as r:
        rel = json.load(r)
    asset = None
    for a in rel.get("assets", []):
        n = a.get("name", "")
        if n.startswith("scrcpy-win64") and n.endswith(".zip"): asset = a; break
    if not asset: raise RuntimeError("nao achei o scrcpy Windows oficial")
    destino = pasta_portatil(); os.makedirs(destino, exist_ok=True)
    zip_path = os.path.join(destino, asset["name"])
    log("Baixando " + asset["name"] + " …")
    urllib.request.urlretrieve(asset["browser_download_url"], zip_path)
    with zipfile.ZipFile(zip_path) as z: z.extractall(destino)
    try: os.remove(zip_path)
    except Exception: pass
    s, a = achar_ferramentas()
    if not s: raise RuntimeError("baixou mas nao achei scrcpy.exe/adb.exe")
    log("Pronto: espelho real baixado (portátil, sem instalar).")
    return s, a

def rodar(cmd, entrada=None, timeout=60):
    flags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
    p = subprocess.run(cmd, input=entrada, capture_output=True, text=True,
                       timeout=timeout, creationflags=flags)
    return p.returncode, (p.stdout or "") + (p.stderr or "")

def parse_mdns(texto):
    """adb mdns services -> [(ip, porta)] de _adb-tls-connect."""
    achados = []
    for linha in texto.splitlines():
        if "_adb-tls-connect" in linha:
            m = re.search(r"(\d+\.\d+\.\d+\.\d+):(\d+)", linha)
            if m: achados.append((m.group(1), m.group(2)))
    return achados

class App:
    def __init__(self, raiz):
        self.raiz = raiz; raiz.title("KORVIL — Espelho REAL do celular")
        raiz.configure(bg="#050b14"); raiz.geometry("560x640")
        salvo = ler_salvo()
        def rot(txt, tam=12, cor="#9beaff"):
            tk.Label(raiz, text=txt, bg="#050b14", fg=cor,
                     font=("Segoe UI", tam, "bold"), wraplength=520,
                     justify="left").pack(anchor="w", padx=16, pady=(8, 2))
        def campo(valor=""):
            e = tk.Entry(raiz, font=("Segoe UI", 15)); e.insert(0, valor)
            e.pack(fill="x", padx=16, pady=2); return e
        rot("📱💻 ESPELHO REAL — celular apagado, PC mexendo", 17, "#22e6ff")
        rot("Visualizador real do seu celular. Mexer aqui faz real lá, "
            "com a tela do celular desligada. Só mostra lá se desbloquear "
            "pelo PC (Alt+P + PIN) ou no botão físico.", 11, "#e8fbff")
        rot("1) IP do celular (ex.: 192.168.0.10)")
        self.ip = campo(salvo.get("ip", ""))
        rot("2) Porta de CONECTAR (a de cima, na tela Depuração Wi-Fi)")
        self.porta = campo(salvo.get("porta", ""))
        rot("3) Só na 1ª vez — porta + código de PAREAR (Parear com código)")
        linha = tk.Frame(raiz, bg="#050b14"); linha.pack(fill="x", padx=16)
        self.porta_parear = tk.Entry(linha, font=("Segoe UI", 15), width=12)
        self.porta_parear.pack(side="left", padx=(0, 8))
        self.codigo = tk.Entry(linha, font=("Segoe UI", 15), width=12)
        self.codigo.pack(side="left")
        self.apagada = tk.BooleanVar(value=True)
        tk.Checkbutton(raiz, text="🌑 Tela do celular APAGADA enquanto espelha",
                       variable=self.apagada, bg="#050b14", fg="#e8fbff",
                       selectcolor="#123", font=("Segoe UI", 12, "bold")
                       ).pack(anchor="w", padx=16, pady=8)
        def botao(txt, fn, cor="#00d5ff"):
            tk.Button(raiz, text=txt, command=lambda: self.em_thread(fn),
                      bg=cor, fg="#00131c", font=("Segoe UI", 14, "bold"),
                      pady=10).pack(fill="x", padx=16, pady=4)
        botao("🔎 PROCURAR CELULAR NA REDE", self.procurar, "#7b2ff7")
        botao("🔗 PAREAR (só 1ª vez)", self.parear, "#ffb020")
        botao("📱💻 ESPELHAR REAL", self.espelhar)
        self.log_txt = tk.Text(raiz, height=9, bg="#000", fg="#bff3ff",
                               font=("Consolas", 10))
        self.log_txt.pack(fill="both", expand=True, padx=16, pady=10)
        self.log("Passo único no celular: Depuração Wi-Fi ligada → Parear com código.\n"
                 "Depois de pareado, é só ESPELHAR REAL. Mesmo Wi-Fi nos dois.")

    def log(self, m):
        self.raiz.after(0, lambda: (self.log_txt.insert("end", str(m) + "\n"),
                                    self.log_txt.see("end")))
    def em_thread(self, fn):
        threading.Thread(target=self._seguro, args=(fn,), daemon=True).start()
    def _seguro(self, fn):
        try: fn()
        except Exception as e:
            self.log("❌ " + str(e))
            self.raiz.after(0, lambda: messagebox.showerror("KORVIL", str(e)))
    def ferramentas(self):
        s, a = achar_ferramentas()
        return (s, a) if s else baixar_scrcpy(self.log)
    def alvo(self):
        ip, porta = self.ip.get().strip(), self.porta.get().strip()
        if not ip or not porta:
            raise RuntimeError("Põe o IP e a porta de CONECTAR do celular "
                               "(tela Depuração Wi-Fi), ou clica PROCURAR.")
        return ip, porta
    def procurar(self):
        _, adb = self.ferramentas()
        _, saida = rodar([adb, "mdns", "services"], timeout=30)
        achados = parse_mdns(saida)
        if not achados:
            self.log("Não achei. Liga a Depuração Wi-Fi no celular, mesmo Wi-Fi, e procura de novo.")
            return
        ip, porta = achados[0]
        self.raiz.after(0, lambda: (self.ip.delete(0, "end"), self.ip.insert(0, ip),
                                    self.porta.delete(0, "end"), self.porta.insert(0, porta)))
        salvar(ip, porta)
        self.log(f"Achei o celular: {ip}:{porta} (salvo). Agora ESPELHAR REAL.")
    def parear(self):
        _, adb = self.ferramentas()
        ip = self.ip.get().strip()
        pp, cod = self.porta_parear.get().strip(), self.codigo.get().strip()
        if not ip or not pp or not cod:
            raise RuntimeError("Pra parear: IP + porta de PAREAR + código de 6 números "
                               "(celular: Depuração Wi-Fi > Parear com código).")
        cod_saida, saida = rodar([adb, "pair", f"{ip}:{pp}", cod], timeout=60)
        self.log(saida.strip() or "parear sem resposta")
        if "Successfully paired" in saida:
            self.log("✅ Pareado e salvo pra sempre. Agora põe a porta de CONECTAR e ESPELHAR REAL.")
        else:
            raise RuntimeError("Não pareou. Confere IP/porta/código (o código muda a cada vez) e mesmo Wi-Fi.")
    def espelhar(self):
        scrcpy, adb = self.ferramentas()
        ip, porta = self.alvo(); alvo = f"{ip}:{porta}"
        _, saida = rodar([adb, "connect", alvo], timeout=30)
        self.log(saida.strip())
        if "connected" not in saida.lower():
            raise RuntimeError("Não conectou. Celular com Depuração Wi-Fi ligada, mesmo Wi-Fi, "
                               "já pareado? Se a porta mudou, clica PROCURAR.")
        salvar(ip, porta)
        cmd = [scrcpy, "-s", alvo, "--stay-awake",
               "--window-title", "KORVIL — meu celular REAL"]
        if self.apagada.get(): cmd.append("--turn-screen-off")
        self.log("Abrindo visualizador REAL… tela do celular "
                 + ("APAGADA. " if self.apagada.get() else "ligada. ")
                 + "Alt+P liga a tela pelo PC; teclado digita o PIN.")
        flags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
        subprocess.Popen(cmd, creationflags=flags,
                         cwd=os.path.dirname(scrcpy) or None)

if __name__ == "__main__":
    raiz = tk.Tk(); App(raiz); raiz.mainloop()
