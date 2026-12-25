#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""KORVIL V93 - Espelhar Celular no PC, PORTATIL, SEM INSTALAR.

Uso facil igual antes, visual igual: abre este arquivo, digita qualquer
senha (so na primeira vez), clica CONECTAR ESPELHADO. O pedido vai
direto pro app KORVIL do celular ja com a senha certa e la e SO clicar
ATIVAR - sem digitar de novo, sem pedir captura/espelho de tela no
celular. Ao ativar, ja conecta no espelho REAL: visualizador nativo
real (ADB Wi-Fi + scrcpy oficial --turn-screen-off), nada falso, nao e
gravacao. O celular fica normal, tela apagada; mexer no PC faz real
nele. So mostra no celular se desbloquear pelo PC (Alt+P + PIN na
janela do espelho) ou desbloqueio fisico.

Conexao e pareamento salvos pra sempre (so hash da senha + endereco,
em %APPDATA%\\KORVIL): nas proximas vezes abre e reconecta SOZINHO,
sem CONECTAR, sem ATIVAR, sem senha e sem parear de novo. So pede de
novo se apagar a conexao salva (botao nesta janela) ou trocar de
aparelho. Mesmo index unico do app/PC/espelho: INDEX_CANONICO. Na primeirissima vez, se o PC nunca pareou com o
celular, aparecem porta+codigo de parear (Depuracao Wi-Fi) uma unica
vez - limite do Android, depois nunca mais.

Clone REAL do celular: com internet/Wi-Fi tudo que fizer aqui atualiza
direto no celular e vice-versa; offline fica salvo na fila e aplica
sozinho ao conectar, sem perder nem duplicar.
Sem instalar, sem atalho, sem iniciar com o Windows, sem abrir
sozinho, sem chat. Fechou a janela, acabou. Mesmo Wi-Fi nos dois.
"""
import hashlib
import json
import os
import re
import shutil
import socket
import subprocess
import threading
import time
import tkinter as tk
import urllib.parse
import urllib.request
import webbrowser
import zipfile

UDP = 47681
TCP = 47682
VERSAO = 92
INDEX_CANONICO = "https://korvil-app.github.io/korvil-app/app/index.html"  # V93: index unico app/PC/espelho
API_SCRCPY = "https://api.github.com/repos/Genymobile/scrcpy/releases/latest"


def hash_senha(senha):
    # mesmo prefixo da V78: o hash salvo no celular continua valendo
    return hashlib.sha256(("KORVIL-ESPELHO-V78:" + senha).encode("utf-8")).hexdigest()


def caminho_salvo():
    base = os.environ.get("APPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "espelho-conexao.json")


def ler_salvo():
    dados = {}
    for nome in ("espelho-conexao.json", "espelho-real.json"):
        try:
            base = os.environ.get("APPDATA") or os.path.expanduser("~")
            with open(os.path.join(base, "KORVIL", nome), encoding="utf-8") as f:
                d = json.load(f)
            if isinstance(d, dict):
                for k, v in d.items():
                    dados.setdefault(k, v)
        except Exception:
            pass
    return dados


def salvar_conexao(senha_hash, ip, adb_ip="", adb_porta=""):
    """Salva pra sempre: so hash + enderecos. Nunca a senha em claro."""
    try:
        caminho = caminho_salvo()
        os.makedirs(os.path.dirname(caminho), exist_ok=True)
        atual = ler_salvo()
        # V93: aceitou em qualquer lugar (pedido/link) = aceito pra
        # sempre dos dois lados; reconecta sem senha/ATIVAR de novo.
        atual.update({"senha_hash": senha_hash, "ip": ip, "versao": VERSAO,
                      "aceito_pra_sempre": True, "index": INDEX_CANONICO})
        if adb_ip:
            atual["adb_ip"] = adb_ip
        if adb_porta:
            atual["adb_porta"] = str(adb_porta)
        with open(caminho, "w", encoding="utf-8") as f:
            json.dump(atual, f)
        # compatibilidade com o arquivo REAL da V81
        with open(os.path.join(os.path.dirname(caminho), "espelho-real.json"),
                  "w", encoding="utf-8") as f:
            json.dump({"ip": atual.get("adb_ip", ip),
                       "porta": atual.get("adb_porta", ""), "versao": VERSAO}, f)
    except Exception:
        pass


def salvar_contato(email, telefone):
    """V93: contato do pedido configuravel, salvo SO neste PC
    (%APPDATA%\\KORVIL\\espelho-conexao.json). Nunca no codigo/zip."""
    try:
        caminho = caminho_salvo()
        os.makedirs(os.path.dirname(caminho), exist_ok=True)
        atual = ler_salvo()
        atual["contato_email"] = (email or "").strip()
        atual["contato_telefone"] = re.sub(r"[^0-9+]", "", telefone or "")
        with open(caminho, "w", encoding="utf-8") as f:
            json.dump(atual, f)
        return atual
    except Exception:
        return {}

def enviar(ip, req, timeout=8):
    with socket.create_connection((ip, TCP), timeout=timeout) as s:
        s.settimeout(timeout)
        s.sendall((json.dumps(req) + "\n").encode("utf-8"))
        dados = b""
        while not dados.endswith(b"\n"):
            parte = s.recv(262144)
            if not parte:
                break
            dados += parte
    return json.loads(dados.decode("utf-8")) if dados else None

# ---- V93 fila offline do espelho/sincronizacao (lado PC) ----
# Online (qualquer internet/Wi-Fi): sync manda/aplica na hora, dos dois
# lados. Offline: tudo enfileirado aqui fica salvo em
# %APPDATA%\KORVIL\fila-sync-v85.json (sobrevive fechar/reabrir) e, ao
# conectar, aplica sozinho no celular sem perder e sem duplicar (ID
# unico, so sai da fila com confirmacao do celular). Conflito: mantem
# os dois no registro, vale o mais novo. Senha/chave/token/codigo de
# desbloqueio NUNCA entra na fila.
import uuid as _uuid
_FILA_TRAVA = threading.Lock()
_SEGREDO = re.compile(r"(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\-]{8,}")


def _caminho_fila():
    base = os.environ.get("APPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "fila-sync-v85.json")


def _ler_fila():
    try:
        with open(_caminho_fila(), encoding="utf-8") as f:
            d = json.load(f)
        d.setdefault("pendentes", []); d.setdefault("aplicados", [])
        d.setdefault("estado", {}); d.setdefault("registro", [])
        d.setdefault("confirmar", [])
        return d
    except Exception:
        return {"pendentes": [], "aplicados": [], "estado": {},
                "registro": [], "confirmar": []}


def _salvar_fila(d):
    caminho = _caminho_fila()
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    tmp = caminho + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False)
    os.replace(tmp, caminho)  # atomico: nao corrompe se fechar no meio


def _sensivel(chave, valor):
    k = (chave or "").lower()
    if any(x in k for x in ("senha", "chave", "token", "cofre", "codigo",
                            "api", "password", "secret", "pin")):
        return True
    return bool(_SEGREDO.search(valor or ""))


def enfileirar_pc(tipo, chave, valor):
    """Enfileira pro celular. Retorna ID ou '' se recusado (segredo)."""
    if not tipo or valor is None or _sensivel(chave, valor):
        return ""
    with _FILA_TRAVA:
        d = _ler_fila()
        for o in d["pendentes"]:
            if (o.get("tipo") == tipo and o.get("chave") == (chave or "")
                    and o.get("valor") == valor):
                return o["id"]  # nao duplica
        item = {"id": "pc-%d-%s" % (int(time.time() * 1000),
                                    _uuid.uuid4().hex[:8]),
                "tipo": tipo, "chave": chave or "", "valor": valor,
                "quando": int(time.time() * 1000), "origem": "pc"}
        d["pendentes"].append(item)
        d["registro"] = (d["registro"] + ["enfileirou %s %s" % (tipo, chave)])[-200:]
        _salvar_fila(d)
        return item["id"]


def aplicar_recebidos_pc(itens):
    """Aplica itens do celular neste PC. Idempotente. Retorna confirmados."""
    confirmados = []
    if not itens:
        return confirmados
    with _FILA_TRAVA:
        d = _ler_fila()
        feitos = set(d["aplicados"])
        for o in itens:
            oid = o.get("id", "")
            if not oid:
                continue
            if oid in feitos:
                confirmados.append(oid); continue  # nao duplica
            if _sensivel(o.get("chave"), o.get("valor")):
                feitos.add(oid); confirmados.append(oid)
                d["registro"].append("recusou item com segredo")
                continue
            tipo, chave, valor = o.get("tipo"), o.get("chave", ""), o.get("valor", "")
            quando = o.get("quando", 0)
            if tipo in ("config", "index"):
                atual = d["estado"].get(chave)
                if atual and atual.get("valor") != valor and atual.get("quando", 0) > quando:
                    d["registro"].append(
                        "conflito %s: mantido o mais novo deste PC; o do "
                        "celular ficou no registro: %s" % (chave, valor))
                else:
                    d["estado"][chave] = {"valor": valor, "quando": quando}
            elif tipo in ("agenda", "ponte", "creditos"):
                linhas = set(filter(None, str(d["estado"].get(tipo, {}).get("valor", "")).split("\n")))
                linhas.update(filter(None, str(valor).split("\n")))
                d["estado"][tipo] = {"valor": "\n".join(sorted(linhas)), "quando": quando}
            else:
                d["estado"]["%s:%s" % (tipo, chave)] = {"valor": valor, "quando": quando}
            feitos.add(oid); confirmados.append(oid)
            d["registro"].append("aplicou %s %s (%s)" % (tipo, chave, oid))
        d["aplicados"] = list(feitos)[-1000:]
        d["registro"] = d["registro"][-200:]
        _salvar_fila(d)
    return confirmados


def sincronizar_fila_pc(ip, token):
    """Uma volta de sync com o celular. True se conectou (online)."""
    with _FILA_TRAVA:
        d = _ler_fila()
        pendentes, confirmar = list(d["pendentes"]), list(d["confirmar"])
        estado = d["estado"]
    req = {"tipo": "sync", "token": token,
           "agenda": estado.get("agenda", {}).get("valor", ""),
           "ponte": estado.get("ponte", {}).get("valor", ""),
           "creditos": estado.get("creditos", {}).get("valor", ""),
           "fila_sync": pendentes, "fila_confirmados": confirmar}
    r = enviar(ip, req, timeout=8)
    if not r or not r.get("ok"):
        return False  # offline/sem resposta: fila continua salva
    confirmados_celular = aplicar_recebidos_pc(r.get("fila_sync") or [])
    with _FILA_TRAVA:
        d = _ler_fila()
        ok_ids = set(r.get("fila_confirmados") or [])
        antes = len(d["pendentes"])
        d["pendentes"] = [o for o in d["pendentes"] if o.get("id") not in ok_ids]
        d["confirmar"] = confirmados_celular
        if antes != len(d["pendentes"]):
            d["registro"] = (d["registro"] + [
                "sincronizou %d item(ns) da fila" % (antes - len(d["pendentes"]))])[-200:]
        _salvar_fila(d)
    return True


def fila_pendentes_pc():
    with _FILA_TRAVA:
        return len(_ler_fila()["pendentes"])


def descobrir_celular(espera=7, ip_salvo=""):
    achados = []
    if ip_salvo:
        achados.append(ip_salvo)
    fim = time.time() + espera
    try:
        ds = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        ds.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        ds.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        ds.bind(("", UDP))
        ds.settimeout(1.0)
    except OSError:
        return achados
    ultimo_chamado = 0
    while time.time() < fim:
        if time.time() - ultimo_chamado > 2:
            ultimo_chamado = time.time()
            try:
                ds.sendto(("KORVIL-MESH|computador|%d" % VERSAO).encode(),
                          ("255.255.255.255", UDP))
            except OSError:
                pass
        try:
            dados, end = ds.recvfrom(512)
        except socket.timeout:
            continue
        except OSError:
            break
        msg = dados.decode("utf-8", "ignore")
        if msg.startswith("KORVIL-MESH|celular"):
            if end[0] not in achados:
                achados.insert(0, end[0])
            break
    ds.close()
    return achados


# ---- espelho REAL (scrcpy oficial portatil, sem instalar) ----
def pasta_portatil():
    base = os.environ.get("LOCALAPPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "scrcpy")


def achar_ferramentas():
    aqui = os.path.dirname(os.path.abspath(__file__)) if "__file__" in globals() else os.getcwd()
    candidatos = [aqui, os.path.join(aqui, "scrcpy"), pasta_portatil()]
    if os.path.isdir(pasta_portatil()):
        for nome in os.listdir(pasta_portatil()):
            candidatos.append(os.path.join(pasta_portatil(), nome))
    for pasta in candidatos:
        s = os.path.join(pasta, "scrcpy.exe")
        a = os.path.join(pasta, "adb.exe")
        if os.path.isfile(s) and os.path.isfile(a):
            return s, a
    s, a = shutil.which("scrcpy"), shutil.which("adb")
    if s and a:
        return s, a
    return None, None


def baixar_scrcpy(log):
    log("Baixando espelho real oficial (scrcpy) — só na primeira vez…")
    req = urllib.request.Request(API_SCRCPY, headers={"User-Agent": "KORVIL-V82"})
    with urllib.request.urlopen(req, timeout=60) as r:
        rel = json.load(r)
    asset = None
    for a in rel.get("assets", []):
        n = a.get("name", "")
        if n.startswith("scrcpy-win64") and n.endswith(".zip"):
            asset = a
            break
    if not asset:
        raise RuntimeError("nao achei o scrcpy Windows oficial")
    destino = pasta_portatil()
    os.makedirs(destino, exist_ok=True)
    zip_path = os.path.join(destino, asset["name"])
    log("Baixando " + asset["name"] + " …")
    urllib.request.urlretrieve(asset["browser_download_url"], zip_path)
    with zipfile.ZipFile(zip_path) as z:
        z.extractall(destino)
    try:
        os.remove(zip_path)
    except Exception:
        pass
    s, a = achar_ferramentas()
    if not s:
        raise RuntimeError("baixou mas nao achei scrcpy.exe/adb.exe")
    log("Pronto: espelho real baixado (portátil, sem instalar).")
    return s, a


def rodar(cmd, timeout=60):
    flags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
    p = subprocess.run(cmd, capture_output=True, text=True,
                       timeout=timeout, creationflags=flags)
    return p.returncode, (p.stdout or "") + (p.stderr or "")


def parse_mdns(texto):
    achados = []
    for linha in texto.splitlines():
        if "_adb-tls-connect" in linha:
            m = re.search(r"(\d+\.\d+\.\d+\.\d+):(\d+)", linha)
            if m:
                achados.append((m.group(1), m.group(2)))
    return achados


class Espelho:
    def __init__(self, raiz):
        self.raiz = raiz
        self.ip = None
        self.token = ""
        self.pedido_id = ""
        self.rodando = False
        self.senha_hash = ""
        self.adb_ip = ""
        self.adb_porta = ""
        self.proc = None
        self.cheia = False
        self.salvo = ler_salvo()
        raiz.title("KORVIL - Espelhar Celular no PC (sem instalar) V93")
        raiz.configure(bg="#050b14")
        alt_tela = raiz.winfo_screenheight()
        altura = max(640, min(alt_tela - 70, 1080))
        largura = int(altura * 0.56)
        raiz.geometry("%dx%d" % (largura, altura))
        raiz.minsize(360, 560)

        self.topo = tk.Frame(raiz, bg="#050b14")
        self.topo.pack(fill="x")
        tk.Label(self.topo, text="📱💻 Espelhar celular no PC",
                 fg="#00e5ff", bg="#050b14", font=("Segoe UI", 16, "bold")).pack(pady=(10, 2))
        if self.salvo.get("senha_hash"):
            texto = ("✅ Conexão salva pra sempre.\n"
                     "Reconectando sozinho, sem senha e sem ATIVAR…")
        else:
            texto = ("Mesmo Wi-Fi nos dois. Digita qualquer senha aqui\n"
                     "(só desta vez) e no celular só clica ATIVAR.")
        tk.Label(self.topo, text=texto, fg="white", bg="#050b14",
                 font=("Segoe UI", 11)).pack()
        self.senha = tk.Entry(self.topo, show="*", font=("Segoe UI", 15), justify="center")
        self.senha.pack(padx=30, pady=8, fill="x")
        if not self.salvo.get("senha_hash"):
            self.senha.focus_set()
        self.botao = tk.Button(self.topo, text="CONECTAR ESPELHADO",
                               font=("Segoe UI", 14, "bold"), bg="#0a2a44", fg="white",
                               command=self.conectar)
        self.botao.pack(padx=30, fill="x", ipady=7)
        self.senha.bind("<Return>", lambda e: self.conectar())
        if self.salvo.get("senha_hash"):
            tk.Button(self.topo, text="Apagar conexão salva (pedir senha de novo)",
                      command=self.apagar_salva, bg="#1a0533", fg="#e8e0ff",
                      relief="flat", font=("Segoe UI", 9)).pack(padx=30, pady=(4, 0), fill="x")
            # V93: reconecta sozinho ao abrir, sem clicar CONECTAR
            raiz.after(700, self.conectar)

        # Pareamento: so aparece na primeirissima vez, se este PC ainda
        # nunca pareou com o celular (limite do Android). Depois, nunca.
        self.parear_frame = tk.Frame(raiz, bg="#050b14")
        tk.Label(self.parear_frame,
                 text="Só desta vez: no celular, Depuração Wi-Fi > Parear com código.\n"
                      "Põe aqui a porta + código que aparecer lá:",
                 fg="#ffe1a8", bg="#050b14", font=("Segoe UI", 10)).pack(pady=4)
        linha = tk.Frame(self.parear_frame, bg="#050b14")
        linha.pack()
        self.porta_parear = tk.Entry(linha, font=("Segoe UI", 14), width=10)
        self.porta_parear.pack(side="left", padx=4)
        self.codigo_parear = tk.Entry(linha, font=("Segoe UI", 14), width=10)
        self.codigo_parear.pack(side="left", padx=4)
        tk.Button(self.parear_frame, text="🔗 PAREAR E CONECTAR",
                  font=("Segoe UI", 12, "bold"), bg="#ffb020", fg="#00131c",
                  command=self.parear).pack(padx=30, pady=6, fill="x", ipady=5)

        self.status = tk.Label(raiz, text="Sem instalar nada. Fechou, acabou.",
                               fg="#c0c8d4", bg="#050b14", font=("Segoe UI", 10),
                               wraplength=520)
        self.status.pack(pady=4)
        botoes = tk.Frame(raiz, bg="#050b14")
        botoes.pack()
        for rotulo, tecla in (("◀ Voltar", "voltar"), ("⌂ Início", "inicio"),
                              ("▦ Recentes", "recentes"), ("⛶ Tela cheia", "cheia"),
                              ("✕ Parar", "parar")):
            tk.Button(botoes, text=rotulo, bg="#0a2a44", fg="white",
                      command=lambda t=tecla: self.tecla(t)).pack(side="left", padx=3)

        # V93 fila offline: digita comando/edicao, enfileira pro celular;
        # online vai na hora, offline aplica sozinho ao conectar.
        linha_fila = tk.Frame(raiz, bg="#050b14")
        linha_fila.pack(fill="x", padx=10, pady=(4, 0))
        self.fila_entrada = tk.Entry(linha_fila, font=("Segoe UI", 11))
        self.fila_entrada.pack(side="left", expand=True, fill="x")
        tk.Button(linha_fila, text="Salvar pro celular (fila)",
                  bg="#1a0533", fg="#e8e0ff", relief="flat",
                  font=("Segoe UI", 9), command=self.enfileirar_ui).pack(side="left", padx=4)
        self.fila_rotulo = tk.Label(raiz, fg="#8fd8ff", bg="#050b14",
                                    font=("Segoe UI", 9))
        self.fila_rotulo.pack()
        self._atualizar_fila_rotulo()
        # V93 botoes CEL/PC: aqui CEL selecionado (espelho real);
        # PC volta ao original sem apagar a conexao salva.
        linha_modo = tk.Frame(raiz, bg="#050b14"); linha_modo.pack(fill="x", padx=10, pady=(6, 0))
        tk.Button(linha_modo, text="💻 PC — original", command=self.voltar_pc_original,
                  bg="#1a0533", fg="#e8e0ff", relief="flat", font=("Segoe UI", 11, "bold")).pack(side="left", expand=True, fill="x", padx=2)
        tk.Button(linha_modo, text="📱 CEL — espelhado ●", command=self.conectar,
                  bg="#0a2a44", fg="#00e5ff", relief="flat", font=("Segoe UI", 11, "bold")).pack(side="left", expand=True, fill="x", padx=2)
        # V93 contato do pedido: configuravel, salvo so neste PC.
        # Canais abrem o app com mensagem+link prontos; envio
        # silencioso automatico sem servico nao existe (honesto).
        linha_c = tk.Frame(raiz, bg="#050b14"); linha_c.pack(fill="x", padx=10, pady=(6, 0))
        self.contato_email = tk.Entry(linha_c, font=("Segoe UI", 10))
        self.contato_email.insert(0, self.salvo.get("contato_email", ""))
        self.contato_email.pack(side="left", expand=True, fill="x", padx=2)
        self.contato_tel = tk.Entry(linha_c, font=("Segoe UI", 10), width=16)
        self.contato_tel.insert(0, self.salvo.get("contato_telefone", ""))
        self.contato_tel.pack(side="left", padx=2)
        tk.Button(linha_c, text="Salvar contato", command=self.salvar_contato_ui,
                  bg="#1a0533", fg="#e8e0ff", relief="flat", font=("Segoe UI", 9)).pack(side="left", padx=2)
        tk.Label(raiz, text="Contato (e-mail / telefone com DDI+DDD) fica só neste PC. Pedido abre pronto pra enviar — sem envio silencioso.",
                 fg="#8a94a6", bg="#050b14", font=("Segoe UI", 8), wraplength=520).pack()
        linha_p = tk.Frame(raiz, bg="#050b14"); linha_p.pack(fill="x", padx=10)
        for rotulo, canal in (("✉ E-mail", "email"), ("WhatsApp", "whats"), ("SMS", "sms"), ("🔔 Notificação PC", "toast")):
            tk.Button(linha_p, text=rotulo, command=lambda c=canal: self.pedir_canal(c),
                      bg="#0a2a44", fg="white", relief="flat", font=("Segoe UI", 9)).pack(side="left", expand=True, fill="x", padx=2)
        self.tela = tk.Canvas(raiz, bg="black", highlightthickness=0)
        self.tela.pack(padx=6, pady=6, expand=True, fill="both")
        self.tela.bind("<Configure>", lambda e: self._desenhar_espera())
        raiz.bind("<Escape>", lambda e: self._sair_cheia())
        raiz.protocol("WM_DELETE_WINDOW", self.fechar)
        self._desenhar_espera()

    def _desenhar_espera(self):
        try:
            w, h = self.tela.winfo_width(), self.tela.winfo_height()
            self.tela.delete("all")
            if w > 60 and h > 60:
                self.tela.create_text(
                    w // 2, h // 2, fill="#2a4a5a", font=("Segoe UI", 14, "bold"),
                    justify="center",
                    text="📱 celular apagado, normal\n\n"
                         "o espelho REAL abre na janela\n"
                         "do visualizador ao conectar\n\n"
                         "(nada falso, é a tela real dele)")
        except tk.TclError:
            pass

    def dizer(self, texto):
        self.raiz.after(0, lambda: self.status.config(text=texto))

    def apagar_salva(self):
        # V93: unica forma de a conexao salva acabar neste PC.
        for nome in ("espelho-conexao.json", "espelho-real.json"):
            try:
                base = os.environ.get("APPDATA") or os.path.expanduser("~")
                os.remove(os.path.join(base, "KORVIL", nome))
            except Exception:
                pass
        self.salvo = {}
        self.dizer("Conexão salva apagada. Digita uma senha e clica "
                   "CONECTAR pra salvar de novo (só desta vez).")

    def conectar(self):
        senha = self.senha.get()
        if senha:
            senha_hash = hash_senha(senha)
        elif self.salvo.get("senha_hash"):
            senha_hash = self.salvo["senha_hash"]
        else:
            self.dizer("Digita uma senha primeiro (qualquer uma, só desta vez).")
            return
        self.senha_hash = senha_hash
        self.botao.config(state="disabled")
        threading.Thread(target=self._conectar, args=(senha_hash,), daemon=True).start()

    def _conectar(self, senha_hash):
        try:
            self.dizer("Procurando o celular no mesmo Wi-Fi…")
            ips = descobrir_celular(ip_salvo=self.salvo.get("ip", ""))
            if not ips:
                self.dizer("Não achei o celular. Confere: mesmo Wi-Fi, app KORVIL "
                           "aberto/atualizado V93 no celular. Tenta de novo.")
                return
            ultimo_erro = None
            r = None
            for ip in ips:
                try:
                    r = enviar(ip, {"tipo": "pedido_espelho", "senha_hash": senha_hash,
                                    "nome_pc": socket.gethostname(), "versao": VERSAO,
                                    "index": INDEX_CANONICO,
                                    "aceito_pra_sempre": bool(self.salvo.get("aceito_pra_sempre"))})
                    if r and r.get("ok"):
                        self.ip = ip
                        break
                    ultimo_erro = (r or {}).get("erro", "sem resposta")
                except Exception as e:
                    ultimo_erro = str(e)
            else:
                self.dizer("Celular não respondeu: %s. Mesmo Wi-Fi? App V93 aberto?" % ultimo_erro)
                return
            self.pedido_id = r.get("pedido_id", "")
            self.dizer("Pedido no celular! Conexão salva reconecta sozinha; "
                       "na 1ª vez, lá é só clicar ATIVAR (sem digitar senha)…")
            fim = time.time() + 180
            while time.time() < fim:
                time.sleep(1.5)
                r = enviar(self.ip, {"tipo": "pedido_status", "pedido_id": self.pedido_id})
                if not r or not r.get("ok"):
                    continue
                st = r.get("status")
                if st == "aceito":
                    self.token = r.get("token", "")
                    salvar_conexao(senha_hash, self.ip)
                    threading.Thread(target=self._loop_sync_fila, daemon=True).start()
                    self.salvo = ler_salvo()
                    self.dizer("✅ Ativado no celular! Conectando o espelho REAL…")
                    self.raiz.after(0, self._esconder_topo)
                    self._abrir_real(r.get("estado") or {})
                    return
                if st in ("recusado", "parado"):
                    self.dizer("Pedido recusado no celular. Clica CONECTAR pra tentar de novo.")
                    return
            self.dizer("Demorou: pedido expirou. Clica CONECTAR de novo.")
        except Exception as e:
            self.dizer("Erro: %s. Mesmo Wi-Fi? App V93 aberto no celular?" % e)
        finally:
            self.raiz.after(0, lambda: self.botao.config(state="normal"))

    def _atualizar_fila_rotulo(self):
        try:
            n = fila_pendentes_pc()
            self.fila_rotulo.config(
                text="Fila offline: %d aguardando — aplica sozinha ao conectar, sem duplicar." % n
                if n else "Fila offline vazia: tudo sincronizado com o celular.")
        except Exception:
            pass

    def enfileirar_ui(self):
        texto = self.fila_entrada.get().strip()
        if not texto:
            return
        if enfileirar_pc("comando", "", texto):
            self.fila_entrada.delete(0, "end")
            self.dizer("Salvo na fila pro celular. Online vai na hora; "
                       "offline aplica sozinho ao conectar.")
            if self.ip and self.token:
                threading.Thread(target=self._sync_fila_uma_vez, daemon=True).start()
        else:
            self.dizer("Não enfileirei: senha/chave/token nunca vai na fila.")
        self._atualizar_fila_rotulo()

    def _sync_fila_uma_vez(self):
        try:
            if self.ip and self.token:
                sincronizar_fila_pc(self.ip, self.token)
        except Exception:
            pass  # offline: fila continua salva
        self.raiz.after(0, self._atualizar_fila_rotulo)

    def _loop_sync_fila(self):
        while True:
            self._sync_fila_uma_vez()
            time.sleep(10)

    def _esconder_topo(self):
        try:
            self.topo.pack_forget()
        except tk.TclError:
            pass

    def ferramentas(self):
        s, a = achar_ferramentas()
        return (s, a) if s else baixar_scrcpy(self.dizer)

    def _endereco_real(self, estado):
        """Endereco ADB do celular: vem do app ao ativar; senao salvo/mDNS."""
        ip = estado.get("adb_ip") or ""
        porta = str(estado.get("adb_porta") or "")
        # espera o app descobrir sozinho (mDNS no celular)
        fim = time.time() + 25
        while (not ip or not porta) and time.time() < fim:
            time.sleep(1.5)
            try:
                r = enviar(self.ip, {"tipo": "espelho_real_info", "token": self.token},
                           timeout=5)
                est = (r or {}).get("estado") or {}
                ip = est.get("adb_ip") or ip
                porta = str(est.get("adb_porta") or porta)
                # V83: ao ATIVAR o celular liga Wi-Fi/depuracao no mesmo
                # tempo; espera ele descobrir e entregar o endereco.
            except Exception:
                pass
        if not ip or not porta:
            ip = ip or self.salvo.get("adb_ip") or self.salvo.get("ip") or self.ip or ""
            porta = porta or str(self.salvo.get("adb_porta") or self.salvo.get("porta") or "")
        if not porta:
            # procura na rede pelo adb (mDNS)
            try:
                _, adb = self.ferramentas()
                _, saida = rodar([adb, "mdns", "services"], timeout=30)
                achados = parse_mdns(saida)
                if achados:
                    ip, porta = achados[0]
            except Exception:
                pass
        return ip, porta

    def _abrir_real(self, estado):
        try:
            ip, porta = self._endereco_real(estado)
            if not ip or not porta:
                self.dizer("Ativado, mas a Depuração Wi-Fi ainda não está ligada no "
                           "celular (só 1ª vez): toca em \"Ligar Depuração Wi-Fi\" "
                           "no pedido lá, volta e clica CONECTAR de novo.")
                self.raiz.after(0, self._mostrar_topo)
                return
            self.adb_ip, self.adb_porta = ip, porta
            scrcpy, adb = self.ferramentas()
            alvo = "%s:%s" % (ip, porta)
            _, saida = rodar([adb, "connect", alvo], timeout=30)
            if "connected" not in saida.lower():
                # primeirissima vez sem pareamento: mostra parear uma vez
                self.dizer("Só falta parear esta única vez (fica salvo pra sempre). "
                           "No celular: Depuração Wi-Fi > Parear com código.")
                self.raiz.after(0, lambda: self.parear_frame.pack(fill="x", pady=4))
                return
            # V83: concede uma vez (salvo pra sempre) a permissao pro
            # app ligar Wi-Fi/Depuracao sozinho ao ativar a conexao, e
            # ja deixa a depuracao ligada pra proxima vez conectar direto.
            try:
                rodar([adb, "-s", alvo, "shell", "pm", "grant",
                       "br.com.korvil.kl.telinha",
                       "android.permission.WRITE_SECURE_SETTINGS"], timeout=20)
                rodar([adb, "-s", alvo, "shell", "settings", "put",
                       "global", "adb_wifi_enabled", "1"], timeout=20)
            except Exception:
                pass
            salvar_conexao(self.senha_hash, self.ip, ip, porta)
            self.salvo = ler_salvo()
            cmd = [scrcpy, "-s", alvo, "--stay-awake", "--turn-screen-off",
                   "--window-title", "KORVIL — meu celular REAL"]
            flags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
            self.proc = subprocess.Popen(cmd, creationflags=flags,
                                         cwd=os.path.dirname(scrcpy) or None)
            self.rodando = True
            self.dizer("✅ Espelho REAL conectado e salvo pra sempre! Celular "
                       "apagado/normal; mexer na janela do espelho faz real nele. "
                       "Alt+P liga a tela pelo PC (teclado digita o PIN).")
            threading.Thread(target=self._vigiar, daemon=True).start()
        except Exception as e:
            self.dizer("Erro ao abrir o espelho real: %s" % e)
            self.raiz.after(0, self._mostrar_topo)

    def _mostrar_topo(self):
        try:
            self.topo.pack(fill="x", before=self.status)
        except tk.TclError:
            pass

    def _vigiar(self):
        proc = self.proc
        if proc is None:
            return
        proc.wait()
        if self.rodando:
            self.rodando = False
            self.dizer("Espelho fechado. Conexão continua salva pra sempre: "
                       "abre este arquivo e reconecta sozinho.")
            self.raiz.after(0, self._mostrar_topo)

    def parear(self):
        threading.Thread(target=self._parear, daemon=True).start()

    def _parear(self):
        try:
            _, adb = self.ferramentas()
            pp = self.porta_parear.get().strip()
            cod = self.codigo_parear.get().strip()
            ip = self.adb_ip or self.ip or ""
            if not ip or not pp or not cod:
                self.dizer("Pra parear: porta + código de 6 números do celular "
                           "(Depuração Wi-Fi > Parear com código).")
                return
            _, saida = rodar([adb, "pair", "%s:%s" % (ip, pp), cod], timeout=60)
            if "Successfully paired" not in saida:
                self.dizer("Não pareou. Confere porta/código (o código muda a "
                           "cada vez) e mesmo Wi-Fi. " + saida.strip()[:160])
                return
            self.dizer("✅ Pareado e salvo pra sempre! Conectando o espelho REAL…")
            self.raiz.after(0, lambda: self.parear_frame.pack_forget())
            # porta de conectar pode ter mudado: redescobre pelo app/mDNS
            self._abrir_real({})
        except Exception as e:
            self.dizer("Erro ao parear: %s" % e)

    def tecla(self, tecla):
        if tecla == "cheia":
            self.dizer("Na janela do espelho real: Alt+F = tela cheia, "
                       "Alt+P = ligar a tela do celular pelo PC.")
            return
        if tecla == "parar":
            self.rodando = False
            if self.proc is not None:
                try:
                    self.proc.terminate()
                except Exception:
                    pass
                self.proc = None
            if self.ip and self.token:
                threading.Thread(target=self._enviar_seguro,
                                 args=({"tipo": "parar_espelho", "token": self.token},),
                                 daemon=True).start()
            self.dizer("Espelhamento parado. Conexão continua salva pra sempre.")
            self._mostrar_topo()
            return
        codigos = {"voltar": "4", "inicio": "3", "recentes": "187"}
        if tecla in codigos and self.adb_ip and self.adb_porta:
            threading.Thread(target=self._tecla_real, args=(codigos[tecla],),
                             daemon=True).start()

    def _tecla_real(self, codigo):
        try:
            _, adb = self.ferramentas()
            rodar([adb, "-s", "%s:%s" % (self.adb_ip, self.adb_porta),
                   "shell", "input", "keyevent", codigo], timeout=15)
        except Exception as e:
            self.dizer("⚠ Tecla não foi: %s" % e)

    def _sair_cheia(self):
        if self.cheia:
            self.cheia = False
            self.raiz.attributes("-fullscreen", False)

    def _enviar_seguro(self, req):
        try:
            enviar(self.ip, req, timeout=5)
        except Exception:
            pass

    def voltar_pc_original(self):
        # V93: volta ao PC original; conexao/aceite continuam salvos.
        self.tecla("parar")
        self.dizer("💻 PC original. Conexao salva pra sempre: CEL reconecta sem senha.")
    def salvar_contato_ui(self):
        self.salvo = salvar_contato(self.contato_email.get(), self.contato_tel.get()) or self.salvo
        self.dizer("Contato salvo só neste PC (nunca no código/zip).")
    def _msg_pedido(self):
        return ("KORVIL V93: pedido de espelho do PC. Aceita uma vez e fica "
                "aceito pra sempre (sem senha de novo). Abre: " + INDEX_CANONICO)
    def pedir_canal(self, canal):
        # Abre o canal com mensagem+link prontos; quem envia e voce
        # (um toque). Sem servico, envio silencioso nao existe.
        self.salvar_contato_ui()
        msg = urllib.parse.quote(self._msg_pedido())
        email = self.contato_email.get().strip()
        tel = re.sub(r"[^0-9]", "", self.contato_tel.get())
        try:
            if canal == "email":
                if not email: self.dizer("Poe teu e-mail no contato e salva primeiro."); return
                webbrowser.open("mailto:%s?subject=%s&body=%s" % (email, urllib.parse.quote("KORVIL V93 - espelho"), msg))
            elif canal == "whats":
                if not tel: self.dizer("Poe teu telefone (DDI+DDD+numero) e salva primeiro."); return
                webbrowser.open("https://wa.me/%s?text=%s" % (tel, msg))
            elif canal == "sms":
                if not tel: self.dizer("Poe teu telefone (DDI+DDD+numero) e salva primeiro."); return
                webbrowser.open("sms:+%s?&body=%s" % (tel, msg))
            else:
                self._toast_windows()
                return
            self.dizer("Pedido aberto pronto pra enviar (um toque teu). Aceitou uma vez = pra sempre.")
        except Exception as e:
            self.dizer("Nao abriu o canal: %s" % e)
    def _toast_windows(self):
        # Notificacao nativa do Windows neste PC (app/pedido local).
        try:
            ps = ("[Windows.UI.Notifications.ToastNotificationManager,Windows.UI.Notifications,ContentType=WindowsRuntime]|Out-Null;"
                  "$t=[Windows.UI.Notifications.ToastNotificationManager]::GetTemplateContent(1);"
                  "$t.GetElementsByTagName('text').Item(0).AppendChild($t.CreateTextNode('KORVIL V93: pedido de espelho - aceita uma vez, pra sempre.'))|Out-Null;"
                  "[Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('KORVIL').Show([Windows.UI.Notifications.ToastNotification]::new($t))")
            subprocess.Popen(["powershell", "-NoProfile", "-Command", ps],
                             creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            self.dizer("🔔 Notificação do Windows mostrada neste PC.")
        except Exception as e:
            self.dizer("Notificação não abriu: %s" % e)
    def fechar(self):
        self.rodando = False
        if self.proc is not None:
            try:
                self.proc.terminate()
            except Exception:
                pass
        self.raiz.destroy()


if __name__ == "__main__":
    raiz = tk.Tk()
    Espelho(raiz)
    raiz.mainloop()
