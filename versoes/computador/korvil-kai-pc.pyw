# -*- coding: utf-8 -*-
"""
KORVIL / Kai — versão de COMPUTADOR (Windows) v47 (5.6-korvil)
Mesma coisa do celular, só muda a plataforma. Mesma base do repositório:
versoes/computador/ ao lado de versoes/apk/telinha/ (celular).
Bolinha flutuante sempre por cima, arrastável; clique abre o mini chat;
chamada por voz "Kai" com bip e "Estou te ouvindo, Criador. Pode falar, Criador.";
círculo neon turquesa/ciano: pulsando = aguardando, fixo = ele falando,
girando = executando. Atualização interna por cima a partir do repositório,
preservando configurações/chaves/conversa locais. Versão nova = arquivo novo,
nunca apagar a antiga (a cópia da atual fica ao lado antes de trocar).

Chaves de API: só neste computador, no arquivo de configuração local
(%APPDATA%\\KORVIL\\config.json no Windows). NUNCA no código, no zip ou no repo.
Para cadastrar, cole no chat no formato:  OPENAI_API_KEY = sua-chave
                                          ou  GEMINI_API_KEY = sua-chave
Sem chave, o Kai responde localmente e executa os comandos do PC.
Só biblioteca padrão do Python (tkinter). Voz usa só o que o Windows já tem
(System.Speech via PowerShell + SAPI). Sem microfone/reconhecedor, o chat
por texto continua funcionando, sem travar.
"""
import hashlib
import json
import secrets
import math
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
import webbrowser
from datetime import datetime
from pathlib import Path

VERSION_CODE = 47
VERSION_NAME = "5.6-korvil"
BASE_REPO = "https://korvil-app.github.io/korvil-app/versoes/computador/"
URL_VERSAO = BASE_REPO + "versao-computador.json"
URL_VERSAO_CELULAR = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/versao.json"
URL_SINCRONIZACAO = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/atualizacao.json"
URL_PROGRAMA = BASE_REPO + "korvil-kai-pc.pyw"
URL_ZIP = BASE_REPO + "korvil-kai-computador-v47.zip.b64"
FRASE_OUVINDO = "Estou te ouvindo, Criador. Pode falar, Criador."
IS_WINDOWS = sys.platform.startswith("win")
# Padrões ligados (configurados): tudo nasce ligado; usuário pode desligar.
PADROES={"kai_bola":True,"chat":True,"bordas_neon":True,"barra_topo":False,"torre_k":True,"evolucoes":True,"voz_ligada":True,"atualizacao_automatica":True,"sincronizar_celular_pc":True,"iniciar_com_windows":True,"primeira_abertura_guiada":True}

# ---------- pastas locais (config/chaves/conversa: só neste aparelho) ----------
if IS_WINDOWS:
    PASTA_LOCAL = Path(os.environ.get("APPDATA", str(Path.home()))) / "KORVIL"
else:
    PASTA_LOCAL = Path.home() / ".korvil"
try:
    PASTA_LOCAL.mkdir(parents=True, exist_ok=True)
except Exception:
    PASTA_LOCAL = Path.home()
ARQ_CONFIG = PASTA_LOCAL / "config.json"
ARQ_CONVERSA = PASTA_LOCAL / "conversa.json"


def ler_json(caminho, padrao):
    try:
        return json.loads(Path(caminho).read_text(encoding="utf-8"))
    except Exception:
        return padrao


def salvar_json(caminho, dados):
    """Auto-save atômico (sem botão salvar)."""
    try:
        tmp = Path(str(caminho) + ".tmp")
        tmp.write_text(json.dumps(dados, ensure_ascii=False, indent=2), encoding="utf-8")
        tmp.replace(caminho)
    except Exception:
        pass


def normalizar(texto):
    t = unicodedata.normalize("NFKD", (texto or "").lower())
    return "".join(c for c in t if not unicodedata.combining(c)).strip()


# ---------- voz do Windows (só o que o Windows já tem) ----------
PS_ESCUTA = r"""
$ErrorActionPreference = 'Stop'
try {
  Add-Type -AssemblyName System.Speech
  $info = [System.Speech.Recognition.SpeechRecognitionEngine]::InstalledRecognizers() |
          Where-Object { $_.Culture.Name -eq 'pt-BR' } | Select-Object -First 1
  if (-not $info) {
    $info = [System.Speech.Recognition.SpeechRecognitionEngine]::InstalledRecognizers() |
            Select-Object -First 1
  }
  if (-not $info) { Write-Output 'ERRO:sem-reconhecedor'; exit 2 }
  while ($true) {
    $rec = New-Object System.Speech.Recognition.SpeechRecognitionEngine($info)
    $rec.SetInputToDefaultAudioDevice()
    $escolhas = New-Object System.Speech.Recognition.Choices
    @('Kai','Ei Kai','Ok Kai','Ola Kai') | ForEach-Object { $escolhas.Add($_) }
    $gb = New-Object System.Speech.Recognition.GrammarBuilder
    $gb.Culture = $info.Culture
    $gb.Append($escolhas)
    $rec.LoadGrammar((New-Object System.Speech.Recognition.Grammar($gb)))
    $r = $rec.Recognize([TimeSpan]::FromSeconds(60))
    $rec.Dispose()
    if ($r -and $r.Text -match '(?i)kai') {
      Write-Output 'WAKE'; [Console]::Out.Flush()
      Start-Sleep -Milliseconds 2800
      $dit = New-Object System.Speech.Recognition.SpeechRecognitionEngine($info)
      $dit.SetInputToDefaultAudioDevice()
      $dit.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar))
      $d = $dit.Recognize([TimeSpan]::FromSeconds(12))
      $dit.Dispose()
      if ($d -and $d.Text) { Write-Output ('TEXT:' + $d.Text) }
      else { Write-Output 'TEXT:' }
      [Console]::Out.Flush()
    }
  }
} catch {
  Write-Output ('ERRO:' + $_.Exception.Message)
}
"""

PS_FALA = r"""
param([string]$Texto)
try {
  Add-Type -AssemblyName System.Speech
  $voz = New-Object System.Speech.Synthesis.SpeechSynthesizer
  $pt = $voz.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.Name -eq 'pt-BR' } | Select-Object -First 1
  if ($pt) { $voz.SelectVoice($pt.VoiceInfo.Name) }
  $voz.Speak($Texto)
} catch {}
"""


def bip():
    if IS_WINDOWS:
        try:
            import winsound
            winsound.Beep(1320, 160)
            winsound.Beep(1760, 160)
            return
        except Exception:
            pass
    print("\a", end="", flush=True)


# ---------- código próprio do KORVIL (hash local, nunca senha do Windows) ----------
def _hash_codigo(sal, codigo):
    return hashlib.sha256(f"{sal}:{codigo}".encode("utf-8")).hexdigest()

def definir_codigo_korvil(config, codigo):
    sal = secrets.token_hex(16)
    config["codigo_korvil_sal"] = sal
    config["codigo_korvil_hash"] = _hash_codigo(sal, codigo)
    config["codigo_korvil_existe"] = True  # só existência sincroniza
    salvar_json(ARQ_CONFIG, config)

def conferir_codigo_korvil(config, codigo):
    esperado = config.get("codigo_korvil_hash", "")
    return bool(esperado) and esperado == _hash_codigo(
        config.get("codigo_korvil_sal", ""), codigo)


class KaiPC:
    def __init__(self):
        import tkinter as tk
        from tkinter import messagebox
        self.tk = tk
        self.messagebox = messagebox
        self.config = ler_json(ARQ_CONFIG, {})
        if not isinstance(self.config,dict): self.config={}
        self._primeira_vez=not self.config.get("configurado_v45")
        for k,v in PADROES.items(): self.config.setdefault(k,v)
        self.config["configurado_v45"]=True; salvar_json(ARQ_CONFIG,self.config)
        try:
            import base64 as _b64
            for _n in ("korvil.ico","korvil-bola.png","korvil.png"):
                _f=Path(__file__).resolve().parent/_n; _b=Path(str(_f)+".b64")
                if not _f.exists() and _b.exists(): _f.write_bytes(_b64.b64decode(_b.read_text()))
        except Exception: pass
        self._preparar_iniciar_windows(); self._criar_atalhos()
        self.conversa = ler_json(ARQ_CONVERSA, [])
        if not isinstance(self.conversa, list):
            self.conversa = []
        self.estado = "aguardando"  # aguardando | falando | executando
        self.chat_aberto = False
        self.angulo = 0
        self.pulso = 0
        self.proc_voz = None
        self.voz_ok = False
        self._arrastou = False
        self._press = (0, 0, 0, 0)

        self.root = tk.Tk()
        self.root.title("KORVIL — Kai")
        self.root.overrideredirect(True)          # sem borda
        self.root.attributes("-topmost", True)    # sempre por cima
        if IS_WINDOWS:
            try:
                self.root.attributes("-transparentcolor", "#010203")
            except Exception:
                pass
        self.root.configure(bg="#010203")
        x = max(0, min(int(self.config.get("pos_x", 60)), self.root.winfo_screenwidth() - 100))
        y = max(24, min(int(self.config.get("pos_y", 60)), self.root.winfo_screenheight() - 100))
        self.root.geometry(f"96x96+{x}+{y}")

        self.canvas = tk.Canvas(self.root, width=96, height=96, bg="#010203",
                                highlightthickness=0, cursor="hand2")
        self.canvas.pack(side="top")
        self._bola_img=None
        try:
            _f=Path(__file__).resolve().parent/"korvil-bola.png"
            if _f.exists():
                _im=self.tk.PhotoImage(file=str(_f)); self._bola_img=_im.subsample(3,3)  # 192->64px
        except Exception: self._bola_img=None
        self.canvas.bind("<ButtonPress-1>", self._press_ev)
        self.canvas.bind("<B1-Motion>", self._drag_ev)
        self.canvas.bind("<ButtonRelease-1>", self._release_ev)
        self.canvas.bind("<Button-3>", self._menu)

        # ---- mini chat (mesma janela) ----
        self.painel = tk.Frame(self.root, bg="#0b0018", highlightbackground="#762ed0",
                               highlightthickness=1)
        topo = tk.Frame(self.painel, bg="#0b0018")
        topo.pack(fill="x")
        tk.Label(topo, text="⚡ KORVIL — Kai  v46", bg="#0b0018", fg="#00f5d4",
                 font=("Segoe UI", 11, "bold")).pack(side="left", padx=8, pady=4)
        tk.Button(topo, text="— minimizar", command=self.fechar_chat, bg="#1a0533",
                  fg="#e8e0ff", relief="flat").pack(side="right", padx=4, pady=4)
        self.texto = tk.Text(self.painel, width=46, height=16, bg="#07000f", fg="#f2ecff",
                             insertbackground="#00f5d4", wrap="word", relief="flat",
                             font=("Segoe UI", 10))
        self.texto.pack(fill="both", expand=True, padx=6)
        self.texto.configure(state="disabled")
        linha = tk.Frame(self.painel, bg="#0b0018")
        linha.pack(fill="x", padx=6, pady=4)
        self.entrada = tk.Entry(linha, bg="#150330", fg="#ffffff",
                                insertbackground="#00f5d4", relief="flat",
                                font=("Segoe UI", 11))
        self.entrada.pack(side="left", fill="x", expand=True, ipady=5)
        self.entrada.bind("<Return>", lambda e: self.enviar())
        tk.Button(linha, text="Enviar", command=self.enviar, bg="#762ed0", fg="white",
                  relief="flat", padx=10).pack(side="left", padx=4)
        tk.Button(linha, text="🎤 Ouvir", command=self.ouvir_agora, bg="#063b3b",
                  fg="#00f5d4", relief="flat", padx=8).pack(side="left")
        botoes = tk.Frame(self.painel, bg="#0b0018")
        botoes.pack(fill="x", padx=6, pady=(0, 6))
        for rotulo, cmd in (("⬇ Baixar arquivo completo", self.baixar_completo),
                            ("⧉ Copiar código completo", self.copiar_codigo),
                            ("🔐 Código KORVIL", self.abrir_codigo_korvil),
                            ("⟳ Atualizar", lambda: self.checar_atualizacao(manual=True)),
                            ("🔑 Chaves (caixa única)", self.abrir_caixa_chaves),
                            ("🗼 Torre K", self.abrir_torre_k),("🔊 Voz: ligada", self.alternar_voz),("⚙ Configurações", self.abrir_configuracoes),
                            ("Sair", self.sair)):
            tk.Button(botoes, text=rotulo, command=cmd, bg="#1a0533", fg="#e8e0ff",
                      relief="flat", padx=6, pady=3).pack(side="left", padx=2)

        for msg in self.conversa[-30:]:
            self._mostrar(msg.get("quem", "Kai"), msg.get("texto", ""), salvar=False)
        self._animar()
        try:
            self._v45_init()
        except Exception as e:
            self._mostrar('Kai', f'Bordas/barra PC não abriram ({e}); chat continua.')
        if self.config.get("voz_ligada",True): threading.Thread(target=self._iniciar_escuta, daemon=True).start()
        if self.config.get("atualizacao_automatica",True): threading.Thread(target=self._sincronizar_automatico, daemon=True).start()
        if "--app" in sys.argv: self.root.after(300,self.abrir_janela_app)
        if self._primeira_vez and self.config.get("primeira_abertura_guiada",True): self.root.after(600,self.abrir_configuracoes)

    # ---------- bolinha / animação neon ----------
    def _animar(self):
        c = self.canvas
        c.delete("all")
        cx = cy = 48
        self.pulso = (self.pulso + 1) % 60
        if self.estado == "aguardando":       # pulsando
            r = 34 + 4 * math.sin(self.pulso / 60 * 2 * math.pi)
            largura, cor = 3, "#00f5d4"
        elif self.estado == "falando":        # fixo
            r, largura, cor = 37, 4, "#00e5ff"
        else:                                 # executando: girando
            r, largura, cor = 36, 4, "#00f5d4"
            self.angulo = (self.angulo + 14) % 360
        c.create_oval(cx - 32, cy - 32, cx + 32, cy + 32, fill="#0b0018",
                      outline="#762ed0", width=2)
        if self.estado == "executando":
            c.create_arc(cx - r, cy - r, cx + r, cy + r, start=self.angulo, extent=250,
                         style="arc", outline=cor, width=largura)
            c.create_arc(cx - r, cy - r, cx + r, cy + r, start=self.angulo + 180, extent=60,
                         style="arc", outline="#762ed0", width=largura)
        else:
            c.create_oval(cx - r, cy - r, cx + r, cy + r, outline=cor, width=largura)
        # v46: icone corvo REAL (igual celular)
        if getattr(self,"_bola_img",None):
            c.create_image(cx, cy - 4, image=self._bola_img)
        else:
            c.create_text(cx, cy - 4, text="🐦‍⬛", font=("Segoe UI Emoji", 26))
        c.create_text(cx + 24, cy + 18, text="⚡", fill="#00f5d4", font=("Segoe UI", 13, "bold"))
        c.create_text(cx, cy + 26, text="KAI", fill="#b79cff", font=("Segoe UI", 7, "bold"))
        self.root.after(50, self._animar)

    def set_estado(self, estado):
        self.estado = estado

    # ---------- arrastar / clicar ----------
    def _press_ev(self, ev):
        self._arrastou = False
        self._press = (ev.x_root, ev.y_root, self.root.winfo_x(), self.root.winfo_y())

    def _drag_ev(self, ev):
        dx, dy = ev.x_root - self._press[0], ev.y_root - self._press[1]
        if abs(dx) + abs(dy) > 3:
            self._arrastou = True
            self.root.geometry(f"+{self._press[2] + dx}+{self._press[3] + dy}")

    def _release_ev(self, ev):
        if self._arrastou:
            self.config["pos_x"], self.config["pos_y"] = self.root.winfo_x(), self.root.winfo_y()
            salvar_json(ARQ_CONFIG, self.config)
        else:
            self.fechar_chat() if self.chat_aberto else self.abrir_chat()

    def _menu(self, ev):
        m = self.tk.Menu(self.root, tearoff=0, bg="#0b0018", fg="#f2ecff")
        m.add_command(label="⚡ Abrir aplicativo KORVIL", command=self.abrir_janela_app)
        m.add_command(label="Abrir/fechar chat", command=lambda: self.fechar_chat() if self.chat_aberto else self.abrir_chat())
        m.add_command(label="🎤 Ouvir agora (diga: Kai)", command=self.ouvir_agora)
        m.add_command(label="⬇ Baixar arquivo completo", command=self.baixar_completo)
        m.add_command(label="⧉ Copiar código completo", command=self.copiar_codigo)
        m.add_command(label="🔐 Código próprio do KORVIL", command=self.abrir_codigo_korvil)
        m.add_command(label="⟳ Verificar atualização", command=lambda: self.checar_atualizacao(manual=True))
        m.add_separator()
        m.add_command(label="Sair", command=self.sair)
        m.tk_popup(ev.x_root, ev.y_root)

    def abrir_chat(self):
        if self.chat_aberto:
            return
        self.chat_aberto = True
        x, y = self.root.winfo_x(), self.root.winfo_y()
        self.canvas.pack_forget()
        self.painel.pack(fill="both", expand=True)
        larg, alt = 420, 470
        sw, sh = self.root.winfo_screenwidth(), self.root.winfo_screenheight()
        x = max(0, min(x, sw - larg)); y = max(0, min(y, sh - alt))
        self.root.geometry(f"{larg}x{alt}+{x}+{y}")
        self.entrada.focus_set()

    def fechar_chat(self):
        if not self.chat_aberto:
            return
        self.chat_aberto = False
        x, y = self.root.winfo_x(), self.root.winfo_y()
        self.painel.pack_forget()
        self.canvas.pack(side="top")
        self.root.geometry(f"96x96+{x}+{y}")
        self.config["pos_x"], self.config["pos_y"] = x, y
        salvar_json(ARQ_CONFIG, self.config)

    # ---------- v45 PC: bordas neon, barra holograma, evoluções, Torre K, chaves ----------

    def _criar_atalhos(self):
        """v46: app visivel - atalho KORVIL (icone corvo) Area de Trabalho + Menu Iniciar."""
        if not IS_WINDOWS: return
        try:
            import subprocess
            alvo=Path(__file__).resolve(); ico=alvo.parent/"korvil.ico"
            exe=Path(sys.executable)
            if exe.name.lower()=="python.exe" and (exe.parent/"pythonw.exe").exists(): exe=exe.parent/"pythonw.exe"
            destinos=[Path.home()/"Desktop"/"KORVIL.lnk",
                      Path(os.environ.get("APPDATA",""))/"Microsoft/Windows/Start Menu/Programs/KORVIL.lnk"]
            for d in destinos:
                d.parent.mkdir(parents=True,exist_ok=True)
                ps=(f"$s=(New-Object -ComObject WScript.Shell).CreateShortcut('{d}');"
                    f"$s.TargetPath='{exe}';$s.Arguments='\"{alvo}\" --app';"
                    f"$s.WorkingDirectory='{alvo.parent}';$s.IconLocation='{ico}';"
                    f"$s.Description='KORVIL - Kai';$s.Save()")
                subprocess.run(["powershell","-NoProfile","-Command",ps],timeout=15,
                               creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
        except Exception: pass
    def abrir_janela_app(self):
        """v46: janela completa do aplicativo KORVIL (nao so a bola)."""
        if getattr(self,"_janela_app",None):
            try: self._janela_app.lift(); self._janela_app.focus_force(); return
            except Exception: self._janela_app=None
        win=self.tk.Toplevel(self.root); self._janela_app=win
        win.title("KORVIL — Kai"); win.geometry("980x640"); win.configure(bg="#050b14")
        try: win.iconbitmap(str(Path(__file__).resolve().parent/"korvil.ico"))
        except Exception: pass
        win.protocol("WM_DELETE_WINDOW",lambda:(setattr(self,"_janela_app",None),win.destroy()))
        topo=self.tk.Frame(win,bg="#0b0018"); topo.pack(fill="x")
        self.tk.Label(topo,text="⚡ KORVIL — Kai  v47",bg="#0b0018",fg="#00f5d4",font=("Segoe UI",18,"bold")).pack(side="left",padx=16,pady=12)
        self._app_status=self.tk.Label(topo,text="",bg="#0b0018",fg="#e8e0ff",font=("Segoe UI",11)); self._app_status.pack(side="right",padx=16)
        corpo=self.tk.Frame(win,bg="#050b14"); corpo.pack(fill="both",expand=True)
        lado=self.tk.Frame(corpo,bg="#0b0018",width=240); lado.pack(side="left",fill="y")
        for rot,cmd in [("🗼 Torre K",self.abrir_torre_k),("🔑 Chaves — caixa única",self.abrir_caixa_chaves),
                        ("📈 Evoluções",self.abrir_evolucoes),("⚙ Configurações",self.abrir_configuracoes),
                        ("⬇ Baixar arquivo completo",self.baixar_completo),("⧉ Copiar código completo",self.copiar_codigo),
                        ("⟳ Atualizar",lambda:self.checar_atualizacao(manual=True)),("🔊 Voz ligada/desligada",self.alternar_voz)]:
            self.tk.Button(lado,text=rot,command=cmd,bg="#1a0533",fg="#e8e0ff",relief="flat",anchor="w",padx=12,pady=10,font=("Segoe UI",11)).pack(fill="x",padx=8,pady=3)
        chat=self.tk.Frame(corpo,bg="#050b14"); chat.pack(side="left",fill="both",expand=True)
        self._app_texto=self.tk.Text(chat,bg="#07000f",fg="#f2ecff",insertbackground="#00f5d4",wrap="word",relief="flat",font=("Segoe UI",11))
        self._app_texto.pack(fill="both",expand=True,padx=10,pady=10); self._app_texto.configure(state="disabled")
        for msg in self.conversa[-30:]:
            self._app_texto.configure(state="normal"); self._app_texto.insert("end",f"{msg.get('quem','Kai')}: {msg.get('texto','')}\n\n"); self._app_texto.configure(state="disabled")
        linha=self.tk.Frame(chat,bg="#050b14"); linha.pack(fill="x",padx=10,pady=(0,10))
        ent=self.tk.Entry(linha,bg="#150330",fg="white",insertbackground="#00f5d4",relief="flat",font=("Segoe UI",12))
        ent.pack(side="left",fill="x",expand=True,ipady=7)
        def enviar_app():
            txt=ent.get().strip()
            if txt: ent.delete(0,"end"); self.processar(txt,por_voz=False)
        ent.bind("<Return>",lambda e:enviar_app())
        self.tk.Button(linha,text="Enviar",command=enviar_app,bg="#762ed0",fg="white",relief="flat",padx=16).pack(side="left",padx=6)
        self.tk.Button(linha,text="🎤 Ouvir",command=self.ouvir_agora,bg="#063b3b",fg="#00f5d4",relief="flat",padx=12).pack(side="left")
        ent.focus_set()
    def _preparar_iniciar_windows(self):
        """Opção padrão preparada: atalho na pasta Inicializar do Windows (sem admin)."""
        if not IS_WINDOWS or not self.config.get("iniciar_com_windows",True): return
        try:
            startup=Path(os.environ.get("APPDATA",""))/"Microsoft/Windows/Start Menu/Programs/Startup"
            startup.mkdir(parents=True,exist_ok=True)
            alvo=Path(__file__).resolve()
            (startup/"KORVIL-Kai.bat").write_text(f'@echo off\r\nstart "" pyw -3 "{alvo}" 2>nul || start "" pythonw "{alvo}"\r\n',encoding="utf-8")
        except Exception: pass
    def alternar_voz(self):
        self.config["voz_ligada"]=not self.config.get("voz_ligada",True); salvar_json(ARQ_CONFIG,self.config)
        self.responder("🔊 Voz ligada. Chame: Kai." if self.config["voz_ligada"] else "🔇 Voz desligada. Só mensagens, sem falar.")
        if self.config["voz_ligada"]: threading.Thread(target=self._iniciar_escuta,daemon=True).start()
    def abrir_configuracoes(self):
        win=self.tk.Toplevel(self.root); win.title("KORVIL — configuração rápida"); win.attributes("-topmost",True); win.configure(bg="#07001a"); win.geometry("520x560")
        self.tk.Label(win,text="⚡ KORVIL configurado — tudo ligado por padrão",bg="#07001a",fg="#00f5d4",font=("Segoe UI",13,"bold"),wraplength=480).pack(padx=12,pady=10)
        self.tk.Label(win,text="Primeira abertura guiada, sem travar: confira, cole as chaves se quiser e toque Começar. Pode fechar no X a qualquer hora.",bg="#07001a",fg="#e8e0ff",wraplength=480).pack(padx=12)
        vars={}
        nomes=[("kai_bola","Kai bola flutuante"),("chat","Chat do Kai"),("bordas_neon","4 bordas neon"),("barra_topo","Barra no topo (desligada: nao cobre abas)"),("torre_k","Torre K animada"),("evolucoes","Evoluções 3min / hora cheia"),("voz_ligada","Voz (botão liga/desliga)"),("atualizacao_automatica","Atualização automática"),("sincronizar_celular_pc","Sincronizar celular ↔ PC"),("iniciar_com_windows","Iniciar com o Windows")]
        for k,rot in nomes:
            v=self.tk.BooleanVar(value=bool(self.config.get(k,True))); vars[k]=v
            self.tk.Checkbutton(win,text=rot,variable=v,bg="#07001a",fg="#ffffff",selectcolor="#762ed0",activebackground="#07001a",activeforeground="#00f5d4",font=("Segoe UI",11)).pack(anchor="w",padx=30)
        def salvar():
            for k,v in vars.items(): self.config[k]=bool(v.get())
            salvar_json(ARQ_CONFIG,self.config); self._preparar_iniciar_windows(); win.destroy()
            self.responder("✅ Configuração salva e ativa. Bordas/barra/voz novas valem ao reabrir; o resto já está ligado.")
        for rot,cmd in [("🔑 Colar todas as chaves (caixa única)",self.abrir_caixa_chaves),("⬇ Baixar arquivo completo",self.baixar_completo),("⧉ Copiar código completo",self.copiar_codigo),("✅ Começar",salvar)]:
            self.tk.Button(win,text=rot,command=cmd,bg="#762ed0",fg="white",relief="flat",padx=10,pady=6).pack(fill="x",padx=30,pady=4)
    def _v45_init(self):
        self._menus={}; self._setas={}; self._menu_aberto=None; self._menu_timer=None
        self._evolucoes=self.config.get("evolucoes",[])
        # v47: SEM barra superior sobre abas/janelas. So linhas externas.
        if self.config.get("bordas_neon",True): self._criar_bordas()
        self._tick_v45()
    def _janela(self,w,h,x,y):
        t=self.tk.Toplevel(self.root); t.overrideredirect(True); t.attributes("-topmost",True)
        t.configure(bg="#020812"); t.geometry(f"{w}x{h}+{x}+{y}"); return t
    def _clique_atravessa(self,win):
        # v46: borda/barra EXTERNAS - clique passa para a janela de baixo
        # (Windows: WS_EX_TRANSPARENT|LAYERED|NOACTIVATE). So a setinha clica.
        if not IS_WINDOWS: return
        try:
            import ctypes
            win.update_idletasks()
            hwnd=ctypes.windll.user32.GetParent(win.winfo_id()) or win.winfo_id()
            GWL_EXSTYLE=-20; estilo=ctypes.windll.user32.GetWindowLongW(hwnd,GWL_EXSTYLE)
            ctypes.windll.user32.SetWindowLongW(hwnd,GWL_EXSTYLE,estilo|0x00000020|0x00080000|0x08000000)
        except Exception: pass
    def _bateria(self):
        if IS_WINDOWS:
            try:
                import ctypes
                class S(ctypes.Structure): _fields_=[("AC",ctypes.c_byte),("Flag",ctypes.c_byte),("Pct",ctypes.c_byte),("Res",ctypes.c_byte),("Life",ctypes.c_ulong),("Full",ctypes.c_ulong)]
                s=S(); ctypes.windll.kernel32.GetSystemPowerStatus(ctypes.byref(s))
                return (int(s.Pct) if 0<=s.Pct<=100 else None, s.AC==1)
            except Exception: pass
        return (None,False)
    def _criar_barra_topo(self):
        sw=self.root.winfo_screenwidth(); self._barra=self._janela(sw,22,0,0)
        self._barra_lbl=self.tk.Label(self._barra,bg="#020812",fg="#00f5d4",font=("Segoe UI",10,"bold"),anchor="w")
        self._barra_lbl.pack(fill="both",expand=True,padx=10)
        self._clique_atravessa(self._barra)  # v46: nao atrapalha janelas
    def _criar_bordas(self):
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        # v47: so linhas de 2px nas extremidades, clique atravessa.
        # NENHUMA barra/setinha em cima: area das abas do navegador livre.
        specs={"cima":(sw,2,0,0,None),"baixo":(sw,2,0,sh-2,"▲"),"esquerda":(2,sh,0,0,"▶"),"direita":(2,sh,sw-2,0,"◀")}
        for lado,(w,h,x,y,seta) in specs.items():
            strip=self._janela(w,h,x,y); strip.configure(bg="#00e5ff"); self._clique_atravessa(strip)
            if seta is None: continue  # cima: so a linha, sem setinha sobre as abas
            if lado=="baixo": aw,ah,bx,by=36,18,sw//2-18,sh-18
            else: aw,ah,bx,by=18,36,(0 if lado=="esquerda" else sw-18),sh//2-18
            win=self._janela(aw,ah,bx,by); b=self.tk.Button(win,text=seta,command=lambda l=lado:self._toggle_menu(l),bg="#021a2a",fg="#00f5ff",relief="flat",font=("Segoe UI",9,"bold"),bd=0,padx=0,pady=0)
            b.pack(fill="both",expand=True); self._setas[lado]=(win,b,seta)
    def _toggle_menu(self,lado):
        if self._menu_aberto==lado: self._fechar_menu(); return
        self._fechar_menu(); self._menu_aberto=lado
        win,b,seta=self._setas[lado]; b.configure(text="✕",fg="#ffffff",bg="#762ed0")
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        w,h,x,y={"cima":(min(560,sw-20),300,(sw-min(560,sw-20))//2,46),"baixo":(min(560,sw-20),260,(sw-min(560,sw-20))//2,sh-284),"esquerda":(300,min(520,sh-80),22,(sh-min(520,sh-80))//2),"direita":(300,min(520,sh-80),sw-322,(sh-min(520,sh-80))//2)}[lado]
        m=self._janela(w,h,x,y); m.configure(bg="#07001a",highlightbackground="#00e5ff",highlightthickness=2)
        self._menus[lado]=m
        topo=self.tk.Frame(m,bg="#07001a"); topo.pack(fill="x")
        self.tk.Label(topo,text=f"⚡ KORVIL · {lado.upper()} · HOLOGRAMA",bg="#07001a",fg="#00f5d4",font=("Segoe UI",11,"bold")).pack(side="left",padx=8,pady=6)
        self.tk.Button(topo,text="✕ Fechar",command=self._fechar_menu,bg="#762ed0",fg="white",relief="flat").pack(side="right",padx=6)
        itens=[("💬 Chat do Kai",self.abrir_chat),("🗼 Torre K animada",self.abrir_torre_k),("🔑 Chaves — caixa única",self.abrir_caixa_chaves),("📈 Evoluções (3min/hora)",self.abrir_evolucoes),("⬇ Baixar arquivo completo",self.baixar_completo),("⧉ Copiar código completo",self.copiar_codigo),("⟳ Atualizar",lambda:self.checar_atualizacao(manual=True))]
        for rot,cmd in itens:
            self.tk.Button(m,text=rot,command=lambda c=cmd:(self._fechar_menu(),c()),bg="#150330",fg="#f2ecff",relief="flat",anchor="w",padx=10,pady=6).pack(fill="x",padx=8,pady=2)
        m.bind("<Escape>",lambda e:self._fechar_menu()); m.focus_set()
        def _fora(e,m=m,lado=lado):
            w=e.widget
            while w is not None:
                if w is m or (lado in self._setas and w is self._setas[lado][1]): return
                w=getattr(w,"master",None)
            self._fechar_menu()
        self._fora_id=self.root.bind_all("<Button-1>",_fora,add="+")
        self._menu_timer=self.root.after(30000,self._fechar_menu)
    def _fechar_menu(self):
        if getattr(self,"_fora_id",None):
            try:self.root.unbind_all("<Button-1>")
            except Exception:pass
            self._fora_id=None
        if self._menu_timer:
            try:self.root.after_cancel(self._menu_timer)
            except Exception:pass
            self._menu_timer=None
        for m in list(self._menus.values()):
            try:m.destroy()
            except Exception:pass
        self._menus={}; 
        if self._menu_aberto in self._setas:
            win,b,seta=self._setas[self._menu_aberto]; b.configure(text=seta,fg="#00f5ff",bg="#021a2a")
        self._menu_aberto=None
    def _tick_v45(self):
        try:
            if not self.chat_aberto:
                self.root.deiconify(); self.root.attributes("-topmost",True); self.root.lift()
            agora=datetime.now(); pct,carreg=self._bateria()
            prox3=180-(agora.minute%3)*60-agora.second; proxh=3600-agora.minute*60-agora.second
            bat=f"⚡{pct}%" if pct is not None else "🔋--%"
            if carreg: bat+=" carregando"
            getattr(self,"_app_status",None) and self._app_status.configure(text=f"{agora:%H:%M}  {bat}  evolução 3min em {prox3//60}:{prox3%60:02d}"); getattr(self,"_barra_lbl",None) and self._barra_lbl.configure(text=f"🐦‍⬛ KAI {agora:%H:%M:%S}   {bat}   📈 evolução: avanço em {prox3//60}:{prox3%60:02d} · hora cheia em {proxh//60}:{proxh%60:02d}   bordas neon ativas — clique na setinha abre, clique de novo fecha")
            if agora.second==0 and agora.minute%3==0:
                reg={"quando":agora.isoformat(timespec="seconds"),"texto":"Avanço de 3 minutos registrado" if agora.minute else "Evolução da hora cheia concluída"}
                if not self._evolucoes or self._evolucoes[-1].get("quando")!=reg["quando"]:
                    self._evolucoes=(self._evolucoes+[reg])[-200:]; self.config["evolucoes"]=self._evolucoes; salvar_json(ARQ_CONFIG,self.config)
        except Exception: pass
        self.root.after(1000,self._tick_v45)
    def abrir_evolucoes(self):
        self.abrir_chat(); linhas="\n".join(f"• {e.get('quando','')} — {e.get('texto','')}" for e in self._evolucoes[-30:]) or "Ainda sem registros nesta sessão; avanços a cada 3 min, conclusão na hora cheia."
        self.responder("📈 Evoluções em tempo real:\n"+linhas)
    def _confirmar_chaves_grande(self,nomes,ok=True):
        # v46: confirmacao GRANDE na tela, so nomes (nunca valores)
        win=self.tk.Toplevel(self.root); win.title("KORVIL — chaves"); win.attributes("-topmost",True)
        win.configure(bg="#050b14"); win.geometry("560x340"); win.lift(); win.focus_force()
        cor="#00e5ff" if ok else "#ff5252"
        self.tk.Label(win,text="✅ Chaves salvas e ativas!" if ok else "⚠️ Não reconheci as chaves",
            bg="#050b14",fg=cor,font=("Segoe UI",20,"bold"),wraplength=500).pack(padx=18,pady=(24,10))
        corpo=("Ativadas juntas neste PC:\n"+"\n".join("• "+n for n in nomes)+"\n\nValores não mostrados.") if ok else "Cola com nome, ex.: GROQ_API_KEY=valor\nou a chave solta (gsk_..., sk-..., AIza...).\nNada foi salvo."
        self.tk.Label(win,text=corpo,bg="#050b14",fg="white",font=("Segoe UI",14),wraplength=500,justify="center").pack(padx=18,pady=8)
        self.tk.Button(win,text="✅ Entendi",command=win.destroy,bg="#762ed0",fg="white",relief="flat",font=("Segoe UI",14,"bold"),pady=12).pack(fill="x",padx=24,pady=16)
        win.bind("<Escape>",lambda e:win.destroy())
    def abrir_caixa_chaves(self):
        win=self.tk.Toplevel(self.root); win.title("KORVIL — todas as chaves de uma vez"); win.attributes("-topmost",True); win.configure(bg="#07001a"); win.geometry("560x420")
        self.tk.Label(win,text="Cole TODAS as chaves de uma vez (com nomes). Ficam só neste PC.",bg="#07001a",fg="#00f5d4",font=("Segoe UI",11,"bold"),wraplength=520).pack(padx=10,pady=8)
        txt=self.tk.Text(win,height=14,bg="#150330",fg="white",insertbackground="#00f5d4"); txt.pack(fill="both",expand=True,padx=10)
        def salvar():
            bruto=txt.get("1.0","end"); achadas={}
            for nome,valor in re.findall(r"([A-Za-z0-9_]{2,40})\s*[:=]\s*([^\s\"']+)",bruto): achadas[nome.upper()]=valor
            for valor in re.findall(r"(gsk_[A-Za-z0-9_\-]+|sk-[A-Za-z0-9_\-]+|AIza[A-Za-z0-9_\-]+)",bruto):
                achadas.setdefault("GROQ_API_KEY" if valor.startswith("gsk_") else "GEMINI_API_KEY" if valor.startswith("AIza") else "OPENAI_API_KEY",valor)
            if not achadas: self._confirmar_chaves_grande([],ok=False); return
            ch=self.config.get("chaves",{}); ch.update(achadas); self.config["chaves"]=ch; salvar_json(ARQ_CONFIG,self.config)
            txt.delete("1.0","end"); win.destroy(); self._confirmar_chaves_grande(sorted(achadas)); self.responder("🔑 Chaves salvas e ativas juntas neste PC: "+", ".join(sorted(achadas))+". (valores não mostrados)")
        self.tk.Button(win,text="🔑 Salvar e ativar todas",command=salvar,bg="#762ed0",fg="white",relief="flat",font=("Segoe UI",14,"bold"),pady=14).pack(fill="x",padx=10,pady=8)
    def abrir_torre_k(self):
        win=self.tk.Toplevel(self.root); win.title("Torre K — KORVIL"); win.attributes("-topmost",True); win.configure(bg="#020812"); win.geometry("420x640")
        c=self.tk.Canvas(win,width=420,height=640,bg="#020812",highlightthickness=0); c.pack(fill="both",expand=True)
        setores=[("K-A.I","#b79cff"),("S.O.K.","#00e5ff"),("SISTEMA K","#00f5d4"),("K-TP","#4da3ff"),("K-AFORTUNADO","#ffd166"),("K-ALMA","#7CFFB2"),("K-O.R","#ff7ad9"),("K-ONVERSA","#00c2ff"),("FORJA","#ff8c42"),("ÔMEGA","#e8e0ff")]
        estado={"f":0}
        def desenha():
            if not win.winfo_exists(): return
            f=estado["f"]; estado["f"]+=1; c.delete("all")
            c.create_text(210,28,text="🗼 TORRE K",fill="#00f5d4",font=("Segoe UI",16,"bold"))
            # haste + braços do K
            c.create_rectangle(150,70,205,600,outline="#00e5ff",width=3,fill="#0b0018")
            c.create_polygon(205,300,330,90,365,115,240,330,outline="#762ed0",width=3,fill="#12002b")
            c.create_polygon(205,330,365,560,330,590,205,390,outline="#762ed0",width=3,fill="#12002b")
            for i,(nome,cor) in enumerate(setores):
                y=95+i*50; ativo=(f//18)%len(setores)==i
                c.create_rectangle(158,y,197,y+34,fill=cor if ativo else "#1a0533",outline=cor)
                c.create_text(255,y+17,text=nome,fill=cor if ativo else "#8f86b8",font=("Segoe UI",9,"bold"),anchor="w")
            for j,x in enumerate((168,285,285)):
                t=(f/90+j/3)%1; yy=580-480*(t if j%2==0 else 1-t)
                c.create_rectangle(x,yy,x+22,yy+30,fill="#00f5d4",outline="white")
                c.create_text(x+11,yy+15,text="🐦",font=("Segoe UI",9))
            c.create_oval(165,45,195,75,outline="#00f5d4",width=3); c.create_text(180,60,text="👁",font=("Segoe UI",12))
            win.after(60,desenha)
        desenha()


    def _sincronizar_automatico(self):
        """Celular<->PC sincronizados: confere os dois manifestos ao abrir e a cada 30min.
        Alvo = maior versionCode dos dois; PC só troca pelo arquivo PC da mesma versão
        (nunca downgrade, nunca arquivo da outra plataforma), preservando config/chaves
        locais (%APPDATA%/KORVIL fica fora do programa). Sem reinstalar."""
        while True:
            try:
                def _get(u):
                    req=urllib.request.Request(u,headers={"User-Agent":"KORVIL-PC"})
                    with urllib.request.urlopen(req,timeout=20) as r: return json.loads(r.read().decode())
                vpc=_get(URL_VERSAO); vcel=_get(URL_VERSAO_CELULAR)
                alvo=max(int(vpc.get("versionCode",0)),int(vcel.get("versionCode",0)))
                if alvo>VERSION_CODE and int(vpc.get("versionCode",0))>=alvo:
                    self.checar_atualizacao(manual=False)
                elif alvo>VERSION_CODE:
                    self.responder(f"📱 Celular já está na v{alvo}; PC aguarda o pacote PC da mesma versão para sincronizar sem erro (sem baixar arquivo do celular).")
            except Exception:
                pass
            time.sleep(1800)


    def sair(self):
        self.config["pos_x"], self.config["pos_y"] = self.root.winfo_x(), self.root.winfo_y()
        salvar_json(ARQ_CONFIG, self.config)
        try:
            if self.proc_voz:
                self.proc_voz.terminate()
        except Exception:
            pass
        self.root.destroy()

    # ---------- chat / auto-save ----------
    def _mostrar(self, quem, texto, salvar=True):
        def _faz():
            self.texto.configure(state="normal")
            self.texto.insert("end", f"{quem}: {texto}\n\n")
            self.texto.see("end")
            self.texto.configure(state="disabled")
            at=getattr(self,"_app_texto",None)
            if at:
                try:
                    at.configure(state="normal"); at.insert("end",f"{quem}: {texto}\n\n"); at.see("end"); at.configure(state="disabled")
                except Exception: pass
        try:
            self.root.after(0, _faz)
        except Exception:
            pass
        if salvar:
            self.conversa.append({"quem": quem, "texto": texto,
                                  "quando": datetime.now().isoformat(timespec="seconds")})
            self.conversa = self.conversa[-500:]
            salvar_json(ARQ_CONVERSA, self.conversa)

    def responder(self, texto, falar=False):
        self._mostrar("Kai", texto)
        if falar:
            self.falar(texto)

    def enviar(self):
        texto = self.entrada.get().strip()
        if not texto:
            return
        self.entrada.delete(0, "end")
        self.processar(texto, por_voz=False)

    # ---------- voz: escuta contínua do nome "Kai" ----------
    def _iniciar_escuta(self):
        if not IS_WINDOWS:
            self._mostrar("Kai", "Neste sistema a voz do Windows não existe; "
                                 "o chat por texto funciona normalmente.")
            return
        try:
            script = PASTA_LOCAL / "voz-kai.ps1"
            script.write_text(PS_ESCUTA, encoding="utf-8")
            self.proc_voz = subprocess.Popen(
                ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
                 "-File", str(script)],
                stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                text=True, encoding="utf-8", errors="ignore",
                creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            for linha in self.proc_voz.stdout:
                linha = linha.strip()
                if linha == "WAKE":
                    self.voz_ok = True
                    bip()
                    self.set_estado("falando")
                    self.root.after(0, self.abrir_chat)
                    self.responder(FRASE_OUVINDO, falar=True)
                elif linha.startswith("TEXT:"):
                    comando = linha[5:].strip()
                    if comando:
                        self._mostrar("Você (voz)", comando)
                        self.processar(comando, por_voz=True)
                    else:
                        self.set_estado("aguardando")
                elif linha.startswith("ERRO:"):
                    self.voz_ok = False
                    self._mostrar("Kai", "Voz indisponível neste PC (" + linha[5:] +
                                  "). Verifique o microfone e o reconhecimento de fala "
                                  "pt-BR do Windows. O chat por texto continua.")
                    self.set_estado("aguardando")
                    break
        except Exception as e:
            self._mostrar("Kai", f"Voz não iniciou ({e}). Chat por texto continua.")

    def ouvir_agora(self):
        self.abrir_chat()
        if not IS_WINDOWS:
            self.responder("A escuta por voz usa o reconhecimento do Windows; "
                           "aqui use o texto.")
            return
        if self.proc_voz and self.proc_voz.poll() is None:
            bip()
            self.responder('Estou escutando. Diga "Kai" e depois o comando.', falar=True)
        else:
            self.responder("Reiniciando a escuta… diga \"Kai\" em seguida.")
            threading.Thread(target=self._iniciar_escuta, daemon=True).start()

    def falar(self, texto):
        if not self.config.get("voz_ligada",True): return
        self.set_estado("falando")
        def _fala():
            try:
                if IS_WINDOWS:
                    script = PASTA_LOCAL / "fala-kai.ps1"
                    if not script.exists():
                        script.write_text(PS_FALA, encoding="utf-8")
                    subprocess.run(
                        ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
                         "-File", str(script), "-Texto", texto[:600]],
                        timeout=60,
                        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            except Exception:
                pass
            finally:
                if self.estado == "falando":
                    self.set_estado("aguardando")
        threading.Thread(target=_fala, daemon=True).start()

    # ---------- baixar completo / copiar código (sempre visíveis) ----------
    def abrir_codigo_korvil(self):
        """Página de desbloqueio do KORVIL no PC: código próprio
        (qualquer caractere) ou padrão próprio desenhado, hash local.
        Nunca a senha do Windows, nunca código em texto."""
        tk = self.tk
        janela = tk.Toplevel(self.root)
        janela.title("KORVIL — código próprio")
        janela.configure(bg="#0b0018")
        janela.attributes("-topmost", True)
        tk.Label(janela, text="Código próprio do KORVIL", bg="#0b0018",
                 fg="#00f5d4", font=("Segoe UI", 13, "bold")).pack(padx=14, pady=8)
        tk.Label(janela, text="Diferente da senha do Windows. Aceita números, "
                 "letras, sinais ou mistura. Guardado só como hash neste PC.",
                 bg="#0b0018", fg="#e8e0ff", wraplength=340).pack(padx=14)
        campo = tk.Entry(janela, show="•", bg="#150330", fg="#ffffff",
                         insertbackground="#00f5d4", relief="flat",
                         font=("Segoe UI", 12))
        campo.pack(fill="x", padx=14, pady=8, ipady=5)
        estado = tk.Label(janela, text=("Código já criado neste PC."
                          if self.config.get("codigo_korvil_hash")
                          else "Nenhum código ainda neste PC."),
                          bg="#0b0018", fg="#b79cff")
        estado.pack(padx=14)
        def salvar():
            codigo = campo.get()
            if len(codigo) < 4:
                estado.configure(text="Código curto demais. Pelo menos 4.")
                return
            definir_codigo_korvil(self.config, codigo)
            campo.delete(0, "end")
            estado.configure(text="Código salvo como hash local, Criador.")
        def conferir():
            ok = conferir_codigo_korvil(self.config, campo.get())
            campo.delete(0, "end")
            estado.configure(text="Código certo, Criador. KORVIL liberado."
                             if ok else "Código diferente, Criador.")
        linha = tk.Frame(janela, bg="#0b0018"); linha.pack(pady=6)
        tk.Button(linha, text="Salvar código", command=salvar, bg="#762ed0",
                  fg="white", relief="flat", padx=10).pack(side="left", padx=4)
        tk.Button(linha, text="Conferir", command=conferir, bg="#1a0533",
                  fg="#e8e0ff", relief="flat", padx=10).pack(side="left", padx=4)
        tk.Label(janela, text="Padrão próprio do KORVIL (clica nos pontinhos "
                 "na tua ordem; padrão do Windows fica manual):",
                 bg="#0b0018", fg="#e8e0ff", wraplength=340).pack(padx=14, pady=(8, 2))
        padrao = []
        grade = tk.Frame(janela, bg="#0b0018"); grade.pack(pady=4)
        for lin in range(3):
            for col in range(3):
                numero = lin * 3 + col + 1
                tk.Button(grade, text="●", width=4,
                          command=lambda n=numero: padrao.append(n),
                          bg="#150330", fg="#00f5d4", relief="flat",
                          font=("Segoe UI", 14)).grid(row=lin, column=col, padx=4, pady=4)
        def salvar_padrao():
            if len(padrao) < 4:
                estado.configure(text="Clica em pelo menos 4 pontinhos.")
                return
            definir_codigo_korvil(self.config,
                                  "padrao:" + "".join(map(str, padrao)))
            padrao.clear()
            estado.configure(text="Padrão salvo como hash local, Criador.")
        def conferir_padrao():
            ok = conferir_codigo_korvil(
                self.config, "padrao:" + "".join(map(str, padrao)))
            padrao.clear()
            estado.configure(text="Padrão certo, Criador. KORVIL liberado."
                             if ok else "Padrão diferente, Criador.")
        linha2 = tk.Frame(janela, bg="#0b0018"); linha2.pack(pady=6)
        tk.Button(linha2, text="Salvar padrão", command=salvar_padrao,
                  bg="#762ed0", fg="white", relief="flat", padx=10).pack(side="left", padx=4)
        tk.Button(linha2, text="Conferir padrão", command=conferir_padrao,
                  bg="#1a0533", fg="#e8e0ff", relief="flat", padx=10).pack(side="left", padx=4)
        tk.Button(janela, text="Fechar", command=janela.destroy, bg="#1a0533",
                  fg="#e8e0ff", relief="flat", padx=10).pack(pady=(2, 10))
        campo.focus_set()


    def baixar_completo(self):
        def _baixa():
            self.set_estado("executando")
            try:
                destino = Path.home() / "Downloads" / "korvil-kai-computador-v18.zip"
                destino.parent.mkdir(parents=True, exist_ok=True)
                req = urllib.request.Request(URL_ZIP, headers={"User-Agent": "KORVIL-Kai-PC/18"})
                with urllib.request.urlopen(req, timeout=30) as r:
                    destino.write_bytes(r.read())
                self.responder(f"Arquivo completo baixado em: {destino}")
            except Exception:
                # Sem internet/repo ainda: copia o próprio programa completo.
                try:
                    destino = Path.home() / "Downloads" / "korvil-kai-pc.pyw"
                    destino.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copyfile(Path(__file__).resolve(), destino)
                    self.responder(f"Sem acesso ao repositório agora; copiei o programa "
                                   f"completo para: {destino}")
                except Exception as e:
                    self.responder(f"Não consegui baixar agora ({e}). Link: {URL_ZIP}")
            finally:
                self.set_estado("aguardando")
        threading.Thread(target=_baixa, daemon=True).start()

    def copiar_codigo(self):
        try:
            codigo = Path(__file__).resolve().read_text(encoding="utf-8")
            self.root.clipboard_clear()
            self.root.clipboard_append(codigo)
            self.root.update()
            self.responder(f"Código completo copiado ({len(codigo)} caracteres). "
                           "É só colar onde quiser.")
        except Exception as e:
            self.responder(f"Não consegui copiar o código ({e}).")

    # ---------- atualização interna por cima (sem apagar, preservando local) ----------
    def checar_atualizacao(self, manual=False):
        try:
            req = urllib.request.Request(URL_VERSAO, headers={"User-Agent": "KORVIL-Kai-PC/18"})
            with urllib.request.urlopen(req, timeout=15) as r:
                info = json.loads(r.read().decode("utf-8"))
            novo = int(info.get("versionCode", 0))
            if novo > VERSION_CODE:
                url = info.get("url_programa") or URL_PROGRAMA
                self.root.after(0, lambda: self._oferecer_atualizacao(info, url))
            elif manual:
                self.responder(f"Você já está na versão mais nova (v{VERSION_CODE} / {VERSION_NAME}).")
        except Exception:
            if manual:
                self.responder("Não consegui conferir a atualização agora (sem internet "
                               "ou página ainda não publicada). Nada foi alterado.")

    def _oferecer_atualizacao(self, info, url):
        self.abrir_chat()
        nome = info.get("versionName", "")
        self.responder(f"Tem atualização: v{info.get('versionCode')} {nome}. "
                       "Atualiza por cima, sem desinstalar, preservando suas "
                       "configurações, chaves e conversa deste PC.")
        # v46 regra do dono: atualiza SOZINHO por cima, sem baixar de novo
        # nem perguntar; versao antiga guardada ao lado, config/chaves ficam.
        threading.Thread(target=self._aplicar_atualizacao, args=(url,), daemon=True).start()

    def _aplicar_atualizacao(self, url):
        self.set_estado("executando")
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "KORVIL-Kai-PC/18"})
            with urllib.request.urlopen(req, timeout=60) as r:
                novo_codigo = r.read().decode("utf-8")
            compile(novo_codigo, "korvil-kai-pc.pyw", "exec")  # só troca se for válido
            if "VERSION_CODE" not in novo_codigo:
                raise ValueError("arquivo baixado não é o programa do Kai")
            atual = Path(__file__).resolve()
            copia = atual.with_name(f"korvil-kai-pc-v{VERSION_CODE}.pyw")
            if copia.exists():
                copia = atual.with_name(
                    f"korvil-kai-pc-v{VERSION_CODE}-{datetime.now():%Y%m%d-%H%M%S}.pyw")
            shutil.copyfile(atual, copia)          # versão antiga guardada, nunca apagada
            tmp = atual.with_name("korvil-kai-pc-novo.pyw")
            tmp.write_text(novo_codigo, encoding="utf-8")
            try:
                import base64 as _b64
                for _n in ("korvil.ico","korvil-bola.png","korvil.png","Instalar-KORVIL.pyw"):
                    _u=BASE_REPO+_n+(".b64" if not _n.endswith(".pyw") else "")
                    with urllib.request.urlopen(urllib.request.Request(_u,headers={"User-Agent":"KORVIL-PC"}),timeout=30) as _r:
                        _d=_r.read()
                    (atual.parent/_n).write_bytes(_b64.b64decode(_d) if _n.endswith((".ico",".png")) else _d)
            except Exception: pass
            tmp.replace(atual)                     # troca só o programa; config fica local
            self.responder(f"Atualizado. Versão antiga guardada em {copia.name}. Reiniciando…")
            time.sleep(1)
            subprocess.Popen([sys.executable, str(atual)])
            self.root.after(0, self.root.destroy)
        except Exception as e:
            self.responder(f"Atualização não aplicada ({e}). Nada foi alterado.")
            self.set_estado("aguardando")

    # ---------- comandos do PC + IA ----------
    def processar(self, texto, por_voz=False):
        # Cadastro de chave: NOME = chave  (só local, nunca ecoada nem no auto-save)
        m = re.match(r"^\s*([A-Za-z_][A-Za-z0-9_ ]*?)\s*=\s*(\S+)\s*$", texto)
        eh_chave = bool(m and re.search(r"(key|chave|api|token|openai|gemini)",
                                        normalizar(m.group(1))))
        if not por_voz:
            self._mostrar("Você", (m.group(1).strip().upper() + " = •••••••• (oculta)")
                          if eh_chave else texto)
        if eh_chave:
            nome = re.sub(r"\s+", "_", m.group(1).strip().upper())
            if "GEMINI" in nome or "GOOGLE" in nome:
                nome = "GEMINI_API_KEY"
            elif "OPENAI" in nome or "GPT" in nome:
                nome = "OPENAI_API_KEY"
            chaves = self.config.setdefault("chaves", {})
            chaves[nome] = m.group(2)
            salvar_json(ARQ_CONFIG, self.config)
            self._confirmar_chaves_grande([nome])
            self.responder(f"Chave {nome} salva só neste computador. Ela não vai para o código nem para o repositório.",
                           falar=por_voz)
            return
        threading.Thread(target=self._executar, args=(texto, por_voz), daemon=True).start()

    def _confirmar(self, pergunta):
        resultado = {}
        def _pergunta():
            resultado["ok"] = self.messagebox.askyesno("KORVIL — confirmar", pergunta)
        self.root.after(0, _pergunta)
        for _ in range(600):
            if "ok" in resultado:
                return resultado["ok"]
            time.sleep(0.1)
        return False

    def _tecla_midia(self, vk):
        if not IS_WINDOWS:
            return False
        try:
            import ctypes
            ctypes.windll.user32.keybd_event(vk, 0, 0, 0)
            ctypes.windll.user32.keybd_event(vk, 0, 2, 0)  # soltar
            return True
        except Exception:
            return False

    def _executar(self, texto, por_voz):
        self.set_estado("executando")
        t = normalizar(texto)
        resp = None
        try:
            resp = self._comando_local(texto, t, por_voz)
            if resp is None:
                resp = self._resposta_ia(texto)
        except Exception as e:
            resp = f"Deu erro aqui, Criador: {e}"
        finally:
            self.set_estado("aguardando")
        if resp:
            self.responder(resp, falar=por_voz)

    def _comando_local(self, texto, t, por_voz):
        if t == "desbloquear" or t.startswith("desbloquear "):
            resto = texto[12:].strip() if len(texto) > 12 else ""
            if resto and self.config.get("codigo_korvil_hash"):
                ok = conferir_codigo_korvil(self.config, resto)
                self.responder("Código certo, Criador. KORVIL liberado."
                               if ok else "Código diferente, Criador.",
                               falar=por_voz)
                return True
            self.root.after(0, self.abrir_codigo_korvil)
            self.responder("Abrindo o código próprio do KORVIL, Criador. "
                           "Nunca me fala a senha do Windows.", falar=por_voz)
            return True
        agora = datetime.now()
        # destrutivo / pagamento / envio: sempre confirmação na tela
        if re.search(r"\b(apagar|deletar|excluir|formatar|pagar|pagamento|pix|"
                     r"enviar (email|e-mail|mensagem)|desligar|reiniciar)\b", t):
            if not self._confirmar(f'Confirmar este comando?\n\n"{texto}"\n\n'
                                   "Comando destrutivo/pagamento/envio nunca roda sem sua confirmação."):
                return "Cancelado, Criador. Nada foi feito."
            if "desligar" in t and IS_WINDOWS:
                subprocess.Popen(["shutdown", "/s", "/t", "30"])
                return "Desligando em 30 segundos. Para cancelar: shutdown /a no Executar."
            if "reiniciar" in t and IS_WINDOWS:
                subprocess.Popen(["shutdown", "/r", "/t", "30"])
                return "Reiniciando em 30 segundos. Para cancelar: shutdown /a no Executar."
            return ("Confirmado, mas eu não apago arquivos nem faço pagamento/envio "
                    "sozinho pelo PC. Faço isso com você, passo a passo, na tela certa.")
        if re.search(r"\b(horas|que horas)\b", t):
            return f"São {agora:%H:%M}, Criador."
        if re.search(r"\b(data|que dia|dia de hoje)\b", t):
            return f"Hoje é {agora:%d/%m/%Y}, Criador."
        if "volume" in t or t in ("mudo", "silencio", "som"):
            if "mudo" in t or "silencio" in t:
                ok = self._tecla_midia(0xAD)  # VK_VOLUME_MUTE
                return "Mudo alternado." if ok else "Volume por tecla de mídia só no Windows."
            subir = not any(p in t for p in ("diminuir", "abaixar", "baixo", "menos"))
            ok = all(self._tecla_midia(0xAF if subir else 0xAE) for _ in range(4))
            return ("Volume aumentado." if subir else "Volume diminuído.") if ok else \
                   "Volume por tecla de mídia só no Windows."
        if any(p in t for p in ("pausar", "play", "tocar musica", "continuar musica")):
            return "Play/pause enviado." if self._tecla_midia(0xB3) else "Mídia só no Windows."
        if "proxima musica" in t or "pular musica" in t:
            return "Próxima faixa." if self._tecla_midia(0xB0) else "Mídia só no Windows."
        if "bloquear" in t and ("tela" in t or "computador" in t or "pc" in t):
            if IS_WINDOWS:
                try:
                    import ctypes
                    ctypes.windll.user32.LockWorkStation()
                    return "Tela bloqueada."
                except Exception:
                    pass
            return "Bloquear a tela assim só funciona no Windows."
        if any(p in t for p in ("captura de tela", "print da tela", "tirar print", "screenshot")):
            try:
                from PIL import ImageGrab
                pasta = Path.home() / "Pictures" / "KORVIL"
                pasta.mkdir(parents=True, exist_ok=True)
                arq = pasta / f"captura-{agora:%Y%m%d-%H%M%S}.png"
                ImageGrab.grab().save(arq)
                return f"Captura salva em: {arq}"
            except Exception:
                return ("Captura de tela precisa do Pillow neste PC "
                        "(instale uma vez: py -m pip install pillow). "
                        "Enquanto isso: Win+Shift+S recorta a tela.")
        if any(p in t for p in ("fechar o chat", "minimizar", "fechar chat", "esconder")):
            self.root.after(0, self.fechar_chat)
            return "Chat minimizado. A bolinha continua aqui; clique nela para voltar."
        if "baixar arquivo completo" in t or t == "baixar":
            self.root.after(0, self.baixar_completo)
            return "Baixando o arquivo completo…"
        if "copiar codigo" in t:
            self.root.after(0, self.copiar_codigo)
            return ""
        if t in ("atualizar", "verificar atualizacao", "checar atualizacao"):
            self.checar_atualizacao(manual=True)
            return ""
        m = re.match(r"^(?:pesquisar|buscar|procurar)(?: no google)?\s+(.+)$", t)
        if m:
            webbrowser.open("https://www.google.com/search?q=" +
                            urllib.parse.quote(m.group(1)))
            return f"Pesquisando no Google: {m.group(1)}"
        m = re.match(r"^(?:abrir|abre|iniciar)\s+(.+)$", t)
        if m:
            return self._abrir(m.group(1).strip())
        if t in ("ajuda", "o que voce faz", "comandos"):
            return ("Posso: abrir app/site pelo nome (\"abrir youtube\", \"abrir calculadora\"), "
                    "pesquisar no Google, volume/mudo, play/pause, bloquear a tela, "
                    "captura de tela, horas/data, minimizar o chat, baixar o arquivo "
                    "completo, copiar o código completo e verificar atualização. "
                    "Chamando \"Kai\" por voz eu acordo com bip. "
                    "Para respostas de IA completas, cole uma vez no chat: "
                    "OPENAI_API_KEY = sua-chave  (ou GEMINI_API_KEY = sua-chave) — "
                    "fica salva só neste PC.")
        if t in ("oi", "ola", "kai", "ei kai"):
            return FRASE_OUVINDO
        return None  # vai para a IA (ou resposta local sem chave)

    def _abrir(self, alvo):
        sites = {"youtube": "https://www.youtube.com", "google": "https://www.google.com",
                 "github": "https://github.com", "gmail": "https://mail.google.com",
                 "whatsapp": "https://web.whatsapp.com", "instagram": "https://www.instagram.com"}
        apps = {"calculadora": "calc", "bloco de notas": "notepad", "notas": "notepad",
                "explorador": "explorer", "arquivos": "explorer", "paint": "mspaint",
                "chrome": "chrome", "edge": "msedge", "spotify": "spotify",
                "configuracoes": "ms-settings:", "terminal": "wt", "cmd": "cmd"}
        if alvo in sites:
            webbrowser.open(sites[alvo])
            return f"Abrindo {alvo}."
        if re.match(r"^[\w-]+(\.[\w-]+)+(/\S*)?$", alvo):
            webbrowser.open("https://" + alvo)
            return f"Abrindo https://{alvo}"
        if alvo in apps:
            try:
                if IS_WINDOWS and apps[alvo].endswith(":"):
                    os.startfile(apps[alvo])
                else:
                    subprocess.Popen([apps[alvo]], shell=IS_WINDOWS)
                return f"Abrindo {alvo}."
            except Exception:
                return f"Não achei {alvo} instalado neste PC."
        webbrowser.open("https://www.google.com/search?q=" + urllib.parse.quote(alvo))
        return f"Não conheço \"{alvo}\" como app/site; pesquisei no Google para você."

    def _resposta_ia(self, texto):
        chaves = self.config.get("chaves", {})
        sistema = ("Você é o Kai, do KORVIL, assistente pessoal do Criador no computador. "
                   "Responda em pt-BR, curto e direto. Se pedirem comando do PC que você "
                   "não executou, diga o comando exato que ele pode falar/digitar.")
        historico = [{"role": "system", "content": sistema}]
        for msg in self.conversa[-12:]:
            papel = "user" if msg.get("quem", "").startswith("Você") else "assistant"
            historico.append({"role": papel, "content": msg.get("texto", "")})
        historico.append({"role": "user", "content": texto})
        try:
            if chaves.get("OPENAI_API_KEY"):
                corpo = json.dumps({"model": self.config.get("modelo_openai", "gpt-4o-mini"),
                                    "messages": historico}).encode()
                req = urllib.request.Request(
                    "https://api.openai.com/v1/chat/completions", data=corpo,
                    headers={"Content-Type": "application/json",
                             "Authorization": "Bearer " + chaves["OPENAI_API_KEY"]})
                with urllib.request.urlopen(req, timeout=60) as r:
                    dados = json.loads(r.read().decode())
                return dados["choices"][0]["message"]["content"].strip()
            if chaves.get("GEMINI_API_KEY"):
                conteudo = "\n".join(m["content"] for m in historico)
                corpo = json.dumps({"contents": [{"parts": [{"text": conteudo}]}]}).encode()
                modelo = self.config.get("modelo_gemini", "gemini-2.0-flash")
                req = urllib.request.Request(
                    f"https://generativelanguage.googleapis.com/v1beta/models/{modelo}:generateContent",
                    data=corpo,
                    headers={"Content-Type": "application/json",
                             "x-goog-api-key": chaves["GEMINI_API_KEY"]})
                with urllib.request.urlopen(req, timeout=60) as r:
                    dados = json.loads(r.read().decode())
                return dados["candidates"][0]["content"]["parts"][0]["text"].strip()
        except urllib.error.HTTPError as e:
            return (f"A IA respondeu erro {e.code} (chave/modelo/limite). "
                    "Confira a chave cadastrada; ela continua só neste PC.")
        except Exception as e:
            return f"Não consegui falar com a IA agora ({e}). Comandos do PC seguem funcionando."
        # sem chave: responde local e pede as chaves uma vez
        if not self.config.get("pediu_chaves"):
            self.config["pediu_chaves"] = True
            salvar_json(ARQ_CONFIG, self.config)
            return ("Estou sem chave de IA neste PC, Criador. Comandos do computador "
                    "eu já executo (diga \"ajuda\"). Para eu conversar com IA completa, "
                    "cole aqui uma vez:  OPENAI_API_KEY = sua-chave   ou   "
                    "GEMINI_API_KEY = sua-chave   — fica salva só neste computador, "
                    "nunca no código nem no repositório.")
        return ("Sem chave de IA neste PC eu respondo localmente. Diga \"ajuda\" para "
                "os comandos, ou cole OPENAI_API_KEY = sua-chave para ativar a IA.")


def main():
    try:
        app = KaiPC()
    except Exception as e:
        # Sem interface gráfica (ex.: teste fora do Windows): não trava, avisa.
        print(f"KORVIL/Kai PC v{VERSION_CODE} ({VERSION_NAME}): interface não abriu ({e}).")
        print("No Windows, abra com iniciar-korvil-kai.bat (Python 3 com tkinter).")
        return 1
    app.responder(f"Kai no computador, v{VERSION_CODE} ({VERSION_NAME}) — igual ao celular, "
                  "só muda a plataforma. Clique na bolinha para abrir/fechar o chat, "
                  "arraste para mover, ou chame \"Kai\" por voz. Diga \"ajuda\" para os comandos.")
    app.root.mainloop()
    return 0


if __name__ == "__main__":
    sys.exit(main())
