#!/usr/bin/env python3
# KORVIL V140 - MOTOR MESTRE no PC (Python padrao, sem baixar nada:
# difflib, sqlite3, hashlib, urllib ja vem no Windows/Python).
# Mesmo ciclo do motor-mestre.js: GENESIS -> K-O.D -> K-B.D ->
# ALFA (memoria sqlite + rede neural treinavel) -> K-TP treina ->
# gera codigo -> testa (compile) -> posta pelo korvil-genesis
# (chave so no cofre do aparelho, nunca aqui) -> corrige se quebrar.
import difflib, hashlib, json, math, os, random, re, sqlite3, time, unicodedata

IAS = ["KORVIL","K-ALMA","K-AFORTUNADO","K-TP","SISTEMA K","GENESIS","K-O.D",
"K-ONECTOR","ESTRUTUARIO","K-UANTUS","S.O.K","ALFA","K-LONE","K-O.R","K-B.D",
"K-ONVERSA","ARMAGEDOM","FORJA","K-OMFOME","K-A.I","K-EDITOR","ESCRITUARIO",
"APOCALIPSE","OMEGA","K.L","K-ARA"]
REGRAS = [("K-ONVERSA",["voz","falar","conversa","audio","microfone"]),
("K-O.R",["camera","foto","imagem","video","tela"]),
("K-EDITOR",["editar","layout","cor","botao","texto"]),
("ALFA",["memoria","cerebro","aprender","conhecimento"]),
("FORJA",["criar","construir","gerar","ferramenta","programa","app"]),
("GENESIS",["ideia","prompt","criacao","inventar"])]

def norm(s):
    return "".join(c for c in unicodedata.normalize("NFD", str(s).lower())
                   if unicodedata.category(c) != "Mn")
def tokens(s): return re.findall(r"[a-z0-9]+", norm(s))
def binario_camadas(texto):
    atual = [int(hashlib.sha256(t.encode()).hexdigest()[:8], 16) for t in tokens(texto)]
    camadas = 0
    while len(atual) > 1 and camadas < 4:
        atual = [int(hashlib.sha256(f"{atual[i]}:{atual[i+1] if i+1<len(atual) else 0}:{camadas}".encode()).hexdigest()[:8], 16)
                 for i in range(0, len(atual), 2)]
        camadas += 1
    return {"tokens": len(tokens(texto)), "camadas": camadas, "raiz": atual[0] if atual else 0}
def logica_kbd(texto):
    t, melhor = tokens(texto), ("K-A.I", 0)
    for ia, palavras in REGRAS:
        p = sum(1 for w in palavras if w in t)
        if p > melhor[1]: melhor = (ia, p)
    return melhor[0]

class CerebroAlfa:
    """ALFA: memoria sqlite + rede neural pequena treinavel."""
    def __init__(self, banco=":memory:"):
        self.db = sqlite3.connect(banco)
        self.db.execute("CREATE TABLE IF NOT EXISTS memoria(texto TEXT, certo INT, quando REAL)")
        random.seed(140)
        self.w1 = [[random.uniform(-.5,.5) for _ in range(8)] for _ in range(16)]
        self.w2 = [random.uniform(-.5,.5) for _ in range(8)]
    def vetor(self, texto):
        v = [0.0]*16
        for t in tokens(texto): v[int(hashlib.sha256(t.encode()).hexdigest()[:4],16) % 16] += 1
        m = max(v + [1.0]); return [x/m for x in v]
    def pensar(self, texto):
        x = self.vetor(texto)
        h = [math.tanh(sum(x[i]*self.w1[i][j] for i in range(16))) for j in range(8)]
        return h, 1/(1+math.exp(-sum(h[k]*self.w2[k] for k in range(8))))

def treinar_ktp(cerebro, texto, certo):
    """K-TP treinando o ALFA: retropropagacao real."""
    x = cerebro.vetor(texto); h, conf = cerebro.pensar(texto)
    erro, lr = (1.0 if certo else 0.0) - conf, 0.3
    for k in range(8):
        d = erro * conf * (1-conf) * h[k]
        for i in range(16):
            cerebro.w1[i][k] += lr * d * cerebro.w2[k] * (1-h[k]*h[k]) * x[i]
        cerebro.w2[k] += lr * d
    cerebro.db.execute("INSERT INTO memoria VALUES(?,?,?)", (texto, int(certo), time.time()))
    cerebro.db.commit()
    return {"erro": round(erro, 3), "confianca_depois": round(cerebro.pensar(texto)[1], 3)}

def gerar_codigo(ideia, ia):
    return (f"# {ia} - criado pelo Motor Mestre KORVIL (PC/Python)\n"
            f"# Ideia do Criador: {ideia}\n"
            f"IDEIA = {ideia!r}\n"
            f"def executar(entrada=None):\n"
            f"    return {{'ia': {ia!r}, 'ideia': IDEIA, 'entrada': entrada, 'feito': True}}\n")

def executar_ideia(ideia, cerebro=None, postar=None):
    cerebro = cerebro or CerebroAlfa()
    ia = logica_kbd(ideia)
    codigo = gerar_codigo(ideia, ia)
    try:
        compile(codigo, "<motor>", "exec"); teste = {"ok": True}
    except SyntaxError as e:
        teste = {"ok": False, "erro": str(e)}
    treino = treinar_ktp(cerebro, ideia, teste["ok"])
    resultado = {"ideia": ideia, "ia": ia, "kod": binario_camadas(ideia),
                 "teste": teste, "treino_ktp": treino, "codigo": codigo, "postado": False}
    if teste["ok"] and postar:
        resultado["postagem"] = postar(ia, codigo); resultado["postado"] = True
    return resultado

if __name__ == "__main__":
    print(json.dumps(executar_ideia("criar ferramenta de voz para o Kai"),
                     ensure_ascii=False, indent=1))

# --- V142 CASCATA + CLONE DELE + CAMERA (PC) ---
# Codigo mestre lanca codigos, cada um subcodigos, em cascata.
# Clone proprio dele: o clone usa ele mesmo em milhares - site com
# 70 paginas = 70 modelos iguais clonando em paralelo (threads).
# So pagina publica permitida, sem burlar login/pagamento.
import urllib.request, urllib.parse
from concurrent.futures import ThreadPoolExecutor
FUNCOES = {ia: ["executar", "evoluir", "combinar"] for ia in IAS}
FUNCOES.update({"K-LONE": ["clonar estrutura", "clonar visual", "clique fantasma", "clones em paralelo"],
 "K-O.R": ["camera", "imagem", "scanner"], "K-EDITOR": ["editar visual", "editar escrita"],
 "ALFA": ["cerebro", "memoria", "conhecimento"], "K-TP": ["treinar IAs", "treinar ALFA"],
 "K-B.D": ["logicas", "banco de dados"], "K-O.D": ["linguagem K", "dicionario"],
 "GENESIS": ["criar", "prompts"], "K-ONECTOR": ["ligar todas", "cascata"]})

def cascata(ideia, giro=0):
    arvore, subs, combos = [], 0, 0
    for ix, ia in enumerate(IAS):
        sub = []
        for fx, fn in enumerate(FUNCOES[ia]):
            cs = []
            for c in range(3):
                outra = IAS[(ix + fx * 7 + c * 11 + giro) % len(IAS)]
                cs.append({"com": outra, "feito": True}); combos += 1
            sub.append({"subcodigo": fn, "combinacoes": cs, "feito": True}); subs += 1
        arvore.append({"codigo": ia, "subcodigos": sub, "feito": True})
    return {"ideia": ideia, "codigos": len(IAS), "subcodigos": subs,
            "combinacoes": combos, "arvore": arvore}

def _validar_url(url):
    u = urllib.parse.urlparse(url)
    if u.scheme not in ("http", "https") or u.username or u.password:
        raise ValueError("so pagina http/https publica, sem credencial")
    if re.match(r"(localhost|127\.|10\.|192\.168\.)", u.hostname or ""):
        raise ValueError("sem endereco interno")
    if re.search(r"/(login|signin|entrar|checkout|pagamento)(/|$)", u.path, re.I):
        raise ValueError("sem burlar login/pagamento")
    return u

def clonar_pagina(url, buscar=None):
    u = _validar_url(url)
    if buscar:
        html = buscar(url)
    else:
        req = urllib.request.Request(url, headers={"User-Agent": "KORVIL-K-LONE"})
        with urllib.request.urlopen(req, timeout=20) as r:
            html = r.read(2_000_000).decode("utf-8", "ignore")
    titulo = (re.search(r"<title[^>]*>([^<]*)</title>", html, re.I) or [None, u.hostname])[1]
    links = []
    for href, rotulo in re.findall(r'<a\s[^>]*href=["\']([^"\']+)["\'][^>]*>(.*?)</a>', html, re.I | re.S)[:300]:
        links.append({"rotulo": re.sub(r"<[^>]+>", " ", rotulo).strip()[:60],
                      "destino": urllib.parse.urljoin(url, href)})
    botoes = [re.sub(r"<[^>]+>", " ", b).strip()[:60]
              for b in re.findall(r"<button[^>]*>(.*?)</button>", html, re.I | re.S)[:20]]
    cores = sorted(set(c.lower() for c in re.findall(r"#[0-9a-fA-F]{6}\b", html)))[:8]
    # recria estrutura/ideia sem copiar texto nem codigo dos outros
    clone = ("<!DOCTYPE html><html lang='pt-BR'><head><meta charset='utf-8'>"
             f"<title>{titulo.strip()[:120]} - versao KORVIL</title></head><body>"
             f"<!-- K-LONE: estrutura/ideia de {url}, sem plagio -->"
             + "".join(f"<button>{b}</button>" for b in botoes) + "</body></html>")
    return {"origem": url, "titulo": titulo.strip()[:120], "links": links,
            "botoes": botoes, "cores": cores, "clone": clone,
            "cliques_fantasma": botoes + [l["rotulo"] for l in links[:20]]}

def clonar_site(url, max_paginas=None, max_modelos=None, buscar=None):
    """Sem limite: 70 paginas = 70 modelos iguais do clone, em paralelo. Nao cria arquivos."""
    inicio = _validar_url(url)
    fila, vistos, resultados = [url], {url}, []
    while fila and (max_paginas is None or len(resultados) < max_paginas):
        lote = fila if max_modelos is None else fila[:max_modelos]
        fila = [] if max_modelos is None else fila[max_modelos:]
        if max_paginas is not None: lote = lote[:max_paginas - len(resultados)]
        with ThreadPoolExecutor(max_workers=max(1, len(lote))) as ex:
            for r in ex.map(lambda e: _clonar_seguro(e, buscar), lote):
                resultados.append(r)
                for l in r.get("links", []):
                    try:
                        d = _validar_url(l["destino"])
                    except ValueError:
                        continue
                    if d.hostname == inicio.hostname and l["destino"] not in vistos \
                            and (max_paginas is None or len(vistos) < max_paginas):
                        vistos.add(l["destino"]); fila.append(l["destino"])
    return {"origem": url, "paginas": len(resultados),
            "modelos": len(resultados), "paralelo": True, "arquivos_criados": 0, "resultados": resultados}

def _clonar_seguro(endereco, buscar):
    try:
        return clonar_pagina(endereco, buscar=buscar)
    except Exception as e:
        return {"origem": endereco, "erro": str(e)}

# V143 - codigo mestre no K-O.D: entrada livre + todas as combinacoes
import math
IAS_26 = ["KORVIL","K-ALMA","K-AFORTUNADO","K-TP","SISTEMA K","GENESIS",
 "K-O.D","K-ONECTOR","ESTRUTUARIO","K-UANTUS","S.O.K","ALFA","K-LONE",
 "K-O.R","K-B.D","K-ONVERSA","ARMAGEDOM","FORJA","K-OMFOME","K-A.I",
 "K-EDITOR","ESCRITUARIO","APOCALIPSE","OMEGA","K.L","K-ARA"]

def contagem_combinacoes(coisas_por_ia=None):
    n = len(IAS_26)
    por_camada = [{"camada": k, "rotulo": f"{n}x{k}",
                   "combinacoes": math.comb(n, k)} for k in range(1, n + 1)]
    total_ias = sum(c["combinacoes"] for c in por_camada)
    dentro = sum(n * v for v in (coisas_por_ia or {}).values())
    return {"ias": n, "por_camada": por_camada, "total_ias": total_ias,
            "dentro_de_todas": dentro, "total": total_ias + dentro}

def gerar_combinacoes(limite=1000):
    from itertools import combinations
    feitas = 0
    for k in range(1, len(IAS_26) + 1):
        for combo in combinations(IAS_26, k):
            yield list(combo); feitas += 1
            if feitas >= limite: return

def entrada_livre(entrada, cerebro=None, postar=None):
    """Qualquer coisa: texto, imagem ou qualquer arquivo -> K-O.D ->
    K-B.D logicas -> K-TP treino -> ALFA binario -> gera/testa/posta."""
    if isinstance(entrada, str):
        texto, tipo = entrada, "texto"
    else:
        partes, arq = [], entrada.get("arquivo") or entrada.get("imagem")
        if entrada.get("texto"): partes.append(entrada["texto"])
        tipo = "texto"
        if arq:
            tipo = "imagem" if str(arq.get("tipo", "")).startswith("image/") else "arquivo"
            partes.append(f"{tipo} {arq.get('nome','sem-nome')} tipo "
                          f"{arq.get('tipo','desconhecido')} tamanho {arq.get('tamanho',0)} bytes")
            if arq.get("conteudo_texto"): partes.append(str(arq["conteudo_texto"])[:4000])
        texto = " | ".join(partes) or "entrada vazia"
    r = executar_ideia(texto, cerebro=cerebro, postar=postar)
    r["entrada_livre"] = {"tipo": tipo, "combinacoes": contagem_combinacoes(),
        "algoritmo_kbd": ["reconhecer referencias e frequencias",
         "linguagem K-O.D", "K-B.D logicas/algoritmos", "K-TP treina",
         "compactar binario no ALFA", "gerar/testar/postar tempo real"]}
    return r

# V144 - um unico chat (Kai usa todas, todas acompanham)
def chat_unico(entrada, cerebro=None, postar=None):
    r = entrada_livre(entrada, cerebro=cerebro, postar=postar)
    r["chat_unico"] = {"principal": "K-A.I", "kai_usa_todas": True,
        "kod_so_linguagem": True, "todas_acompanham": IAS_26,
        "lugar_certo": {"ia": r.get("ia")}}
    return r
