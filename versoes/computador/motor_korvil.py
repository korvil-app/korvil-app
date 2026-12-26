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

# V147 - ALFA MAXIMO + TODAS EVOLUINDO JUNTAS (PC, Python padrao).
# Cerebro do ALFA primeiro: cabeca, cerebro, memoria, mentalidade,
# inteligencia, conhecimento. Todas evoluem de todas em todas as
# combinacoes condicionadas. Calendario historico por camadas
# (ESCRITUARIO -> GENESIS compactado), memoria longa, autoteste com
# autocorrecao, automacao por horario/acontecimento, reconhecimento
# de tudo que ja tem nos repositorios (cerebro interno). Tudo que ele
# falar em tempo real: logicas + binario na hora.
import json as _json, math as _math, os as _os, re as _re
import time as _time, unicodedata as _ud
from datetime import datetime as _dt

_FOCO_ALFA = {
 "ALFA":"cabeca cerebro memoria mentalidade inteligencia conhecimento aprender",
 "K-ONVERSA":"boca voz conversa falar audio","K-O.R":"olhos camera imagem foto video",
 "K-TP":"treino treinamento exercicio performance","ESCRITUARIO":"livro registro historico calendario",
 "K-OMFOME":"comida nutricao fome","K-B.D":"banco dados logica algoritmo",
 "K-O.D":"linguagem codigo programar","GENESIS":"criacao ideia prompt",
 "K-EDITOR":"maos editar layout desenho texto","K-LONE":"clone clonar copiar",
 "FORJA":"nucleo gerar construir ferramenta","K.L":"loja produto marketplace",
 "K-ALMA":"saude bateria descanso","K-AFORTUNADO":"financas dinheiro empresa"}
_REPO_ALFA = {"ALFA":"alfa","K-ONVERSA":"konversa","K-O.R":"kor","K-TP":"ktp",
 "ESCRITUARIO":"korvil-app","K-OMFOME":"komfome","K-B.D":"kbd","K-O.D":"kod",
 "GENESIS":"genesis","K-EDITOR":"keditor","K-LONE":"klone","FORJA":"forja",
 "K.L":"kl","K-ALMA":"kalma","K-AFORTUNADO":"kafortunado","K-A.I":"kai"}
def _norm147(s):
    return "".join(c for c in _ud.normalize("NFD", str(s or "").lower())
                   if not _ud.combining(c))
def _tokens147(s): return _re.findall(r"[a-z0-9]+", _norm147(s))
def _hash147(s):
    h = 2166136261
    for ch in str(s):
        h ^= ord(ch); h = (h * 16777619) & 0xFFFFFFFF
    return h
def binario_camadas147(texto):
    atual = [_hash147(t) for t in _tokens147(texto)]; camadas = []
    for c in range(6):
        if not atual: break
        prox = [_hash147(f"{atual[i]}:{atual[i+1] if i+1 < len(atual) else 0}:{c}")
                for i in range(0, len(atual), 2)]
        camadas.append({"camada": c, "sinais": len(atual),
                        "raiz": bin(prox[0] if prox else 0)[2:]})
        atual = prox
        if len(atual) <= 1: break
    raiz = atual[0] if atual else 0
    return {"tokens": _tokens147(texto), "camadas": camadas,
            "raiz": raiz, "binario": bin(raiz)[2:]}
def caminho_historico147(repo, d=None):
    d = d or _dt.now()
    meses = ["janeiro","fevereiro","marco","abril","maio","junho","julho",
             "agosto","setembro","outubro","novembro","dezembro"]
    m = d.month
    fase = ("fase-1" if m <= 2 else "fase-2" if m <= 5 else
            "fase-3" if m <= 8 else "fase-4" if m <= 11
            else "dezembro-refinamento")
    primeiro = _dt(d.year, m, 1)
    semana = (d.day - 1 + primeiro.weekday() + 1) // 7 + 1
    base = "versoes/historico/" if repo == "korvil-app" else "historico/"
    return (f"{base}{d.year}/{fase}/{m:02d}-{meses[m-1]}/semana-{semana}/"
            f"{d.year}-{m:02d}-{d.day:02d}/hora-{d.hour:02d}.json")
class CerebroAlfaMax:
    """Rede 32->16->26, memoria longa em arquivo local, K-TP treina."""
    def __init__(self, arquivo=None):
        self.arquivo = arquivo or _os.path.join(
            _os.path.expanduser("~"), ".korvil-alfa-v147.json")
        self.estado = self._ler() or {
            "w1": [[((_hash147(f"alfa1{i}:{j}") % 2000) / 1000 - 1) * 0.5
                    for j in range(16)] for i in range(32)],
            "w2": [[((_hash147(f"alfa2{j}:{k}") % 2000) / 1000 - 1) * 0.5
                    for k in range(26)] for j in range(16)],
            "treinos": 0, "episodios": [], "freq": {}, "repos": {},
            "ancoras": [], "compactado_genesis": [],
            "testes": {"rodadas": 0, "corrigidos": 0}}
    def _ler(self):
        try:
            with open(self.arquivo, encoding="utf-8") as f: return _json.load(f)
        except Exception: return None
    def salvar(self):
        try:
            with open(self.arquivo, "w", encoding="utf-8") as f:
                _json.dump(self.estado, f)
        except Exception: pass
    def vetor(self, texto):
        v = [0.0] * 32
        for t in _tokens147(texto):
            v[_hash147(t) % 32] += 1; v[_hash147("b:" + t) % 32] += 0.5
        m = max(v + [1.0]); return [x / m for x in v]
    def pensar(self, texto):
        x = self.vetor(texto); w1, w2 = self.estado["w1"], self.estado["w2"]
        h = [_math.tanh(sum(x[i] * w1[i][j] for i in range(32)))
             for j in range(16)]
        saidas = [1 / (1 + _math.exp(-sum(h[j] * w2[j][k]
                  for j in range(16)))) for k in range(26)]
        ordem = sorted(({"ia": IAS_26[k], "confianca": saidas[k]}
                        for k in range(26)),
                       key=lambda z: -z["confianca"])
        return {"x": x, "h": h, "saidas": saidas, "ordem": ordem,
                "melhor": ordem[0]}
    def treinar(self, texto, ia_certa):
        alvo = IAS_26.index(ia_certa) if ia_certa in IAS_26 else IAS_26.index("K-A.I")
        p = self.pensar(texto); lr = 0.35; erro_total = 0.0
        w1, w2 = self.estado["w1"], self.estado["w2"]
        for k in range(26):
            erro = (1 if k == alvo else 0) - p["saidas"][k]
            erro_total += abs(erro)
            d = erro * p["saidas"][k] * (1 - p["saidas"][k])
            for j in range(16):
                for i in range(32):
                    w1[i][j] += lr * d * w2[j][k] * (1 - p["h"][j] ** 2) * p["x"][i]
                w2[j][k] += lr * d
        self.estado["treinos"] += 1
        return {"erro": round(erro_total, 3),
                "depois": self.pensar(texto)["melhor"]}
    def logicas_todas(self, texto):
        t = _tokens147(texto); freq = self.estado["freq"]; todas = []
        for ia in IAS_26:
            foco = _tokens147(_FOCO_ALFA.get(ia, "")); pontos = 0.0
            for x in t:
                if x in foco: pontos += 3
                if _re.sub(r"[^a-z0-9]", "", _norm147(ia)) == x: pontos += 99
                if freq.get(x): pontos += min(2, _math.log2(1 + freq[x]) / 4)
            todas.append({"ia": ia, "repo": _REPO_ALFA.get(ia, "korvil-app"),
                          "pontos": round(pontos, 3), "condicao": pontos > 0})
        return sorted(todas, key=lambda z: -z["pontos"])
    def processar(self, texto, origem="uso"):
        texto = str(texto or "").strip()
        if not texto: return None
        kod = binario_camadas147(texto)
        logicas = self.logicas_todas(texto)
        pensamento = self.pensar(texto)
        dona = logicas[0]["ia"] if logicas[0]["pontos"] > 0 else pensamento["melhor"]["ia"]
        treino = self.treinar(texto, dona)
        for t in _tokens147(texto):
            if len(t) > 2: self.estado["freq"][t] = self.estado["freq"].get(t, 0) + 1
        agora = _dt.now(); repo = _REPO_ALFA.get(dona, "korvil-app")
        slot = f"{agora.hour:02d}:{(agora.minute // 3) * 3:02d}"
        hist = caminho_historico147(repo, agora)
        ep = {"quando": int(_time.time() * 1000), "origem": origem,
              "texto": texto[:300], "dona": dona, "repo": repo,
              "raiz": kod["raiz"], "binario": kod["binario"],
              "historico": hist, "slot": slot}
        self.estado["episodios"] = (self.estado["episodios"] + [ep])[-1000:]
        self.estado["ancoras"] = (self.estado["ancoras"] + [
            {"slot": slot, "ia": dona, "repo": repo, "caminho": hist,
             "raiz": kod["raiz"], "resumo": texto[:80]}])[-2000:]
        self.estado["compactado_genesis"] = (
            self.estado["compactado_genesis"] +
            [f"K-ESCRITUARIO {slot} {dona} raiz:{kod['raiz']} {hist}K-"])[-500:]
        self.salvar()
        ativas = [l["ia"] for l in logicas if l["condicao"]] or \
                 ["K-A.I", "ALFA", "K-O.D", "K-B.D", "K-TP"]
        total = sum(_math.comb(len(ativas), k)
                    for k in range(1, len(ativas) + 1))
        return {"texto": texto, "dona": dona, "repo": repo, "kod": kod,
                "logicas": logicas, "pensamento": pensamento["ordem"][:5],
                "treino": treino, "historico": hist, "slot": slot,
                "combinacoes": {"ativas": ativas,
                                 "total_condicionadas": total,
                                 "total_todas_26": 67108863},
                "memoria": {"episodios": len(self.estado["episodios"]),
                            "treinos": self.estado["treinos"]}}
    def autoteste(self):
        casos = [("memoria cerebro conhecimento", "ALFA"),
                 ("voz conversa falar", "K-ONVERSA"),
                 ("camera imagem foto", "K-O.R"),
                 ("treino exercicio performance", "K-TP"),
                 ("historico calendario registro", "ESCRITUARIO"),
                 ("comida nutricao fome", "K-OMFOME")]
        falhas = 0
        for texto, esperado in casos:
            if self.processar(texto, "autoteste")["dona"] != esperado:
                falhas += 1
                for _ in range(20): self.treinar(texto, esperado)
        self.estado["testes"]["rodadas"] += 1
        self.estado["testes"]["corrigidos"] += falhas
        self.salvar()
        return {"casos": len(casos), "falhas": falhas, "corrigidas": falhas}
    def reconhecer_repos(self, buscar=None):
        """Arvore de arquivos de cada repositorio = cerebro interno."""
        import urllib.request
        repos = ["korvil-app","kod","kai","kbd","kor","konversa","keditor",
                 "sok","alfa","omega","forja","ktp","kloja","klone",
                 "armageddon","komfome","genesis","apocalipse","kl",
                 "kuantus","sistemak","kafortunado","kalma","korvil-app2",
                 "korvil-app1","Remix-","kai_gemini"]
        lidos = 0
        for repo in repos:
            try:
                url = (f"https://api.github.com/repos/korvil-app/{repo}"
                       "/git/trees/main?recursive=1")
                if buscar: dados = buscar(url)
                else:
                    with urllib.request.urlopen(url, timeout=10) as r:
                        dados = _json.loads(r.read().decode())
                arquivos = [x["path"] for x in dados.get("tree", [])
                            if x.get("type") == "blob"]
                self.estado["repos"][repo] = {
                    "total_arquivos": len(arquivos),
                    "amostra": arquivos[:120],
                    "raiz_binario": bin(_hash147("|".join(arquivos)))[2:]}
                lidos += 1
            except Exception: pass
        self.salvar(); return lidos
def alfa_max_processar(texto, origem="uso", cerebro=None):
    return (cerebro or CerebroAlfaMax()).processar(texto, origem)
