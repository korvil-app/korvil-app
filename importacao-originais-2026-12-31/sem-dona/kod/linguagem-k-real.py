#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
SISTEMA KORVIL PROPRIO - LINGUAGEM K v3
========================================
Tudo proprio, do KORVIL, sem instalar nada dos outros.

O QUE MUDOU NA v3 (pedido: tudo proprio, sem instalar nada)
-----------------------------------------------------------
- REMOVIDO: instalacao automatica de qualquer coisa de fora.
  Nao baixa pacote, nao chama gerenciador do sistema, nao
  procura ferramenta externa para rodar codigo.
- REMOVIDO: execucao por runtimes externos. Blocos de outras
  linguagens nao chamam ferramenta de fora: ou rodam no
  Nucleo K interno, ou sao transpilados internamente, ou
  retornam aviso claro do modo proprio.
- NOVO Nucleo K: maquina virtual propria (VM K) que executa
  bytecode KBC1 compilado pelo Compilador K, tambem proprio.
- NOVO Compilador K:  K-compilar / --compilar gera arquivo
  compilado com nome direto, sem extensao dos outros.
  Rodar compilado: --rodar-compilado / K-rodar-compilado
- NOVO Transpilador K interno: converte codigo K para
  Python, JavaScript, C e HTML usando so texto interno,
  sem chamar nenhuma ferramenta externa.
- NOVA Biblioteca Padrao KORVIL: matematica, texto, listas,
  tempo, arquivos com nome direto e dispositivos - tudo
  implementado aqui dentro, so com a biblioteca padrao
  da linguagem hospedeira, sem baixar nada.
- NOVO Sistema e Dispositivos: K-sistema, K-dispositivo,
  --sistema e --dispositivos mostram o aparelho, bateria,
  rede, camera e microfone pelo que o sistema operacional
  ja expoe, sem instalar nada. Se algo nao esta exposto,
  a K avisa com honestidade, nao inventa.
- NOVOS construtores (geram artefatos, nao instalam nada):
  --gerar-executavel  -> pasta SaidaKORVIL com executavel
                         KORVIL (zipapp, nome direto) e
                         lancador para Windows
  --gerar-android     -> projeto Android em SaidaKORVIL
                         (estrutura e codigo gerados pela K;
                         montar o APK pede o Android Studio
                         no aparelho de destino, a K nao
                         instala nada por voce)
  --gerar-webapp      -> WebApp em SaidaKORVIL, pagina
                         gerada pela propria K

LIMITE HONESTO (leia, senhor)
-----------------------------
Este arquivo .py e a SEMENTE do sistema: para nascer, ele
precisa de um interpretador Python ja presente no aparelho
- e a ultima dependencia de fora, e esta declarada aqui.
Tudo que a K faz DEPOIS de nascer e proprio: linguagem,
compilador, VM, biblioteca, sistema de arquivos, terminal
K> e os construtores. O executavel gerado por
--gerar-executavel reduz o atrito (um arquivo so, nome
direto KORVIL, executavel no Linux/Mac e com lancador no
Windows), mas por dentro ele ainda carrega esta mesma
semente em Python. Um binario 100% sem nenhuma linguagem
hospedeira so nasce compilando o Transpilador K para C
em uma maquina que ja tenha compilador - a K gera esse
codigo C (--transpilar ProgramaK para c), ela nao instala
o compilador.

COMO USAR
---------
  python linguagem-k-real.py --sistema
  python linguagem-k-real.py --dispositivos
  python linguagem-k-real.py --exemplos
  python linguagem-k-real.py MinhaPagina
  python linguagem-k-real.py MeuProjeto
  python linguagem-k-real.py --compilar MeuPrograma
  python linguagem-k-real.py --rodar-compilado MeuProgramaCompilado
  python linguagem-k-real.py --transpilar MeuPrograma para python
  python linguagem-k-real.py --gerar-executavel
  python linguagem-k-real.py --gerar-android
  python linguagem-k-real.py --gerar-webapp
  python linguagem-k-real.py            (abre o terminal K>)

Autor: KORVIL | Versao: 3.0.0
"""
import ast, base64, datetime, json, os, platform, re, shutil
import socket, sqlite3, subprocess, sys, tempfile, textwrap
import time, urllib.request, webbrowser, zipapp

VERSAO = "3.0.0"
SISTEMAS_KORVIL = ["K-A.I","K-B.D","K-O.R","SISTEMA K","K-TP",
 "K-AFORTUNADO","K-ALMA","S.O.K.","Alfa","Omega","Forja","K.L",
 "K-OMFOME","K-ONVERSA","K-EDITOR"]
# ============ SISTEMA DE ARQUIVOS KORVIL (nome direto) ============
EXTENSOES_DOS_OUTROS = {".html",".htm",".txt",".py",".js",".css",
 ".json",".md",".k",".xml",".csv",".java",".c",".cpp",".php",
 ".rb",".go",".rs",".pyc"}
TIPOS_K = ["pagina","programa","ideia","texto","interface",
 "projeto","dados","capa"]
CORES_PADRAO_KORVIL = {"fundo":"#050010","principal":"#8B3DFF",
 "destaque":"#00E5FF","texto":"#FFFFFF","alerta":"#FFD400"}
MODELO_INICIO = "K-nome: {nome}\nK-tipo: {tipo}\nK-pagina-inicial: sim\nK-criado-por: KORVIL\n"
MODELO_CAPA = "Titulo: {nome}\nFundo: preto e roxo, neon\nSimbolo: K brilhando, raios\nEstilo: holografico\n"
MODELO_CORES = "fundo: #050010\nprincipal: #8B3DFF\ndestaque: #00E5FF\ntexto: #FFFFFF\nalerta: #FFD400\n"
MODELO_INTERFACE = "tela: unica, sem rolagem\ntopo: nome + K brilhando\ncentro: conteudo\nbaixo: chat / K>\n"
MODELO_IDEIAS = "Escreva suas ideias, uma por linha, sem formato.\n"

def nome_direto(nome):
    nome = str(nome).strip().strip('"').strip("'")
    base = os.path.basename(nome)
    raiz, ext = os.path.splitext(base)
    return raiz if ext.lower() in EXTENSOES_DOS_OUTROS else base

def limpar_nome(nome):
    n = re.sub(r"\s+", "", nome_direto(nome).strip())
    return n or "SemNome"

def eh_arquivo_k(caminho):
    try:
        with open(caminho, encoding="utf-8", errors="ignore") as f:
            ini = f.read(600).lower()
        return ("k-nome:" in ini or "k-tipo:" in ini or
                "k-codigo:" in ini or "k-mostrar" in ini or
                ini.startswith("k-"))
    except Exception:
        return False

def separar_arquivo_k(texto):
    meta, secoes, cod = {}, {}, []
    atual, tem = None, False
    for linha in texto.splitlines():
        baixa = linha.strip().lower()
        m = re.match(r"k-(nome|tipo|capa|cor-[\w-]+|pagina-inicial|criado-por)\s*:\s*(.+)$", baixa)
        if m and atual is None:
            meta[m.group(1)] = linha.split(":", 1)[1].strip(); continue
        m2 = re.match(r"k-(codigo|interface|ideia|ideias|capa|dados|inicio)\s*:\s*(.*)$", baixa)
        if m2:
            tem = True; atual = m2.group(1)
            secoes.setdefault(atual, [])
            if m2.group(2): secoes[atual].append(linha.split(":", 1)[1])
            continue
        if atual == "codigo": cod.append(linha)
        elif atual: secoes[atual].append(linha)
    st = {k: "\n".join(v).strip() for k, v in secoes.items()}
    codigo = textwrap.dedent("\n".join(cod).strip()) if tem else texto
    return meta, st, codigo

def criar_arquivo_k(nome, tipo="pagina", ideia="", capa="", pasta="."):
    nome = limpar_nome(nome)
    if tipo not in TIPOS_K: tipo = "pagina"
    dest = os.path.join(pasta, nome)
    conteudo = (f"K-nome: {nome}\nK-tipo: {tipo}\n"
        f"K-capa: {capa or 'Fundo preto e roxo, K brilhando, raios'}\n"
        f"K-cor-fundo: {CORES_PADRAO_KORVIL['fundo']}\n"
        f"K-cor-principal: {CORES_PADRAO_KORVIL['principal']}\n"
        f"K-cor-destaque: {CORES_PADRAO_KORVIL['destaque']}\n"
        f"K-pagina-inicial: sim\nK-ideia: {ideia or 'Minha ideia na Linguagem K'}\n\n"
        "K-interface:\n  titulo: " + nome + "\n\n"
        "K-codigo:\n  K-mostrar \"Ola, senhor. Arquivo K rodando: " + nome + "\"\n")
    with open(dest, "w", encoding="utf-8") as f: f.write(conteudo)
    return dest

def criar_projeto_k(nome, pasta="."):
    nome = limpar_nome(nome); raiz = os.path.join(pasta, nome)
    os.makedirs(raiz, exist_ok=True)
    arqs = {"Inicio": MODELO_INICIO.format(nome=nome, tipo="projeto"),
        "Capa": MODELO_CAPA.format(nome=nome), "Cores": MODELO_CORES,
        "Interface": MODELO_INTERFACE, "Ideias": MODELO_IDEIAS,
        "Codigo": 'K-mostrar "Projeto K rodando: ' + nome + '"\nK-ativar\n',
        "Dados": ""}
    for n, c in arqs.items():
        with open(os.path.join(raiz, n), "w", encoding="utf-8") as f: f.write(c)
    return raiz

def listar_arquivos_k(pasta="."):
    itens = []
    for nome in sorted(os.listdir(pasta)):
        cam = os.path.join(pasta, nome)
        if os.path.isdir(cam) and os.path.exists(os.path.join(cam, "Codigo")):
            itens.append(f"  [PROJETO K] {nome}/ (Inicio, Capa, Cores, Interface, Ideias, Codigo)")
        elif os.path.isfile(cam) and "." not in nome:
            itens.append(f"  [{'ARQUIVO K' if eh_arquivo_k(cam) else 'DADO K'}] {nome}")
    return itens

def resolver_destino(caminho):
    if os.path.exists(caminho): return caminho
    limpo = limpar_nome(caminho)
    for cand in (limpo, caminho + ".k", os.path.join(caminho, "Codigo")):
        if os.path.exists(cand): return cand
    return caminho

class ErroK(Exception): pass
class RetornoK(Exception):
    def __init__(self, valor): self.valor = valor

# ============ BIBLIOTECA PADRAO KORVIL (propria) ============
# Tudo implementado aqui. Nenhuma funcao baixa ou instala nada.
import math
def _k_somar(*a): return sum(a)
def _k_raiz(x): return math.sqrt(x)
def _k_potencia(a, b): return a ** b
def _k_maiusculo(s): return str(s).upper()
def _k_minusculo(s): return str(s).lower()
def _k_inverter(s): return str(s)[::-1]
def _k_juntar(lista, sep=" "): return sep.join(str(x) for x in lista)
def _k_separar(s, sep=" "): return str(s).split(sep)
def _k_contar(x): return len(x)
def _k_ordenar(lista): return sorted(lista)
def _k_unico(lista): return list(dict.fromkeys(lista))
BIBLIOTECA_KORVIL = {
 "somar": _k_somar, "raiz": _k_raiz, "potencia": _k_potencia,
 "maiusculo": _k_maiusculo, "minusculo": _k_minusculo,
 "inverter": _k_inverter, "juntar": _k_juntar,
 "separar": _k_separar, "contar": _k_contar,
 "ordenar": _k_ordenar, "unico": _k_unico,
 "tamanho": len, "texto": str, "numero": float, "inteiro": int,
 "absoluto": abs, "minimo": min, "maximo": max, "lista": list,
 "arredondar": round,
 "hora": lambda: datetime.datetime.now().strftime("%H:%M:%S"),
 "agora": lambda: datetime.datetime.now().strftime("%d/%m/%Y %H:%M:%S"),
 "ler_arquivo": lambda c: open(c, encoding="utf-8").read(),
}
def descrever_biblioteca():
    nomes = ["somar","raiz","potencia","maiusculo","minusculo",
     "inverter","juntar","separar","contar","ordenar","unico",
     "tamanho","texto","numero","inteiro","absoluto","minimo",
     "maximo","lista","arredondar","hora","agora","ler_arquivo"]
    return ("Biblioteca Padrao KORVIL (propria, embutida):\n" +
            "\n".join(f"  {n}()" for n in nomes) +
            "\n  + comandos K-sistema e K-dispositivo")

# ============ DISPOSITIVOS E SISTEMA (sem instalar nada) ============
def info_sistema():
    return {"sistema_operacional": platform.system(),
     "versao_so": platform.version(), "arquitetura": platform.machine(),
     "processador": platform.processor() or platform.machine(),
     "aparelho": platform.node() or "desconhecido",
     "nucleo_k": f"Linguagem K v{VERSAO} - VM K + Compilador K",
     "modo": "PROPRIO - sem instalacao de fora, sem runtime externo",
     "pasta_atual": os.getcwd()}

def _bateria():
    # Linux: le o que o proprio sistema ja expoe em /sys
    base = "/sys/class/power_supply"
    try:
        for nome in os.listdir(base):
            cap = os.path.join(base, nome, "capacity")
            if os.path.exists(cap):
                return open(cap).read().strip() + "%"
    except Exception: pass
    return "nao exposta pelo sistema neste aparelho"

def _rede():
    try:
        nome = socket.gethostname()
        ip = socket.gethostbyname(nome)
        return f"{nome} / {ip}"
    except Exception:
        return "nao exposta neste aparelho"

def _cameras():
    cams = []
    if os.path.isdir("/dev"):
        cams = ["/dev/" + n for n in sorted(os.listdir("/dev"))
                if n.startswith("video")]
    if cams: return ", ".join(cams)
    return ("nenhuma camera listada pelo sistema operacional "
            "via biblioteca padrao - a K nao inventa camera")

def info_dispositivos():
    s = info_sistema()
    return {"aparelho": s["aparelho"], "sistema": s["sistema_operacional"],
     "arquitetura": s["arquitetura"], "bateria": _bateria(),
     "rede": _rede(), "camera": _cameras(),
     "microfone": ("detectavel apenas pelo sistema/navegador no "
                   "aparelho - via biblioteca padrao, sem instalar nada, "
                   "a K nao acessa o microfone direto"),
     "localizacao": "nao acessada - a K nao pede GPS sem ordem sua"}

def mostrar_sistema():
    s = info_sistema()
    print("[K-SISTEMA] Sistema KORVIL Proprio")
    for k, v in s.items(): print(f"  {k}: {v}")
    print(f"  sistemas_korvil: {len(SISTEMAS_KORVIL)} modulos")

def mostrar_dispositivos():
    print("[K-DISPOSITIVOS] Aparelho atual (leitura propria, sem instalar nada):")
    for k, v in info_dispositivos().items(): print(f"  {k}: {v}")

# ============ COMPILADOR K + VM K (proprios) ============
# Bytecode KBC1: cabecalho + instrucoes JSON codificadas.
# Formato proprio KORVIL, gravado com nome direto, sem extensao.
OPCODES = {"k-mostrar": 1, "k-definir": 2, "k-se": 3, "k-senao": 4,
 "k-repetir": 5, "k-enquanto": 6, "k-para": 7, "k-funcao": 8,
 "k-retornar": 9, "k-ativar": 10, "k-pedir": 11, "outro": 99}
OP_POR_CODIGO = {v: k for k, v in OPCODES.items()}

def _opcode_de(txt):
    baixa = txt.lower()
    for chave in OPCODES:
        if chave != "outro" and baixa.startswith(chave): return OPCODES[chave]
    return OPCODES["outro"]

def compilar_codigo(codigo):
    """Compila codigo K (texto) para bytecode KBC1 (bytes)."""
    instrucoes = []
    for bruta in codigo.splitlines():
        if not bruta.strip(): continue
        indent = len(bruta) - len(bruta.lstrip(" "))
        indent = indent // 4 + (1 if bruta.startswith("\t") else 0)
        txt = bruta.strip()
        instrucoes.append([indent, _opcode_de(txt), txt])
    corpo = base64.b64encode(
        json.dumps(instrucoes, ensure_ascii=False).encode("utf-8"))
    return b"KBC1\n" + corpo + b"\nFIMK\n"

def salvar_compilado(codigo, nome_saida):
    nome_saida = limpar_nome(nome_saida)
    with open(nome_saida, "wb") as f: f.write(compilar_codigo(codigo))
    return nome_saida

def carregar_compilado(caminho):
    dados = open(caminho, "rb").read()
    if not dados.startswith(b"KBC1"):
        raise ErroK("Arquivo nao e bytecode KBC1 do Compilador K.")
    corpo = dados.split(b"\n", 1)[1].rsplit(b"\nFIMK", 1)[0]
    instrucoes = json.loads(base64.b64decode(corpo).decode("utf-8"))
    linhas = []
    for indent, op, txt in instrucoes:
        if OP_POR_CODIGO.get(op) == "outro" or True:
            linhas.append((indent, txt, "    " * indent + txt))
    return linhas

def transpilar_codigo(codigo, destino):
    """Transpilador interno: K -> python/javascript/c/html.
    So gera texto. Nao executa nem chama ferramenta externa."""
    destino = destino.lower()
    if destino in ("js",): destino = "javascript"
    if destino not in ("python", "javascript", "c", "html"):
        raise ErroK("Destino aceito: python, javascript, c, html")
    saida = []
    indent_nivel = 0
    for bruta in codigo.splitlines():
        txt = bruta.strip()
        if not txt or txt.lower().startswith("k-nota"): continue
        baixa = txt.lower()
        ind = "    " * indent_nivel if destino != "c" else "  " * indent_nivel
        m = re.match(r"k-mostrar\s+(.+)$", txt, re.I)
        if m:
            arg = m.group(1)
            if destino == "python": saida.append(f"{ind}print({arg})")
            elif destino == "javascript": saida.append(f"{ind}console.log({arg});")
            elif destino == "c": saida.append(f'{ind}printf("%s\\n", {arg});')
            else: saida.append(f"<p>{arg.strip(chr(34))}</p>")
            continue
        m = re.match(r"k-definir\s+(\w+)\s*=\s*(.+)$", txt, re.I)
        if m:
            if destino == "python": saida.append(f"{ind}{m.group(1)} = {m.group(2)}")
            elif destino == "javascript": saida.append(f"{ind}let {m.group(1)} = {m.group(2)};")
            elif destino == "c": saida.append(f"{ind}int {m.group(1)} = {m.group(2)};")
            else: saida.append(f"<!-- {m.group(1)} = {m.group(2)} -->")
            continue
        if baixa.startswith("k-se "):
            cond = txt[5:].rstrip(":").strip()
            if destino == "python": saida.append(f"{ind}if {cond}:")
            elif destino == "javascript": saida.append(f"{ind}if ({cond}) {{")
            elif destino == "c": saida.append(f"{ind}if ({cond}) {{")
            else: saida.append(f"<!-- se {cond} -->")
            indent_nivel += 1; continue
        if baixa.startswith("k-senao"):
            indent_nivel = max(0, indent_nivel - 1)
            ind = "    " * indent_nivel if destino != "c" else "  " * indent_nivel
            if destino == "python": saida.append(f"{ind}else:")
            elif destino in ("javascript", "c"): saida.append(f"{ind}}} else {{")
            indent_nivel += 1; continue
        # linha nao mapeada: vira comentario no destino
        if destino == "python": saida.append(f"{ind}# K: {txt}")
        elif destino == "html": saida.append(f"<!-- K: {txt} -->")
        else: saida.append(f"{ind}// K: {txt}")
    if destino == "c":
        saida = ["#include <stdio.h>", "int main(void) {"] + \
                ["  " + l.strip() if not l.startswith("#") else l for l in saida] + \
                ["  return 0;", "}"]
    if destino == "html":
        saida = ["<!DOCTYPE html>", "<html lang='pt-BR'><body>"] + saida + ["</body></html>"]
    return "\n".join(saida) + "\n"

# ============ INTERPRETADOR / VM K ============
OPS_BIN = {ast.Add: lambda a,b: a+b, ast.Sub: lambda a,b: a-b,
 ast.Mult: lambda a,b: a*b, ast.Div: lambda a,b: a/b,
 ast.FloorDiv: lambda a,b: a//b, ast.Mod: lambda a,b: a%b,
 ast.Pow: lambda a,b: a**b}
OPS_CMP = {ast.Eq: lambda a,b: a==b, ast.NotEq: lambda a,b: a!=b,
 ast.Lt: lambda a,b: a<b, ast.LtE: lambda a,b: a<=b,
 ast.Gt: lambda a,b: a>b, ast.GtE: lambda a,b: a>=b,
 ast.In: lambda a,b: a in b, ast.NotIn: lambda a,b: a not in b}

class InterpretadorK:
    """Executa codigo K e tambem bytecode KBC1 (VM K)."""
    def __init__(self):
        self.env = {"verdadeiro": True, "falso": False, "nada": None}
        self.env.update(BIBLIOTECA_KORVIL)
        self.funcoes = {}
        self.sql = sqlite3.connect(":memory:")
        self.sistemas_ativos = False
        self.meta_k, self.secoes_k = {}, {}
        self.nome_atual = "Inicio"

    def avaliar(self, expr):
        expr = expr.strip()
        if not expr: return None
        try: arvore = ast.parse(expr, mode="eval").body
        except SyntaxError as e: raise ErroK(f"Expressao invalida: {expr!r} ({e.msg})")
        return self._no(arvore)

    def _no(self, n):
        if isinstance(n, ast.Constant): return n.value
        if isinstance(n, ast.Name):
            if n.id in self.env: return self.env[n.id]
            raise ErroK(f"Variavel nao definida: {n.id}")
        if isinstance(n, ast.BinOp) and type(n.op) in OPS_BIN:
            return OPS_BIN[type(n.op)](self._no(n.left), self._no(n.right))
        if isinstance(n, ast.UnaryOp):
            v = self._no(n.operand)
            if isinstance(n.op, ast.USub): return -v
            if isinstance(n.op, ast.Not): return not v
            return v
        if isinstance(n, ast.BoolOp):
            vals = [self._no(x) for x in n.values]
            return all(vals) if isinstance(n.op, ast.And) else any(vals)
        if isinstance(n, ast.Compare):
            esq = self._no(n.left)
            for op, comp in zip(n.ops, n.comparators):
                d = self._no(comp)
                if type(op) not in OPS_CMP or not OPS_CMP[type(op)](esq, d): return False
                esq = d
            return True
        if isinstance(n, ast.Call):
            args = [self._no(a) for a in n.args]
            if isinstance(n.func, ast.Name):
                nome = n.func.id
                if nome in self.funcoes: return self.chamar_funcao(nome, args)
                if nome in self.env and callable(self.env[nome]):
                    return self.env[nome](*args)
            raise ErroK("Funcao desconhecida na expressao")
        if isinstance(n, ast.List): return [self._no(x) for x in n.elts]
        if isinstance(n, ast.Tuple): return tuple(self._no(x) for x in n.elts)
        if isinstance(n, ast.Subscript): return self._no(n.value)[self._no(n.slice)]
        if isinstance(n, ast.IfExp):
            return self._no(n.body if self._no(n.test) else n.orelse)
        raise ErroK(f"Expressao nao suportada: {ast.dump(n)[:80]}")

    def chamar_funcao(self, nome, args):
        params, corpo, base = self.funcoes[nome]
        if len(args) != len(params):
            raise ErroK(f"{nome} espera {len(params)}, recebeu {len(args)}")
        salvo = dict(self.env); self.env.update(dict(zip(params, args)))
        try: self.executar_bloco(corpo, base)
        except RetornoK as r: return r.valor
        finally:
            novos = {k: v for k, v in self.env.items() if k not in salvo}
            self.env = salvo
            self.env.update({k: v for k, v in novos.items() if k in params})
        return None

    def preparar(self, codigo):
        linhas = []
        for bruta in codigo.splitlines():
            if not bruta.strip(): continue
            indent = len(bruta) - len(bruta.lstrip(" "))
            indent = indent // 4 + (1 if bruta.startswith("\t") else 0)
            linhas.append((indent, bruta.strip(), bruta))
        return linhas

    def coletar_bloco(self, linhas, i, pai):
        bloco = []
        while i < len(linhas) and linhas[i][0] > pai:
            bloco.append(linhas[i]); i += 1
        return bloco, i

    def executar(self, codigo):
        if "k-codigo:" in codigo.lower():
            meta, secoes, so = separar_arquivo_k(codigo)
            self.meta_k, self.secoes_k = meta, secoes
            if meta:
                print(f"[K] Arquivo K: {meta.get('nome','(sem nome)')} | tipo: {meta.get('tipo','pagina')}")
                if meta.get('capa'): print(f"[K] Capa: {meta['capa']}")
                cores = {k: v for k, v in meta.items() if k.startswith('cor-')}
                if cores: print("[K] Cores: " + ", ".join(f"{k[4:]}={v}" for k, v in cores.items()))
                if meta.get('ideia') or secoes.get('ideia'):
                    print(f"[K] Ideia: {meta.get('ideia') or secoes.get('ideia')}")
            codigo = so
        self.executar_bloco(self.preparar(codigo), 0)

    def executar_compilado(self, caminho):
        linhas = carregar_compilado(caminho)
        print(f"[VM K] Executando bytecode KBC1: {caminho} ({len(linhas)} instrucoes)")
        self.executar_bloco(linhas, 0)

    def executar_bloco(self, linhas, base):
        i = 0
        while i < len(linhas):
            if linhas[i][0] < base: break
            i = self.executar_linha(linhas, i, base)

    def _bloco_ou_erro(self, linhas, i, indent, cmd):
        bloco, ni = self.coletar_bloco(linhas, i + 1, indent)
        if not bloco: raise ErroK(f"{cmd} precisa de linhas indentadas embaixo.")
        return bloco, ni

    def executar_linha(self, linhas, i, base):
        indent, txt, bruta = linhas[i]
        baixa = txt.lower()
        if txt.startswith("#") or baixa.startswith("k-nota"): return i + 1
        m = re.match(r"k-(python|javascript|js|sql|go|php|ruby|java|cpp|c|rust|terminal|html|pagina)(?![a-z])\s*:?\s*(.*)$", baixa)
        if m and m.group(1) == "pagina" and ":" not in txt: m = None
        if m:
            lang, resto = m.group(1), m.group(2)
            if resto:
                self.executar_bloco_externo(lang, resto, unico=True); return i + 1
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, txt)
            corpo = textwrap.dedent("\n".join(b[2] for b in bloco))
            self.executar_bloco_externo(lang, corpo, unico=False)
            return ni
        return self.executar_simples(linhas, i, indent, txt, baixa)

    def executar_bloco_externo(self, lang, corpo, unico=False):
        """Modo proprio: NENHUMA ferramenta externa e chamada.
        python/sql/html/terminal tem nucleo interno; javascript
        tem mini-interpretador interno; os demais sao
        transpilados ou avisados, nunca executados por fora."""
        if lang == "sql": self.executar_sql(corpo); return
        if lang == "terminal":
            for cmd in corpo.splitlines():
                if cmd.strip(): self.executar_terminal(cmd.strip())
            return
        if lang in ("html", "pagina"): self.executar_html(corpo); return
        if lang == "python": self.executar_python_interno(corpo); return
        if lang in ("javascript", "js"): self.executar_js_interno(corpo); return
        # go/php/ruby/java/c/cpp/rust: modo proprio
        print(f"[K-PROPRIO] Bloco '{lang}' NAO roda em ferramenta externa "
              f"e nada sera instalado.")
        print(f"[K-PROPRIO] Use a Linguagem K direto, ou converta com: "
              f"K-transpilar <arquivo> para {lang if lang in ('c',) else 'python'}")
        print("[K-PROPRIO] Linhas recebidas (nao executadas por fora):")
        for l in corpo.splitlines()[:5]: print(f"    {l}")

    def executar_python_interno(self, codigo):
        # Nucleo interno: roda dentro da propria VM/processo, sem
        # chamar interpretador externo e sem instalar nada.
        g = dict(self.env); g.update({"__builtins__": __builtins__})
        try: exec(compile(codigo, "<K-nucleo-interno>", "exec"), g)
        except Exception as e: raise ErroK(f"Erro no bloco interno: {e}")
        for k, v in g.items():
            if not k.startswith("__"): self.env[k] = v

    def executar_js_interno(self, codigo):
        # Mini-interpretador interno (subconjunto): console.log,
        # let/var/const e contas. Proprio, sem ferramenta externa.
        for linha in codigo.splitlines():
            l = linha.strip().rstrip(";")
            if not l: continue
            m = re.match(r"console\.log\((.+)\)$", l)
            if m:
                partes = self._dividir_virgulas(m.group(1))
                print(*[self._valor_ou_texto(p) for p in partes]); continue
            m = re.match(r"(?:let|var|const)\s+(\w+)\s*=\s*(.+)$", l)
            if m: self.env[m.group(1)] = self.avaliar(m.group(2)); continue
            m = re.match(r"(\w+)\s*=\s*(.+)$", l)
            if m: self.env[m.group(1)] = self.avaliar(m.group(2)); continue
            print(f"[K-JS-INTERNO] Linha fora do subconjunto interno: {l}")

    def executar_simples(self, linhas, i, indent, txt, baixa):
        if baixa.startswith("k-se "):
            cond = txt[5:].rstrip(":").strip()
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-se")
            ok = self.avaliar(self._cond(cond))
            if ok: self.executar_bloco(bloco, bloco[0][0])
            if ni < len(linhas) and linhas[ni][0] == indent and linhas[ni][1].lower().startswith("k-senao"):
                bloco2, ni2 = self._bloco_ou_erro(linhas, ni, indent, "K-senao")
                if not ok: self.executar_bloco(bloco2, bloco2[0][0])
                return ni2
            return ni
        if baixa.startswith("k-senao"):
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-senao"); return ni
        m = re.match(r"k-repetir\s+(.+?)\s*(?:vezes)?\s*:?$", baixa)
        if m:
            n = int(self.avaliar(m.group(1)))
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-repetir")
            for _ in range(n): self.executar_bloco(bloco, bloco[0][0])
            return ni
        if baixa.startswith("k-enquanto "):
            cond = self._cond(txt[11:].rstrip(":").strip())
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-enquanto")
            guarda = 0
            while self.avaliar(cond):
                self.executar_bloco(bloco, bloco[0][0]); guarda += 1
                if guarda > 100000: raise ErroK("K-enquanto passou de 100 mil voltas.")
            return ni
        m = re.match(r"k-para\s+cada\s+(\w+)\s+em\s+(.+?)\s*:?$", baixa)
        if m:
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-para")
            for item in self.avaliar(m.group(2)):
                self.env[m.group(1)] = item
                self.executar_bloco(bloco, bloco[0][0])
            return ni
        m = re.match(r"k-funcao\s+(\w+)\s*\((.*?)\)\s*:?$", baixa)
        if m:
            params = [p.strip() for p in m.group(2).split(",") if p.strip()]
            bloco, ni = self._bloco_ou_erro(linhas, i, indent, "K-funcao")
            self.funcoes[m.group(1)] = (params, bloco, bloco[0][0]); return ni
        if baixa.startswith("k-retornar"):
            resto = txt[10:].strip()
            raise RetornoK(self.avaliar(resto) if resto else None)
        self.executar_comando(txt, baixa); return i + 1

    def _cond(self, cond):
        cond = re.sub(r"\be\b", "and", cond)
        cond = re.sub(r"\bou\b", "or", cond)
        cond = re.sub(r"\bnao\b", "not", cond)
        return cond

    def executar_comando(self, txt, baixa):
        if baixa.startswith("k-mostrar"):
            partes = self._dividir_virgulas(txt[9:].strip())
            print(*[self._valor_ou_texto(p) for p in partes]); return
        if baixa.startswith("k-definir"):
            resto = txt[9:].strip()
            if "=" in resto:
                var, expr = resto.split("=", 1)
                self.env[var.strip()] = self.avaliar(expr.strip())
            else:
                p = resto.split(None, 1)
                self.env[p[0]] = self.avaliar(p[1]) if len(p) > 1 else None
            return
        if baixa.startswith("k-perguntar"):
            resto = txt[11:].strip()
            m = re.match(r"(.+?)\s+em\s+(\w+)$", resto)
            if m: self.env[m.group(2)] = input(self._valor_ou_texto(m.group(1)) + " ")
            else: input(resto.strip('"') + " ")
            return
        if baixa.startswith("k-esperar"):
            time.sleep(float(self.avaliar(txt[9:].strip() or "1"))); return
        if baixa.startswith("k-ativar") or baixa == "k-sistemas":
            self.sistemas_ativos = True
            print("[K] CELULA KORVIL ATIVA - puxando os 15 sistemas:")
            for s in SISTEMAS_KORVIL: print(f"  [ON] {s}")
            print("[K] 15/15 sistemas online, senhor."); return
        if baixa.startswith("k-sistema"):
            mostrar_sistema(); return
        if baixa.startswith("k-dispositivo"):
            mostrar_dispositivos(); return
        if baixa.startswith("k-biblioteca"):
            print(descrever_biblioteca()); return
        if baixa.startswith("k-linguagens"):
            print("Modo proprio v3: nao ha linguagens externas.")
            print("Interno: Linguagem K, Nucleo interno, mini-JS interno, SQL embutido.")
            print("Saida: Transpilador K gera python/javascript/c/html como texto.")
            return
        if baixa.startswith("k-precisa") or baixa.startswith("k-instalar"):
            print("[K-PROPRIO] Modo proprio: a K NAO instala nada dos outros.")
            print("[K-PROPRIO] Se precisar de uma funcao, ela ja esta na "
                  "Biblioteca Padrao KORVIL (K-biblioteca) ou entra no Nucleo K.")
            return
        if baixa.startswith("k-compilar"):
            resto = txt[10:].strip()
            partes = resto.split()
            if not partes: raise ErroK("Use: K-compilar <ArquivoK> [NomeCompilado]")
            origem = resolver_destino(partes[0])
            saida = partes[1] if len(partes) > 1 else limpar_nome(partes[0]) + "Compilado"
            codigo = open(origem, encoding="utf-8").read()
            dest = salvar_compilado(codigo, saida)
            print(f"[COMPILADOR K] {origem} -> {dest} (bytecode KBC1, nome direto)"); return
        if baixa.startswith("k-rodar-compilado"):
            resto = txt[17:].strip().split()
            if not resto: raise ErroK("Use: K-rodar-compilado <NomeCompilado>")
            self.executar_compilado(resolver_destino(resto[0])); return
        if baixa.startswith("k-transpilar"):
            m = re.match(r"k-transpilar\s+(\S+)\s+para\s+(\w+)", baixa)
            if not m: raise ErroK("Use: K-transpilar <ArquivoK> para python|javascript|c|html")
            origem = resolver_destino(m.group(1))
            codigo = open(origem, encoding="utf-8").read()
            if "k-codigo:" in codigo.lower(): codigo = separar_arquivo_k(codigo)[2]
            saida = transpilar_codigo(codigo, m.group(2))
            dest = limpar_nome(m.group(1)) + "Em" + m.group(2).capitalize()
            with open(dest, "w", encoding="utf-8") as f: f.write(saida)
            print(f"[TRANSPILADOR K] {origem} -> {dest} ({m.group(2)}, nome direto)"); return
        if baixa.startswith("k-executar"):
            self.executar_terminal(self._texto_puro(txt[10:].strip())); return
        if baixa.startswith("k-baixar"):
            m = re.match(r"k-baixar\s+(\S+)\s+para\s+(.+)$", baixa)
            if not m: raise ErroK("Use: K-baixar <url> para <arquivo>")
            destino = nome_direto(m.group(2).strip())
            print(f"[K] Baixando {m.group(1)} ...")
            urllib.request.urlretrieve(m.group(1), destino)
            print(f"[K] Salvo em {destino} (nome direto, {os.path.getsize(destino)} bytes)."); return
        if baixa.startswith("k-abrir"):
            alvo = self._texto_puro(txt[7:].strip()); webbrowser.open(alvo)
            print(f"[K] Abrindo {alvo}"); return
        if baixa.startswith("k-salvar"):
            m = re.match(r"k-salvar\s+(.+?)\s+em\s+(.+)$", txt, re.I)
            if not m: raise ErroK("Use: K-salvar <valor> em <arquivo>")
            bruto = m.group(2).strip(); destino = nome_direto(bruto)
            if destino != bruto: print(f"[K] Extensao removida: '{bruto}' -> '{destino}'")
            with open(destino, "w", encoding="utf-8") as f: f.write(str(self._valor_ou_texto(m.group(1))))
            print(f"[K] Salvo em {destino} (sem extensao)"); return
        if baixa.startswith("k-criar"):
            partes = txt[7:].strip().split()
            if not partes: raise ErroK("Use: K-criar <NomeDireto> [tipo pagina]")
            tipo = "pagina"
            lows = [x.lower() for x in partes]
            if "tipo" in lows and lows.index("tipo") + 1 < len(partes):
                tipo = partes[lows.index("tipo") + 1].lower()
            dest = criar_arquivo_k(partes[0], tipo)
            print(f"[K] Arquivo K criado SEM extensao: {dest}"); return
        if baixa.startswith("k-projeto"):
            resto = txt[9:].strip()
            if not resto: raise ErroK("Use: K-projeto <NomeDoProjeto>")
            raiz = criar_projeto_k(resto.split()[0])
            print(f"[K] Projeto K criado: {raiz}/ (Inicio, Capa, Cores, Interface, Ideias, Codigo, Dados)"); return
        if baixa.startswith("k-listar"):
            itens = listar_arquivos_k(".")
            print("[K] Arquivos K (nome direto):")
            print("\n".join(itens) if itens else "  (nenhum ainda)"); return
        if baixa.startswith("k-capa"):
            self.meta_k["capa"] = txt[6:].strip()
            print(f"[K] Capa: {self.meta_k['capa'] or '(padrao KORVIL)'}"); return
        if baixa.startswith("k-cor"):
            for k, v in CORES_PADRAO_KORVIL.items(): print(f"  {k}: {v}")
            return
        if baixa.startswith("k-ideia"):
            self.secoes_k["ideia"] = txt[7:].strip()
            print(f"[K] Ideia guardada: {self.secoes_k['ideia']}"); return
        if baixa.startswith("k-interface"):
            self.secoes_k["interface"] = txt[11:].strip()
            print(f"[K] Interface: {self.secoes_k['interface'] or 'tela unica, K brilhando, chat embaixo'}"); return
        if baixa.startswith("k-pagina") or baixa.startswith("k-inicio"):
            resto = txt.split(None, 1)[1].strip() if " " in txt else "Inicio"
            self.nome_atual = limpar_nome(resto) or "Inicio"
            print(f"[K] Pagina atual: {self.nome_atual} (nome direto)"); return
        if baixa.startswith("k-tipo"):
            print(f"[K] Tipo: {self.meta_k.get('tipo', txt[6:].strip() or 'pagina')} - {', '.join(TIPOS_K)}"); return
        if baixa.startswith("k-pedir"):
            self.comando_pedir(txt[7:].strip().strip('"')); return
        if baixa.startswith("k-chamar"):
            nome = txt[8:].strip().rstrip("()")
            if nome in self.funcoes: self.chamar_funcao(nome, [])
            else: raise ErroK(f"Funcao nao definida: {nome}")
            return
        m = re.match(r"(\w+)\((.*)\)$", txt)
        if m and m.group(1) in self.funcoes:
            args = [self.avaliar(a) for a in self._dividir_virgulas(m.group(2))] if m.group(2).strip() else []
            self.chamar_funcao(m.group(1), args); return
        raise ErroK(f"Comando nao reconhecido: {txt!r}. Veja --ajuda.")

    def _texto_puro(self, s): return s.strip().strip('"').strip("'")
    def _valor_ou_texto(self, parte):
        parte = parte.strip()
        try: return self.avaliar(parte)
        except Exception: return parte.strip('"')
    def _dividir_virgulas(self, s):
        partes, atual, aspas, prof = [], "", None, 0
        for ch in s:
            if aspas:
                atual += ch
                if ch == aspas: aspas = None
            elif ch in "\"'": aspas = ch; atual += ch
            elif ch in "([": prof += 1; atual += ch
            elif ch in ")]": prof -= 1; atual += ch
            elif ch == "," and prof == 0: partes.append(atual); atual = ""
            else: atual += ch
        if atual.strip(): partes.append(atual)
        return [p for p in partes if p.strip()]

    def comando_pedir(self, pedido):
        p = pedido.lower(); print(f"[K-pedir] {pedido}")
        if "hora" in p: print(f"Agora sao {self.env['hora']()}, senhor."); return
        if "data" in p or "hoje" in p: print(f"Hoje e {self.env['agora']()}, senhor."); return
        if "sistema" in p and "dispositivo" not in p: mostrar_sistema(); return
        if "dispositivo" in p or "aparelho" in p or "bateria" in p: mostrar_dispositivos(); return
        if "ativar" in p or "ativa" in p: self.executar_comando("K-ativar", "k-ativar"); return
        if "biblioteca" in p: print(descrever_biblioteca()); return
        m = re.search(r"calcul\w*\s+(.+)$", p)
        if m: print(f"= {self.avaliar(m.group(1))}"); return
        m = re.search(r"abrir?\s+(https?://\S+)", pedido)
        if m: webbrowser.open(m.group(1)); print(f"[K] Abrindo {m.group(1)}"); return
        print("[K] Pedido registrado. Use um comando K- ou K-pedir com "
              "hora / data / sistema / dispositivos / ativar / calcular.")

    def executar_terminal(self, cmd):
        # Comando que o PROPRIO usuario pediu no K-terminal.
        # Nao e runtime de linguagem e nao instala nada por conta.
        print(f"[terminal] {cmd}")
        r = subprocess.run(cmd, shell=True, capture_output=True, text=True)
        if r.stdout: print(r.stdout, end="" if r.stdout.endswith("\n") else "\n")
        if r.stderr: print(r.stderr, end="" if r.stderr.endswith("\n") else "\n")
        if r.returncode != 0: print(f"[terminal] saiu com codigo {r.returncode}")
        return r.returncode

    def executar_sql(self, codigo):
        codigo = codigo.strip().strip('"')
        try:
            cur = self.sql.cursor()
            for cmd in [c.strip() for c in codigo.split(";") if c.strip()]:
                cur.execute(cmd)
                if cur.description:
                    print(" | ".join(d[0] for d in cur.description))
                    for linha in cur.fetchall(): print(" | ".join(str(x) for x in linha))
            self.sql.commit(); print("[K-SQL] ok (banco embutido, proprio).")
        except sqlite3.Error as e: raise ErroK(f"Erro SQL: {e}")

    def executar_html(self, corpo):
        dest = os.path.join(os.getcwd(), nome_direto(self.nome_atual or "Pagina"))
        with open(dest, "w", encoding="utf-8") as f:
            f.write(corpo if "<html" in corpo.lower() else
                    f"<!DOCTYPE html>\n<html lang='pt-BR'><body>\n{corpo}\n</body></html>")
        print(f"[K-PAGINA] Salva em {dest} (sem extensao)")

# ============ CONSTRUTORES (geram artefatos, nao instalam) ============
def _pasta_saida():
    d = os.path.join(os.getcwd(), "SaidaKORVIL"); os.makedirs(d, exist_ok=True); return d

def gerar_executavel():
    saida = _pasta_saida(); fonte = os.path.abspath(__file__)
    # Zipapp proprio: um arquivo so, nome direto KORVIL, executavel.
    with tempfile.TemporaryDirectory() as td:
        appdir = os.path.join(td, "app"); os.makedirs(appdir)
        shutil.copy(fonte, os.path.join(appdir, "__main__.py"))
        alvo = os.path.join(saida, "KORVIL")
        if os.path.exists(alvo): os.remove(alvo)
        zipapp.create_archive(appdir, target=alvo,
            interpreter="/usr/bin/env python3")
        try: os.chmod(alvo, 0o755)
        except Exception: pass
    lancador = os.path.join(saida, "IniciarWindows.bat")
    with open(lancador, "w", encoding="utf-8") as f:
        f.write("@echo off\r\npython \"%~dp0..\\linguagem-k-real.py\" %*\r\n")
    leia = os.path.join(saida, "LEIA")
    with open(leia, "w", encoding="utf-8") as f:
        f.write("SISTEMA KORVIL - executavel gerado pela Linguagem K v3\n"
                "Linux/Mac: ./KORVIL --sistema  (arquivo unico, nome direto)\n"
                "Windows: IniciarWindows.bat (usa o Python ja presente)\n"
                "Honesto: por dentro e a semente Python da K. Nada foi instalado.\n")
    print(f"[K] Executavel gerado: {alvo}")
    print(f"[K] Lancador Windows: {lancador}")
    print(f"[K] Leia: {leia}")
    return alvo

def gerar_android():
    base = os.path.join(_pasta_saida(), "AndroidProjeto")
    os.makedirs(os.path.join(base, "app"), exist_ok=True)
    arquivos = {
        "Inicio": "Projeto Android gerado pela Linguagem K v3\nNome direto, sem extensao dos outros.\n",
        "Capa": MODELO_CAPA.format(nome="KORVILAndroid"),
        "Cores": MODELO_CORES, "Interface": MODELO_INTERFACE,
        "Ideias": "App Android do Sistema KORVIL Proprio.\n",
        "Codigo": 'K-mostrar "KORVIL Android"\nK-ativar\n',
        "Dados": "",
    }
    for n, c in arquivos.items():
        with open(os.path.join(base, n), "w", encoding="utf-8") as f: f.write(c)
    with open(os.path.join(base, "AndroidManifest.xml"), "w", encoding="utf-8") as f:
        f.write('<manifest xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '  <application android:label="KORVIL">\n'
                '    <activity android:name=".MainActivity" android:exported="true">\n'
                '      <intent-filter><action android:name="android.intent.action.MAIN"/>\n'
                '      <category android:name="android.intent.category.LAUNCHER"/></intent-filter>\n'
                '    </activity></application></manifest>\n')
    with open(os.path.join(base, "MainActivity.kt"), "w", encoding="utf-8") as f:
        f.write("package korvil.app\nimport android.app.Activity\n"
                "import android.os.Bundle\nimport android.widget.TextView\n"
                "class MainActivity : Activity() {\n"
                "  override fun onCreate(b: Bundle?) { super.onCreate(b)\n"
                "    val t = TextView(this); t.text = \"SISTEMA KORVIL PROPRIO\"\n"
                "    setContentView(t) } }\n")
    with open(os.path.join(base, "build.gradle"), "w", encoding="utf-8") as f:
        f.write("// Gerado pela Linguagem K v3 - montar no Android Studio do destino\n"
                "plugins { id 'com.android.application' }\nandroid { namespace 'korvil.app' }\n")
    print(f"[K] Projeto Android gerado: {base}/")
    print("[K] Contem Inicio, Capa, Cores, Interface, Ideias, Codigo, Dados + AndroidManifest.xml, MainActivity.kt, build.gradle")
    print("[K] Honesto: gerar o APK pede o Android Studio no destino. A K nao instala nada.")
    return base

def gerar_webapp():
    base = os.path.join(_pasta_saida(), "WebApp"); os.makedirs(base, exist_ok=True)
    html = ("<!DOCTYPE html>\n<html lang='pt-BR'><head><meta charset='utf-8'>"
            "<title>KORVIL</title><style>body{background:#050010;color:#fff;"
            "font-family:sans-serif;text-align:center}h1{color:#8B3DFF;"
            "text-shadow:0 0 18px #8B3DFF}</style></head><body>"
            "<h1>K</h1><p>SISTEMA KORVIL PROPRIO</p>"
            "<p>WebApp gerado pela Linguagem K v3, sem instalar nada.</p>"
            "</body></html>")
    with open(os.path.join(base, "Aplicativo"), "w", encoding="utf-8") as f: f.write(html)
    with open(os.path.join(base, "index.html"), "w", encoding="utf-8") as f: f.write(html)
    print(f"[K] WebApp gerado: {base}/")
    print("[K] Principal com nome direto: Aplicativo | copia index.html so para o navegador abrir direto.")
    return base

# ============ EXEMPLOS E AJUDA ============
EXEMPLO_COMPLETO = '''K-nota Exemplo completo v3 - tudo proprio
K-ativar
K-sistema
K-mostrar "Ola, senhor. Linguagem K v3, sistema proprio."
K-definir nome = "KORVIL"
K-definir base = 7
K-para cada i em [1, 2, 3]:
    K-mostrar base, "x", i, "=", base * i
K-funcao dobro(x):
    K-retornar x * 2
K-mostrar "Dobro de 21 =", dobro(21)
K-mostrar "Maiusculo:", maiusculo(nome)
K-se base > 5:
    K-mostrar "Base maior que 5."
K-senao:
    K-mostrar "Base menor."
K-python:
    print("[Nucleo interno da K] 2 + 2 =", 2 + 2)
K-javascript:
    console.log("[Mini-JS interno da K] rodando sem ferramenta externa.");
K-sql:
    CREATE TABLE herois (nome TEXT, nivel INTEGER);
    INSERT INTO herois VALUES ('KORVIL', 99);
    SELECT nome, nivel FROM herois;
K-biblioteca
'''
EXEMPLO_SEM_EXTENSAO = """K-nome: MinhaPagina
K-tipo: pagina
K-capa: Fundo preto e roxo, K brilhando, raios
K-cor-fundo: #050010
K-cor-principal: #8B3DFF
K-cor-destaque: #00E5FF
K-pagina-inicial: sim
K-ideia: Pagina no Sistema KORVIL Proprio v3, sem extensao e sem instalar nada

K-interface:
  titulo: Bem-vindo, senhor

K-codigo:
  K-mostrar "Ola, senhor. MinhaPagina v3, tudo proprio."
  K-ativar
  K-salvar "Ideia salva pela K v3" em NotaDaK
  K-listar
"""
EXEMPLO_PROGRAMA = '''K-nota Programa para compilar com o Compilador K
K-mostrar "Programa K para compilar"
K-definir x = 21
K-mostrar "Dobro:", x * 2
'''
AJUDA = """
SISTEMA KORVIL PROPRIO - LINGUAGEM K v3
  Modo proprio: nada e instalado, nenhum runtime externo roda.
  K-mostrar / K-definir / K-se / K-senao / K-repetir / K-enquanto
  K-para cada / K-funcao / K-retornar / K-perguntar / K-esperar
  K-ativar                 15 sistemas KORVIL
  K-sistema                info do sistema proprio e do aparelho
  K-dispositivo            bateria, rede, camera, microfone (honesto)
  K-biblioteca             Biblioteca Padrao KORVIL embutida
  K-compilar <Arq> [Saida] Compilador K -> bytecode KBC1, nome direto
  K-rodar-compilado <Arq>  VM K executa o bytecode KBC1
  K-transpilar <Arq> para python|javascript|c|html
  K-python:   nucleo interno  | K-javascript: mini-JS interno
  K-sql:      banco embutido  | K-terminal: comando seu, explicito
  K-html: / K-pagina:  pagina com nome direto, sem extensao
  K-precisa / K-instalar   modo proprio: NAO instala, avisa e
                           aponta a Biblioteca KORVIL
  K-criar / K-projeto / K-listar / K-salvar / K-capa / K-cor /
  K-ideia / K-interface / K-pagina / K-tipo / K-pedir / K-baixar / K-abrir
Flags: --ajuda --versao --sistema --dispositivos --exemplos
  --listar --criar <Nome> --projeto <Nome>
  --compilar <Arq> [Saida]  --rodar-compilado <Arq>
  --transpilar <Arq> para <destino>
  --gerar-executavel  --gerar-android  --gerar-webapp
"""
def escrever_exemplos(pasta="."):
    arq = os.path.join(pasta, "exemplo-completo.k")
    with open(arq, "w", encoding="utf-8") as f: f.write(EXEMPLO_COMPLETO)
    print(f"Exemplo criado: {arq}")
    direto = os.path.join(pasta, "MinhaPagina")
    with open(direto, "w", encoding="utf-8") as f: f.write(EXEMPLO_SEM_EXTENSAO)
    print(f"Arquivo K sem extensao criado: {direto}")
    prog = os.path.join(pasta, "MeuPrograma")
    with open(prog, "w", encoding="utf-8") as f: f.write(EXEMPLO_PROGRAMA)
    print(f"Programa K criado: {prog} (compile: --compilar MeuPrograma)")
    raiz = criar_projeto_k("MeuProjeto", pasta)
    print(f"Projeto K criado: {raiz}/")
    return arq

def repl():
    print(f"SISTEMA KORVIL PROPRIO v{VERSAO} - terminal K>")
    print("Comandos K- | 'ajuda' lista | 'sair' fecha | bloco termina com linha vazia.")
    k = InterpretadorK()
    while True:
        try: linha = input("K> ")
        except (EOFError, KeyboardInterrupt): print(); break
        if linha.strip().lower() in ("sair", "exit", "quit"): break
        if linha.strip().lower() in ("ajuda", "help"): print(AJUDA); continue
        if not linha.strip(): continue
        codigo = linha
        if linha.rstrip().endswith(":"):
            while True:
                extra = input("... ")
                if not extra.strip(): break
                codigo += "\n" + (extra if extra.startswith((" ", "\t")) else "    " + extra)
        try: k.executar(codigo)
        except RetornoK: print("[K] K-retornar fora de funcao.")
        except ErroK as e: print(f"[ERRO K] {e}")
        except Exception as e: print(f"[ERRO] {type(e).__name__}: {e}")

def main(argv):
    if "--ajuda" in argv or "--help" in argv or "-h" in argv:
        print(AJUDA); return 0
    if "--versao" in argv: print(f"Sistema KORVIL Proprio - Linguagem K v{VERSAO}"); return 0
    if "--sistema" in argv: mostrar_sistema(); return 0
    if "--dispositivos" in argv: mostrar_dispositivos(); return 0
    if "--biblioteca" in argv: print(descrever_biblioteca()); return 0
    if "--exemplos" in argv: escrever_exemplos(); return 0
    if "--gerar-executavel" in argv: gerar_executavel(); return 0
    if "--gerar-android" in argv: gerar_android(); return 0
    if "--gerar-webapp" in argv: gerar_webapp(); return 0
    if "--listar" in argv:
        itens = listar_arquivos_k(".")
        print("[K] Arquivos K (nome direto):")
        print("\n".join(itens) if itens else "  (nenhum ainda)"); return 0
    if "--criar" in argv:
        i = argv.index("--criar"); nome = argv[i+1] if i+1 < len(argv) else "MinhaPagina"
        print(f"[K] Arquivo K criado SEM extensao: {criar_arquivo_k(nome)}"); return 0
    if "--projeto" in argv:
        i = argv.index("--projeto"); nome = argv[i+1] if i+1 < len(argv) else "MeuProjeto"
        raiz = criar_projeto_k(nome)
        print(f"[K] Projeto K criado: {raiz}/"); return 0
    if "--compilar" in argv:
        i = argv.index("--compilar")
        if i+1 >= len(argv): print("[ERRO K] Use: --compilar <ArquivoK> [Saida]"); return 1
        origem = resolver_destino(argv[i+1])
        saida = argv[i+2] if i+2 < len(argv) else limpar_nome(argv[i+1]) + "Compilado"
        codigo = open(origem, encoding="utf-8").read()
        if "k-codigo:" in codigo.lower(): codigo = separar_arquivo_k(codigo)[2]
        dest = salvar_compilado(codigo, saida)
        print(f"[COMPILADOR K] {origem} -> {dest} (bytecode KBC1, nome direto)"); return 0
    if "--rodar-compilado" in argv:
        i = argv.index("--rodar-compilado")
        if i+1 >= len(argv): print("[ERRO K] Use: --rodar-compilado <NomeCompilado>"); return 1
        k = InterpretadorK()
        try: k.executar_compilado(resolver_destino(argv[i+1]))
        except Exception as e: print(f"[ERRO K] {e}"); return 1
        return 0
    if "--transpilar" in argv:
        i = argv.index("--transpilar")
        if i+3 >= len(argv) or argv[i+2] != "para":
            print("[ERRO K] Use: --transpilar <ArquivoK> para python|javascript|c|html"); return 1
        origem = resolver_destino(argv[i+1]); destino = argv[i+3]
        codigo = open(origem, encoding="utf-8").read()
        if "k-codigo:" in codigo.lower(): codigo = separar_arquivo_k(codigo)[2]
        try: saida = transpilar_codigo(codigo, destino)
        except ErroK as e: print(f"[ERRO K] {e}"); return 1
        dest = limpar_nome(argv[i+1]) + "Em" + destino.capitalize()
        with open(dest, "w", encoding="utf-8") as f: f.write(saida)
        print(f"[TRANSPILADOR K] {origem} -> {dest} ({destino}, nome direto)")
        print(saida); return 0
    arquivos = [a for a in argv if not a.startswith("--")]
    if not arquivos: repl(); return 0
    k = InterpretadorK()
    for caminho in arquivos:
        caminho = resolver_destino(caminho)
        if not os.path.exists(caminho):
            print(f"[ERRO K] Arquivo nao encontrado: {caminho}"); return 1
        if os.path.isdir(caminho):
            print(f"--- Projeto K: {caminho} ---")
            for parte in ("Inicio", "Capa", "Cores", "Interface", "Ideias"):
                ap = os.path.join(caminho, parte)
                if os.path.exists(ap):
                    conteudo = open(ap, encoding="utf-8").read().strip()
                    if conteudo: print(f"[{parte}]\n{conteudo}")
            codigo_arq = os.path.join(caminho, "Codigo")
            if not os.path.exists(codigo_arq):
                print("[ERRO K] Projeto K sem Codigo."); return 1
            caminho = codigo_arq
        # bytecode KBC1 direto?
        try:
            with open(caminho, "rb") as f: cab = f.read(4)
        except Exception: cab = b""
        print(f"--- executando {caminho} ---")
        try:
            if cab.startswith(b"KBC1"): k.executar_compilado(caminho)
            else: k.executar(open(caminho, encoding="utf-8").read())
        except ErroK as e: print(f"[ERRO K] {e}"); return 1
        except Exception as e: print(f"[ERRO] {type(e).__name__}: {e}"); return 1
    print("--- fim da execucao ---"); return 0

if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
