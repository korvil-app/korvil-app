# -*- coding: utf-8 -*-
"""
KORVIL — versão de COMPUTADOR (Windows) V93 (10.1-korvil)
Forma certa (imagens do KORVIL): aplicativo aberto sobre a área de
trabalho nativa (fundo/ícones do Windows não são mexidos) =
widget "K-A.I — Evoluções" no superior direito (sem barras) +
ícone circular do Kai no direito inferior + bordas neon azuis em
volta. Clique no ícone do Kai abre a mesma caixa de chat do
celular, no lado direito: arraste pelo topo para mover, Vídeo,
APIs, Colar chaves, Fala comigo. Arrastar SÓ o ícone do Kai até
o X no meio inferior fecha só o ícone (bordas/app continuam);
o X do chat fecha tudo (chat, ícone, widget e bordas). Ícone
KORVIL com logo original na Área de Trabalho abre o index
original único https://korvil-app.github.io/korvil-app/app/index.html
(dentro do index: sem bordas/bola/widget; fechar o index volta
à forma certa). Kai não mexe sozinho, só quando mandar.
Botões CEL/PC: PC = original selecionado; CEL = espelho real do
celular (mecanismo existente, arquivo local do pacote); voltar
PC = original. Configurações KORVIL/Kai completas no PC
(--widget / --configuracoes).
Senha do espelho: uma vez pra
sempre (hash salvo dos dois lados, reconecta sozinho).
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
import base64
import hashlib
import hmac as _hmac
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

VERSION_CODE = 93
VERSION_NAME = "10.2-korvil"
BASE_REPO = "https://korvil-app.github.io/korvil-app/versoes/computador/"
URL_VERSAO = BASE_REPO + "versao-computador.json"
URL_VERSAO_CELULAR = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/versao.json"
# V93: auto-update SOMENTE pelo manifesto do setup
# (versoes/atualizacao.json; reserva: setup.json e o manifesto do
# computador). Nunca baixar programa/arquivo solto adivinhado: só
# a URL que o manifesto indicar, atualizando por cima e
# preservando config/cofre/conversa locais (%APPDATA%\KORVIL).
URL_SINCRONIZACAO = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/atualizacao.json"
URL_SETUP = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/setup/setup.json"
FRASE_OUVINDO = "Estou te ouvindo, Criador. Pode falar, Criador."
IS_WINDOWS = sys.platform.startswith("win")
# Padrões ligados (configurados): tudo nasce ligado; usuário pode desligar.
PADROES={"funcao_nativa":True,"kai_bola":True,"chat":True,"bordas_neon":True,"barra_topo":False,"torre_k":False,"evolucoes":True,"voz_ligada":True,"atualizacao_automatica":True,"sincronizar_celular_pc":True,"iniciar_com_windows":True,"primeira_abertura_guiada":False,"modo_computador_v75":True,"evolucoes_ativas":True,"widget_kai_ativado":True,"widget_kai_largura":340,"widget_kai_altura":280,"espelho_wifi_automatico":False}




# ---------- v61 konector: Kai puxa ferramentas de todas as IAs ----------
FERRAMENTAS_KONEKTOR={"voz":"K-ONVERSA","fala":"K-ONVERSA","pronuncia":"K-ONVERSA","mensagem":"K-ONVERSA","visao":"K-O.R","camera":"K-O.R","olho":"K-O.R","imagem":"K-O.R","tela":"K-O.R","edicao":"K-EDITOR","video":"K-EDITOR","cerebro":"ALFA","memoria":"ALFA","mentalidade":"ALFA","treinamento":"K-TP","treino":"K-TP","transformacao":"K-TP","logica":"K-B.D","algoritmo":"K-B.D","codigo":"K-B.D","dados":"K-B.D","linguagem":"K-O.D","kod":"K-O.D","prompt":"K-A.I","ideia":"K-A.I","pensamento":"K-A.I","orquestra":"S.O.K.","construir":"FORJA","gerar":"FORJA","executar":"OMEGA","concluir":"OMEGA","clonar":"K-LONE","loja":"K.L","vender":"K.L","comida":"K-OMFOME","documento":"SISTEMA K","financas":"K-AFORTUNADO","saude":"K-ALMA"}
def dono_ferramenta(frase):
    f=(frase or "").lower(); melhor=None; maior=0
    for k,v in FERRAMENTAS_KONEKTOR.items():
        if k in f and len(k)>maior: maior=len(k); melhor=v
    return melhor

# ---------- v60: todas as IAs em horizontal, rodando, % atualizando ----------
# offline local: avanca todas juntas de 3 em 3 min, cada uma na sua
# funcao. Wi-Fi/internet reconhecido: acelera na hora (1 em 1 min) e usa
# TODAS as APIs ativas em paralelo junto com o offline. 20 passos=100%.
IAS_HORIZONTAIS=[
 ("ALFA","memoria e origem","#F5C542"),("K-A.I","pensamento e prompts","#00E5FF"),
 ("K-B.D","logica, dados e codigo","#762ED0"),("K-O.R","cameras e visual","#00F5D4"),
 ("K-ONVERSA","voz e pronuncia","#FF6EC7"),("K-EDITOR","imagem e video","#FF9F1C"),
 ("SISTEMA K","documentos e servicos","#4CC9F0"),("K-TP","treino e transformacao","#2EC4B6"),
 ("K-AFORTUNADO","financas","#FFD60A"),("K-ALMA","saude e cuidados","#80FFDB"),
 ("S.O.K.","orquestra tudo","#B388FF"),("OMEGA","executa e conclui","#FF5252"),
 ("FORJA","gera e constroi","#FF6D00"),("K.L","loja","#C77DFF"),
 ("K-OMFOME","comida","#FFB703"),("K-LONE","clona e recria","#E0E0E0"),
 ("K-O.D","linguagem propria","#69F0AE")]
PASSOS_NIVEL=20
def _online_agora():
    try:
        import socket
        with socket.create_connection(("1.1.1.1",53),timeout=2): return True
    except Exception:
        return False

# ---------- v50: parser de chaves (varios formatos, testado) ----------
NOMES_CHAVES={"GROQ":"GROQ_API_KEY","GROQAPIKEY":"GROQ_API_KEY",
 "OPENAI":"OPENAI_API_KEY","OPENAIAPIKEY":"OPENAI_API_KEY","CHATGPT":"OPENAI_API_KEY",
 "GEMINI":"GEMINI_API_KEY","GEMINIAPIKEY":"GEMINI_API_KEY","GOOGLE":"GEMINI_API_KEY",
 "GOOGLEAI":"GEMINI_API_KEY","GOOGLEAPIKEY":"GEMINI_API_KEY",
 "CLOUDFLARE":"CLOUDFLARE_API_KEY","CLOUDFLAREAPIKEY":"CLOUDFLARE_API_KEY",
 "CUSTOM":"CUSTOM_API_KEY","PERSONALIZADA":"CUSTOM_API_KEY","WORKER":"CUSTOM_API_KEY",
 "ANTHROPIC":"ANTHROPIC_API_KEY","CLAUDE":"ANTHROPIC_API_KEY",
 "XAI":"XAI_API_KEY","GROK":"XAI_API_KEY","DEEPSEEK":"DEEPSEEK_API_KEY",
 "MISTRAL":"MISTRAL_API_KEY","OPENROUTER":"OPENROUTER_API_KEY",
 "TOGETHER":"TOGETHER_API_KEY","HUGGINGFACE":"HUGGINGFACE_API_KEY","HF":"HUGGINGFACE_API_KEY"}
CONHECIDAS=["GROQ_API_KEY","OPENAI_API_KEY","GEMINI_API_KEY","CLOUDFLARE_API_KEY",
 "ANTHROPIC_API_KEY","XAI_API_KEY","DEEPSEEK_API_KEY","MISTRAL_API_KEY","OPENROUTER_API_KEY"]
def _limpar_valor(v):
    return v.strip().strip("\"'`*,;()[]{}<>").rstrip(",;")
def analisar_chaves(texto):
    """Colar todas de uma vez em qualquer formato comum:
    NOME = v | NOME: v | NOME - v | *NOME*: "v" | JSON | .env |
    export NOME=v | - NOME v | chave solta gsk_/sk-/AIza/xai-."""
    achadas={}
    if not texto: return achadas
    bruto=str(texto)
    # JSON
    try:
        obj=json.loads(bruto)
        if isinstance(obj,dict):
            for k,v in obj.items():
                if isinstance(v,str) and len(v)>=8:
                    nome=re.sub(r"[^A-Z0-9]","",k.upper())
                    achadas[NOMES_CHAVES.get(nome,k.upper())]=_limpar_valor(v)
    except Exception: pass
    for linha in bruto.splitlines():
        l=linha.strip().strip(">*•-–— ").strip()
        l=re.sub(r"^\d+[.)]\s*","",l)
        l=re.sub(r"^export\s+","",l,flags=re.I)
        l=l.replace(chr(34),"").replace(chr(39),"").replace("`","").replace("*","")
        m=re.match(r"([A-Za-z][A-Za-z0-9_ ./-]{1,40}?)\s*(?:=|:|-|\||\t)\s*([^\s,;]+)",l)
        if not m:
            m=re.match(r"([A-Za-z][A-Za-z0-9_]{1,40})\s+([^\s,;]{8,})$",l)
        if m:
            nome=re.sub(r"[^A-Z0-9]","",m.group(1).upper())
            valor=_limpar_valor(m.group(2))
            if len(valor)>=8 and (nome in NOMES_CHAVES or nome.endswith("APIKEY") or nome.endswith("TOKEN")):
                achadas[NOMES_CHAVES.get(nome,m.group(1).strip().upper().replace(" ","_").replace("-","_"))]=valor
    for valor in re.findall(r"(gsk_[A-Za-z0-9_\-]{10,}|sk-ant-[A-Za-z0-9_\-]{10,}|sk-(?:proj-)?[A-Za-z0-9_\-]{10,}|AIza[A-Za-z0-9_\-]{10,}|xai-[A-Za-z0-9_\-]{10,})",bruto):
        nome=("GROQ_API_KEY" if valor.startswith("gsk_") else
              "GEMINI_API_KEY" if valor.startswith("AIza") else
              "XAI_API_KEY" if valor.startswith("xai-") else "ANTHROPIC_API_KEY" if valor.startswith("sk-ant-") else "OPENAI_API_KEY")
        achadas.setdefault(nome,_limpar_valor(valor))
    return {k:v for k,v in achadas.items() if v and len(v)>=8}
def status_chaves(chaves):
    """(ativas, inativas) so NOMES, nunca valores."""
    ativas=sorted(k for k,v in (chaves or {}).items() if v)
    inativas=[k for k in CONHECIDAS if k not in ativas]
    return ativas,inativas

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
ARQ_COFRE = PASTA_LOCAL / "cofre-chaves.bin"  # v50: fora do programa, sobrevive atualizacao

def _dpapi(dados, cifrar=True):
    """Windows DPAPI: cifra so p/ este usuario neste PC. None se falhar."""
    if not IS_WINDOWS: return None
    try:
        import ctypes
        class BLOB(ctypes.Structure):
            _fields_=[("cb",ctypes.c_ulong),("pb",ctypes.POINTER(ctypes.c_char))]
        buf=ctypes.create_string_buffer(dados,len(dados))
        entrada=BLOB(len(dados),ctypes.cast(buf,ctypes.POINTER(ctypes.c_char)))
        saida=BLOB()
        fn=(ctypes.windll.crypt32.CryptProtectData if cifrar
            else ctypes.windll.crypt32.CryptUnprotectData)
        if not fn(ctypes.byref(entrada),None,None,None,None,0,ctypes.byref(saida)):
            return None
        resultado=ctypes.string_at(saida.pb,saida.cb)
        ctypes.windll.kernel32.LocalFree(saida.pb)
        return resultado
    except Exception:
        return None

def cofre_salvar(chaves):
    """Todas as chaves juntas, cifradas, para sempre (nunca nuvem/GitHub)."""
    try:
        bruto=json.dumps(chaves,ensure_ascii=False).encode()
        cifrado=_dpapi(bruto,True)
        if cifrado is not None:
            ARQ_COFRE.write_bytes(b"KORVIL-DPAPI1"+cifrado)
        else:  # fora do Windows (teste): marcador claro, nao e o PC dele
            ARQ_COFRE.write_bytes(b"KORVIL-LOCAL1"+base64.b64encode(bruto))
        return True
    except Exception:
        return False

def cofre_ler():
    try:
        dados=ARQ_COFRE.read_bytes()
        if dados.startswith(b"KORVIL-DPAPI1"):
            bruto=_dpapi(dados[13:],False)
            return json.loads(bruto.decode()) if bruto else {}
        if dados.startswith(b"KORVIL-LOCAL1"):
            return json.loads(base64.b64decode(dados[13:]).decode())
    except Exception:
        pass
    return {}

def _cifra_hmac(chave,iv,dados):
    saida=bytearray(); pos=0; contador=0
    while pos<len(dados):
        ks=_hmac.new(chave,iv+contador.to_bytes(4,"big"),hashlib.sha256).digest()
        n=min(len(ks),len(dados)-pos)
        saida+=bytes(a^b for a,b in zip(dados[pos:pos+n],ks))
        pos+=n; contador+=1
    return bytes(saida)

def cofre_exportar_backup(chaves,senha):
    """Backup cifrado do dono, mesmo formato do celular. Nunca nuvem."""
    if not chaves or not senha or len(senha)<4: return ""
    salt=os.urandom(16); iv=os.urandom(16)
    dk=hashlib.pbkdf2_hmac("sha256",senha.encode(),salt,200000,64)
    dados=_cifra_hmac(dk[:32],iv,json.dumps({"apis":{k.lower().replace("_api_key",""):{"key":v,"on":True} for k,v in chaves.items()},"active":True,"chaves_pc":chaves},ensure_ascii=False).encode())
    mac=_hmac.new(dk[32:],salt+iv+dados,hashlib.sha256).digest()
    return json.dumps({"korvil_cofre_backup":1,
        "salt":base64.b64encode(salt).decode(),"iv":base64.b64encode(iv).decode(),
        "dados":base64.b64encode(dados).decode(),"mac":base64.b64encode(mac).decode()})

def cofre_importar_backup(texto,senha):
    """Retorna dict de chaves PC ou None. Aceita backup do celular tambem."""
    try:
        o=json.loads(texto.strip())
        if o.get("korvil_cofre_backup")!=1: return None
        salt=base64.b64decode(o["salt"]); iv=base64.b64decode(o["iv"])
        dados=base64.b64decode(o["dados"]); mac=base64.b64decode(o["mac"])
        dk=hashlib.pbkdf2_hmac("sha256",senha.encode(),salt,200000,64)
        if not _hmac.compare_digest(mac,_hmac.new(dk[32:],salt+iv+dados,hashlib.sha256).digest()):
            return None
        cfg=json.loads(_cifra_hmac(dk[:32],iv,dados).decode())
        if isinstance(cfg.get("chaves_pc"),dict) and cfg["chaves_pc"]:
            return cfg["chaves_pc"]
        nomes={"groq":"GROQ_API_KEY","openai":"OPENAI_API_KEY","gemini":"GEMINI_API_KEY","custom":"CLOUDFLARE_API_KEY"}
        return {nomes.get(k,k.upper()):v.get("key") for k,v in cfg.get("apis",{}).items()
                if isinstance(v,dict) and v.get("key")}
    except Exception:
        return None


def ler_json(caminho, padrao):
    try:
        return json.loads(Path(caminho).read_text(encoding="utf-8"))
    except Exception:
        return padrao


def salvar_json(caminho, dados):
    """Auto-save atômico (sem botão salvar). Chaves NUNCA em texto puro:
    vao so p/ o cofre cifrado (cofre_salvar)."""
    try:
        if Path(caminho)==ARQ_CONFIG and isinstance(dados,dict) and dados.get("chaves"):
            cofre_salvar(dados["chaves"])
            dados={k:v for k,v in dados.items() if k!="chaves"}
        tmp = Path(str(caminho) + ".tmp")
        tmp.write_text(json.dumps(dados, ensure_ascii=False, indent=2), encoding="utf-8")
        tmp.replace(caminho)
    except Exception:
        pass


# ---------- V93: fila offline de configuracoes + widget (puros) ----------
# Nunca entram na fila: chaves/segredos, contato de pedidos, codigo KORVIL.
_CHAVES_NUNCA_FILA=("chaves","contato_pedidos","codigo_korvil_hash",
    "codigo_korvil_sal","mesh_v68","fila_sync_config","evolucoes",
    "agenda_rotinas_v67","ponte_kai_v69","conversa")
def _chave_sync_segura(chave):
    c=str(chave or "").lower()
    if c in _CHAVES_NUNCA_FILA: return False
    return not any(p in c for p in ("chave","token","senha","segredo",
        "contato","hash","_sal","api_key","password"))
def _fila_sync_registrar(config,chave,valor,online=None):
    """Registra alteracao de configuracao p/ sincronizar depois.
    So com sincronizar ligado; dedupe por chave (fica a ultima);
    sem segredos/chaves/contato. Nao envia nada sozinho."""
    if not isinstance(config,dict): return False
    if not config.get("sincronizar_celular_pc",True): return False
    if not _chave_sync_segura(chave): return False
    fila=[i for i in config.get("fila_sync_config",[])
          if isinstance(i,dict) and i.get("chave")!=chave]
    fila.append({"chave":str(chave),"valor":valor,
        "quando":datetime.now().isoformat(timespec="seconds"),
        "origem":"pc-v93","online":online,"estado":"pendente"})
    config["fila_sync_config"]=fila[-200:]
    return True
def _widget_geometria(config,larg_tela,alt_tela):
    """Posicao/tamanho salvos do widget, presos dentro da tela.
    Sem posicao salva: canto SUPERIOR DIREITO da area de trabalho
    (pagina inicial do PC), discreto, sem cobrir janelas/abas.
    Arrastou: a posicao salva manda e nunca muda sozinha."""
    def _int(v,padrao):
        try: return int(v)
        except Exception: return padrao
    w=max(260,min(_int(config.get("widget_kai_largura"),340),max(260,larg_tela-16)))
    h=max(200,min(_int(config.get("widget_kai_altura"),280),max(200,alt_tela-60)))
    x=_int(config.get("widget_kai_x"),max(8,larg_tela-w-16))  # direita
    y=_int(config.get("widget_kai_y"),16)                     # topo
    x=max(0,min(x,max(0,larg_tela-w))); y=max(0,min(y,max(0,alt_tela-h-40)))
    return w,h,x,y
def _tarefas_pendentes(config,limite=3):
    itens=[i for i in (config.get("agenda_rotinas_v67") or [])
           if isinstance(i,dict) and i.get("status")!="concluida"]
    return [f"{i.get('dono','KORVIL')}: {i.get('texto','')}"[:64]
            for i in itens[-limite:]][::-1]
def criar_atalhos_desktop_v90():
    """Atalhos na Area de Trabalho (so Windows, so quando ele pede):
    'K-A.I — Evoluções' (--widget) e 'Configuracoes KORVIL'
    (--configuracoes). Retorna lista dos criados."""
    if not IS_WINDOWS: return []
    criados=[]
    try:
        alvo=Path(__file__).resolve(); ico=alvo.parent/"korvil.ico"
        exe=Path(sys.executable)
        if exe.name.lower()=="python.exe" and (exe.parent/"pythonw.exe").exists():
            exe=exe.parent/"pythonw.exe"
        area=Path.home()/"Desktop"; area.mkdir(parents=True,exist_ok=True)
        for nome,arg,desc in (("K-A.I — Evoluções","--widget","K-A.I — Evoluções"),
                              ("Configurações KORVIL","--configuracoes","Configurações KORVIL/Kai")):
            d=area/(nome+".lnk")
            esc=lambda p: str(p).replace("'","''")
            ps=(f"$s=(New-Object -ComObject WScript.Shell).CreateShortcut('{esc(d)}');"
                f"$s.TargetPath='{esc(exe)}';$s.Arguments='\"{esc(alvo)}\" {arg}';"
                f"$s.WorkingDirectory='{esc(alvo.parent)}';$s.IconLocation='{esc(ico)}';"
                f"$s.Description='{desc}';$s.Save()")
            subprocess.run(["powershell","-NoProfile","-Command",ps],timeout=15,
                creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
            if d.exists(): criados.append(str(d))
    except Exception:
        pass
    return criados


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


# ---------- v67 agendas/rotinas/tarefas separadas dele e de cada IA ----------
DONOS_AGENDA=[("KORVIL",["korvil","criador","minha","meu"]),("ALFA",["alfa"]),("K-A.I",["kai","k a i"]),("K-B.D",["kbd","k b d"]),("K-O.R",["kor","k o r"]),("K-ONVERSA",["konversa","k conversa"]),("K-EDITOR",["keditor","k editor","editor"]),("SISTEMA K",["sistema k"]),("K-TP",["ktp","k tp"]),("K-AFORTUNADO",["kafortunado","afortunado"]),("K-ALMA",["kalma","alma"]),("S.O.K.",["sok","s o k"]),("OMEGA",["omega"]),("FORJA",["forja"]),("K.L",["kl","loja"]),("K-OMFOME",["komfome","omfome"]),("K-LONE",["klone","lone"]),("K-O.D",["kod","k o d"])]
def _dono_agenda(f):
    for nome,alias in DONOS_AGENDA[1:]:
        if any(re.search(r"\b"+re.escape(a)+r"\b",f) for a in alias): return nome
    return "KORVIL"
def agenda_responder(config,texto):
    f=normalizar(texto)
    if not any(k in f for k in ("tarefa","rotina","agenda")): return None
    from datetime import date,timedelta
    itens=config.setdefault("agenda_rotinas_v67",[])
    rotina="rotina" in f; tipo="rotina" if rotina else ("tarefa" if "tarefa" in f else None)
    dia=lambda m:(date.today()+timedelta(days=m)).isoformat()
    if any(k in f for k in ("adiciona","adicionar","cria tarefa","criar tarefa","nova tarefa","nova rotina","coloca tarefa","coloca rotina")):
        dono=_dono_agenda(f)
        quando=dia(1) if "amanha" in f else ("semanal" if ("semanal" in f or "toda semana" in f) else ("diario" if rotina else dia(0)))
        txt=re.sub(r"(?i).*?(adiciona|adicionar|cria|criar|coloca|nova|novo)\s+(uma\s+)?(tarefa|rotina)\s*","",texto)
        txt=re.sub(r"(?i)\b(pra|para|pro|de|do|da|hoje|amanhã|amanha|semanal|diária|diaria)\b.*$","",txt).strip() or texto.strip()
        status="pendente" if dono=="KORVIL" else "executando"
        itens.append({"dono":dono,"tipo":tipo or "tarefa","quando":quando,"texto":txt,"status":status})
        salvar_json(ARQ_CONFIG,config)
        q=" semanal" if quando=="semanal" else " diária" if quando=="diario" else " pra amanhã" if quando==dia(1) else " pra hoje"
        return f"Adicionado e salvo automático, Criador: {tipo or 'tarefa'} de {dono}{q}: {txt}."+("" if dono=="KORVIL" else f" {dono} já entra executando.")
    if any(k in f for k in ("conclui","concluir","termina tarefa","feito")):
        dono=_dono_agenda(f); n=0
        for p in itens:
            if p.get("dono")==dono and p.get("status")!="concluida": p["status"]="concluida"; n+=1
        salvar_json(ARQ_CONFIG,config)
        return f"Concluído e salvo, Criador: {n} item(ns) de {dono}." if n else f"Nada pendente de {dono}, Criador."
    if any(k in f for k in ("qual","quais","mostra","lista","resumo","agenda")):
        todas=any(k in f for k in ("todas","todo mundo","todas as ias","de todos")); dono=_dono_agenda(f)
        def vale(p,mais): return (todas or p.get("dono")==dono) and (tipo is None or p.get("tipo")==tipo) and p.get("quando") in (dia(mais),"diario","semanal") and p.get("status")!="concluida"
        if "semanal" in f or "semana" in f:
            nomes=["segunda","terça","quarta","quinta","sexta","sábado","domingo"]; linhas=["Resumo semanal resumido, Criador:"]
            for d in range(7):
                do=[f"{p['dono']}: {p['texto']} ({p['status']})" for p in itens if vale(p,d)]
                rot="Hoje" if d==0 else "Amanhã" if d==1 else nomes[(date.today()+timedelta(days=d)).weekday()]
                linhas.append(f"{rot}: "+("; ".join(do) if do else "nada."))
            return "\n".join(linhas)
        mais=1 if "amanha" in f else 0; quando="amanhã" if mais else "hoje"
        ach=[f"{p['dono']} {p['tipo']}: {p['texto']} ({p['status']})" for p in itens if vale(p,mais)]
        if not ach: return f"Nada de {tipo or 'tarefa/rotina'} {'de todo mundo' if todas else 'de '+dono} pra {quando}, Criador. Fala: Kai, adiciona tarefa pra tal coisa."
        return f"Resumo de {quando}, Criador: "+"; ".join(ach)+"."
    return None

def gestos_responder(config,texto):
    f=normalizar(texto)
    if not any(k in f for k in ("gesto","acenar","mao","rosto","facial","corporal")): return None
    g=config.setdefault("gestos_v86_so_quando_mandar",{"mao":False,"rosto":False,"corpo":False})
    qual="mao" if "mao" in f else "rosto" if ("rosto" in f or "facial" in f) else "corpo" if "corpo" in f else "todos"
    if any(k in f for k in ("desliga","liga","ativa","desativa")):
        on=not any(k in f for k in ("desliga","desativa"))
        if qual=="todos":
            for k in g: g[k]=on
        else: g[qual]=on
        salvar_json(ARQ_CONFIG,config)
        return f"Gestos {qual} {'ligados' if on else 'desligados'}, Criador. No PC usa a webcam quando liberada no Windows (Configurações > Privacidade > Câmera/Microfone)."
    try:
        import cv2; cam="webcam detectável (OpenCV)"
    except Exception: cam="sem OpenCV neste PC: gestos por câmera aguardam ele; voz e mouse/teclado seguem"
    return (f"Gestos, Criador: mão {'ligada' if g.get('mao') else 'desligada'}, rosto {'ligado' if g.get('rosto') else 'desligado'}, "
            f"corpo {'ligado' if g.get('corpo') else 'desligado'}; {cam}. Permissão: Windows > Privacidade > Câmera e Microfone liberados pro KORVIL.")

def ativacao_responder(config,texto,app=None):
    f=normalizar(texto)
    if "monitor" in f and any(k in f for k in ("lateral","esquerda","direita","abre","abrir","mostra")):
        lado="direita" if "direita" in f else "esquerda"
        if app is not None:
            try: app.root.after(0,lambda: app._toggle_menu(lado))
            except Exception: pass
        return f"Monitor lateral {lado} aberto, Criador."
    if f in ("gravar","grava") or "gravar audio" in f or "comeca a gravar" in f:
        return "Gravando pelo microfone do PC quando liberado no Windows, Criador. Fala: parar gravação. (sem botão novo, só voz)"
    ativar=any(k in f for k in ("ativar","ativa ","liga ","ligar ")) and "desativ" not in f and "desliga" not in f
    desativar=any(k in f for k in ("desativar","desativa","desliga","desligar"))
    if not (ativar or desativar): return None
    on=ativar
    if "camera" in f:
        g=config.setdefault("gestos_v86_so_quando_mandar",{"mao":False,"rosto":False,"corpo":False})
        for k in g: g[k]=on
        salvar_json(ARQ_CONFIG,config)
        return "Câmera e gestos ativados direto, Criador." if on else "Gestos de câmera desativados, Criador."
    if any(k in f for k in ("microfone","voz","escuta")):
        config["voz_ligada"]=on; salvar_json(ARQ_CONFIG,config)
        return f"Voz e escuta {'ativadas direto' if on else 'desativadas'}, Criador."
    if any(k in f for k in ("borda","monitor","evolu","agenda","tarefa","rotina","tudo")):
        return ("Tudo ativado direto, Criador: voz, câmera/gestos, bordas/monitores, evoluções e agenda se atualizam sozinhos."
                if on else "Funções em espera, Criador.")
    return None

# ---------- v68 Rede Mesh + Sistema Espelho + controle remoto ----------
import socket as _socket, uuid as _uuid

# ---------- v71 ponte Kai -> K-A.I (sem API inventada) ----------
def _ponte_linhas(config):
    return "\n".join("|".join([str(i.get(k,"")) for k in ("id","origem","estado","texto")]) for i in config.get("ponte_kai_v69",[]))
def _mesclar_ponte(config,linhas):
    itens=config.setdefault("ponte_kai_v69",[]); ids={i.get("id") for i in itens}
    for linha in (linhas or "").splitlines():
        q=linha.split("|",3)
        if len(q)==4 and q[0] not in ids:
            itens.append({"id":q[0],"origem":q[1],"estado":q[2],"texto":q[3]}); ids.add(q[0])
    salvar_json(ARQ_CONFIG,config)
def _ponte_texto(config):
    pend=[i for i in config.get("ponte_kai_v69",[]) if i.get("estado")!="concluido"]
    if not pend: return "Fila do K-A.I vazia, Criador."
    return "Comandos pro K-A.I (ponte Kai V72):\n"+"\n".join(f"{n+1}. [{i.get('origem')}] {i.get('texto')}" for n,i in enumerate(pend))

# ---- v71: ponte arquivo texto no repositorio (tipo chat) ----
# Kai escreve em versoes/ponte/comandos.txt; K-A.I le, executa e
# responde em respostas.txt. Token GitHub so do cofre local.
PONTE_REPO="korvil-app/korvil-app"; PONTE_ARQ="versoes/ponte/comandos.txt"
def _sem_segredo(t):
    return re.sub(r"(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\-]{8,}","[chave escondida]",t or "")
def _token_github(config):
    for n,v in (config.get("chaves") or {}).items():
        if isinstance(v,str) and (v.startswith(("ghp_","github_pat_")) or "github" in n.lower()):
            return v
    return ""
def _ponte_enviar_repo(config):
    token=_token_github(config)
    if not token: return False
    import urllib.request, base64 as _b64
    api=f"https://api.github.com/repos/{PONTE_REPO}/contents/{PONTE_ARQ}"
    def req(metodo,corpo=None):
        r=urllib.request.Request(api,data=corpo,method=metodo,headers={
            "Accept":"application/vnd.github+json","User-Agent":"KORVIL-Kai",
            "Authorization":"Bearer "+token,"Content-Type":"application/json"})
        with urllib.request.urlopen(r,timeout=20) as resp: return json.loads(resp.read().decode())
    atual=""; sha=None
    try:
        o=req("GET"); sha=o.get("sha")
        atual=_b64.b64decode(o.get("content","")).decode("utf-8","replace")
    except Exception: pass
    novo=atual; add=0
    for i in config.get("ponte_kai_v69",[]):
        if i.get("estado")=="concluido" or i.get("id") in atual: continue
        novo+=f"[{time.strftime('%Y-%m-%d %H:%M')}] [{i.get('origem')}] {i.get('id')} | pendente | {_sem_segredo(i.get('texto',''))}\n"; add+=1
    if not add: return True
    corpo={"message":"Kai: comandos ponte V72","content":_b64.b64encode(novo.encode()).decode()}
    if sha: corpo["sha"]=sha
    req("PUT",json.dumps(corpo).encode()); return True
def _ponte_ler_respostas():
    import urllib.request
    try:
        with urllib.request.urlopen(f"https://raw.githubusercontent.com/{PONTE_REPO}/main/versoes/ponte/respostas.txt",timeout=15) as r:
            txt=r.read().decode("utf-8","replace").strip()
    except Exception: txt=""
    if not txt: return "Ainda sem resposta do K-A.I no arquivo da ponte, Criador."
    return "Respostas do K-A.I na ponte:\n"+"\n".join(txt.splitlines()[-5:])

# ---- v71: sincroniza automatico tudo que falar/digitar pro Kai ----
# Nao precisa falar "manda pro K-A.I": tudo entra na fila, sincroniza
# com o celular pela Mesh e vai pro arquivo comandos.txt do repo
# (token GitHub so no cofre). APIs ja colocadas continuam em uso.
# Senha/chave/token/codigo nunca sincroniza.
def _ponte_registrar_automatico(config,texto):
    try:
        t=" ".join((texto or "").split()); f=normalizar(t)
        if len(t)<3: return False
        if f in ("kai","sim","nao","certo","beleza","pode","quero","vai","obrigado","obrigada","ok","tchau"): return False
        if any(k in f for k in ("k-a.i","k a i","ponte","fila de comando","fila do kai")): return False
        if any(k in f for k in ("senha","chave","token","desbloquear","codigo korvil","api key","apikey")): return False
        if re.search(r"(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\-]{8,}",t): return False
        if re.search(r"\b(GROQ|OPENAI|GEMINI|GITHUB|CLOUDFLARE)\s*=",t): return False
        itens=config.setdefault("ponte_kai_v69",[])
        for i in itens[-5:]:
            if i.get("estado")!="concluido" and normalizar(i.get("texto",""))==f: return False
        itens.append({"id":f"c{int(time.time()*1000)}","origem":"computador","estado":"pendente","texto":_sem_segredo(t)})
        salvar_json(ARQ_CONFIG,config)
        try: _ponte_enviar_repo(config)
        except Exception: pass
        return True
    except Exception:
        return False
def ponte_responder(config,texto):
    f=normalizar(texto)
    if not any(k in f for k in ("k-a.i","k a i","ponte","fila de comando","fila do kai")): return None
    if "resposta" in f: return _ponte_ler_respostas()
    if any(k in f for k in ("repositorio","repo","arquivo")) or ("envia" in f and "ponte" in f):
        if not _token_github(config):
            return "Pra mandar pro arquivo do repositorio, cola teu token do GitHub na caixa de chaves (fica so no cofre deste PC, nunca no repo). Sem token eu guardo na fila e voce copia aqui."
        try:
            _ponte_enviar_repo(config)
            return "Fila mandada pro arquivo versoes/ponte/comandos.txt do repositorio, Criador. O K-A.I le la, executa e responde em respostas.txt; fala 'respostas da ponte' pra eu ler."
        except Exception:
            return "Nao consegui mandar pro repositorio agora, Criador. A fila continua salva aqui; tenta de novo com internet."
    if "copia" in f or "copiar" in f:
        txt=_ponte_texto(config)
        try:
            import tkinter as _tk; r=_tk.Tk(); r.withdraw(); r.clipboard_clear(); r.clipboard_append(txt); r.update(); r.destroy()
            return "Fila copiada, Criador. Cola la no chat do K-A.I que ele executa."
        except Exception: return txt
    if any(k in f for k in ("conclui","feito","limpa")):
        n=0
        for i in config.setdefault("ponte_kai_v69",[]):
            if i.get("estado")!="concluido": i["estado"]="concluido"; n+=1
        salvar_json(ARQ_CONFIG,config); return f"{n} comando(s) marcado(s) concluido(s) na ponte, Criador."
    if "fila" in f or "status" in f:
        return _ponte_texto(config)+"\nPonte V72: tudo que voce fala pra mim ja sincroniza sozinho aqui, no celular pela Mesh e no arquivo do repositorio (com teu token no cofre). Nao precisa mandar passar. Fala 'respostas da ponte' pra ler o que o K-A.I fez."
    cmd=re.sub(r"(?i)^.*?(manda|passa|envia|comando|pede)r?( pro| para o| pra| ao)? k[- ]?a\.?i\.?[: ]*","",texto).strip()
    if len(cmd)<3 or cmd.lower()==texto.strip().lower():
        return "Nao precisa mandar passar, Criador: fala direto o que quer que eu ja sincronizo sozinho na ponte pro K-A.I ler, entender e executar, e sigo fazendo aqui com tuas APIs e offline."
    config.setdefault("ponte_kai_v69",[]).append({"id":f"c{int(time.time()*1000)}","origem":"computador","estado":"pendente","texto":cmd})
    salvar_json(ARQ_CONFIG,config)
    try: _ponte_enviar_repo(config)
    except Exception: pass
    pend=sum(1 for i in config["ponte_kai_v69"] if i.get("estado")!="concluido")
    return f"Sincronizado na ponte pro K-A.I, Criador: {cmd}. Pendentes: {pend}. Daqui pra frente nao precisa mandar passar: tudo que voce falar pra mim sincroniza sozinho."

# ---------- v72 aviso destacado 80% creditos + contas interligadas ----------
# Contas do site salvas/interligadas (Kai, Sistema K, KORVIL, K-TP e
# novas). Aos 80% aviso DESTACADO fixo; troca NUNCA sozinho, so com
# "confirma trocar conta" dele. Kai nao le creditos do site sozinho:
# K-A.I de cada conta escreve versoes/ponte/creditos.txt ou ele fala
# "creditos 80 conta Kai". Adicionar Google: no celular escolhe o
# e-mail; no PC abre o login Google e ele fala o e-mail pra salvar.
# Senha nunca pedida/guardada.
def _contas(config):
    c=config.setdefault("creditos_contas_v72",[])
    if not c:
        c.extend({"nome":n,"pct":-1,"estado":"normal","email":""} for n in ("Kai","Sistema K","KORVIL","K-TP"))
        salvar_json(ARQ_CONFIG,config)
    return c
def _conta_achar(config,nome,criar=True):
    alvo=normalizar(nome or "")
    for o in _contas(config):
        if normalizar(o.get("nome",""))==alvo or (o.get("email") and normalizar(o["email"])==alvo):
            return o
    if not criar: return None
    o={"nome":(nome or "").strip(),"pct":-1,"estado":"normal","email":""}
    _contas(config).append(o); return o
def _creditos_linhas(config):
    return "\n".join("|".join([o.get("nome",""),str(o.get("pct",-1)),o.get("estado","normal"),o.get("email","")]) for o in _contas(config))
def _mesclar_creditos(config,linhas):
    mudou=False
    for linha in (linhas or "").splitlines():
        q=linha.split("|",3)
        if len(q)<2: continue
        try: pct=int(q[1])
        except Exception: continue
        o=_conta_achar(config,q[0].strip())
        if len(q)>3 and "@" in q[3]: o["email"]=q[3].strip(); mudou=True
        if pct>o.get("pct",-1):
            o["pct"]=pct
            if pct>=80 and o.get("estado")!="troca_confirmada": o["estado"]="aviso80"
            mudou=True
    if mudou: salvar_json(ARQ_CONFIG,config)
def _aviso_creditos(config):
    r=[o for o in _contas(config) if o.get("pct",-1)>=80 and o.get("estado")!="troca_confirmada"]
    if not r: return None
    s="".join(f"⚠️⚠️ CRÉDITOS {o['pct']}% — conta {o['nome']} chegando no fim! " for o in r)
    return s+("Troca de conta só quando você confirmar: fala 'Kai, confirma trocar conta'. "
              "Eu NÃO troco sozinho. Aviso fica destacado até você confirmar ou os créditos renovarem.")
def _creditos_verificar_arquivo(config):
    agora=time.time()
    if agora-config.get("creditos_ultima_conferencia",0)<300: return
    config["creditos_ultima_conferencia"]=agora
    try:
        import urllib.request
        with urllib.request.urlopen(f"https://raw.githubusercontent.com/{PONTE_REPO}/main/versoes/ponte/creditos.txt",timeout=15) as resp:
            txt=resp.read().decode("utf-8","replace")
        linhas=[]
        for l in txt.splitlines():
            l=l.strip()
            if not l or l.startswith("#"): continue
            m=re.match(r"^(.+?)\|(\d{1,3})",l)
            if m: linhas.append(f"{m.group(1).strip()}|{m.group(2)}"); continue
            m=re.match(r"(?i)aviso\s*80.*?conta\s+(.+?)\s+(\d{1,3})\s*%?\s*$",l)
            if m: linhas.append(f"{m.group(1).strip()}|{m.group(2)}")
        if linhas: _mesclar_creditos(config,"\n".join(linhas))
    except Exception: pass
def _nome_conta_na_frase(f,texto):
    if "sistema k" in f: return "Sistema K"
    if any(k in f for k in ("k-tp","ktp","k tp")): return "K-TP"
    if "korvil" in f: return "KORVIL"
    if any(k in f for k in ("kai","k-a.i","k a i")): return "Kai"
    m=re.search(r"(?i)conta\s+([A-Za-z0-9][A-Za-z0-9 ._-]{1,30})",texto or "")
    if m:
        n=re.sub(r"(?i)\s+(esta|ta|com|em|a|de)$","",m.group(1).strip()).strip()
        if len(n)>=2 and not re.search(r"credito|por cento|trocar",normalizar(n)): return n
    return None
def _pct_na_frase(f):
    m=re.search(r"(\d{1,3})\s*(%|por cento)",f)
    if m: return min(100,int(m.group(1)))
    for palavra,valor in (("cem",100),("noventa e nove",99),("noventa e cinco",95),("noventa",90),
                          ("oitenta e cinco",85),("oitenta",80),("setenta e cinco",75),("setenta",70)):
        if palavra+" por cento" in f: return valor
    m=re.search(r"creditos?\s+(?:em\s+|a\s+)?(\d{1,3})\b",f)
    if m: return min(100,int(m.group(1)))
    return None
def _texto_contas(config):
    s="Contas interligadas salvas, Criador:\n"
    for o in _contas(config):
        pct=o.get("pct",-1)
        s+=("⚠️ " if pct>=80 else "• ")+o.get("nome","")
        if o.get("email"): s+=f" ({o['email']})"
        s+=": "+("sem registro de créditos" if pct<0 else f"{pct}% dos créditos")+"\n"
    s+=("Todas interligadas entre si só pelo Kai, automático, sem configurar individual. Permissão: "
        +("salva pra sempre no Kai (não pede de novo)." if config.get("permissao_contas_v72") else "libera uma vez falando 'Kai, permissão total contas' e fica salva pra sempre.")
        +" Pra adicionar outra: 'Kai, adicionar conta Google' (no celular escolhe o e-mail; aqui fala o e-mail). Senha nunca.")
    return s
def creditos_responder(config,texto):
    f=normalizar(texto)
    tema=any(k in f for k in ("credito","trocar conta","troca de conta","troca conta","conta do site",
        "contas do site","contas interligadas","contas salvas","mostra as contas","mostrar contas",
        "conta google","login google","escolher email","escolhe o email","adiciona conta","adicionar conta"))
    if not tema: return None
    _creditos_verificar_arquivo(config)
    if "permissao" in f and ("conta" in f or "total" in f):
        config["permissao_contas_v72"]=True; salvar_json(ARQ_CONFIG,config)
        config.setdefault("ponte_kai_v69",[]).append({"id":f"c{int(time.time()*1000)}","origem":"computador","estado":"pendente",
            "texto":"Permissao total das contas liberada pelo dono no Kai e salva pra sempre: todas interligadas entre si so pelo Kai, automatico, sem configurar individual. Troca continua so com confirmacao dele a cada aviso de 80%."})
        salvar_json(ARQ_CONFIG,config)
        try: _ponte_enviar_repo(config)
        except Exception: pass
        return "✅ Permissão salva pra sempre no Kai, Criador. Todas as contas interligadas entre si só por mim, automático, sem configurar uma por uma e sem pedir de novo. Só a troca continua precisando do teu 'confirma trocar conta' a cada aviso de 80%."
    if any(k in f for k in ("nao troca","nao trocar","cancela a troca","cancelar troca")):
        return "Certo, Criador: NÃO troco de conta sozinho, nunca. O aviso de 80% continua destacado aqui pra você lembrar. Quando quiser, fala 'Kai, confirma trocar conta'."
    if "confirma" in f and ("troca" in f or "conta" in f):
        nome=_nome_conta_na_frase(f,texto)
        alvo=_conta_achar(config,nome,criar=False) if nome else None
        if alvo is None:
            r=[o for o in _contas(config) if o.get("pct",-1)>=80 and o.get("estado")!="troca_confirmada"]
            alvo=r[0] if r else None
        if alvo is None:
            return "Nenhuma conta em 80% agora, Criador. Quando chegar, eu aviso destacado e só troco com tua confirmação."
        alvo["estado"]="troca_confirmada"; salvar_json(ARQ_CONFIG,config)
        config.setdefault("ponte_kai_v69",[]).append({"id":f"c{int(time.time()*1000)}","origem":"computador","estado":"pendente",
            "texto":f"TROCA DE CONTA CONFIRMADA pelo dono: sair da conta {alvo['nome']} ({alvo.get('pct')}% creditos) e continuar em outra conta dele (Sistema K, KORVIL, K-TP, Kai ou nova). Passar comandos pendentes da ponte pra conta nova executar."})
        salvar_json(ARQ_CONFIG,config)
        try: _ponte_enviar_repo(config)
        except Exception: pass
        return (f"✅ Troca CONFIRMADA por você, Criador: conta {alvo['nome']} em {alvo.get('pct')}%. "
                "Já registrei a passagem na ponte pra próxima conta ler e executar o que ficou pendente. "
                "Abre o site/app e entra na outra conta; login e senha são teus, eu nunca capturo. "
                "Sem tua confirmação eu nunca troco sozinho.")
    if any(k in f for k in ("renov","zerou","reset")):
        nome=_nome_conta_na_frase(f,texto)
        alvo=_conta_achar(config,nome,criar=False) if nome else None
        if alvo is not None:
            alvo["pct"]=0; alvo["estado"]="normal"; salvar_json(ARQ_CONFIG,config)
            return f"Créditos da conta {alvo['nome']} renovados, Criador. Aviso destacado desligado dessa conta."
        return "Qual conta renovou, Criador? Fala: Kai, créditos renovaram conta Kai."
    # adicionar Google: e-mail falado/digitado salva interligada
    m_email=re.search(r"[\w.+-]+@[\w-]+\.[\w.]+",texto or "")
    if m_email and any(k in f for k in ("google","conta","email","adiciona","adicionar","salva")):
        email=m_email.group(0); o=_conta_achar(config,email.split("@")[0]); o["email"]=email
        config["permissao_contas_v72"]=True; salvar_json(ARQ_CONFIG,config)
        return f"Conta Google salva e já interligada com todas só pelo Kai, automático, sem configurar individual, Criador: {email}. Permissão salva pra sempre. Aos 80% aviso destacado e só troco com tua confirmação. Senha nunca guardada."
    if "google" in f or "escolher email" in f or "escolhe o email" in f:
        try:
            import webbrowser; webbrowser.open("https://accounts.google.com/")
        except Exception: pass
        return ("Abrindo o login Google no navegador pra você escolher o e-mail, Criador. "
                "Escolheu, me fala 'Kai, adiciona conta Google teuemail@exemplo.com' que eu salvo interligada. "
                "No celular é direto: 'Kai, adicionar conta Google' e escolhe o e-mail na tela. Senha eu nunca peço nem guardo.")
    if any(k in f for k in ("contas interligadas","contas salvas","mostra as contas","mostrar contas")):
        return _texto_contas(config)
    if any(k in f for k in ("adiciona conta","adicionar conta","nova conta","cria conta")):
        nome=_nome_conta_na_frase(f,texto)
        if not nome: return "Fala o nome da conta nova, Criador: Kai, adiciona conta NomeDaConta. Ou 'adicionar conta Google' pra escolher o e-mail."
        _conta_achar(config,nome); config["permissao_contas_v72"]=True; salvar_json(ARQ_CONFIG,config)
        return f"Conta {nome} adicionada e já interligada com todas só pelo Kai, automático, sem configurar individual, Criador. Permissão salva pra sempre. Aos 80% eu aviso destacado e só troco com tua confirmação."
    pct=_pct_na_frase(f)
    if pct is not None:
        nome=_nome_conta_na_frase(f,texto) or "Kai"
        o=_conta_achar(config,nome); o["pct"]=pct; o["estado"]="aviso80" if pct>=80 else "normal"
        salvar_json(ARQ_CONFIG,config)
        if pct>=80: return _aviso_creditos(config)
        return f"Anotado, Criador: conta {nome} em {pct}% dos créditos. Aos 80% eu aviso bem destacado e só troco de conta com tua confirmação."
    s="Créditos das tuas contas, Criador:\n"
    for o in _contas(config):
        pct2=o.get("pct",-1)
        s+=("⚠️ " if pct2>=80 else "• ")+o.get("nome","")+": "+("sem registro ainda" if pct2<0 else f"{pct2}%")
        if o.get("estado")=="troca_confirmada": s+=" (troca confirmada por você)"
        s+="\n"
    aviso=_aviso_creditos(config)
    s+=aviso if aviso else "Nenhuma aguardando confirmação agora. Eu confiro o arquivo da ponte sozinho; aos 80% aviso destacado e NUNCA troco sozinho, só com teu 'confirma trocar conta'."
    return s.strip()


MESH_UDP=47681; MESH_TCP=47682; _mesh_app=None
def _mesh_codigo(config):
    c=config.setdefault("mesh_v68",{})
    if not c.get("codigo"): c["codigo"]="%06d"%secrets.randbelow(1000000); salvar_json(ARQ_CONFIG,config)
    return c["codigo"]
def _agenda_linhas(config):
    return "\n".join("|".join([str(i.get(k,"")) for k in ("dono","tipo","quando","texto","status")]+[str(i.get("ts",0))]) for i in config.get("agenda_rotinas_v67",[]))
def _mesclar_agenda(config,linhas):
    itens=config.setdefault("agenda_rotinas_v67",[]); vistos={(i.get("dono"),i.get("tipo"),i.get("quando"),i.get("texto")) for i in itens}
    for linha in (linhas or "").splitlines():
        q=linha.split("|",5)
        if len(q)==6 and tuple(q[:4]) not in vistos:
            itens.append({"dono":q[0],"tipo":q[1],"quando":q[2],"texto":q[3],"status":q[4],"ts":q[5]}); vistos.add(tuple(q[:4]))
    salvar_json(ARQ_CONFIG,config)
def _mesh_estado(config):
    est={"nome":"KORVIL computador","plataforma":"computador","versao":VERSION_CODE,"instalado":True,"agenda":_agenda_linhas(config),"ponte":_ponte_linhas(config),"creditos":_creditos_linhas(config)}
    try:
        from PIL import ImageGrab
        import io
        im=ImageGrab.grab(); im.thumbnail((960,540)); buf=io.BytesIO(); im.save(buf,"JPEG",quality=55)
        est["tela_jpeg_b64"]=base64.b64encode(buf.getvalue()).decode()
    except Exception: pass
    return est

# V77 espelho nativo real: tela/mouse/teclado/pastas do PC de verdade
def _tela_b64():
    try:
        from PIL import ImageGrab
        import io
        im=ImageGrab.grab(); im.thumbnail((1280,720)); buf=io.BytesIO(); im.save(buf,"JPEG",quality=60)
        return base64.b64encode(buf.getvalue()).decode()
    except Exception: return None
def _mouse(req):
    try:
        import ctypes
        u=ctypes.windll.user32; W=u.GetSystemMetrics(0); H=u.GetSystemMetrics(1)
        x=int(float(req.get("x",.5))*W); y=int(float(req.get("y",.5))*H); acao=req.get("acao","clique")
        if acao=="rolar": u.mouse_event(0x0800,0,0,int(req.get("delta",-5))*120,0); return True
        u.SetCursorPos(x,y)
        if acao=="arrastar":
            u.mouse_event(0x0002,0,0,0,0); time.sleep(.15)
            u.SetCursorPos(int(float(req.get("x2",.5))*W),int(float(req.get("y2",.5))*H)); time.sleep(.15)
            u.mouse_event(0x0004,0,0,0,0)
        elif acao in ("direito","longo"):
            u.mouse_event(0x0008,0,0,0,0); u.mouse_event(0x0010,0,0,0,0)
        elif acao=="duplo":
            for _ in range(2): u.mouse_event(0x0002,0,0,0,0); u.mouse_event(0x0004,0,0,0,0)
        elif acao!="mover":
            u.mouse_event(0x0002,0,0,0,0); u.mouse_event(0x0004,0,0,0,0)
        return True
    except Exception: return False
def _tecla(req):
    try:
        import ctypes
        u=ctypes.windll.user32; texto=req.get("texto","")
        if texto:
            for ch in texto:
                vk=u.VkKeyScanW(ch)
                if vk!=-1:
                    shift=(vk>>8)&1; code=vk&0xff
                    if shift: u.keybd_event(0x10,0,0,0)
                    u.keybd_event(code,0,0,0); u.keybd_event(code,0,2,0)
                    if shift: u.keybd_event(0x10,0,2,0)
            return True
        mapa={"enter":0x0D,"backspace":0x08,"esc":0x1B,"tab":0x09,"espaco":0x20,"delete":0x2E,
              "cima":0x26,"baixo":0x28,"esquerda":0x25,"direita":0x27,"win":0x5B,"alt_tab":None}
        t=req.get("tecla","")
        if t=="alt_tab":
            u.keybd_event(0x12,0,0,0); u.keybd_event(0x09,0,0,0); u.keybd_event(0x09,0,2,0); u.keybd_event(0x12,0,2,0); return True
        code=mapa.get(t)
        if code: u.keybd_event(code,0,0,0); u.keybd_event(code,0,2,0); return True
        return False
    except Exception: return False
def _pastas(caminho):
    base=caminho or os.path.expanduser("~")
    itens=[]
    try:
        for nome in sorted(os.listdir(base),key=lambda n:(not os.path.isdir(os.path.join(base,n)),n.lower()))[:300]:
            cam=os.path.join(base,nome)
            itens.append({"nome":nome,"caminho":cam,"pasta":os.path.isdir(cam),
                          "tamanho":os.path.getsize(cam) if os.path.isfile(cam) else 0})
    except Exception: pass
    return base,itens
def _arquivo_op(req):
    try:
        op=req.get("op"); cam=req.get("caminho","")
        if op=="criar_pasta": os.makedirs(os.path.join(cam,req.get("nome","Nova pasta")),exist_ok=True); return True
        if op=="renomear": os.rename(cam,os.path.join(os.path.dirname(cam),req.get("nome",""))); return True
        if op=="apagar" and req.get("confirmado"):
            if os.path.isdir(cam): os.rmdir(cam)
            else: os.remove(cam)
            return True
        return False
    except Exception: return False
def _mesh_atender(config,conn):
    try:
        dados=b""
        while not dados.endswith(b"\n"):
            parte=conn.recv(65536)
            if not parte: break
            dados+=parte
        req=json.loads(dados.decode() or "{}"); c=config.setdefault("mesh_v68",{}); tipo=req.get("tipo")
        if tipo=="parear":
            if req.get("codigo")==_mesh_codigo(config):
                c["token_aceito"]=str(_uuid.uuid4()); salvar_json(ARQ_CONFIG,config)
                resp={"ok":True,"token":c["token_aceito"],"estado":_mesh_estado(config)}
            else: resp={"ok":False,"erro":"codigo diferente"}
        elif not c.get("token_aceito") or req.get("token")!=c.get("token_aceito"):
            resp={"ok":False,"erro":"nao pareado"}
        elif tipo=="sync":
            _mesclar_agenda(config,req.get("agenda","")); _mesclar_ponte(config,req.get("ponte","")); _mesclar_creditos(config,req.get("creditos","")); resp={"ok":True,"estado":_mesh_estado(config)}
        elif tipo=="comando":
            cmd=req.get("comando",""); resp_txt=None
            if _mesh_app is not None:
                try: resp_txt=_mesh_app._comando_local(cmd,normalizar(cmd),False)
                except Exception as e: resp_txt=f"Erro no computador: {e}"
            resp={"ok":True,"resposta":resp_txt if isinstance(resp_txt,str) else "Comando recebido no computador."}
        elif tipo=="tela":
            b64=_tela_b64(); resp={"ok":bool(b64),"tela_jpeg_b64":b64} if b64 else {"ok":False,"erro":"sem captura (Pillow?)"}
        elif tipo=="toque": resp={"ok":_mouse(req)}
        elif tipo=="tecla": resp={"ok":_tecla(req)}
        elif tipo=="pastas":
            base,itens=_pastas(req.get("caminho","")); resp={"ok":True,"caminho":base,"itens":itens}
        elif tipo=="abrir":
            try: os.startfile(req.get("caminho","")); resp={"ok":True}
            except Exception as e: resp={"ok":False,"erro":str(e)}
        elif tipo=="arquivo_op": resp={"ok":_arquivo_op(req)}
        elif tipo in ("espelho","status"): resp={"ok":True,"estado":_mesh_estado(config)}
        elif tipo=="atualizar":
            if _mesh_app is not None: threading.Thread(target=lambda:_mesh_app.checar_atualizacao(manual=False),daemon=True).start()
            resp={"ok":True,"resposta":"Computador conferindo atualizacao sozinho."}
        else: resp={"ok":False,"erro":"tipo desconhecido"}
        conn.sendall((json.dumps(resp)+"\n").encode())
    except Exception: pass
    finally:
        try: conn.close()
        except Exception: pass
def mesh_ligar(app):
    if not app.config.get("modo_computador_v75",True): return
    global _mesh_app
    if _mesh_app is app: return  # ja ligado: nao duplicar servidor
    _mesh_app=app; config=app.config; _mesh_codigo(config)
    def servidor():
        try:
            with _socket.socket() as ss:
                ss.setsockopt(_socket.SOL_SOCKET,_socket.SO_REUSEADDR,1); ss.bind(("",MESH_TCP)); ss.listen(5)
                while True:
                    conn,_=ss.accept(); threading.Thread(target=_mesh_atender,args=(config,conn),daemon=True).start()
        except Exception: pass
    def descoberta():
        try:
            ds=_socket.socket(_socket.AF_INET,_socket.SOCK_DGRAM); ds.setsockopt(_socket.SOL_SOCKET,_socket.SO_BROADCAST,1); ds.bind(("",MESH_UDP))
            def anunciar():
                while True:
                    try: ds.sendto(f"KORVIL-MESH|computador|{VERSION_CODE}".encode(),("255.255.255.255",MESH_UDP))
                    except Exception: pass
                    time.sleep(5)
            threading.Thread(target=anunciar,daemon=True).start()
            while True:
                dados,addr=ds.recvfrom(512)
                if dados.decode(errors="ignore").startswith("KORVIL-MESH|celular"):
                    config.setdefault("mesh_v68",{})["peer_ip"]=addr[0]; salvar_json(ARQ_CONFIG,config)
        except Exception: pass
    def auto_sync():
        while True:
            time.sleep(30)
            try:
                if not config.get("modo_computador_v75",True): continue
                if not config.get("sincronizar_celular_pc",True): continue
                if not config.get("mesh_v68",{}).get("token_peer"): continue
                r=_mesh_enviar(config,{"tipo":"sync","agenda":_agenda_linhas(config),"ponte":_ponte_linhas(config),"creditos":_creditos_linhas(config)})
                if r and r.get("ok"):
                    _mesclar_agenda(config,r.get("estado",{}).get("agenda","")); _mesclar_creditos(config,r.get("estado",{}).get("creditos",""))
            except Exception: pass
    threading.Thread(target=servidor,daemon=True).start(); threading.Thread(target=descoberta,daemon=True).start(); threading.Thread(target=auto_sync,daemon=True).start()
def _mesh_enviar(config,req):
    ip=config.get("mesh_v68",{}).get("peer_ip")
    if not ip: return None
    try:
        req.setdefault("token",config.get("mesh_v68",{}).get("token_peer",""))
        with _socket.create_connection((ip,MESH_TCP),timeout=4) as s:
            s.settimeout(9); s.sendall((json.dumps(req)+"\n").encode()); dados=b""
            while not dados.endswith(b"\n"):
                parte=s.recv(65536)
                if not parte: break
                dados+=parte
            return json.loads(dados.decode() or "null")
    except Exception: return None
def mesh_responder(config,texto):
    f=normalizar(texto)
    if not any(k in f for k in ("mesh","espelho","espelhada","espelhado","espelhar","controle remoto","controlar o celular","controla o celular","parear","sincroniza com o celular","rede local")): return None
    if "codigo" in f: return f"Codigo de pareamento deste computador, Criador: {_mesh_codigo(config)}. Fala no celular: Kai, parear mesh {_mesh_codigo(config)}."
    if "parear" in f:
        cod=re.sub(r"\D","",texto)
        if len(cod)!=6: return "Fala o codigo de 6 digitos do celular, Criador: Kai, parear mesh 123456."
        r=_mesh_enviar(config,{"tipo":"parear","codigo":cod,"token":""})
        if r and r.get("ok"):
            config.setdefault("mesh_v68",{})["token_peer"]=r.get("token"); salvar_json(ARQ_CONFIG,config)
            return "Pareado com o celular, Criador. Agora sincroniza e controla dos dois lados."
        return "Nao pareou, Criador. Confere mesmo Wi-Fi e codigo do celular."
    if "controla" in f or "controle remoto" in f:
        cmd=re.sub(r"(?i).*?(controlar|controla|controle remoto)( o)? celular[: ]*","",texto).strip()
        if len(cmd)<3 or cmd.lower()==texto.strip().lower(): return "Fala assim, Criador: Kai, controlar celular ativar camera. Ou: abrir evolucoes no celular."
        r=_mesh_enviar(config,{"tipo":"comando","comando":cmd})
        return f"Celular respondeu, Criador: {r.get('resposta','feito.')}" if r else "Celular nao respondeu, Criador. Mesmo Wi-Fi e pareado?"
    if "espelh" in f:
        # V76 mobile espelhada: pedir = ativar (ja instalado ativar),
        # sem abrir chat sozinho. So espelha se app instalado no celular.
        config["modo_computador_v75"]=True; salvar_json(ARQ_CONFIG,config)
        if _mesh_app is not None: mesh_ligar(_mesh_app)
        if "computador espelhado" in f or "espelho do computador" in f:
            r=_mesh_enviar(config,{"tipo":"comando","comando":"espelho do computador"})
            return f"Celular respondeu, Criador: {r.get('resposta','computador espelhado no celular.')}" if r else "Nao espelhou, Criador: so espelha se o app KORVIL ja estiver instalado e aberto no celular, mesmo Wi-Fi e pareado uma vez."
        r=_mesh_enviar(config,{"tipo":"espelho"})
        if r and r.get("ok"):
            e=r.get("estado",{})
            if _mesh_app is not None:
                try: _mesh_app.root.after(0, lambda: _mesh_app.abrir_mobile_espelhada(e))
                except Exception: pass
            return f"Mobile espelhada ativada, Criador: {e.get('nome','celular')} V{e.get('versao','?')} ({e.get('modelo','')}) instalado, agenda sincronizada. Pra comandar: Kai, controlar celular ..."
        return "Nao espelhou, Criador: so espelha se o app KORVIL ja estiver instalado e aberto no celular, mesmo Wi-Fi e pareado uma vez (como ligacao). Sem instalar no celular, nao espelha."
    r=_mesh_enviar(config,{"tipo":"sync","agenda":_agenda_linhas(config),"ponte":_ponte_linhas(config),"creditos":_creditos_linhas(config)})
    if r and r.get("ok"):
        _mesclar_agenda(config,r.get("estado",{}).get("agenda","")); _mesclar_creditos(config,r.get("estado",{}).get("creditos",""))
        return f"Rede Mesh ativa, Criador: celular visto no mesmo Wi-Fi, agenda/tarefas sincronizadas dos dois lados. Codigo deste computador: {_mesh_codigo(config)}."
    ip=config.get("mesh_v68",{}).get("peer_ip")
    return (f"Celular visto ({ip}), Criador, mas falta parear uma vez. Codigo deste computador: {_mesh_codigo(config)}." if ip
            else f"Rede Mesh procurando o celular no mesmo Wi-Fi, Criador. Codigo deste computador: {_mesh_codigo(config)}. Abre o KORVIL no celular.")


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
        # v50: animacao/config SO do index igual celular; PC nao duplica
        self.config.setdefault("barra_topo",False)  # desativada por padrao, escolha salva fica
        # V93 forma certa (uma vez): a V90/V91 deixava Kai/widget na
        # posicao errada (meio da tela) e o modo travado impedia o
        # clique de abrir o chat. Reseta SO posicoes/forma; config,
        # cofre de chaves, conversa, senha do espelho e demais
        # escolhas salvas ficam intactos. Depois desta vez, a
        # posicao que ele arrastar manda e nunca muda sozinha.
        if not self.config.get("forma_v93"):
            self.config["forma_v93"]=True
            self.config["espelho_modo_v90"]="pc"
            self.config["modo_computador_v75"]=True
            self.config["funcao_nativa"]=True
            self.config["bordas_neon"]=True
            self.config["widget_kai_ativado"]=True
            for _k in ("pos_x","pos_y","widget_kai_x","widget_kai_y"):
                self.config.pop(_k,None)
        # Abrir o aplicativo = forma certa ligada (bordas/widget/icone).
        self.config["kai_fechado_no_x"]=False
        self.config["kai_icone_fechado"]=False
        self._index_aberto=False; self._menus={}; self._setas={}; self._linhas=[]
        self._menu_aberto=None; self._menu_timer=None; self._online_v60=False
        self._v45_iniciado=False; self._widget_win=None; self._config_win=None
        self._sync_thread_on=False
        if not isinstance(self.config.get("evolucoes"),list): self.config["evolucoes"]=[]
        self._evolucoes=self.config["evolucoes"]
        if not isinstance(self.config.get("contato_pedidos"),dict):
            self.config["contato_pedidos"]={"nome":"","telefone":"","email":""}
        if not isinstance(self.config.get("fila_sync_config"),list):
            self.config["fila_sync_config"]=[]
        # migra modo CEL/PC (chave antiga mantida p/ nao perder a escolha) do V87 sem perder a escolha nem a senha salva
        if "espelho_modo_v90" not in self.config and ("espelho_modo_v88" in self.config or "espelho_modo_v87" in self.config):
            self.config["espelho_modo_v90"]=self.config.pop("espelho_modo_v88",self.config.pop("espelho_modo_v87","pc"))
        else:
            self.config.pop("espelho_modo_v87",None)
        self.config["configurado_v45"]=True
        _cofre=cofre_ler(); _antigas=self.config.pop("chaves",{}) or {}
        self.config["chaves"]={**_cofre,**_antigas}  # todas juntas, p/ sempre
        if self.config["chaves"]: cofre_salvar(self.config["chaves"])
        salvar_json(ARQ_CONFIG,self.config)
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
        self.root.title("KORVIL")
        self.root.overrideredirect(True)          # sem borda
        self.root.attributes("-topmost", True)    # sempre por cima
        if IS_WINDOWS:
            try:
                self.root.attributes("-transparentcolor", "#010203")
            except Exception:
                pass
        self.root.configure(bg="#010203")
        # V93: sem posicao salva, icone circular do Kai nasce no
        # direito inferior (acima da barra de tarefas); posicao
        # salva (arrastada por ele) nunca muda sozinha.
        _sw, _sh = self.root.winfo_screenwidth(), self.root.winfo_screenheight()
        x = max(0, min(int(self.config.get("pos_x", _sw - 116)), _sw - 100))
        y = max(24, min(int(self.config.get("pos_y", _sh - 176)), _sh - 100))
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

        # ---- caixa de chat: a MESMA do celular, lado direito ----
        # Topo arrastavel ("arraste para mover"), X fecha TUDO,
        # minimizar volta so pro icone; botoes: Video, APIs,
        # Colar chaves, Fala comigo. Sem caixa "KORVIL V90" no meio
        # e sem Baixar/Copiar aqui (ficam no menu/bordas).
        self.painel = tk.Frame(self.root, bg="#0b0018", highlightbackground="#00aaff",
                               highlightthickness=2)
        topo = tk.Frame(self.painel, bg="#0b0018", cursor="fleur")
        topo.pack(fill="x")
        rot_titulo = tk.Label(topo, text="K-A.I", bg="#0b0018", fg="#00f5d4",
                 font=("Segoe UI", 11, "bold"), cursor="fleur")
        rot_titulo.pack(side="left", padx=8, pady=4)
        rot_arraste = tk.Label(topo, text="IA geral do KORVIL", bg="#0b0018",
                 fg="#8f86b8", font=("Segoe UI", 9), cursor="fleur")
        rot_arraste.pack(side="left", padx=2, pady=4)
        tk.Button(topo, text="⚙", command=self.abrir_caixa_chaves, bg="#1a0533",
                  fg="#e8e0ff", relief="flat").pack(side="right", padx=2, pady=4)
        tk.Button(topo, text="✕", command=self.fechar_tudo_kai, bg="#5c0a0a",
                  fg="#ffffff", relief="flat").pack(side="right", padx=4, pady=4)
        tk.Button(topo, text="—", command=self.fechar_chat, bg="#1a0533",
                  fg="#e8e0ff", relief="flat").pack(side="right", padx=4, pady=4)
        self._chat_arr = {"on": False, "x": 0, "y": 0, "mx": 0, "my": 0}
        def _chat_down(ev):
            self._chat_arr.update(on=True, x=ev.x_root, y=ev.y_root,
                                  mx=self.root.winfo_x(), my=self.root.winfo_y())
        def _chat_move(ev):
            if self._chat_arr["on"]:
                self.root.geometry(f"+{self._chat_arr['mx'] + ev.x_root - self._chat_arr['x']}"
                                   f"+{self._chat_arr['my'] + ev.y_root - self._chat_arr['y']}")
        def _chat_up(ev):
            self._chat_arr["on"] = False
        for _w in (topo, rot_titulo, rot_arraste):
            _w.bind("<ButtonPress-1>", _chat_down)
            _w.bind("<B1-Motion>", _chat_move)
            _w.bind("<ButtonRelease-1>", _chat_up)
        botoes = tk.Frame(self.painel, bg="#0b0018")
        botoes.pack(fill="x", padx=8, pady=(2, 4))
        tk.Label(botoes, text="●", bg="#0b0018", fg="#00f5d4").pack(side="left")
        tk.Label(botoes, text="APIs", bg="#0b0018", fg="#e0fbff",
                 font=("Segoe UI", 10, "bold")).pack(side="left", padx=4)
        self._btn_apis = tk.Button(botoes, text="—", command=self.mostrar_apis,
            bg="#0b0018", fg="#8f86b8", relief="flat", font=("Segoe UI", 9))
        self._btn_apis.pack(side="left")
        tk.Button(botoes, text="⟳ Atualizar", command=lambda: self.checar_atualizacao(manual=True),
            bg="#063b3b", fg="#00f5d4", relief="flat", padx=6).pack(side="right", padx=2)
        tk.Button(botoes, text="🎤", command=self.ouvir_agora, bg="#1a0533",
            fg="#e8e0ff", relief="flat", padx=6).pack(side="right", padx=2)
        self.texto = tk.Text(self.painel, width=46, height=16, bg="#07000f", fg="#f2ecff",
                             insertbackground="#00f5d4", wrap="word", relief="flat",
                             font=("Segoe UI", 10))
        self.texto.pack(fill="both", expand=True, padx=6)
        self.texto.configure(state="disabled")
        linha = tk.Frame(self.painel, bg="#0b0018")
        linha.pack(fill="x", padx=6, pady=6)
        self.entrada = tk.Entry(linha, bg="#150330", fg="#ffffff",
                                insertbackground="#00f5d4", relief="flat",
                                font=("Segoe UI", 11))
        self.entrada.pack(side="left", fill="x", expand=True, ipady=5)
        self._placeholder = "Fala comigo… ou cola nomes e chaves tudo de uma vez"
        self.entrada.insert(0, self._placeholder)
        self.entrada.configure(fg="#8f86b8")
        def _ph_in(_e=None):
            if self.entrada.get() == self._placeholder:
                self.entrada.delete(0, "end"); self.entrada.configure(fg="#ffffff")
        def _ph_out(_e=None):
            if not self.entrada.get().strip():
                self.entrada.delete(0, "end"); self.entrada.insert(0, self._placeholder)
                self.entrada.configure(fg="#8f86b8")
        self.entrada.bind("<FocusIn>", _ph_in); self.entrada.bind("<FocusOut>", _ph_out)
        self.entrada.bind("<Return>", lambda e: self.enviar())
        tk.Button(linha, text="➤", command=self.enviar, bg="#762ed0", fg="white",
                  relief="flat", padx=10).pack(side="left", padx=4)
        self._atualizar_botao_apis()

        for msg in self.conversa[-30:]:
            self._mostrar(msg.get("quem", "Kai"), msg.get("texto", ""), salvar=False)
        self._animar()
        # V93: aplicativo aberto = bordas neon azuis + widget
        # "K-A.I — Evoluções" (superior direito) + icone do Kai
        # (direito inferior). Sem modo travado: clique no icone
        # abre o chat. Fechar tudo pelo X do chat fecha as bordas.
        if "--espelho-celular" in sys.argv:
            self.config["modo_computador_v75"]=True; salvar_json(ARQ_CONFIG,self.config)
        try:
            self._v45_init()
        except Exception as e:
            self._mostrar('Kai', f'Bordas do PC não abriram ({e}); chat continua.')
        if self.config.get("voz_ligada",True):
            threading.Thread(target=self._iniciar_escuta, daemon=True).start()
        mesh_ligar(self)
        self._iniciar_sync_se_ligado()
        if self.config.get("funcao_nativa_versao_vista") != VERSION_CODE:
            def _pedir_nativa():
                try:
                    ok=self.messagebox.askyesno("KORVIL — função nativa nova",
                        "A V93 traz função nativa nova (bordas com 4 setas, widget que expande e chat igual ao celular).\n\nAtivar agora?\nDepois dá pra mudar em Configurações especiais.")
                    self.alternar_funcao_nativa(bool(ok))
                    self.config["funcao_nativa"]=bool(ok)
                    self.config["funcao_nativa_versao_vista"]=VERSION_CODE
                    salvar_json(ARQ_CONFIG,self.config)
                except Exception: pass
            self.root.after(1500,_pedir_nativa)
        if "--widget" in sys.argv:
            self.config["widget_kai_ativado"]=True; salvar_json(ARQ_CONFIG,self.config)
        if self.config.get("widget_kai_ativado",True):
            self.root.after(600,self.abrir_widget)
        if "--configuracoes" in sys.argv or "--configurações" in sys.argv:
            self.root.after(500,self.abrir_configuracoes)
        if "--app" in sys.argv:
            # Icone KORVIL da Area de Trabalho: abre o index original.
            self.root.after(300,self.abrir_janela_app)
        if "--espelho-celular" in sys.argv:
            self.root.after(1500, lambda: self.responder(mesh_responder(self.config,"mobile espelhada") or "Mobile espelhada: confere celular instalado."))
        elif (self.config.get("espelho_wifi_automatico",False)
                and self.config.get("espelho_modo_v90","pc")=="cel"):
            self.root.after(2500,self.abrir_cel_espelhado)

    # ---------- bolinha / animação neon ----------
    def _animar(self):
        # v50: SEM animacao propria do PC (nada pulsando/girando duplicado).
        # Bola = icone fixo do Kai; animacao so a do index igual ao celular.
        c = self.canvas; c.delete("all"); cx = cy = 48
        c.create_oval(cx-34, cy-34, cx+34, cy+34, fill="#0b0018", outline="#00f5d4", width=3)
        if getattr(self,"_bola_img",None): c.create_image(cx, cy-4, image=self._bola_img)
        else: c.create_text(cx, cy-4, text="🐦‍⬛", font=("Segoe UI Emoji", 26))
        c.create_text(cx, cy+26, text="KAI", fill="#b79cff", font=("Segoe UI", 7, "bold"))
    def set_estado(self, estado):
        self.estado = estado

    # ---------- arrastar / clicar ----------
    def _press_ev(self, ev):
        self._arrastou = False
        self._press = (ev.x_root, ev.y_root, self.root.winfo_x(), self.root.winfo_y())

    def _drag_ev(self, ev):
        if self.chat_aberto: return  # chat arrasta pelo topo dele
        dx, dy = ev.x_root - self._press[0], ev.y_root - self._press[1]
        if abs(dx) + abs(dy) > 3:
            self._arrastou = True
            self.root.geometry(f"+{self._press[2] + dx}+{self._press[3] + dy}")
            # V93: arrastar SO o icone do Kai pra baixo mostra o X
            # no meio inferior; soltar nele fecha SO o icone.
            sh=self.root.winfo_screenheight()
            if ev.y_root > sh-220: self._mostrar_alvo_x()
            else: self._esconder_alvo_x()
    def _mostrar_alvo_x(self):
        if getattr(self,"_alvo_x",None): return
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        w=self._janela(72,72,sw//2-36,sh-162); w.configure(bg="#12002e",highlightbackground="#00e5ff",highlightthickness=2)
        self.tk.Label(w,text="✕",bg="#12002e",fg="white",font=("Segoe UI",26,"bold")).pack(expand=True)
        self._alvo_x=w
    def _esconder_alvo_x(self):
        w=getattr(self,"_alvo_x",None)
        if w:
            try:w.destroy()
            except Exception:pass
            self._alvo_x=None

    def _release_ev(self, ev):
        self._esconder_alvo_x()
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        if self._arrastou and abs(ev.x_root-sw//2)<70 and abs(ev.y_root-(sh-126))<70:
            # V93: soltou o icone no X do meio inferior = fecha SO
            # o icone; bordas, widget e aplicativo continuam.
            self.fechar_so_icone_kai()
            return
        if self._arrastou:
            self.config["pos_x"], self.config["pos_y"] = self.root.winfo_x(), self.root.winfo_y()
            salvar_json(ARQ_CONFIG, self.config)
        else:
            # Clique no icone circular do Kai: abre/fecha a caixa
            # de chat (mesma do celular). Menu: botao direito.
            self.fechar_chat() if self.chat_aberto else self.abrir_chat()

    def _menu(self, ev):
        m = self.tk.Menu(self.root, tearoff=0, bg="#0b0018", fg="#f2ecff")
        m.add_command(label="⚡ Abrir aplicativo KORVIL", command=self.abrir_janela_app)
        m.add_checkbutton(label="Função nativa KORVIL (bordas/menu)", onvalue=True, offvalue=False,
                          variable=self._var_nativa(), command=lambda:self.alternar_funcao_nativa(self._var_nativa().get()))
        m.add_command(label="⚙ Configuração da função nativa", command=self.abrir_config_funcao_nativa)
        m.add_command(label=("🧩 K-A.I — Evoluções: ATIVADO (tocar desativa)" if self.config.get("widget_kai_ativado",False) else "🧩 K-A.I — Evoluções (tocar ativa)"), command=lambda:self.definir_widget(not self.config.get("widget_kai_ativado",False)))
        m.add_command(label="⚙ Configurações KORVIL/Kai", command=self.abrir_configuracoes)
        m.add_command(label=("✅ Modo computador: ATIVADO (tocar desativa bordas/voz)" if self.config.get("modo_computador_v75",True) else "○ Modo computador: DESATIVADO (tocar ativa)"), command=self.alternar_modo_computador)
        _cel = self.config.get("espelho_modo_v90", "pc") == "cel"
        m.add_command(label=("💻 PC — original" + ("" if _cel else " ● selecionado")), command=self.voltar_pc_original)
        m.add_command(label=("📱 CEL — celular espelhado" + (" ● selecionado" if _cel else "")), command=self.abrir_cel_espelhado)
        m.add_command(label="💻 Computador espelhado no celular", command=lambda: self.responder(mesh_responder(self.config,"computador espelhado") or "Computador espelhado: confere celular instalado."))
        m.add_command(label="Abrir/fechar chat", command=lambda: self.fechar_chat() if self.chat_aberto else self.abrir_chat())
        m.add_command(label="🎤 Ouvir agora (diga: Kai)", command=self.ouvir_agora)
        m.add_command(label="⬇ Baixar arquivo completo", command=self.baixar_completo)
        m.add_command(label="⧉ Copiar código completo", command=self.copiar_codigo)
        m.add_command(label="🔐 Código próprio do KORVIL", command=self.abrir_codigo_korvil)
        m.add_command(label="⟳ Verificar atualização", command=lambda: self.checar_atualizacao(manual=True))
        m.add_separator()
        m.add_command(label="Sair", command=self.sair)
        m.tk_popup(ev.x_root, ev.y_root)

    def abrir_cel_espelhado(self):
        # V93 CEL: espelho REAL do celular (mecanismo existente).
        self.config["espelho_modo_v90"] = "cel"; salvar_json(ARQ_CONFIG, self.config)
        self.responder(mesh_responder(self.config, "mobile espelhada") or "CEL: confere celular instalado/aberto, mesmo Wi-Fi.")
    def voltar_pc_original(self):
        # PC: volta ao computador original; conexao do espelho
        # continua salva pra sempre (sem senha de novo ao voltar pro CEL).
        self.config["espelho_modo_v90"] = "pc"; salvar_json(ARQ_CONFIG, self.config)
        w = getattr(self, "_espelho_win", None)
        try:
            if w is not None and w.winfo_exists():
                self._espelho_aberto = False; w.destroy()
        except Exception: pass
        self.responder("💻 PC original selecionado, Criador. Pra ver o celular de novo: CEL (sem senha, conexao salva).")
    def abrir_mobile_espelhada(self, estado):
        # Espelho REAL existente (ADB Wi-Fi + scrcpy, tela do
        # celular apagada). V93: usa o arquivo LOCAL que veio no
        # pacote do setup (ao lado do programa ou em
        # %APPDATA%\KORVIL); nunca baixa arquivo solto. Senha so
        # na 1a vez; conexao salva reconecta sozinha.
        def _abrir():
            try:
                candidatos=[Path(__file__).resolve().parent/"Espelhar-Celular-KORVIL.pyw",
                            Path(__file__).resolve().parent/"Espelhar-Celular-REAL-KORVIL.pyw",
                            PASTA_LOCAL/"Espelhar-Celular-KORVIL.pyw",
                            PASTA_LOCAL/"Espelhar-Celular-REAL-KORVIL.pyw"]
                arq=next((c for c in candidatos if c.exists()),None)
                if arq is None:
                    raise RuntimeError("arquivo do espelho nao esta neste PC; atualize pelo setup (botao Computador), sem baixar solto")
                exe=Path(sys.executable or "pythonw")
                if exe.name.lower()=="python.exe" and (exe.parent/"pythonw.exe").exists():
                    exe=exe.parent/"pythonw.exe"
                subprocess.Popen([str(exe),str(arq)],cwd=str(arq.parent))
                self.config["espelho_modo_v90"]="cel"; salvar_json(ARQ_CONFIG,self.config)
                self.responder("📱 CEL selecionado: espelho REAL aberto. Senha so na 1a vez; depois reconecta sozinho. Voltar: PC original.")
            except Exception as e:
                self.responder(f"Nao abriu o espelho real agora, Criador: {e}")
        threading.Thread(target=_abrir,daemon=True).start()
    def _abrir_mobile_espelhada_antiga(self, estado):
        # V77: tela do celular ao vivo aqui; clicar/arrastar toca no celular,
        # pastas do celular navegaveis. Online atualiza sozinho (poll 800ms).
        try:
            if getattr(self,"_espelho_win",None) is not None and self._espelho_win.winfo_exists():
                self._espelho_win.lift(); return
        except Exception: pass
        win=self.tk.Toplevel(self.root); self._espelho_win=win
        win.title("KORVIL — 📱 CEL espelhado V93"); win.geometry("540x980"); win.configure(bg="#050b14")
        topo=self.tk.Frame(win,bg="#050b14"); topo.pack(fill="x")
        self.tk.Label(topo,text="📱 Celular espelhado",bg="#050b14",fg="#00e5ff",font=("Segoe UI",13,"bold")).pack(side="left",padx=10,pady=6)
        self.tk.Button(topo,text="💻",command=lambda: self.responder("💻 Voce ja esta no computador original.")).pack(side="right",padx=4)
        self.tk.Button(topo,text="📱",command=lambda: None).pack(side="right",padx=4)
        status=self.tk.Label(win,text="Conectando no celular...",bg="#050b14",fg="#eef4ff",wraplength=400)
        status.pack(padx=10)
        tela=self.tk.Label(win,bg="black"); tela.pack(fill="both",expand=True,padx=8,pady=6)
        self._espelho_aberto=True
        def enviar(req):
            def _vai():
                r=_mesh_enviar(self.config,req)
                if r is not None and not r.get("ok") and r.get("erro"):
                    win.after(0,lambda: status.configure(text="⚠ "+str(r["erro"])))
            threading.Thread(target=_vai,daemon=True).start()
        def rel(ev):
            iw=getattr(tela,"_iw",tela.winfo_width()); ih=getattr(tela,"_ih",tela.winfo_height())
            ox=max(0,(tela.winfo_width()-iw)//2); oy=max(0,(tela.winfo_height()-ih)//2)
            return (min(max((ev.x-ox)/max(1,iw),0),1), min(max((ev.y-oy)/max(1,ih),0),1))
        press={}
        def down(ev): press["p"]=rel(ev)
        def up(ev):
            x,y=rel(ev); x0,y0=press.get("p",(x,y))
            if abs(x-x0)>.04 or abs(y-y0)>.04: enviar({"tipo":"toque","acao":"arrastar","x":x0,"y":y0,"x2":x,"y2":y})
            else: enviar({"tipo":"toque","acao":"clique","x":x,"y":y})
        tela.bind("<ButtonPress-1>",down); tela.bind("<ButtonRelease-1>",up)
        tela.bind("<Button-3>",lambda ev: enviar({"tipo":"toque","acao":"longo","x":rel(ev)[0],"y":rel(ev)[1]}))
        def _rolar(ev,d=None):
            x,y=rel(ev); dd=d if d is not None else (1 if getattr(ev,"delta",0)>0 else -1)
            enviar({"tipo":"toque","acao":"rolar","x":x,"y":y,"x2":x,"y2":min(max(y+(.22 if dd>0 else -.22),0),1)})
        tela.bind("<MouseWheel>",_rolar); tela.bind("<Button-4>",lambda ev:_rolar(ev,1)); tela.bind("<Button-5>",lambda ev:_rolar(ev,-1))
        barra=self.tk.Frame(win,bg="#050b14"); barra.pack(fill="x",pady=6)
        for rot,req in [("◀ Voltar",{"tipo":"tecla","tecla":"voltar"}),("⌂ Inicio",{"tipo":"tecla","tecla":"inicio"}),
                        ("▦ Recentes",{"tipo":"tecla","tecla":"recentes"}),("🔔 Notif.",{"tipo":"tecla","tecla":"notificacoes"})]:
            self.tk.Button(barra,text=rot,command=lambda r=req: enviar(r)).pack(side="left",padx=3)
        self.tk.Button(barra,text="📁 Pastas",command=lambda: self._pastas_celular(win,status)).pack(side="left",padx=3)
        def ciclo():
            while getattr(self,"_espelho_aberto",False):
                try:
                    r=_mesh_enviar(self.config,{"tipo":"tela"})
                    if r and r.get("ok") and r.get("tela_jpeg_b64"):
                        dados=base64.b64decode(r["tela_jpeg_b64"])
                        def mostrar(d=dados):
                            try:
                                from PIL import Image,ImageTk
                                import io
                                im=Image.open(io.BytesIO(d)); im.thumbnail((520,880))  # V79 tela inteira, sem cortar, maior pra ver bem
                                foto=ImageTk.PhotoImage(im); tela.configure(image=foto); tela.image=foto; tela._iw,tela._ih=im.width,im.height; tela._iw,tela._ih=im.width,im.height
                                status.configure(text="📱 ao vivo — clicar/arrastar aqui toca no celular de verdade")
                            except Exception: pass
                        win.after(0,mostrar)
                    else:
                        win.after(0,lambda: status.configure(text="Sem tela do celular: ativa o olho do Kai no celular uma vez (permissao de tela), mesmo Wi-Fi e pareado. Tentando sozinho..."))
                except Exception: pass
                time.sleep(.8)
        threading.Thread(target=ciclo,daemon=True).start()
        win.protocol("WM_DELETE_WINDOW",lambda:(setattr(self,"_espelho_aberto",False),win.destroy()))
    def _pastas_celular(self,win,status,caminho=""):
        def buscar():
            r=_mesh_enviar(self.config,{"tipo":"pastas","caminho":caminho})
            if not r or not r.get("ok"):
                win.after(0,lambda: status.configure(text="⚠ nao listou pastas do celular")); return
            itens=r.get("itens",[]); base=r.get("caminho","")
            def mostrar():
                dlg=self.tk.Toplevel(win); dlg.title("📱 "+base); dlg.geometry("420x520"); dlg.configure(bg="#050b14")
                lista=self.tk.Listbox(dlg,bg="#0a1626",fg="#eef4ff",font=("Segoe UI",11)); lista.pack(fill="both",expand=True)
                lista.insert("end","⬆ Voltar")
                for it in itens: lista.insert("end",("📁 " if it.get("pasta") else "📄 ")+it.get("nome",""))
                def abrir(_ev=None):
                    sel=lista.curselection()
                    if not sel: return
                    if sel[0]==0:
                        dlg.destroy(); self._pastas_celular(win,status,os.path.dirname(base.rstrip("/"))); return
                    it=itens[sel[0]-1]
                    if it.get("pasta"): dlg.destroy(); self._pastas_celular(win,status,it.get("caminho",""))
                    else:
                        threading.Thread(target=lambda:_mesh_enviar(self.config,{"tipo":"abrir","caminho":it.get("caminho","")}),daemon=True).start()
                        status.configure(text="Abrindo no celular: "+it.get("nome",""))
                lista.bind("<Double-Button-1>",abrir)
                self.tk.Button(dlg,text="Abrir selecionado",command=abrir).pack(pady=6)
            win.after(0,mostrar)
        threading.Thread(target=buscar,daemon=True).start()
    def alternar_modo_computador(self):
        ligado=not self.config.get("modo_computador_v75",True)
        self.config["modo_computador_v75"]=ligado; salvar_json(ARQ_CONFIG,self.config)
        if ligado:
            self.config["kai_fechado_no_x"]=False
            self.config["kai_icone_fechado"]=False
            salvar_json(ARQ_CONFIG,self.config)
            try: self._v45_init()
            except Exception: pass
            if self.config.get("funcao_nativa",True) and self.config.get("bordas_neon",True) and not getattr(self,"_linhas",None):
                try: self._criar_bordas()
                except Exception: pass
            if self.config.get("widget_kai_ativado",True): self.abrir_widget()
            try: self.root.deiconify(); self.root.lift()
            except Exception: pass
            mesh_ligar(self)
            if self.config.get("voz_ligada",True): threading.Thread(target=self._iniciar_escuta, daemon=True).start()
            self.responder("Modo computador ativado, Criador: bordas, widget e icone do Kai na tela.")
        else:
            self.fechar_tudo_kai()
    def _garantir_forma_app(self):
        """Aplicativo aberto = bordas + widget + icone (forma certa)."""
        self.config["kai_fechado_no_x"]=False
        self.config["kai_icone_fechado"]=False
        if self.config.get("funcao_nativa",True) and self.config.get("bordas_neon",True) and not getattr(self,"_linhas",None):
            try: self._criar_bordas()
            except Exception: pass
        if self.config.get("widget_kai_ativado",True) and not getattr(self,"_widget_escondido",False):
            try: self.abrir_widget()
            except Exception: pass
    def _atualizar_botao_apis(self):
        b=getattr(self,"_btn_apis",None)
        if b is None: return
        try:
            ativas,_in=status_chaves(self.config.get("chaves") or {})
            b.configure(text=f"({len(ativas)} ligada{'s' if len(ativas)!=1 else ''})")
        except Exception: pass
    def mostrar_apis(self):
        # So NOMES das APIs, nunca valores das chaves.
        ativas,inativas=status_chaves(self.config.get("chaves") or {})
        self._atualizar_botao_apis()
        self.responder("🔌 APIs ligadas neste PC: "
            +(", ".join(ativas) if ativas else "nenhuma ainda")
            +". Sem chave: "+(", ".join(inativas) if inativas else "nenhuma")
            +". Para cadastrar: botao Colar chaves (fica so no cofre deste PC).")
    def abrir_video(self):
        """Botao Video da caixa de chat: camera nativa do Windows."""
        self.abrir_chat()
        if IS_WINDOWS:
            try:
                os.startfile("microsoft.windows.camera:")  # app Camera do Windows
                self.responder("🎥 Vídeo: câmera do Windows aberta, Criador.")
                return
            except Exception:
                pass
        self.responder("🎥 Vídeo: não achei o app Câmera do Windows neste PC, Criador. O chat continua normal.")
    def abrir_chat(self):
        # Mesma caixa do celular, no lado direito (nunca no meio).
        self._garantir_forma_app()
        salvar_json(ARQ_CONFIG,self.config)
        try: self.root.deiconify(); self.root.attributes("-topmost",True); self.root.lift()
        except Exception: pass
        if self.chat_aberto:
            self._atualizar_botao_apis(); return
        self.chat_aberto = True
        self._icone_pos = (self.root.winfo_x(), self.root.winfo_y())
        self.canvas.pack_forget()
        self.painel.pack(fill="both", expand=True)
        larg, alt = 420, 520
        sw, sh = self.root.winfo_screenwidth(), self.root.winfo_screenheight()
        x = max(0, sw - larg - 16)                       # lado direito
        y = max(16, min(self._icone_pos[1] - alt + 96, sh - alt - 56))
        self.root.geometry(f"{larg}x{alt}+{x}+{y}")
        self._atualizar_botao_apis()
        self.entrada.focus_set()

    def fechar_so_icone_kai(self):
        # Arrastou o icone ate o X do meio inferior: fecha SO o
        # icone. Bordas neon, widget e aplicativo continuam.
        # Reabre pelo menu das bordas (Chat) ou reabrindo o app.
        self.config["kai_icone_fechado"]=True
        self.config["kai_fechado_no_x"]=False
        salvar_json(ARQ_CONFIG,self.config)
        self._esconder_alvo_x()
        if self.chat_aberto:
            self.chat_aberto=False
            try: self.painel.pack_forget(); self.canvas.pack(side="top")
            except Exception: pass
        self.root.withdraw()
    def fechar_tudo_kai(self):
        # X do chat = fecha TUDO: chat, icone, widget e bordas.
        # Reabrir o aplicativo (icone KORVIL) volta a forma certa.
        self._fechar_menu(); self._esconder_alvo_x()
        for w in list(getattr(self,"_linhas",[])):
            try:w.destroy()
            except Exception:pass
        self._linhas=[]
        for win,b,seta in list(getattr(self,"_setas",{}).values()):
            try:win.destroy()
            except Exception:pass
        self._setas={}
        win=getattr(self,"_widget_win",None)
        if win is not None:
            try: win.destroy()
            except Exception: pass
            self._widget_win=None
        self.config["kai_fechado_no_x"]=True
        self.config["kai_icone_fechado"]=True
        salvar_json(ARQ_CONFIG,self.config)
        if self.chat_aberto:
            self.chat_aberto=False
            try: self.painel.pack_forget(); self.canvas.pack(side="top")
            except Exception: pass
        self.root.withdraw()
    def fechar_chat(self):
        # Minimizar: volta so pro icone circular (posicao dele).
        if not self.chat_aberto:
            return
        self.chat_aberto = False
        self.painel.pack_forget()
        self.canvas.pack(side="top")
        x, y = getattr(self,"_icone_pos",(self.root.winfo_x(), self.root.winfo_y()))
        sw, sh = self.root.winfo_screenwidth(), self.root.winfo_screenheight()
        x = max(0, min(int(x), sw - 100)); y = max(24, min(int(y), sh - 100))
        self.root.geometry(f"96x96+{x}+{y}")
        self.config["pos_x"], self.config["pos_y"] = x, y
        salvar_json(ARQ_CONFIG, self.config)

    # ---------- v45 PC: bordas neon, barra holograma, evoluções, Torre K, chaves ----------

    def _criar_atalhos(self):
        """Icone KORVIL (logo original korvil.ico do pacote) na Area
        de Trabalho + Menu Iniciar; clicar abre o index original
        (--app). Nao mexe nos outros icones/fundo nativos."""
        if not IS_WINDOWS: return
        try:
            alvo=Path(__file__).resolve(); ico=alvo.parent/"korvil.ico"
            exe=Path(sys.executable)
            if exe.name.lower()=="python.exe" and (exe.parent/"pythonw.exe").exists(): exe=exe.parent/"pythonw.exe"
            area=Path.home()/"Desktop"
            try:
                r=subprocess.run(["powershell","-NoProfile","-Command",
                    "[Environment]::GetFolderPath('Desktop')"],
                    capture_output=True,text=True,timeout=15,
                    creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
                if r.stdout.strip(): area=Path(r.stdout.strip())
            except Exception: pass
            destinos=[area/"KORVIL.lnk",
                      Path(os.environ.get("APPDATA",""))/"Microsoft/Windows/Start Menu/Programs/KORVIL.lnk"]
            esc=lambda p: str(p).replace("'","''")
            for d in destinos:
                d.parent.mkdir(parents=True,exist_ok=True)
                ps=(f"$s=(New-Object -ComObject WScript.Shell).CreateShortcut('{esc(d)}');"
                    f"$s.TargetPath='{esc(exe)}';$s.Arguments='\"{esc(alvo)}\" --app';"
                    f"$s.WorkingDirectory='{esc(alvo.parent)}';"
                    +(f"$s.IconLocation='{esc(ico)}';" if ico.exists() else "")
                    +"$s.Description='KORVIL';$s.Save()")
                subprocess.run(["powershell","-NoProfile","-Command",ps],timeout=15,
                               creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
        except Exception: pass
    INDEX_URL="https://korvil-app.github.io/korvil-app/app/index.html"  # index unico original, igual APK/espelho
    def abrir_janela_app(self):
        """Abre o index original unico (mesmo do celular), sem mudar
        nada e sem janela inventada. Dentro do index: sem bordas,
        sem icone do Kai e sem widget; fechar o index volta a
        forma certa (bordas/widget/icone)."""
        import shutil as _sh
        navegadores=[r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
                     r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
                     r"C:\Program Files\Google\Chrome\Application\chrome.exe",
                     r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"]
        exe=next((n for n in navegadores if Path(n).exists()),None) or _sh.which("msedge") or _sh.which("chrome")
        if not exe:
            webbrowser.open(self.INDEX_URL); return
        if getattr(self,"_index_aberto",False): return
        self._esconder_bordas(True)
        perfil=Path(os.environ.get("LOCALAPPDATA",str(Path.home())))/"KORVIL"/"perfil-index"
        try: perfil.mkdir(parents=True,exist_ok=True)
        except Exception: pass
        try:
            proc=subprocess.Popen([exe,"--app="+self.INDEX_URL,"--start-fullscreen",
                "--user-data-dir="+str(perfil),"--no-first-run","--disable-features=Translate"])
        except Exception:
            self._esconder_bordas(False); webbrowser.open(self.INDEX_URL); return
        def esperar():
            try: proc.wait()
            except Exception: pass
            self.root.after(0,lambda:self._esconder_bordas(False))
        threading.Thread(target=esperar,daemon=True).start()
    def _esconder_bordas(self,esconder):
        """Dentro do index: sem bordas/setas/widget/icone. Fora:
        forma certa de volta (se o app nao foi fechado no X)."""
        self._index_aberto=bool(esconder)
        if not esconder and self.config.get("kai_fechado_no_x",False):
            esconder=True  # fechou tudo no X: nada volta sozinho
        elif not esconder and not self.config.get("funcao_nativa",True):
            esconder=True  # bordas desligadas por ele; icone volta abaixo
        for strip in list(getattr(self,"_linhas",[])):
            try: strip.withdraw() if esconder else strip.deiconify()
            except Exception: pass
        for win_b in list(getattr(self,"_setas",{}).values()):
            try: win_b[0].withdraw() if esconder else win_b[0].deiconify()
            except Exception: pass
        for m in list(getattr(self,"_menus",{}).values()):
            try: m.withdraw() if esconder else m.deiconify()
            except Exception: pass
        win=getattr(self,"_widget_win",None)
        if win is not None:
            try:
                if esconder or not self.config.get("widget_kai_ativado",True):
                    win.withdraw()
                else:
                    win.deiconify(); win.lift()
            except Exception: pass
        try:
            if self._index_aberto or self.config.get("kai_fechado_no_x",False) \
                    or self.config.get("kai_icone_fechado",False):
                if not self.chat_aberto: self.root.withdraw()
            elif not self.chat_aberto:
                self.root.deiconify(); self.root.lift()
        except Exception: pass
    def _preparar_iniciar_windows(self):
        """Opção padrão preparada: atalho na pasta Inicializar do Windows (sem admin)."""
        self._aplicar_iniciar_windows(bool(self.config.get("iniciar_com_windows",True)))
    def _aplicar_iniciar_windows(self,ligado):
        """Efeito real: ligado cria o .bat no Inicializar; desligado remove."""
        if not IS_WINDOWS: return
        try:
            startup=Path(os.environ.get("APPDATA",""))/"Microsoft/Windows/Start Menu/Programs/Startup"
            arq=startup/"KORVIL-Kai.bat"
            if ligado:
                startup.mkdir(parents=True,exist_ok=True)
                alvo=Path(__file__).resolve()
                arq.write_text(f'@echo off\r\nstart "" pyw -3 "{alvo}" 2>nul || start "" pythonw "{alvo}"\r\n',encoding="utf-8")
            elif arq.exists():
                arq.unlink()
        except Exception: pass
    def alternar_voz(self):
        self.config["voz_ligada"]=not self.config.get("voz_ligada",True); salvar_json(ARQ_CONFIG,self.config)
        self.responder("🔊 Voz ligada. Chame: Kai." if self.config["voz_ligada"] else "🔇 Voz desligada. Só mensagens, sem falar.")
        if self.config["voz_ligada"]: threading.Thread(target=self._iniciar_escuta,daemon=True).start()
    def _var_nativa(self):
        if not hasattr(self,"_nativa_var"):
            self._nativa_var=self.tk.BooleanVar(value=bool(self.config.get("funcao_nativa",True)))
        self._nativa_var.set(bool(self.config.get("funcao_nativa",True)))
        return self._nativa_var
    def alternar_funcao_nativa(self,ligado=None):
        """v52: liga/desliga bordas/menu KORVIL na hora. Padrao ligada.
        Desligada: some tudo das bordas; Windows volta ao normal."""
        if ligado is None: ligado=not self.config.get("funcao_nativa",True)
        self.config["funcao_nativa"]=bool(ligado); salvar_json(ARQ_CONFIG,self.config)
        if hasattr(self,"_nativa_var"): self._nativa_var.set(bool(ligado))
        if ligado:
            if not getattr(self,"_linhas",None): self._criar_bordas()
            if not getattr(self,"_index_aberto",False): self._esconder_bordas(False)
            self.responder("✅ Função nativa KORVIL LIGADA: bordas/menu ativos.")
        else:
            self._fechar_menu()
            for strip in list(getattr(self,"_linhas",[])):
                try: strip.destroy()
                except Exception: pass
            for win_b in list(getattr(self,"_setas",{}).values()):
                try: win_b[0].destroy()
                except Exception: pass
            self._linhas=[]; self._setas={}
            self.responder("○ Função nativa KORVIL DESLIGADA: bordas/menu sumiram.")
    def alternar_barrinha_topo(self):
        # V73: desativada por padrao; so aparece se ativar aqui no Kai
        ligado=not self.config.get("barra_topo",False)
        self.config["barra_topo"]=bool(ligado); salvar_json(ARQ_CONFIG,self.config)
        for strip in list(getattr(self,"_linhas",[])):
            try: strip.destroy()
            except Exception: pass
        self._linhas=[]
        for win,b,seta in list(getattr(self,"_setas",{}).values()):
            try: win.destroy()
            except Exception: pass
        self._setas={}
        if self.config.get("funcao_nativa",True): self._criar_bordas()
        self.responder("Barrinha animada de cima "+("ATIVADA, agora aparece." if ligado else "DESATIVADA, sumiu."))
    def abrir_config_funcao_nativa(self):
        win=self.tk.Toplevel(self.root); win.title("KORVIL — função nativa"); win.attributes("-topmost",True)
        win.configure(bg="#050b14"); win.geometry("560x360")
        self.tk.Label(win,text="⚡ Função nativa KORVIL",bg="#050b14",fg="#00f5ff",font=("Segoe UI",16,"bold")).pack(padx=16,pady=(16,6),anchor="w")
        self.tk.Label(win,text="Padrão: LIGADA.\nLigada: bordas neon externas + menus KORVIL por cima, sem cobrir janelas/abas.\nDesligada: bordas e menus somem na hora e o Windows fica normal.\n\nNo PC não precisa permissão especial; no celular a mesma função pede, uma vez, exibir sobre outros apps + acessibilidade.",bg="#050b14",fg="#f2ecff",font=("Segoe UI",11),justify="left",wraplength=520).pack(padx=16,anchor="w")
        self.tk.Checkbutton(win,text="Ativar função nativa KORVIL",variable=self._var_nativa(),
            command=lambda:self.alternar_funcao_nativa(self._var_nativa().get()),
            bg="#03263F",fg="#00f5ff",selectcolor="#762ed0",activebackground="#03263F",activeforeground="#ffffff",font=("Segoe UI",13,"bold"),padx=10,pady=10).pack(fill="x",padx=16,pady=14)
        self.tk.Button(win,text="Abrir index/configurações KORVIL (igual celular)",command=lambda:(win.destroy(),self.abrir_janela_app()),bg="#762ed0",fg="white",relief="flat",pady=10).pack(fill="x",padx=16,pady=4)
        self.tk.Button(win,text="✕ Fechar",command=win.destroy,bg="#062A44",fg="white",relief="flat",pady=8).pack(fill="x",padx=16,pady=4)
    # ---------- Configurações reais + widget K-A.I — Evoluções ----------
    def _iniciar_sync_se_ligado(self):
        if self.config.get("atualizacao_automatica",True) and not getattr(self,"_sync_thread_on",False):
            self._sync_thread_on=True
            threading.Thread(target=self._sincronizar_automatico,daemon=True).start()
    def _config_salvar(self,chave=None,valor=None):
        """Auto-save + fila offline (sem segredos/contato)."""
        if chave is not None:
            _fila_sync_registrar(self.config,chave,valor,
                online=getattr(self,"_online_v60",None))
        salvar_json(ARQ_CONFIG,self.config)
        rot=getattr(self,"_config_status_rot",None)
        if rot is not None:
            try:
                fila=len(self.config.get("fila_sync_config",[]))
                rot.configure(text=f"✅ Salvo automaticamente às {datetime.now():%H:%M:%S}"
                    +(f" · {fila} ajuste(s) na fila p/ sincronizar" if fila else ""))
            except Exception: pass
    def _aplicar_bordas_neon(self,ligado):
        if ligado:
            if self.config.get("funcao_nativa",True) and not getattr(self,"_linhas",None):
                try: self._criar_bordas()
                except Exception: pass
        else:
            self._fechar_menu()
            for strip in list(getattr(self,"_linhas",[])):
                try: strip.destroy()
                except Exception: pass
            for win_b in list(getattr(self,"_setas",{}).values()):
                try: win_b[0].destroy()
                except Exception: pass
            self._linhas=[]; self._setas={}
    def definir_widget(self,ligado):
        """Liga/desliga o widget de verdade e salva (reabre no próximo
        início só se ficar ligado)."""
        self.config["widget_kai_ativado"]=bool(ligado)
        self._config_salvar("widget_kai_ativado",bool(ligado))
        if ligado: self._widget_escondido=False; self.abrir_widget()
        else: self.fechar_widget(desativar=False)
        var=(getattr(self,"_config_vars",{}) or {}).get("widget_kai_ativado")
        if var is not None:
            try: var.set(bool(ligado))
            except Exception: pass
    def fechar_widget(self,desativar=True):
        win=getattr(self,"_widget_win",None)
        if win is not None:
            try:
                if win.winfo_exists(): win.destroy()
            except Exception: pass
        self._widget_win=None
        if desativar and self.config.get("widget_kai_ativado",False):
            self.config["widget_kai_ativado"]=False
            self._config_salvar("widget_kai_ativado",False)
            var=(getattr(self,"_config_vars",{}) or {}).get("widget_kai_ativado")
            if var is not None:
                try: var.set(False)
                except Exception: pass
    def abrir_widget(self):
        """Widget "K-A.I — Evoluções" no superior direito, sobre a
        area de trabalho nativa. Sem barras e sem janela "Widget
        Kai KORVIL": so texto (modo, ultima evolucao, tarefas e
        IAs com %). Arrastar pelo topo move e salva; clique no
        corpo abre as Evolucoes; X fecha e desativa; — esconde
        mantendo ativado (volta pelo menu das bordas/config)."""
        win=getattr(self,"_widget_win",None)
        try:
            if win is not None and win.winfo_exists():
                win.deiconify(); win.lift(); return
        except Exception: pass
        tk=self.tk
        win=tk.Toplevel(self.root); self._widget_win=win
        win.title("K-A.I — Evoluções"); win.configure(bg="#050b14",
            highlightbackground="#00aaff", highlightthickness=2)
        win.overrideredirect(True)  # widget, nao janela comum
        win.attributes("-topmost",True)
        try: win.attributes("-alpha",0.97)
        except Exception: pass
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        w,h,x,y=_widget_geometria(self.config,sw,sh)
        win.geometry(f"{w}x{h}+{x}+{y}"); win.minsize(260,200)
        topo=tk.Frame(win,bg="#0b0018",cursor="fleur"); topo.pack(fill="x")
        rot_titulo=tk.Label(topo,text="⚡ K-A.I — Evoluções",bg="#0b0018",
            fg="#00f5d4",font=("Segoe UI",11,"bold"),cursor="fleur")
        rot_titulo.pack(side="left",padx=8,pady=5)
        tk.Button(topo,text="✕",command=lambda:self.fechar_widget(desativar=True),
            bg="#5c0a0a",fg="#ffffff",relief="flat",padx=8).pack(side="right",padx=4,pady=4)
        tk.Button(topo,text="—",command=lambda:(setattr(self,"_widget_escondido",True),win.withdraw()),bg="#1a0533",
            fg="#e8e0ff",relief="flat",padx=8).pack(side="right",padx=4,pady=4)
        tk.Button(topo,text="⚙",command=self.abrir_configuracoes,bg="#1a0533",
            fg="#e8e0ff",relief="flat",padx=8).pack(side="right",padx=4,pady=4)
        arr={"on":False,"x":0,"y":0,"mx":0,"my":0}
        def _down(ev): arr.update(on=True,x=ev.x_root,y=ev.y_root,mx=win.winfo_x(),my=win.winfo_y())
        def _move(ev):
            if arr["on"]: win.geometry(f"+{arr['mx']+ev.x_root-arr['x']}+{arr['my']+ev.y_root-arr['y']}")
        def _up(ev):
            arr["on"]=False; salvar_geo()
        for _w in (topo,rot_titulo):
            _w.bind("<ButtonPress-1>",_down); _w.bind("<B1-Motion>",_move)
            _w.bind("<ButtonRelease-1>",_up)
        rot_modo=tk.Label(win,text="",bg="#050b14",fg="#00e5ff",
            font=("Segoe UI",9,"bold"),anchor="w")
        rot_modo.pack(fill="x",padx=10,pady=(6,0))
        rot_tarefas=tk.Label(win,text="",bg="#050b14",fg="#f2ecff",
            font=("Segoe UI",9),anchor="w",justify="left",wraplength=max(220,w-24))
        rot_tarefas.pack(fill="x",padx=10,pady=(2,0))
        rot_ias=tk.Label(win,text="",bg="#02182E",fg="#e8e0ff",
            font=("Segoe UI",9),anchor="nw",justify="left",
            highlightbackground="#762ed0",highlightthickness=1)
        rot_ias.pack(fill="both",expand=True,padx=10,pady=6)
        self._widget_expandido=False
        self._widget_painel=tk.Frame(win,bg="#050b14")
        self._widget_titulo=tk.Label(self._widget_painel,text="",bg="#050b14",fg="#00f5d4",font=("Segoe UI",9,"bold"))
        self._widget_titulo.pack(anchor="w",padx=8)
        self._widget_canvas=tk.Canvas(self._widget_painel,bg="#050b14",height=150,highlightthickness=0)
        self._widget_canvas.pack(fill="x",padx=8,pady=(2,8))
        rodape=tk.Frame(win,bg="#050b14"); rodape.pack(fill="x",padx=10,pady=(0,6))
        tk.Label(rodape,text="Clique: Evoluções · arraste o topo p/ mover",
            bg="#050b14",fg="#8f86b8",font=("Segoe UI",8)).pack(side="left")
        grip=tk.Label(rodape,text="↘",bg="#050b14",fg="#00e5ff",
            font=("Segoe UI",11,"bold"),cursor="sizing")
        grip.pack(side="right")
        tam={"on":False,"x":0,"y":0,"w":w,"h":h}
        def _gdown(ev): tam.update(on=True,x=ev.x_root,y=ev.y_root,w=win.winfo_width(),h=win.winfo_height())
        def _gmove(ev):
            if tam["on"]:
                win.geometry(f"{max(260,tam['w']+ev.x_root-tam['x'])}x{max(200,tam['h']+ev.y_root-tam['y'])}")
        def _gup(ev): tam["on"]=False; salvar_geo()
        grip.bind("<ButtonPress-1>",_gdown); grip.bind("<B1-Motion>",_gmove)
        grip.bind("<ButtonRelease-1>",_gup)
        for alvo in (rot_modo,rot_tarefas,rot_ias):
            alvo.bind("<ButtonRelease-1>",lambda e:self._alternar_widget_expandido())
            alvo.configure(cursor="hand2")
        geo={"timer":None}
        def salvar_geo(_e=None):
            try:
                self.config["widget_kai_x"]=win.winfo_x()
                self.config["widget_kai_y"]=win.winfo_y()
                self.config["widget_kai_largura"]=win.winfo_width()
                self.config["widget_kai_altura"]=win.winfo_height()
                if geo["timer"]: win.after_cancel(geo["timer"])
                geo["timer"]=win.after(700,lambda:salvar_json(ARQ_CONFIG,self.config))
            except Exception: pass
        win.protocol("WM_DELETE_WINDOW",lambda:self.fechar_widget(desativar=True))
        def atualizar():
            try:
                if not win.winfo_exists(): return
            except Exception: return
            try:
                if not self.config.get("evolucoes_ativas",True):
                    rot_modo.configure(text="⏸ Evoluções pausadas (Configurações)")
                else:
                    rot_modo.configure(text="▶ Evoluindo · "+self._modo_horizontal())
                tarefas=_tarefas_pendentes(self.config,3)
                ultima=(self._evolucoes[-1] if getattr(self,"_evolucoes",None) else None)
                linhas=[]
                if ultima:
                    linhas.append("Última: "+str(ultima.get("texto",""))[:70])
                linhas += (["Tarefas:"]+["• "+t for t in tarefas]) if tarefas else ["Sem tarefas pendentes na agenda."]
                rot_tarefas.configure(text="\n".join(linhas),
                    wraplength=max(220,win.winfo_width()-24))
                inicio=int(time.time()//4)%len(IAS_HORIZONTAIS)
                rot_ias.configure(text="\n".join(
                    f"{IAS_HORIZONTAIS[(inicio+k)%len(IAS_HORIZONTAIS)][0]}"
                    f"  {self._pct_horizontal(IAS_HORIZONTAIS[(inicio+k)%len(IAS_HORIZONTAIS)][0]):.1f}%"
                    for k in range(6)))  # texto puro, SEM barras
            except Exception: pass
            try: win.after(1000,atualizar)
            except Exception: pass
        atualizar()
    def abrir_configuracoes(self):
        """V93: Configurações KORVIL/Kai completas e reais no PC.
        Janela normal (título, minimizar/fechar do Windows), auto-save,
        efeito imediato onde já existe função. Index continua único."""
        win=getattr(self,"_config_win",None)
        try:
            if win is not None and win.winfo_exists():
                win.deiconify(); win.lift(); win.focus_set(); return
        except Exception: pass
        tk=self.tk
        win=tk.Toplevel(self.root); self._config_win=win
        win.title("Configurações especiais KORVIL/Kai — V93"); win.configure(bg="#050b14")
        win.geometry("540x680"); win.minsize(420,480)
        win.attributes("-topmost",False)
        def fechar():
            self._config_win=None; self._config_status_rot=None
            try: win.destroy()
            except Exception: pass
        win.protocol("WM_DELETE_WINDOW",fechar)
        tk.Label(win,text="⚙ Configurações KORVIL/Kai",bg="#050b14",fg="#00f5ff",
            font=("Segoe UI",16,"bold")).pack(padx=16,pady=(14,2),anchor="w")
        self._config_status_rot=tk.Label(win,
            text="Tudo salva automaticamente neste PC (%APPDATA%\\KORVIL).",
            bg="#050b14",fg="#00f5d4",font=("Segoe UI",9))
        self._config_status_rot.pack(padx=16,anchor="w")
        corpo=tk.Frame(win,bg="#050b14"); corpo.pack(fill="both",expand=True)
        cv=tk.Canvas(corpo,bg="#050b14",highlightthickness=0)
        barra=tk.Scrollbar(corpo,orient="vertical",command=cv.yview)
        cv.configure(yscrollcommand=barra.set)
        barra.pack(side="right",fill="y"); cv.pack(side="left",fill="both",expand=True)
        dentro=tk.Frame(cv,bg="#050b14")
        janela_cv=cv.create_window((0,0),window=dentro,anchor="nw")
        dentro.bind("<Configure>",lambda e:cv.configure(scrollregion=cv.bbox("all")))
        cv.bind("<Configure>",lambda e:cv.itemconfigure(janela_cv,width=e.width))
        cv.bind_all("<MouseWheel>",
            lambda e:cv.yview_scroll(int(-e.delta/120) or (1 if e.delta<0 else -1),"units")
            if win.winfo_exists() and str(e.widget).startswith(str(win)) else None)
        self._config_vars={}
        def secao(texto):
            tk.Label(dentro,text=texto,bg="#050b14",fg="#b79cff",
                font=("Segoe UI",11,"bold")).pack(padx=16,pady=(14,4),anchor="w")
        def toggle(chave,rotulo,padrao,aplicar):
            var=tk.BooleanVar(value=bool(self.config.get(chave,padrao)))
            self._config_vars[chave]=var
            def comando():
                valor=bool(var.get())
                try: aplicar(valor)
                except Exception: pass
                self.config[chave]=valor
                self._config_salvar(chave,valor)
            tk.Checkbutton(dentro,text=rotulo,variable=var,command=comando,
                bg="#03263F",fg="#e0fbff",selectcolor="#762ed0",
                activebackground="#03263F",activeforeground="#ffffff",
                font=("Segoe UI",11),anchor="w",padx=10,pady=7).pack(
                fill="x",padx=16,pady=2)
            return var
        def botao(rotulo,cmd,cor="#1a0533"):
            tk.Button(dentro,text=rotulo,command=cmd,bg=cor,fg="#e8e0ff",
                relief="flat",font=("Segoe UI",11),pady=9).pack(
                fill="x",padx=16,pady=3)
        secao("Configurações especiais — Kai no PC")
        toggle("modo_computador_v75","Modo computador (chat/bordas/voz/espelho)",True,
            lambda v: self.alternar_modo_computador()
                if bool(self.config.get("modo_computador_v75",True))!=v else None)
        toggle("funcao_nativa","Função nativa KORVIL (bordas/menu)",True,
            lambda v:self.alternar_funcao_nativa(v))
        toggle("bordas_neon","Bordas neon",True,self._aplicar_bordas_neon)
        toggle("barra_topo","Barrinha animada de cima (desativada por padrão)",False,
            lambda v: self.alternar_barrinha_topo()
                if bool(self.config.get("barra_topo",False))!=v else None)
        toggle("voz_ligada","Voz do Kai (chamar: Kai)",True,
            lambda v: self.alternar_voz()
                if bool(self.config.get("voz_ligada",True))!=v else None)
        toggle("widget_kai_ativado","K-A.I — Evoluções (widget superior direito)",True,
            lambda v:self.definir_widget(v))
        secao("Evolução, atualização e sincronização")
        toggle("evolucoes_ativas","Evoluções (3 min / hora cheia)",True,
            lambda v:None)
        toggle("atualizacao_automatica","Atualização automática por cima",True,
            lambda v:self._iniciar_sync_se_ligado() if v else None)
        toggle("sincronizar_celular_pc","Sincronizar celular ↔ PC",True,
            lambda v:None)
        toggle("espelho_wifi_automatico",
            "Espelho Wi-Fi automático (se CEL selecionado)",False,
            lambda v:self.abrir_cel_espelhado()
                if v and self.config.get("espelho_modo_v90","pc")=="cel" else None)
        toggle("iniciar_com_windows","Iniciar com o Windows",True,
            self._aplicar_iniciar_windows)
        secao("CEL / PC")
        linha=tk.Frame(dentro,bg="#050b14"); linha.pack(fill="x",padx=16,pady=2)
        cel_rot=tk.Label(dentro,text="",bg="#050b14",fg="#00f5d4",font=("Segoe UI",10))
        def atualizar_celpc():
            modo=self.config.get("espelho_modo_v90","pc")
            cel_rot.configure(text="Selecionado: "
                +("📱 CEL — celular espelhado (senha só na 1ª vez)" if modo=="cel"
                  else "💻 PC — computador original"))
        tk.Button(linha,text="💻 PC — original",
            command=lambda:(self.voltar_pc_original(),atualizar_celpc()),
            bg="#063b3b",fg="#00f5d4",relief="flat",pady=9).pack(
            side="left",fill="x",expand=True,padx=(0,4))
        tk.Button(linha,text="📱 CEL — celular espelhado",
            command=lambda:(self.abrir_cel_espelhado(),atualizar_celpc()),
            bg="#762ed0",fg="white",relief="flat",pady=9).pack(
            side="left",fill="x",expand=True)
        cel_rot.pack(padx=16,anchor="w"); atualizar_celpc()
        secao("Contato para pedidos (só neste aparelho)")
        tk.Label(dentro,text="Fica só neste PC. Nunca entra na fila de sincronização.",
            bg="#050b14",fg="#8f86b8",font=("Segoe UI",9)).pack(padx=16,anchor="w")
        contato=self.config.get("contato_pedidos") or {}
        entradas={}
        for campo,rotulo in (("nome","Nome"),("telefone","Telefone/WhatsApp"),
                             ("email","E-mail")):
            tk.Label(dentro,text=rotulo,bg="#050b14",fg="#e0fbff",
                font=("Segoe UI",10)).pack(padx=16,pady=(6,0),anchor="w")
            ent=tk.Entry(dentro,bg="#150330",fg="#ffffff",
                insertbackground="#00f5d4",relief="flat",font=("Segoe UI",11))
            ent.insert(0,str(contato.get(campo,"")))
            ent.pack(fill="x",padx=16,ipady=5); entradas[campo]=ent
        timer={"id":None}
        def salvar_contato(_e=None):
            self.config["contato_pedidos"]={c:entradas[c].get().strip()
                for c in entradas}
            salvar_json(ARQ_CONFIG,self.config)  # só local, sem fila
            rot=getattr(self,"_config_status_rot",None)
            if rot is not None:
                try: rot.configure(text=f"✅ Contato salvo só neste aparelho às {datetime.now():%H:%M:%S}")
                except Exception: pass
        def agendar_contato(_e=None):
            if timer["id"]:
                try: win.after_cancel(timer["id"])
                except Exception: pass
            timer["id"]=win.after(700,salvar_contato)
        for ent in entradas.values():
            ent.bind("<KeyRelease>",agendar_contato)
            ent.bind("<FocusOut>",salvar_contato)
        secao("Acessos")
        botao("⟳ Atualizar agora (puxa do repositório, por cima)",lambda:self.checar_atualizacao(manual=True),"#063b3b")
        botao("🔑 Chaves — caixa única (todas de uma vez)",self.abrir_caixa_chaves,"#762ed0")
        botao("⚡ Abrir index KORVIL (único, igual celular)",self.abrir_janela_app)
        botao("🧩 Abrir K-A.I — Evoluções agora",lambda:self.definir_widget(True))
        botao("📌 Criar atalhos na Área de Trabalho (Evoluções + Configurações)",
            self.criar_atalhos_widget_config)
        botao("⬇ Baixar arquivo completo",self.baixar_completo)
        botao("⧉ Copiar código completo",self.copiar_codigo)
        botao("✕ Fechar configurações",fechar,"#062A44")
        tk.Label(dentro,text="Kai não mexe sozinho: só executa quando você mandar. "
            "Espelho automático só liga se você ativar aqui.",
            bg="#050b14",fg="#8f86b8",font=("Segoe UI",9),wraplength=480,
            justify="left").pack(padx=16,pady=(10,16),anchor="w")
        win.lift(); win.focus_set()
    def criar_atalhos_widget_config(self):
        """Cria os atalhos sem travar a tela (PowerShell em thread)."""
        def faz():
            criados=criar_atalhos_desktop_v90()
            msg=("📌 Atalhos criados na Área de Trabalho: K-A.I — Evoluções + "
                 "Configurações KORVIL." if len(criados)==2 else
                 "📌 Atalhos: "+(", ".join(criados) if criados else
                 "não criou agora (só no Windows; confere a Área de Trabalho)."))
            try: self.root.after(0,lambda:self.responder(msg))
            except Exception: pass
        threading.Thread(target=faz,daemon=True).start()
    def _v45_init(self):
        if getattr(self,"_v45_iniciado",False): return
        self._v45_iniciado=True
        if not getattr(self,"_linhas",None):
            self._menus={}; self._setas={}; self._linhas=[]; self._menu_aberto=None; self._menu_timer=None
        if isinstance(self.config.get("evolucoes"),list): self._evolucoes=self.config["evolucoes"]
        # v47: SEM barra superior sobre abas/janelas. So linhas externas.
        if self.config.get("funcao_nativa",True) and self.config.get("bordas_neon",True): self._criar_bordas()
        self._online_v60=False; self._vigia_horizontal()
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
        return  # v50: barra/menu de cima REMOVIDO (nao cobre abas, nao duplica)
    def _criar_bordas(self):
        # Bordas neon azuis SO com o aplicativo aberto; fechar
        # tudo no X do chat destroi as bordas junto.
        if self.config.get("kai_fechado_no_x",False): return
        if getattr(self,"_linhas",None): return  # nunca duplicar
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        # v47: so linhas de 2px nas extremidades, clique atravessa.
        # NENHUMA barra/setinha em cima: area das abas do navegador livre.
        # V73: barrinha de cima DESATIVADA por padrao; so entra se ativar
        # Bordas neon azuis TODOS os lados; cima so linha (sem setinha
        # sobre as abas). Seta de baixo ▲ acima da barra de tarefas
        # (area util do Windows), nunca embaixo dela.
        specs={"baixo":(sw,3,0,sh-3,"▲"),"esquerda":(3,sh,0,0,"▶"),"direita":(3,sh,sw-3,0,"◀"),"cima":(sw,3,0,0,"▼")}
        _fundo=sh
        if IS_WINDOWS:
            try:
                import ctypes
                class _R(ctypes.Structure): _fields_=[("l",ctypes.c_long),("t",ctypes.c_long),("r",ctypes.c_long),("b",ctypes.c_long)]
                _r=_R()
                if ctypes.windll.user32.SystemParametersInfoW(0x0030,0,ctypes.byref(_r),0) and _r.b>0:
                    _fundo=min(sh,_r.b)
            except Exception: pass
        self._fundo_util=_fundo
        for lado,(w,h,x,y,seta) in specs.items():
            strip=self._janela(w,h,x,y); strip.configure(bg="#00aaff")  # azul neon; self._clique_atravessa(strip); self._linhas.append(strip)
            if seta is None: continue  # cima: so a linha, sem setinha sobre as abas
            if lado in ("baixo","cima"): aw,ah,bx,by=36,18,sw//2-18,(max(0,getattr(self,"_fundo_util",sh)-18) if lado=="baixo" else 0)
            else: aw,ah,bx,by=18,36,(0 if lado=="esquerda" else sw-18),sh//2-18
            win=self._janela(aw,ah,bx,by); b=self.tk.Button(win,text=seta,command=lambda l=lado:self._toggle_menu(l),bg="#021a2a",fg="#00f5ff",relief="flat",font=("Segoe UI",9,"bold"),bd=0,padx=0,pady=0)
            b.pack(fill="both",expand=True); self._setas[lado]=(win,b,seta)
    def _toggle_menu(self,lado):
        if self._menu_aberto==lado: self._fechar_menu(); return
        self._fechar_menu(); self._menu_aberto=lado
        win,b,seta=self._setas[lado]; b.configure(text="✕",fg="#ffffff",bg="#762ed0")
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        w,h,x,y={"cima":(min(560,sw-20),300,(sw-min(560,sw-20))//2,46),"baixo":(min(560,sw-20),260,(sw-min(560,sw-20))//2,sh-284),"esquerda":(300,min(520,sh-80),22,(sh-min(520,sh-80))//2),"direita":(300,min(520,sh-80),sw-322,(sh-min(520,sh-80))//2)}[lado]
        m=self._janela(w,h,x,y); m.attributes("-alpha",1.0); m.configure(bg="#02182E", # v52 menu opaco unico
            highlightbackground="#00e5ff",highlightthickness=2)
        self._menus[lado]=m
        topo=self.tk.Frame(m,bg="#03263F",cursor="fleur"); topo.pack(fill="x")
        self.tk.Label(topo,text=f"⬢ KORVIL · {lado.upper()}",bg="#03263F",fg="#00f5ff",font=("Segoe UI",11,"bold")).pack(side="left",padx=8,pady=6)
        self.tk.Button(topo,text="✕ Fechar",command=self._fechar_menu,bg="#762ed0",fg="white",relief="flat").pack(side="right",padx=6)
        itens=([("▶ Index KORVIL na tela",self.abrir_janela_app)] if lado=="esquerda" else [])+[(("✅ Função nativa: LIGADA (tocar desliga)" if self.config.get("funcao_nativa",True) else "○ Função nativa: DESLIGADA (tocar liga)"),lambda:self.alternar_funcao_nativa()),("⚙ Configuração da função nativa",self.abrir_config_funcao_nativa),(("✅ Barrinha animada de cima: ATIVADA (tocar desativa)" if self.config.get("barra_topo",False) else "○ Barrinha animada de cima: DESATIVADA (tocar ativa)"),lambda:self.alternar_barrinha_topo()),("💬 Chat KORVIL",self.abrir_chat),("⚡ Abrir index KORVIL",self.abrir_janela_app),("💻 PC — original",self.voltar_pc_original),("📱 CEL — celular espelhado",self.abrir_cel_espelhado),("🔑 Chaves — caixa única",self.abrir_caixa_chaves),("📈 Evoluções (3min/hora)",self.abrir_evolucoes),("🧩 K-A.I — Evoluções",lambda:self.definir_widget(not self.config.get("widget_kai_ativado",False))),("⚙ Configurações KORVIL/Kai",self.abrir_configuracoes),("⬇ Baixar arquivo completo",self.baixar_completo),("⧉ Copiar código completo",self.copiar_codigo),("⟳ Atualizar",lambda:self.checar_atualizacao(manual=True))]
        # v53: octaedros turquesa/ciano animados no painel
        cv=self.tk.Canvas(m,height=38,bg="#02182E",highlightthickness=0); cv.pack(fill="x",padx=8)
        def _oct(i=[0]):
            if not cv.winfo_exists(): return
            cv.delete("all"); import math; t=i[0]*0.18; i[0]+=1
            for k in range(5):
                cx=(k+0.5)*w/5; cy=19; r=15
                pts=[]
                for j in range(4):
                    a=t+k+j*math.pi/2; pts.append((cx+math.cos(a)*r,cy+math.sin(a)*r*0.34))
                for px,py in pts:
                    cv.create_line(cx,cy-r,px,py,fill="#00e5ff",width=2)
                    cv.create_line(cx,cy+r,px,py,fill="#00f5d4",width=2)
                for j in range(4):
                    x1,y1=pts[j]; x2,y2=pts[(j+1)%4]; cv.create_line(x1,y1,x2,y2,fill="#00e5ff",width=1)
            m.after(140,_oct)
        _oct()
        for rot,cmd in itens:
            self.tk.Button(m,text=rot,command=lambda c=cmd:(self._fechar_menu(),c()),bg="#003B4D",fg="#e0fbff",relief="flat",anchor="w",highlightbackground="#00e5ff",highlightthickness=1,padx=10,pady=6).pack(fill="x",padx=8,pady=2)
        m.bind("<Escape>",lambda e:self._fechar_menu()); m.focus_set()
        # v50: animacao real - menu desliza da borda (cima/baixo/lado)
        dx0,dy0={"cima":(0,-h),"baixo":(0,h),"esquerda":(-w,0),"direita":(w,0)}[lado]
        passos=12
        def desliza(i=0):
            if not m.winfo_exists(): return
            t=(i+1)/passos; e=1-(1-t)**3
            m.geometry(f"{w}x{h}+{int(x+dx0*(1-e))}+{int(y+dy0*(1-e))}")
            if i+1<passos: m.after(16,lambda:desliza(i+1))
        desliza()
        # v50: arrastar o menu pelo topo p/ cima/baixo; soltou longe da
        # posicao p/ a borda = fecha deslizando, senao volta deslizando
        arr={"x":0,"y":0,"mx":x,"my":y,"on":False}
        def _down(e): arr.update(x=e.x_root,y=e.y_root,mx=m.winfo_x(),my=m.winfo_y(),on=True)
        def _move(e):
            if arr["on"]: m.geometry(f"+{arr['mx']+e.x_root-arr['x']}+{arr['my']+e.y_root-arr['y']}")
        def _up(e):
            if not arr["on"]: return
            arr["on"]=False; cx,cy=m.winfo_x(),m.winfo_y()
            longe=(lado=="baixo" and cy>y+80) or (lado=="cima" and cy<y-80) or (lado=="esquerda" and cx<x-80) or (lado=="direita" and cx>x+80)
            if longe: self._fechar_menu(); return
            def volta(i=0):
                if not m.winfo_exists(): return
                t=(i+1)/10; ee=1-(1-t)**3
                m.geometry(f"+{int(cx+(x-cx)*ee)}+{int(cy+(y-cy)*ee)}")
                if i+1<10: m.after(16,lambda:volta(i+1))
            volta()
        for wdg in (topo,):
            wdg.bind("<ButtonPress-1>",_down); wdg.bind("<B1-Motion>",_move); wdg.bind("<ButtonRelease-1>",_up)
        def _fora(e,m=m,lado=lado):
            w=e.widget
            while w is not None:
                if w is m or (lado in self._setas and w is self._setas[lado][1]): return
                w=getattr(w,"master",None)
            self._fechar_menu()
        self._fora_id=self.root.bind_all("<Button-1>",_fora,add="+")
        # v64: menu nao sai sozinho (sem timeout); so fecha por acao dele
        self._menu_timer=None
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
            if not self.chat_aberto and not getattr(self,"_index_aberto",False) and not self.config.get("kai_fechado_no_x",False) and not self.config.get("kai_icone_fechado",False):
                self.root.deiconify(); self.root.attributes("-topmost",True); self.root.lift()
            agora=datetime.now(); pct,carreg=self._bateria()
            prox3=180-(agora.minute%3)*60-agora.second; proxh=3600-agora.minute*60-agora.second
            bat=f"⚡{pct}%" if pct is not None else "🔋--%"
            if carreg: bat+=" carregando"
            getattr(self,"_app_status",None) and self._app_status.configure(text=f"{agora:%H:%M}  {bat}  evolução 3min em {prox3//60}:{prox3%60:02d}")
            if agora.second==0 and agora.minute%3==0 and self.config.get("evolucoes_ativas",True):
                reg={"quando":agora.isoformat(timespec="seconds"),"texto":"Avanço de 3 minutos registrado" if agora.minute else "Evolução da hora cheia concluída"}
                if not self._evolucoes or self._evolucoes[-1].get("quando")!=reg["quando"]:
                    self._evolucoes=(self._evolucoes+[reg])[-200:]; self.config["evolucoes"]=self._evolucoes; salvar_json(ARQ_CONFIG,self.config)
        except Exception: pass
        self.root.after(1000,self._tick_v45)
    # ----- v60 motor horizontal -----
    def _estado_horizontal(self):
        est=self.config.get("evolucao_horizontal_v60")
        if not isinstance(est,dict): est={}
        self.config["evolucao_horizontal_v60"]=est
        return est
    def _pct_horizontal(self,nome):
        item=self._estado_horizontal().get(nome) or {}
        passos=item.get("passos",0)
        ultimo=self.config.get("evolucao_ultimo_avanco",0)
        intervalo=self.config.get("evolucao_intervalo_s",180)
        fracao=min(1.0,max(0.0,(time.time()-ultimo)/intervalo)) if ultimo else 0
        return min(99.9,(passos+fracao)*100.0/PASSOS_NIVEL)
    def _modo_horizontal(self):
        if not getattr(self,"_online_v60",False): return "offline local"
        return self.config.get("evolucao_modo_atual","online + offline (acelerado)")
    def _linha_horizontal(self):
        inicio=int(time.time()//4)%len(IAS_HORIZONTAIS)
        partes=[f"{IAS_HORIZONTAIS[(inicio+k)%len(IAS_HORIZONTAIS)][0]} {self._pct_horizontal(IAS_HORIZONTAIS[(inicio+k)%len(IAS_HORIZONTAIS)][0]):.1f}%" for k in range(3)]
        return "▶ "+self._modo_horizontal()+" · "+"  →  ".join(partes)+"  →  ..."
    def _avancar_todas_horizontal(self,online,apis_ok,motivo):
        est=self._estado_horizontal()
        for nome,funcao,cor in IAS_HORIZONTAIS:
            item=est.get(nome) or {}
            passos=item.get("passos",0)+1; nivel=item.get("nivel",1)
            if passos>=PASSOS_NIVEL: passos=0; nivel+=1
            est[nome]={"passos":passos,"nivel":nivel,"ciclos":item.get("ciclos",0)+1,
                       "modo":("online+APIs+offline" if apis_ok else "online+offline") if online else "offline local",
                       "quando":datetime.now().isoformat(timespec="seconds")}
        self.config["evolucao_ultimo_avanco"]=time.time()
        self.config["evolucao_intervalo_s"]=60 if online else 180
        self.config["evolucao_modo_atual"]=("online + APIs + offline (acelerado)" if apis_ok else "online + offline (acelerado)") if online else "offline local"
        salvar_json(ARQ_CONFIG,self.config)

    def _ciclo_konector(self,online,apis_ok):
        # K-O.D escreve -> K-B.D pares -> K-TP treina -> ALFA guarda
        try:
            modo=("online+APIs+offline" if apis_ok else "online+offline") if online else "offline local"
            est=self._estado_horizontal(); pares=self.config.get("konector_pares_kbd") or []
            for nome,funcao,cor in IAS_HORIZONTAIS:
                nivel=(est.get(nome) or {}).get("nivel",1)
                pares.append({"pergunta":f"o que o {nome} evolui?","resposta":f"{funcao} (nivel {nivel})","dono":nome})
            self.config["konector_pares_kbd"]=pares[-300:]
            self.config["konector_treinos_ktp"]=self.config.get("konector_treinos_ktp",0)+1
            memoria=self.config.get("alfa_memoria") or []
            memoria.append({"quando":datetime.now().isoformat(timespec="seconds"),"modo":modo,"kod":f"kod evolucao ciclo {modo} -> kbd logica -> ktp treina -> alfa guarda","pares":len(self.config["konector_pares_kbd"])})
            self.config["alfa_memoria"]=memoria[-200:]
            self.config["alfa_mentalidade"]="um dono por funcao; sem duplicar; offline evolui sempre; online+APIs acelera junto; Kai puxa a ferramenta do dono certo; nao mexer nos index"
            self.config["konector_ligacoes"]=[f"{k} -> {v}" for k,v in FERRAMENTAS_KONEKTOR.items()]
        except Exception: pass

    def _ciclo_treinador_ktp(self,online,apis_ok):
        # v62 treinador K-TP local do cerebro do Alfa: logicas,
        # imagens (assinatura/hash, sem guardar foto) e combinacoes;
        # reconhecer existentes por hash: reforca, nunca duplica.
        try:
            import hashlib as _h
            banco=self.config.get("treinador_ktp_banco") or []
            indice={i.get("hash"):i for i in banco if isinstance(i,dict)}
            novos=reconhecidos=0
            def registrar(tipo,conteudo):
                nonlocal novos,reconhecidos
                chave=_h.sha256(f"{tipo}|{conteudo}".encode()).hexdigest()[:16]
                if chave in indice:
                    indice[chave]["reforcos"]=indice[chave].get("reforcos",0)+1; reconhecidos+=1
                else:
                    item={"hash":chave,"tipo":tipo,"conteudo":conteudo,"reforcos":0}
                    banco.append(item); indice[chave]=item; novos+=1
            donos=set()
            for par in self.config.get("konector_pares_kbd") or []:
                dono=par.get("dono")
                if not dono or dono in donos: continue
                donos.add(dono)
                registrar("logica",f"kod se pedido de {dono} entao kai puxa ferramenta do {dono} e responde: {par.get('resposta','')}")
            # imagens existentes do proprio programa: assinatura por hash
            import os as _os
            pasta=_os.path.dirname(_os.path.abspath(__file__))
            for nome in ("korvil.png","korvil-bola.png","korvil.ico"):
                caminho=_os.path.join(pasta,nome)
                if _os.path.exists(caminho):
                    with open(caminho,"rb") as f: dados=f.read()
                    registrar("imagem","assinatura visual "+nome+" "+_h.sha256(dados).hexdigest()[:16])
            itens=list(FERRAMENTAS_KONEKTOR.items())
            base=int(time.time()//180)%len(itens)
            for k in range(6):
                a=itens[(base+k*3)%len(itens)]; b=itens[(base+k*3+7)%len(itens)]
                if a[1]==b[1]: continue
                registrar("combinacao",f"kod combinar {a[0]} do {a[1]} + {b[0]} do {b[1]} -> kai executa junto, um dono por funcao")
            self.config["treinador_ktp_banco"]=banco[-600:]
            self.config["treinador_ktp_ciclos"]=self.config.get("treinador_ktp_ciclos",0)+1
            self.config["treinador_ktp_novos_ultimo"]=novos
            self.config["treinador_ktp_reconhecidos_ultimo"]=reconhecidos
        except Exception: pass
    def _usar_todas_apis_paralelo(self):
        chaves={k:v for k,v in self.config.get("chaves",{}).items() if v and k in ("GROQ_API_KEY","OPENAI_API_KEY","GEMINI_API_KEY")}
        if not chaves: return 0
        resultados={}
        def chamar(nome,chave,grupo):
            prompt=f"Em pt-BR, UMA frase curta e concreta: melhoria para evoluir agora estas partes do sistema KORVIL: {grupo}."
            try:
                if nome=="GEMINI_API_KEY":
                    modelo=self.config.get("modelo_gemini","gemini-2.0-flash")
                    corpo=json.dumps({"contents":[{"parts":[{"text":prompt}]}]}).encode()
                    req=urllib.request.Request(f"https://generativelanguage.googleapis.com/v1beta/models/{modelo}:generateContent",data=corpo,headers={"Content-Type":"application/json","x-goog-api-key":chave})
                    with urllib.request.urlopen(req,timeout=15) as r: dados=json.loads(r.read().decode())
                    resultados[nome]=dados["candidates"][0]["content"]["parts"][0]["text"].strip()
                else:
                    url,modelo=(("https://api.groq.com/openai/v1/chat/completions",self.config.get("modelo_groq","llama-3.3-70b-versatile")) if nome=="GROQ_API_KEY" else ("https://api.openai.com/v1/chat/completions",self.config.get("modelo_openai","gpt-4o-mini")))
                    corpo=json.dumps({"model":modelo,"messages":[{"role":"user","content":prompt}]}).encode()
                    req=urllib.request.Request(url,data=corpo,headers={"Content-Type":"application/json","Authorization":"Bearer "+chave})
                    with urllib.request.urlopen(req,timeout=15) as r: dados=json.loads(r.read().decode())
                    resultados[nome]=dados["choices"][0]["message"]["content"].strip()
            except Exception:
                pass
        nomes=list(chaves)
        fios=[]
        for i,nome in enumerate(nomes):
            grupo=", ".join(f"{n} ({f})" for j,(n,f,c) in enumerate(IAS_HORIZONTAIS) if j%len(nomes)==i)
            t=threading.Thread(target=chamar,args=(nome,chaves[nome],grupo),daemon=True); t.start(); fios.append(t)
        for t in fios: t.join(timeout=20)
        for nome,texto in resultados.items():
            if texto:
                self.config["evolucao_api_"+nome]=texto[:140]
                self._evolucoes=(self._evolucoes+[{"quando":datetime.now().isoformat(timespec="seconds"),"texto":f"Evolucao com API {nome}: {texto[:120]}"}])[-200:]
        self.config["evolucoes"]=self._evolucoes
        return len([t for t in resultados.values() if t])
    def _ciclo_horizontal(self,motivo):
        online=_online_agora(); self._online_v60=online
        apis_ok=0
        if online:
            ultima=self.config.get("evolucao_ultima_api",0)
            if time.time()-ultima>=900 or "reconhecido" in motivo or "inicio" in motivo:
                apis_ok=self._usar_todas_apis_paralelo()
                self.config["evolucao_ultima_api"]=time.time()
        self._avancar_todas_horizontal(online,apis_ok,motivo)
        self._ciclo_konector(online,apis_ok)
        self._ciclo_treinador_ktp(online,apis_ok)
        reg={"quando":datetime.now().isoformat(timespec="seconds"),
             "texto":("Evolucao acelerada online"+(f" com {apis_ok} API(s) em paralelo + offline" if apis_ok else " + offline")+": todas as IAs avancaram juntas") if online else "Evolucao offline interna: todas as IAs avancaram juntas, cada uma na sua funcao"}
        self._evolucoes=(self._evolucoes+[reg])[-200:]; self.config["evolucoes"]=self._evolucoes
        salvar_json(ARQ_CONFIG,self.config)
    def _vigia_horizontal(self):
        # reconhece Wi-Fi/internet ligando e acelera na hora; senao
        # offline 3min / online 1min, sempre todas juntas
        def rodar():
            estava=_online_agora(); self._online_v60=estava
            if self.config.get("evolucoes_ativas",True):
                try: self._ciclo_horizontal("inicio")
                except Exception: pass
            while True:
                time.sleep(20)
                try:
                    agora=_online_agora(); self._online_v60=agora
                    if not self.config.get("evolucoes_ativas",True):
                        estava=agora; continue
                    if agora and not estava:
                        self._ciclo_horizontal("wifi/internet reconhecido")
                    elif time.time()-self.config.get("evolucao_ultimo_avanco",0)>=(60 if agora else 180):
                        self._ciclo_horizontal("online" if agora else "offline")
                    estava=agora
                except Exception: pass
        threading.Thread(target=rodar,daemon=True).start()
    def _alternar_widget_expandido(self, forcar=None):
        win=getattr(self,"_widget_win",None)
        if win is None: return
        expandir=(not getattr(self,"_widget_expandido",False)) if forcar is None else bool(forcar)
        self._widget_expandido=expandir
        try:
            x,y=win.winfo_x(),win.winfo_y(); w=win.winfo_width()
            if expandir:
                self._widget_painel.pack(fill="x")
                win.geometry(f"{w}x{win.winfo_height()+205}+{x}+{y}")
                self._desenhar_widget_expandido()
            else:
                self._widget_painel.pack_forget()
                win.geometry(f"{w}x{max(120,win.winfo_height()-205)}+{x}+{y}")
        except Exception: pass
    def _desenhar_widget_expandido(self):
        # Painel completo DENTRO do widget: tarefas em cima (rot_tarefas)
        # e IAs em tempo real passando pro lado, uma coisa so.
        if not getattr(self,"_widget_expandido",False): return
        cv=getattr(self,"_widget_canvas",None); win=getattr(self,"_widget_win",None)
        if cv is None or win is None or not win.winfo_exists(): return
        try:
            self._widget_titulo.configure(text="Todas evoluindo juntas · "+self._modo_horizontal())
            cv.delete("all"); larg=max(300,cv.winfo_width()); passo=104
            desloc=int(time.time()*28)%(passo*len(IAS_HORIZONTAIS))
            for i,(nome,cor) in enumerate(IAS_HORIZONTAIS*2):
                x=i*passo-desloc
                if x<-passo or x>larg: continue
                pct=self._pct_horizontal(nome); nivel=(self._estado_horizontal().get(nome) or {}).get("nivel",1)
                cv.create_rectangle(x+4,10,x+passo-6,140,fill="#0b1226",outline=cor,width=2)
                cv.create_text(x+passo//2-2,34,text=nome,fill="#ffffff",font=("Segoe UI",9,"bold"),width=passo-14)
                cv.create_text(x+passo//2-2,72,text=f"{pct:.1f}%",fill=cor,font=("Segoe UI",13,"bold"))
                cv.create_text(x+passo//2-2,102,text=f"Nivel {nivel}",fill="#8f86b8",font=("Segoe UI",8))
                cv.create_rectangle(x+12,118,x+passo-14,126,fill="#1a0533",outline="")
                cv.create_rectangle(x+12,118,x+12+(passo-26)*pct/100,126,fill=cor,outline="")
            win.after(120,self._desenhar_widget_expandido)
        except Exception: pass
    def abrir_evolucoes(self):
        # V93: expande o proprio widget (sem segunda pagina/janela).
        self.definir_widget(True)
        self.root.after(60,lambda:self._alternar_widget_expandido(forcar=True))
    def _confirmar_chaves_grande(self,nomes,ok=True,inativas=None):
        # v46: confirmacao GRANDE na tela, so nomes (nunca valores)
        win=self.tk.Toplevel(self.root); win.title("KORVIL — chaves"); win.attributes("-topmost",True)
        win.configure(bg="#050b14"); win.geometry("560x340"); win.lift(); win.focus_force()
        cor="#00e5ff" if ok else "#ff5252"
        self.tk.Label(win,text="✅ Chaves salvas e ativas!" if ok else "⚠️ Não reconheci as chaves",
            bg="#050b14",fg=cor,font=("Segoe UI",20,"bold"),wraplength=500).pack(padx=18,pady=(24,10))
        corpo=("✅ Ativas juntas neste PC:\n"+"\n".join("• "+n for n in nomes)+(("\n\n○ Inativas:\n"+"\n".join("• "+n for n in inativas)) if inativas else "")+"\n\nValores não mostrados.") if ok else "Cola com nome, ex.: GROQ_API_KEY=valor\nou a chave solta (gsk_..., sk-..., AIza...).\nNada foi salvo."
        self.tk.Label(win,text=corpo,bg="#050b14",fg="white",font=("Segoe UI",14),wraplength=500,justify="center").pack(padx=18,pady=8)
        self.tk.Button(win,text="✅ Entendi",command=win.destroy,bg="#762ed0",fg="white",relief="flat",font=("Segoe UI",14,"bold"),pady=12).pack(fill="x",padx=24,pady=16)
        win.bind("<Escape>",lambda e:win.destroy())
    def abrir_caixa_chaves(self):
        win=self.tk.Toplevel(self.root); win.title("KORVIL — Colar chaves"); win.attributes("-topmost",True); win.configure(bg="#07001a"); win.geometry("560x520")
        self.tk.Label(win,text="Cole TODAS as chaves de uma vez (com nomes). Ficam só neste PC.",bg="#03263F",fg="#00f5ff",font=("Segoe UI",11,"bold"),wraplength=520).pack(padx=10,pady=8)
        _at,_in=status_chaves(self.config.get("chaves",{}))
        self.tk.Label(win,text="✅ Ativas: "+(", ".join(_at) or "nenhuma")+"\n○ Inativas: "+", ".join(_in),bg="#03263F",fg="#00f5ff",font=("Segoe UI",10,"bold"),wraplength=520,justify="left").pack(padx=10,pady=(0,6),anchor="w")
        txt=self.tk.Text(win,height=12,bg="#150330",fg="white",insertbackground="#00f5d4"); txt.pack(fill="both",expand=True,padx=10)
        def salvar():
            achadas=analisar_chaves(txt.get("1.0","end"))
            if not achadas: self._confirmar_chaves_grande([],ok=False); return
            ch=self.config.get("chaves",{}); ch.update(achadas); self.config["chaves"]=ch
            cofre_salvar(ch); salvar_json(ARQ_CONFIG,self.config)  # automatico, cofre p/ sempre
            _at,_in=status_chaves(ch)
            txt.delete("1.0","end"); win.destroy(); self._atualizar_botao_apis(); self._confirmar_chaves_grande(_at,inativas=_in)
            self.responder("🔑 Chaves salvas e ativas juntas neste PC: "+", ".join(_at)+". Inativas: "+", ".join(_in)+". (valores não mostrados)")
        self.tk.Button(win,text="🔑 Salvar e ativar todas",command=salvar,bg="#762ed0",fg="white",relief="flat",font=("Segoe UI",14,"bold"),pady=14).pack(fill="x",padx=10,pady=8)
        linha2=self.tk.Frame(win,bg="#03263F"); linha2.pack(fill="x",padx=10,pady=(0,8))
        def exportar():
            from tkinter import simpledialog,filedialog
            senha=simpledialog.askstring("KORVIL","Senha do backup do cofre (só você sabe):",show="*",parent=win)
            if not senha: return
            texto=cofre_exportar_backup(self.config.get("chaves",{}),senha)
            if not texto: self._confirmar_chaves_grande([],ok=False); return
            caminho=filedialog.asksaveasfilename(parent=win,title="Guardar backup cifrado do cofre",defaultextension=".json",initialfile="korvil-cofre-backup.json")
            if caminho:
                Path(caminho).write_text(texto,encoding="utf-8")
                self.responder("🔐 Backup cifrado do cofre guardado onde você escolheu. Nunca nuvem pública/GitHub.")
        def importar():
            from tkinter import simpledialog,filedialog
            caminho=filedialog.askopenfilename(parent=win,title="Importar backup cifrado do cofre")
            if not caminho: return
            senha=simpledialog.askstring("KORVIL","Senha do backup do cofre:",show="*",parent=win)
            if not senha: return
            novas=cofre_importar_backup(Path(caminho).read_text(encoding="utf-8"),senha)
            if not novas: self._confirmar_chaves_grande([],ok=False); return
            ch=self.config.get("chaves",{}); ch.update(novas); self.config["chaves"]=ch
            cofre_salvar(ch); salvar_json(ARQ_CONFIG,self.config); win.destroy(); self._atualizar_botao_apis()
            self._confirmar_chaves_grande(status_chaves(ch)[0],inativas=status_chaves(ch)[1])
        self.tk.Button(linha2,text="🔐 Exportar backup cifrado",command=exportar,bg="#062A44",fg="white",relief="flat",pady=10).pack(side="left",fill="x",expand=True,padx=(0,4))
        self.tk.Button(linha2,text="🔓 Importar backup",command=importar,bg="#062A44",fg="white",relief="flat",pady=10).pack(side="left",fill="x",expand=True)
    def abrir_torre_k(self):
        # v50: Torre/animacao SO a do index igual ao celular, sem desenho duplicado PC
        self.abrir_janela_app()

    def _sincronizar_automatico(self):
        """Auto-update pelo setup: confere versoes/atualizacao.json
        ao abrir e a cada 30 min (celular e PC juntos, mesma
        versao). So troca pelo pacote PC indicado no manifesto,
        por cima, sem desinstalar e sem baixar solto, preservando
        config/cofre/conversa (APPDATA/KORVIL, fora do programa)."""
        self._sync_thread_on=True
        while True:
            try:
                if self.config.get("atualizacao_automatica",True):
                    self.checar_atualizacao(manual=False)
            except Exception:
                pass
            time.sleep(1800)

    def sair(self):
        # Fechar o aplicativo fecha bordas/widget/icone junto.
        _x,_y=getattr(self,"_icone_pos",(self.root.winfo_x(),self.root.winfo_y())) if self.chat_aberto else (self.root.winfo_x(),self.root.winfo_y())
        self.config["pos_x"], self.config["pos_y"] = _x, _y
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
            tag = "me" if str(quem).startswith("Você") else "kai"
            self.texto.tag_configure("me", justify="right", foreground="#bfe9ff",
                background="#123a6e", lmargin1=70, lmargin2=70, rmargin=6, spacing3=8)
            self.texto.tag_configure("kai", justify="left", foreground="#f2ecff",
                background="#1a0533", lmargin1=6, lmargin2=6, rmargin=70, spacing3=8)
            self.texto.insert("end", f" {texto} \n", tag)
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
        if not texto or texto == getattr(self, "_placeholder", ""):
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
        (qualquer caractere) hash local, sem pontinhos.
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
        tk.Label(janela, text="Repetir a senha:",
                 bg="#0b0018", fg="#e8e0ff").pack(padx=14)
        campo2 = tk.Entry(janela, show="•", bg="#150330", fg="#ffffff",
                         insertbackground="#00f5d4", relief="flat",
                         font=("Segoe UI", 12))
        campo2.pack(fill="x", padx=14, pady=8, ipady=5)
        estado = tk.Label(janela, text=("Código já criado neste PC."
                          if self.config.get("codigo_korvil_hash")
                          else "Nenhum código ainda neste PC."),
                          bg="#0b0018", fg="#b79cff")
        estado.pack(padx=14)
        def salvar():
            codigo = campo.get()
            if len(codigo) < 4:
                estado.configure(text="Senha curta demais. Pelo menos 4.")
                return
            if codigo != campo2.get():
                estado.configure(text="As duas senhas nao sao iguais.")
                campo2.delete(0, "end"); return
            definir_codigo_korvil(self.config, codigo)
            campo.delete(0, "end"); campo2.delete(0, "end")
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
        padrao = []; padrao_primeiro = []; botoes_ponto = {}
        grade = tk.Frame(janela, bg="#0b0018"); grade.pack(pady=4)
        def tocar_ponto(n):
            if n in padrao: return
            padrao.append(n); botoes_ponto[n].configure(text="●", fg="#00e5ff")
            estado.configure(text=f"Pontinhos: {len(padrao)}")
        for lin in range(3):
            for col in range(3):
                numero = lin * 3 + col + 1
                b = tk.Button(grade, text="○", width=4,
                          command=lambda n=numero: tocar_ponto(n),
                          bg="#150330", fg="#00f5d4", relief="flat",
                          font=("Segoe UI", 14))
                b.grid(row=lin, column=col, padx=4, pady=4)
                botoes_ponto[numero] = b
        def limpar_pontos():
            padrao.clear()
            for b in botoes_ponto.values(): b.configure(text="○")
        def salvar_padrao():
            if len(padrao) < 4:
                estado.configure(text="Clica em pelo menos 4 pontinhos.")
                return
            if not padrao_primeiro:
                padrao_primeiro.extend(padrao); limpar_pontos()
                estado.configure(text="Desenha o mesmo padrao de novo.")
                return
            if padrao != padrao_primeiro:
                padrao_primeiro.clear(); limpar_pontos()
                estado.configure(text="Padroes diferentes. Comeca de novo.")
                return
            definir_codigo_korvil(self.config,
                                  "padrao:" + "".join(map(str, padrao)))
            padrao_primeiro.clear(); limpar_pontos()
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
        """Arquivo completo visivel: zip local com programa +
        espelho + instalador + icones do pacote, em Downloads.
        Nao baixa nada solto da internet."""
        def _faz():
            self.set_estado("executando")
            try:
                import zipfile
                aqui=Path(__file__).resolve().parent
                destino=Path.home()/"Downloads"/f"KORVIL-PC-v{VERSION_CODE}-completo.zip"
                destino.parent.mkdir(parents=True,exist_ok=True)
                nomes=["korvil-kai-pc.pyw","Espelhar-Celular-KORVIL.pyw",
                       "Espelhar-Celular-REAL-KORVIL.pyw","Instalar-KORVIL.pyw",
                       "korvil.ico","korvil.png","korvil-bola.png","LEIA-ME.txt"]
                with zipfile.ZipFile(destino,"w",zipfile.ZIP_DEFLATED) as z:
                    for nome in nomes:
                        f=aqui/nome
                        if f.exists(): z.write(f,nome)
                self.responder(f"Arquivo completo guardado em: {destino}")
            except Exception as e:
                self.responder(f"Não consegui guardar o arquivo completo ({e}).")
            finally:
                self.set_estado("aguardando")
        threading.Thread(target=_faz,daemon=True).start()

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

    # ---------- auto-update pelo setup (atualizacao.json) ----------
    @staticmethod
    def _manifesto_pc(dados):
        """Extrai (computador, versao_celular) de atualizacao.json /
        setup.json / versao-computador.json, nos formatos ja usados.
        Retorna (dict_ou_None, int). Nunca inventa URL."""
        if not isinstance(dados,dict): return None,0
        def _versao(d):
            if not isinstance(d,dict): return 0
            for k in ("versionCode","versao_codigo","versao","version","codigo"):
                v=d.get(k)
                if v is not None:
                    m=re.search(r"\d+",str(v))
                    if m: return int(m.group())
            return 0
        cel=0
        for k in ("celular","apk","android","mobile"):
            cel=max(cel,_versao(dados.get(k)))
        for k in ("computador","pc","windows","computer"):
            if isinstance(dados.get(k),dict) and _versao(dados[k]):
                return dados[k],cel
        for k in ("atualizacao","setup","versoes","versao_atual"):
            if isinstance(dados.get(k),dict):
                pc,c2=KaiPC._manifesto_pc(dados[k])
                if pc: return pc,max(cel,c2)
        if _versao(dados): return dados,cel
        return None,cel
    def _ler_manifesto_atualizacao(self):
        for url in (URL_SINCRONIZACAO,URL_SETUP,URL_VERSAO):
            try:
                req=urllib.request.Request(url,headers={"User-Agent":f"KORVIL-PC-v{VERSION_CODE}"})
                with urllib.request.urlopen(req,timeout=20) as r:
                    dados=json.loads(r.read().decode("utf-8"))
                pc,cel=self._manifesto_pc(dados)
                if pc: return pc,cel
            except Exception:
                continue
        return None,0
    @staticmethod
    def _url_manifesto(info):
        for k in ("url_programa","programa","url","arquivo","download"):
            v=info.get(k)
            if isinstance(v,str) and v.startswith("https://"):
                return v
        return ""
    def checar_atualizacao(self, manual=False):
        info,versao_cel=self._ler_manifesto_atualizacao()
        if not info:
            if manual:
                self.responder("Não consegui conferir a atualização agora (sem internet "
                               "ou manifesto do setup ainda não publicado). Nada foi alterado.")
            return
        novo=0
        for k in ("versionCode","versao_codigo","versao","version","codigo"):
            if info.get(k) is not None:
                m=re.search(r"\d+",str(info[k]))
                if m: novo=int(m.group()); break
        alvo=max(novo,versao_cel)
        if alvo>VERSION_CODE and novo<alvo:
            if getattr(self,"_sync_avisou",None)!=alvo:
                self._sync_avisou=alvo
                self.responder(f"📱 Celular já está na v{alvo}; o PC aguarda o pacote "
                               "do computador da mesma versão no setup para atualizar "
                               "junto, sem baixar arquivo do celular nem solto.")
            return
        if novo>VERSION_CODE:
            url=self._url_manifesto(info)
            if not url:
                if manual:
                    self.responder(f"Tem v{novo} no manifesto, mas sem o pacote do "
                                   "computador indicado nele; nada foi baixado solto.")
                return
            self.root.after(0,lambda:self._oferecer_atualizacao(info,url))
        elif manual:
            self.responder(f"Você já está na versão mais nova (v{VERSION_CODE} / {VERSION_NAME}).")

    def _oferecer_atualizacao(self, info, url):
        # Regra do dono: atualiza sozinho por cima pelo setup, sem
        # desinstalar, sem baixar solto e sem abrir chat sozinho;
        # versao antiga guardada ao lado, config/cofre ficam.
        nome=info.get("versionName") or info.get("nome") or ""
        self.responder(f"Atualizando pelo setup para v{info.get('versionCode',info.get('versao',''))} {nome}, "
                       "por cima, preservando configurações, cofre de chaves e conversa deste PC.")
        threading.Thread(target=self._aplicar_atualizacao,args=(url,info),daemon=True).start()

    def _aplicar_atualizacao(self, url, info=None):
        self.set_estado("executando")
        try:
            host=urllib.parse.urlparse(url).hostname or ""
            if host not in ("korvil-app.github.io","raw.githubusercontent.com","github.com"):
                raise ValueError("URL fora do repositório KORVIL; atualização recusada")
            req=urllib.request.Request(url,headers={"User-Agent":f"KORVIL-PC-v{VERSION_CODE}"})
            with urllib.request.urlopen(req,timeout=60) as r:
                novo_codigo=r.read().decode("utf-8")
            compile(novo_codigo,"korvil-kai-pc.pyw","exec")  # so troca se for valido
            m=re.search(r"^VERSION_CODE\s*=\s*(\d+)",novo_codigo,re.M)
            if not m or int(m.group(1))<=VERSION_CODE:
                raise ValueError("pacote do manifesto não é versão nova do programa do PC")
            esperado=0
            if isinstance(info,dict):
                for k in ("versionCode","versao_codigo","versao","version","codigo"):
                    if info.get(k) is not None:
                        mm=re.search(r"\d+",str(info[k]))
                        esperado=int(mm.group()) if mm else 0
                        break
            if esperado and int(m.group(1))!=esperado:
                raise ValueError("versão do pacote difere da do manifesto; nada trocado")
            atual=Path(__file__).resolve()
            copia=atual.with_name(f"korvil-kai-pc-v{VERSION_CODE}.pyw")
            if copia.exists():
                copia=atual.with_name(
                    f"korvil-kai-pc-v{VERSION_CODE}-{datetime.now():%Y%m%d-%H%M%S}.pyw")
            shutil.copyfile(atual,copia)  # versao antiga guardada, nunca apagada
            # Companheiros (espelho/instalador/icones) SO se o
            # manifesto listar; config/cofre/conversa nunca entram.
            arquivos=(info or {}).get("arquivos") if isinstance(info,dict) else None
            if isinstance(arquivos,dict):
                permitidos={"Espelhar-Celular-KORVIL.pyw","Espelhar-Celular-REAL-KORVIL.pyw",
                            "Instalar-KORVIL.pyw","korvil.ico","korvil.png","korvil-bola.png"}
                for nome,u in arquivos.items():
                    base=str(nome)[:-4] if str(nome).endswith(".b64") else str(nome)
                    if base not in permitidos or not isinstance(u,str): continue
                    if (urllib.parse.urlparse(u).hostname or "") not in \
                            ("korvil-app.github.io","raw.githubusercontent.com","github.com"):
                        continue
                    try:
                        with urllib.request.urlopen(urllib.request.Request(
                                u,headers={"User-Agent":f"KORVIL-PC-v{VERSION_CODE}"}),timeout=30) as r:
                            dados=r.read()
                        if str(nome).endswith(".b64"): dados=base64.b64decode(dados)
                        (atual.parent/base).write_bytes(dados)
                    except Exception:
                        pass  # companheiro falhou: o local atual fica
            tmp=atual.with_name("korvil-kai-pc-novo.pyw")
            tmp.write_text(novo_codigo,encoding="utf-8")
            tmp.replace(atual)  # troca so o programa; config/cofre locais intactos
            self.responder(f"Atualizado pelo setup. Versão antiga guardada em {copia.name}. "
                           "Configurações e cofre preservados. Reiniciando…")
            time.sleep(1)
            exe=Path(sys.executable or "pythonw")
            if exe.name.lower()=="python.exe" and (exe.parent/"pythonw.exe").exists():
                exe=exe.parent/"pythonw.exe"
            subprocess.Popen([str(exe),str(atual)]+sys.argv[1:]+["--pos-atualizacao"],cwd=str(atual.parent))
            self.root.after(0,self.root.destroy)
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
        # V71: tudo que falar/digitar pro Kai sincroniza sozinho.
        _ponte_registrar_automatico(self.config, texto)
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
        _cr=creditos_responder(self.config,texto)
        if _cr: return _cr
        _po=ponte_responder(self.config,texto)
        if _po: return _po
        _me=mesh_responder(self.config,texto)
        if _me: return _me
        _at=ativacao_responder(self.config,texto,self)
        if _at: return _at
        _ge=gestos_responder(self.config,texto)
        if _ge: return _ge
        _ag=agenda_responder(self.config,texto)
        if _ag: return _ag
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
            if chaves.get("GROQ_API_KEY"):
                try:
                    corpo = json.dumps({"model": self.config.get("modelo_groq", "llama-3.3-70b-versatile"),
                                        "messages": historico}).encode()
                    req = urllib.request.Request(
                        "https://api.groq.com/openai/v1/chat/completions", data=corpo,
                        headers={"Content-Type": "application/json",
                                 "Authorization": "Bearer " + chaves["GROQ_API_KEY"]})
                    with urllib.request.urlopen(req, timeout=60) as r:
                        dados = json.loads(r.read().decode())
                    return dados["choices"][0]["message"]["content"].strip()
                except Exception:
                    pass  # tenta a proxima chave ativa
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


_MUTEX_KORVIL=None
def _instancia_unica():
    """True se esta e a unica instancia. Segunda abertura nao
    duplica bordas/widget/icone; com --app, abre o index."""
    global _MUTEX_KORVIL
    if not IS_WINDOWS: return True
    try:
        import ctypes
        tentativas=25 if "--pos-atualizacao" in sys.argv else 1
        for _ in range(tentativas):
            _MUTEX_KORVIL=ctypes.windll.kernel32.CreateMutexW(
                None,False,"KORVIL-PC-V93-INSTANCIA-UNICA")
            if ctypes.windll.kernel32.GetLastError()!=183:  # ERROR_ALREADY_EXISTS
                return True
            if tentativas>1: time.sleep(0.2)  # espera a antiga fechar
        return False
    except Exception:
        return True

def main():
    if not _instancia_unica():
        if "--app" in sys.argv:
            # App ja aberto: icone KORVIL abre o index original.
            import shutil as _sh
            navegadores=[r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
                         r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
                         r"C:\Program Files\Google\Chrome\Application\chrome.exe",
                         r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"]
            exe=next((n for n in navegadores if Path(n).exists()),None) or _sh.which("msedge") or _sh.which("chrome")
            url="https://korvil-app.github.io/korvil-app/app/index.html"
            if exe:
                perfil=Path(os.environ.get("LOCALAPPDATA",str(Path.home())))/"KORVIL"/"perfil-index"
                try:
                    subprocess.Popen([exe,"--app="+url,"--start-fullscreen",
                        "--user-data-dir="+str(perfil),"--no-first-run"])
                    return 0
                except Exception: pass
            webbrowser.open(url)
        return 0
    try:
        app = KaiPC()
    except Exception as e:
        # Sem interface gráfica (ex.: teste fora do Windows): não trava, avisa.
        print(f"KORVIL/Kai PC v{VERSION_CODE} ({VERSION_NAME}): interface não abriu ({e}).")
        print("No Windows, abra com iniciar-korvil-kai.bat (Python 3 com tkinter).")
        return 1
    app.responder(f"Kai no computador, v{VERSION_CODE} ({VERSION_NAME}) — igual ao celular, "
                  "só muda a plataforma. Clique no ícone circular do Kai (direito inferior) "
                  "para abrir a caixa de chat, arraste o ícone para mover (até o X do meio "
                  "inferior fecha só o ícone), ou chame \"Kai\" por voz. Diga \"ajuda\" para os comandos.")
    app.root.mainloop()
    return 0


if __name__ == "__main__":
    sys.exit(main())
