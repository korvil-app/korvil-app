#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""KORVIL V80 - Espelhar Celular no PC, PORTATIL, SEM INSTALAR.

Abre este arquivo, digita qualquer senha (so na primeira vez), clica
CONECTAR ESPELHADO. O pedido vai direto pro app KORVIL do celular e la
e SO clicar ATIVAR - a senha ja vai igual, sem digitar de novo no
celular. A conexao fica salva pra sempre (so o hash da senha, em
%APPDATA%\\KORVIL): nas proximas vezes abre, clica CONECTAR e no
celular so ATIVAR.

A tela real inteira do celular aparece aqui SEM CORTAR, na mesma
proporcao, o maior tamanho que couber na janela (botao Tela cheia
deixa maior ainda). Clicar/arrastar aqui toca no celular.

Sem instalar, sem atalho, sem iniciar com o Windows, sem abrir sozinho,
sem chat. Fechou a janela, acabou. So biblioteca padrao do Python.
Bluetooth nao espelha tela: Wi-Fi, mesmo Wi-Fi nos dois.
"""
import base64
import hashlib
import json
import os
import socket
import threading
import time
import tkinter as tk

UDP = 47681
TCP = 47682
VERSAO = 80


def hash_senha(senha):
    # mesmo prefixo da V78: o hash salvo no celular continua valendo
    return hashlib.sha256(("KORVIL-ESPELHO-V78:" + senha).encode("utf-8")).hexdigest()


def caminho_salvo():
    base = os.environ.get("APPDATA") or os.path.expanduser("~")
    return os.path.join(base, "KORVIL", "espelho-conexao.json")


def ler_salvo():
    try:
        with open(caminho_salvo(), "r", encoding="utf-8") as f:
            d = json.load(f)
        return d if isinstance(d, dict) else {}
    except Exception:
        return {}


def salvar_conexao(senha_hash, ip):
    """Salva pra sempre: so hash + ultimo IP. Nunca a senha em claro."""
    try:
        caminho = caminho_salvo()
        os.makedirs(os.path.dirname(caminho), exist_ok=True)
        with open(caminho, "w", encoding="utf-8") as f:
            json.dump({"senha_hash": senha_hash, "ip": ip, "versao": VERSAO}, f)
    except Exception:
        pass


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


def descobrir_celular(espera=7, ip_salvo=""):
    achados = []
    if ip_salvo:
        achados.append(ip_salvo)  # conexao salva: tenta o ultimo IP primeiro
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


def encaixar(img, largura_disp, altura_disp):
    """Escala a imagem INTEIRA pra caber no espaco, sem cortar e sem
    distorcer. PhotoImage so faz zoom/subsample inteiro: procura a
    fracao zoom/subsample mais perto da escala ideal sem passar do
    espaco (era isso que cortava a tela na V78)."""
    iw, ih = img.width(), img.height()
    if iw <= 0 or ih <= 0 or largura_disp < 50 or altura_disp < 50:
        return img
    escala = min(largura_disp / iw, altura_disp / ih)
    melhor = None
    for zoom in range(1, 21):
        for sub in range(1, 41):
            f = zoom / sub
            if f > escala * 1.001:
                continue
            erro = escala - f
            if melhor is None or erro < melhor[0]:
                melhor = (erro, zoom, sub)
    if melhor is None:
        return img.subsample(24, 24)
    _, zoom, sub = melhor
    if zoom > 1:
        img = img.zoom(zoom, zoom)
    if sub > 1:
        img = img.subsample(sub, sub)
    return img


class Espelho:
    def __init__(self, raiz):
        self.raiz = raiz
        self.ip = None
        self.token = ""
        self.pedido_id = ""
        self.rodando = False
        self.img = None
        self.ultimo_png = None
        self.img_x = self.img_y = 0
        self.larg = self.alt = 1
        self.cheia = False
        self.salvo = ler_salvo()
        raiz.title("KORVIL - Espelhar Celular no PC (sem instalar) V80")
        raiz.configure(bg="#050b14")
        # janela grande de verdade: quase a altura da tela do PC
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
                     "Clica CONECTAR e no celular só clica ATIVAR.")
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

        # Canvas: a tela inteira do celular, centrada, sem cortar
        self.tela = tk.Canvas(raiz, bg="black", highlightthickness=0)
        self.tela.pack(padx=6, pady=6, expand=True, fill="both")
        self.tela.bind("<Configure>", lambda e: self._redesenhar())
        self.tela.bind("<Button-3>", lambda e: self.toque(e, "direito"))
        self.inicio_arrasto = None
        self.tela.bind("<ButtonPress-1>",
                       lambda e: setattr(self, "inicio_arrasto", (e.x, e.y)))
        self.tela.bind("<ButtonRelease-1>", self.soltar)
        self.tela.bind("<MouseWheel>", self.rolar)
        self.tela.bind("<Button-4>", lambda e: self.rolar(e, 1))
        self.tela.bind("<Button-5>", lambda e: self.rolar(e, -1))
        self.tela.bind("<ButtonPress-1>", lambda e: (self.tela.focus_set(),
                       setattr(self, "inicio_arrasto", (e.x, e.y))), add="+")
        self.tela.bind("<Key>", self.digitar)
        raiz.bind("<Escape>", lambda e: self._sair_cheia())
        raiz.protocol("WM_DELETE_WINDOW", self.fechar)

    def dizer(self, texto):
        self.raiz.after(0, lambda: self.status.config(text=texto))

    def conectar(self):
        senha = self.senha.get()
        if senha:
            senha_hash = hash_senha(senha)
        elif self.salvo.get("senha_hash"):
            senha_hash = self.salvo["senha_hash"]  # salva pra sempre: nao digita de novo
        else:
            self.dizer("Digita uma senha primeiro (qualquer uma, só desta vez).")
            return
        self.botao.config(state="disabled")
        threading.Thread(target=self._conectar, args=(senha_hash,), daemon=True).start()

    def _conectar(self, senha_hash):
        try:
            self.dizer("Procurando o celular no mesmo Wi-Fi…")
            ips = descobrir_celular(ip_salvo=self.salvo.get("ip", ""))
            if not ips:
                self.dizer("Não achei o celular. Confere: mesmo Wi-Fi, app KORVIL "
                           "aberto/atualizado V80 no celular. Tenta de novo.")
                return
            ultimo_erro = None
            for ip in ips:
                try:
                    r = enviar(ip, {"tipo": "pedido_espelho", "senha_hash": senha_hash,
                                    "nome_pc": socket.gethostname()})
                    if r and r.get("ok"):
                        self.ip = ip
                        break
                    ultimo_erro = (r or {}).get("erro", "sem resposta")
                except Exception as e:
                    ultimo_erro = str(e)
            else:
                self.dizer("Celular não respondeu: %s. Mesmo Wi-Fi? App V80 aberto?" % ultimo_erro)
                return
            self.pedido_id = r.get("pedido_id", "")
            self.dizer("Pedido no celular! Lá é só clicar ATIVAR (sem digitar senha)…")
            fim = time.time() + 180
            while time.time() < fim:
                time.sleep(1.5)
                r = enviar(self.ip, {"tipo": "pedido_status", "pedido_id": self.pedido_id})
                if not r or not r.get("ok"):
                    continue
                st = r.get("status")
                if st == "aceito":
                    self.token = r.get("token", "")
                    self.rodando = True
                    salvar_conexao(senha_hash, self.ip)  # pra sempre
                    self.salvo = {"senha_hash": senha_hash, "ip": self.ip}
                    est = r.get("estado") or {}
                    if est.get("acessibilidade_ligada") is False:
                        self.dizer("Conectado, mas pra MEXER falta liberar no celular: "
                                   "toca em LIBERAR MEXER PELO PC lá e ativa o KORVIL/Kai "
                                   "na Acessibilidade (só 1 vez).")
                    else:
                        self.dizer("✅ Conectado e salvo pra sempre! Tela inteira do celular, "
                                   "sem cortar. Clicar/arrastar/rolar/digitar aqui mexe no celular.")
                    self.raiz.after(0, self._esconder_topo)
                    self._loop_tela()
                    return
                if st in ("recusado", "parado"):
                    self.dizer("Pedido recusado no celular. Clica CONECTAR pra tentar de novo.")
                    return
            self.dizer("Demorou: pedido expirou. Clica CONECTAR de novo.")
        except Exception as e:
            self.dizer("Erro: %s. Mesmo Wi-Fi? App V80 aberto no celular?" % e)
        finally:
            self.raiz.after(0, lambda: self.botao.config(state="normal"))

    def _esconder_topo(self):
        # some senha/botao: sobra a tela do celular o maior possivel
        try:
            self.topo.pack_forget()
        except tk.TclError:
            pass

    def _loop_tela(self):
        falhas = 0
        voltas = 0
        while self.rodando:
            try:
                voltas += 1
                if voltas % 8 == 1:  # confere se da pra mexer, avisa em vez de falhar calado
                    try:
                        st = enviar(self.ip, {"tipo": "status", "token": self.token}, timeout=5)
                        est = (st or {}).get("estado") or {}
                        if est.get("acessibilidade_ligada") is False:
                            self.dizer("⚠ Pra MEXER pelo PC: no celular toca LIBERAR MEXER "
                                       "PELO PC e ativa KORVIL/Kai na Acessibilidade (1 vez).")
                    except Exception:
                        pass
                r = enviar(self.ip, {"tipo": "tela_png", "token": self.token}, timeout=10)
                if r and r.get("ok") and r.get("tela_png_b64"):
                    falhas = 0
                    dados = base64.b64decode(r["tela_png_b64"])
                    self.raiz.after(0, lambda d=dados: self._mostrar(d))
                else:
                    self.dizer("Conectado, aguardando tela: libera a captura de tela "
                               "no celular se ele pedir (só primeira vez).")
                time.sleep(0.8)
            except Exception:
                falhas += 1
                if falhas > 8:
                    self.dizer("Conexão caiu. Reconectando sozinho (conexão salva)…")
                    ips = descobrir_celular(espera=6, ip_salvo=self.ip or "")
                    if ips:
                        self.ip = ips[0]
                        falhas = 0
                    else:
                        time.sleep(3)

    def _mostrar(self, dados_png):
        self.ultimo_png = dados_png
        self._redesenhar()

    def _redesenhar(self):
        if not self.ultimo_png:
            return
        try:
            img = tk.PhotoImage(data=self.ultimo_png)
            disp_w = max(50, self.tela.winfo_width() - 4)
            disp_h = max(50, self.tela.winfo_height() - 4)
            img = encaixar(img, disp_w, disp_h)
            self.img = img
            self.larg, self.alt = img.width(), img.height()
            self.img_x = max(0, (self.tela.winfo_width() - self.larg) // 2)
            self.img_y = max(0, (self.tela.winfo_height() - self.alt) // 2)
            self.tela.delete("all")
            self.tela.create_image(self.img_x, self.img_y, anchor="nw", image=img)
        except tk.TclError:
            pass

    def _rel(self, e):
        x = min(max((e.x - self.img_x) / max(1, self.larg), 0.0), 1.0)
        y = min(max((e.y - self.img_y) / max(1, self.alt), 0.0), 1.0)
        return x, y

    def toque(self, e, acao):
        if not self.rodando:
            return
        try:
            marca = self.tela.create_oval(e.x - 14, e.y - 14, e.x + 14, e.y + 14,
                                          outline="#00e5ff", width=3)
            self.raiz.after(350, lambda: self.tela.delete(marca))
        except tk.TclError:
            pass
        x, y = self._rel(e)
        threading.Thread(target=self._enviar_seguro,
                         args=({"tipo": "toque", "token": self.token,
                                "x": x, "y": y, "acao": acao},), daemon=True).start()

    def soltar(self, e):
        if not self.rodando or not self.inicio_arrasto:
            return
        x0, y0 = self.inicio_arrasto
        self.inicio_arrasto = None
        if abs(e.x - x0) + abs(e.y - y0) < 12:
            self.toque(e, "clique")
        else:
            x = min(max((x0 - self.img_x) / max(1, self.larg), 0.0), 1.0)
            y = min(max((y0 - self.img_y) / max(1, self.alt), 0.0), 1.0)
            x2, y2 = self._rel(e)
            threading.Thread(target=self._enviar_seguro,
                             args=({"tipo": "toque", "token": self.token, "x": x, "y": y,
                                    "x2": x2, "y2": y2, "acao": "arrastar"},),
                             daemon=True).start()

    def tecla(self, tecla):
        if tecla == "cheia":
            self.cheia = not self.cheia
            self.raiz.attributes("-fullscreen", self.cheia)
            self.raiz.after(200, self._redesenhar)
            return
        if tecla == "parar":
            self.rodando = False
            if self.ip and self.token:
                threading.Thread(target=self._enviar_seguro,
                                 args=({"tipo": "parar_espelho", "token": self.token},),
                                 daemon=True).start()
            self.dizer("Espelhamento parado. Conexão continua salva pra sempre.")
            return
        if self.rodando:
            threading.Thread(target=self._enviar_seguro,
                             args=({"tipo": "tecla", "token": self.token, "tecla": tecla},),
                             daemon=True).start()

    def _sair_cheia(self):
        if self.cheia:
            self.cheia = False
            self.raiz.attributes("-fullscreen", False)
            self.raiz.after(200, self._redesenhar)

    def _enviar_seguro(self, req):
        # V80: erro do celular aparece aqui (antes era engolido e parecia
        # que clicar nao fazia nada, sem dizer o motivo)
        try:
            r = enviar(self.ip, req, timeout=5)
            if r is not None and not r.get("ok") and r.get("erro"):
                self.dizer("⚠ " + str(r["erro"]))
        except Exception as e:
            self.dizer("⚠ Sem resposta do celular (%s). Mesmo Wi-Fi?" % e)

    def rolar(self, e, sentido=None):
        if not self.rodando:
            return
        d = sentido if sentido is not None else (1 if getattr(e, "delta", 0) > 0 else -1)
        x, y = self._rel(e)
        # rolar pra cima no PC = arrastar o dedo pra baixo no celular
        y2 = min(max(y + (0.22 if d > 0 else -0.22), 0.0), 1.0)
        threading.Thread(target=self._enviar_seguro,
                         args=({"tipo": "toque", "token": self.token, "x": x, "y": y,
                                "x2": x, "y2": y2, "acao": "rolar"},),
                         daemon=True).start()

    def digitar(self, e):
        if not self.rodando:
            return
        if e.keysym == "BackSpace":
            req = {"tipo": "texto", "token": self.token, "texto": "", "apagar": True}
        elif e.keysym in ("Return", "KP_Enter"):
            req = {"tipo": "texto", "token": self.token, "texto": "\n"}
        elif e.char and len(e.char) == 1 and e.char.isprintable():
            req = {"tipo": "texto", "token": self.token, "texto": e.char}
        else:
            return
        threading.Thread(target=self._enviar_seguro, args=(req,), daemon=True).start()

    def fechar(self):
        self.rodando = False
        self.raiz.destroy()


if __name__ == "__main__":
    raiz = tk.Tk()
    Espelho(raiz)
    raiz.mainloop()
