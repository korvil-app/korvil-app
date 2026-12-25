#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""KORVIL V78 - Espelhar Celular no PC, PORTATIL, SEM INSTALAR.

Abre este arquivo, digita qualquer senha, clica CONECTAR ESPELHADO.
Ele acha o celular no mesmo Wi-Fi e manda o pedido direto pro app
KORVIL do celular. La voce digita a MESMA senha: bateu, a tela nativa
real do celular aparece aqui; clicar/arrastar aqui toca no celular.

Sem instalar, sem atalho, sem iniciar com o Windows, sem abrir sozinho,
sem chat. Fechou a janela, acabou. So biblioteca padrao do Python
(tkinter le PNG; nao precisa Pillow). Bluetooth nao espelha tela: Wi-Fi.
Senha nunca vai em claro na rede: so o hash SHA-256 dela.
"""
import base64
import hashlib
import json
import socket
import threading
import time
import tkinter as tk

UDP = 47681
TCP = 47682
VERSAO = 78


def hash_senha(senha):
    return hashlib.sha256(("KORVIL-ESPELHO-V78:" + senha).encode("utf-8")).hexdigest()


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


def descobrir_celular(espera=7):
    """Escuta o anuncio do celular no Wi-Fi e tambem chama por broadcast."""
    achados = []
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
            for alvo in ("255.255.255.255",):
                try:
                    ds.sendto(("KORVIL-MESH|computador|%d" % VERSAO).encode(), (alvo, UDP))
                except OSError:
                    pass
        try:
            dados, end = ds.recvfrom(512)
        except socket.timeout:
            continue
        except OSError:
            break
        msg = dados.decode("utf-8", "ignore")
        if msg.startswith("KORVIL-MESH|celular") and end[0] not in achados:
            achados.append(end[0])
            break
    ds.close()
    return achados


class Espelho:
    def __init__(self, raiz):
        self.raiz = raiz
        self.ip = None
        self.token = ""
        self.pedido_id = ""
        self.rodando = False
        self.img = None
        self.larg = 405
        self.alt = 720
        raiz.title("KORVIL - Espelhar Celular no PC (sem instalar)")
        raiz.configure(bg="#050b14")
        raiz.geometry("460x860")
        tk.Label(raiz, text="📱💻 Espelhar celular no PC",
                 fg="#00e5ff", bg="#050b14", font=("Segoe UI", 17, "bold")).pack(pady=(14, 4))
        tk.Label(raiz, text="Mesmo Wi-Fi nos dois. Digita qualquer senha aqui,\n"
                            "depois a MESMA senha no app do celular.",
                 fg="white", bg="#050b14", font=("Segoe UI", 11)).pack()
        self.senha = tk.Entry(raiz, show="*", font=("Segoe UI", 16), justify="center")
        self.senha.pack(padx=30, pady=12, fill="x")
        self.senha.focus_set()
        self.botao = tk.Button(raiz, text="CONECTAR ESPELHADO", font=("Segoe UI", 15, "bold"),
                               bg="#0a2a44", fg="white", command=self.conectar)
        self.botao.pack(padx=30, fill="x", ipady=8)
        self.senha.bind("<Return>", lambda e: self.conectar())
        self.status = tk.Label(raiz, text="Sem instalar nada. Fechou, acabou.",
                               fg="#c0c8d4", bg="#050b14", font=("Segoe UI", 10),
                               wraplength=420)
        self.status.pack(pady=8)
        botoes = tk.Frame(raiz, bg="#050b14")
        botoes.pack()
        for rotulo, tecla in (("◀ Voltar", "voltar"), ("⌂ Início", "inicio"),
                              ("▦ Recentes", "recentes"), ("✕ Parar", "parar")):
            tk.Button(botoes, text=rotulo, bg="#0a2a44", fg="white",
                      command=lambda t=tecla: self.tecla(t)).pack(side="left", padx=3)
        self.tela = tk.Label(raiz, bg="black", text="tela do celular aparece aqui",
                             fg="#c0c8d4")
        self.tela.pack(padx=10, pady=10, expand=True, fill="both")
        self.tela.bind("<Button-1>", self.clique)
        self.tela.bind("<Button-3>", lambda e: self.toque(e, "direito"))
        self.inicio_arrasto = None
        self.tela.bind("<ButtonPress-1>", lambda e: setattr(self, "inicio_arrasto", (e.x, e.y)))
        self.tela.bind("<ButtonRelease-1>", self.soltar)
        raiz.protocol("WM_DELETE_WINDOW", self.fechar)

    def dizer(self, texto):
        self.raiz.after(0, lambda: self.status.config(text=texto))

    def conectar(self):
        senha = self.senha.get()
        if not senha:
            self.dizer("Digita uma senha primeiro (qualquer uma).")
            return
        self.botao.config(state="disabled")
        threading.Thread(target=self._conectar, args=(senha,), daemon=True).start()

    def _conectar(self, senha):
        try:
            self.dizer("Procurando o celular no mesmo Wi-Fi…")
            ips = descobrir_celular()
            if not ips:
                self.dizer("Não achei o celular. Confere: mesmo Wi-Fi, app KORVIL "
                           "aberto/atualizado V78 no celular. Tenta de novo.")
                return
            self.ip = ips[0]
            self.dizer("Celular achado (%s). Enviando pedido…" % self.ip)
            r = enviar(self.ip, {"tipo": "pedido_espelho",
                                 "senha_hash": hash_senha(senha),
                                 "nome_pc": socket.gethostname()})
            if not r or not r.get("ok"):
                self.dizer("Celular recusou o pedido: %s" % (r or {}).get("erro", "sem resposta"))
                return
            self.pedido_id = r.get("pedido_id", "")
            self.dizer("Pedido no celular! Digita a MESMA senha no app do celular…")
            fim = time.time() + 180
            while time.time() < fim:
                time.sleep(2)
                r = enviar(self.ip, {"tipo": "pedido_status", "pedido_id": self.pedido_id})
                if not r or not r.get("ok"):
                    continue
                st = r.get("status")
                if st == "aceito":
                    self.token = r.get("token", "")
                    self.rodando = True
                    self.dizer("✅ Conectado! Tela nativa do celular ao vivo. "
                               "Clicar/arrastar aqui toca no celular.")
                    self._loop_tela()
                    return
                if st in ("recusado", "parado"):
                    self.dizer("Pedido recusado no celular. Digita a senha e tenta de novo.")
                    return
            self.dizer("Demorou: pedido expirou. Clica CONECTAR de novo.")
        except Exception as e:
            self.dizer("Erro: %s. Mesmo Wi-Fi? App V78 aberto no celular?" % e)
        finally:
            self.raiz.after(0, lambda: self.botao.config(state="normal"))

    def _loop_tela(self):
        falhas = 0
        while self.rodando:
            try:
                r = enviar(self.ip, {"tipo": "tela_png", "token": self.token}, timeout=10)
                if r and r.get("ok") and r.get("tela_png_b64"):
                    falhas = 0
                    dados = base64.b64decode(r["tela_png_b64"])
                    self.raiz.after(0, lambda d=dados: self._mostrar(d))
                else:
                    self.dizer("Conectado, aguardando tela: libera a captura de tela "
                               "no celular se ele pedir.")
                time.sleep(0.9)
            except Exception:
                falhas += 1
                if falhas > 8:
                    self.dizer("Conexão caiu. Reconectando sozinho…")
                    ips = descobrir_celular(espera=6)
                    if ips:
                        self.ip = ips[0]
                        falhas = 0
                    else:
                        time.sleep(3)

    def _mostrar(self, dados_png):
        try:
            img = tk.PhotoImage(data=dados_png)
            # encaixa na janela sem distorcer (subsample inteiro)
            fator = max(1, img.width() // 430)
            if fator > 1:
                img = img.subsample(fator, fator)
            self.img = img
            self.larg, self.alt = img.width(), img.height()
            self.tela.config(image=img, text="")
        except tk.TclError:
            pass

    def _rel(self, e):
        x = min(max(e.x / max(1, self.larg), 0.0), 1.0)
        y = min(max(e.y / max(1, self.alt), 0.0), 1.0)
        return x, y

    def toque(self, e, acao):
        if not self.rodando:
            return
        x, y = self._rel(e)
        threading.Thread(target=self._enviar_seguro,
                         args=({"tipo": "toque", "token": self.token,
                                "x": x, "y": y, "acao": acao},), daemon=True).start()

    def clique(self, e):
        pass  # clique de verdade sai no soltar (distingue arrastar)

    def soltar(self, e):
        if not self.rodando or not self.inicio_arrasto:
            return
        x0, y0 = self.inicio_arrasto
        self.inicio_arrasto = None
        if abs(e.x - x0) + abs(e.y - y0) < 12:
            self.toque(e, "clique")
        else:
            x, y = x0 / max(1, self.larg), y0 / max(1, self.alt)
            x2, y2 = self._rel(e)
            threading.Thread(target=self._enviar_seguro,
                             args=({"tipo": "toque", "token": self.token, "x": x, "y": y,
                                    "x2": x2, "y2": y2, "acao": "arrastar"},),
                             daemon=True).start()

    def tecla(self, tecla):
        if tecla == "parar":
            self.rodando = False
            if self.ip and self.token:
                threading.Thread(target=self._enviar_seguro,
                                 args=({"tipo": "parar_espelho", "token": self.token},),
                                 daemon=True).start()
            self.dizer("Espelhamento parado.")
            return
        if self.rodando:
            threading.Thread(target=self._enviar_seguro,
                             args=({"tipo": "tecla", "token": self.token, "tecla": tecla},),
                             daemon=True).start()

    def _enviar_seguro(self, req):
        try:
            enviar(self.ip, req, timeout=5)
        except Exception:
            pass

    def fechar(self):
        self.rodando = False
        self.raiz.destroy()


if __name__ == "__main__":
    raiz = tk.Tk()
    Espelho(raiz)
    raiz.mainloop()
