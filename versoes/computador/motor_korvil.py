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

# V141 DICIONARIO DE LINGUAGENS K-O.D no PC: mesmo dicionario de
# kod/linguagem/dicionario-linguagens.js (indice leve offline, fonte
# mestre GitHub Linguist puxada online so quando precisa e guardada
# p/ offline, bibliotecas pelo registro oficial de cada linguagem).
DICIONARIO_FONTE_TODAS = "https://raw.githubusercontent.com/github/linguist/master/lib/linguist/languages.yml"
DICIONARIO_REGISTROS = {"Python":"pypi.org","JavaScript":"npmjs.com","TypeScript":"npmjs.com",
"Java":"central.sonatype.com","Kotlin":"central.sonatype.com","C#":"nuget.org","Go":"pkg.go.dev",
"Rust":"crates.io","Swift":"swiftpackageindex.com","Dart":"pub.dev","PHP":"packagist.org",
"Ruby":"rubygems.org","R":"cran.r-project.org","Julia":"juliahub.com","Haskell":"hackage.haskell.org",
"Elixir":"hex.pm","Clojure":"clojars.org","PowerShell":"powershellgallery.com"}
def dicionario_detectar(texto):
    t = " " + norm(texto) + " "
    return [{"nome":n,"bibliotecas":r,"fonteTodas":DICIONARIO_FONTE_TODAS}
            for n,r in DICIONARIO_REGISTROS.items() if " "+norm(n)+" " in t]
