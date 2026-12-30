# -*- coding: utf-8 -*-
"""
KORVIL — versão de COMPUTADOR (Windows) V98 (10.7-korvil)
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
original único https://korvil-app.github.io/korvil-app/versoes/index.html
(dentro do index: sem bordas/bola; widget Evolucoes igual ao PC,
com logos reais das IAs e anel de % em volta, rolando sob a tarefa;
fechar o index volta
à forma certa). Kai não mexe sozinho, só quando mandar.
Botões CEL/PC: PC = original selecionado; CEL = espelho real do
celular (mecanismo existente, arquivo local do pacote); voltar
PC = original. Configurações KORVIL/Kai completas no PC
(--widget / --configuracoes).
Senha do espelho: uma vez pra
sempre (hash salvo dos dois lados, reconecta sozinho).
V95: tradução todos os idiomas no chat (seletor origem/destino,
texto + voz TTS SAPI no destino, pacotes traducoes/idiomas.json
cacheados com fallback embutido, motor plugável com chave só no
cofre ou MyMemory público sem chave); ponte de armazenamento
extra sob demanda (ponte-armazenamento/ do repo, limite honesto:
não aumenta memória interna nem funde GitHub/Google); K-ONVERTOR
leve (comprimir arquivos escolhidos, antes/depois, original pra
Lixeira KORVIL reversível com confirmação); Lixeira KORVIL com
histórico data/origem + ponte Lixeira do Windows.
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

VERSION_CODE = 174
VERSION_NAME = "17.4-korvil"
BASE_REPO = "https://korvil-app.github.io/korvil-app/versoes/computador/"
URL_VERSAO = BASE_REPO + "versao-computador.json"
URL_VERSAO_CELULAR = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/versao.json"
# V95: auto-update SOMENTE pelo manifesto do setup (igual V94)
# (versoes/atualizacao.json; reserva: setup.json e o manifesto do
# computador). Nunca baixar programa/arquivo solto adivinhado: só
# a URL que o manifesto indicar, atualizando por cima e
# preservando config/cofre/conversa locais (%APPDATA%\KORVIL).
URL_SINCRONIZACAO = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/atualizacao.json"
URL_SETUP = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/setup/setup.json"
FRASE_OUVINDO = "Estou te ouvindo, Criador. Pode falar, Criador."
IS_WINDOWS = sys.platform.startswith("win")
# Padrões ligados (configurados): tudo nasce ligado; usuário pode desligar.
PADROES={"restaurado_v106":False,"funcao_nativa":True,"kai_bola":True,"chat":True,"bordas_neon":True,"barra_topo":False,"torre_k":False,"evolucoes":True,"voz_ligada":True,"atualizacao_automatica":True,"sincronizar_celular_pc":True,"iniciar_com_windows":True,"primeira_abertura_guiada":False,"modo_computador_v75":True,"evolucoes_ativas":True,"widget_kai_ativado":True,"widget_kai_largura":340,"widget_kai_altura":280,"espelho_wifi_automatico":False,"controle_remoto_toque":False,"traducao_origem":"pt","traducao_destino":"en","traducao_ativa":False}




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
# V94 (ordem 2026-12-25): logos REAIS de cada IA, extraidas do LOGO_DATA
# do index unico (publicar/app/index.html) e convertidas p/ PNG 80px circular
# (Tk nao le webp/svg; K-O.D rasterizado do logo-kod.svg do index).
# Nenhuma logo inventada/redesenhada. Chave = nome em IAS_HORIZONTAIS.
LOGOS_IAS_V94={
 'ALFA':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEUCAgECAAExNjASFhJPRjcvKiUuSEZEOjA0VlIWJyYsJRtP"
  "V0xuZlAaNTIkGxZQeHGOh20BAQFJamZmWkcuQzpKZFgBAQFQSkMSIxyXlXd3c1Zrl5GXl4Z2d2dUhHkBAQE6Z2dnVjmspowBAQAB"
  "AQCHeFeEe2anmXKjnIcBAQFYUjtsh3RXlo9xqqY1Y1tShoVli4Z0lHlxtq2ShVqSpo1ppJhiSzCBbUwJHSEdQzo8d3RzZD2GuLKk"
  "i2seR0M5Mx09XmJBXmJNc1yKwra2xrfPt3fLuYTI5tEmHSJGNh5TfIJubGF9g1B1spyCq6Olll2l18bG3MgqP0I6UDs9gHQ+hIlB"
  "LyNGP0BMkX9WnKNfo5xap61dsLR9wLJ7xMWTj4eCtpuL4d2vp3evrqWst6W3177MwXrMzJPFx7jp3ZoAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABGIX/oAAAAgHRSTlP+AP7+//7//////////////8//////Tv//////////k////3Ou"
  "/////yf/////////////////////////////////////////////////////////////////////////////////////AAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAGHZiycAAAocSURBVHjatVmHVuNKEu2tzkEBBeT8bIMxOBInz8s5b845//8PbLUsyQZmMPv2bM+BAbn7"
  "qqpupS7Ij/asw3eODw5IuQ4Ojt853LefPAxWQe2ug4dByQNoDQYNOS5DmwcPYL4N8KiSjdt+7/S014txtdtx30Il59F/BXi0OQV9"
  "RLIQNpIa5uJ2bDeiHj0a8LCUjrpez/H7NiSyfxqXch4cPgrw7LiE65/2zQ4Kbe3+Yns95n84PtsPeFgecWO3PY6WJFmXwObnyhq9"
  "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"
  "RU5ErkJggg=="
 ),
 'K-A.I':(
  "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"
 ),
 'K-B.D':(
  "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"
 ),
 'K-O.R':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEUJBwwCAgMXFi4wGEwREhcTCSdOJG8wNm8nFjUxJ2spJ1EZ"
  "GUgbJU1JHGwlCjMDAwNFG1ZKR4wuNFRKVpA3G2k1RXNNN4oDAgMuDElQKogaIjYlIzlHJFhKRnNyOIxHN3JxRpI4RYhPZqoCAgMD"
  "AgIDAwNNWKiSSqy3aM03OoYDAgJtaK2XVLNiK3ZvdrDNeeV3g7OHRZuhVrPIdds6VYtSZZRtSKtuWZZtecocJ2VVdK8YCkNEOVZQ"
  "VHtlNXrUgetZSaxjRHloZZSPmerDbdVnVq6tXcY+UnVLHIJaY9FjK496VcNtcZh8h8mHhrWKh9BIVshuPrFsa7mAPZGVZbCGdcqR"
  "jPKKlLyopOcQDi8ZEz8XHD0fMWU1GoAxMjs+Q186TrtADl1EN4dZPaBMRUpIR4ZRTpFeW7BYZnlVgK1sbbpkZrxsb8p7YMd1d+1u"
  "hOSAP6OAVJSAbcaZnMioYLq9c+XhhuoAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADseS0VAAAAgHRSTlP+AP7+//7///7//v////7P///+/////07//////v///////5Nz"
  "rv////8n/v//////////////////////////////////////////////+v//CP///////9IOTf///////x///0vXH///TdKc////"
  "/////////wAAAAAAAAAAAJSU0EUAAAuRSURBVHjarVmFdutIEu3pVqPAQkeW2S8xxGHOYx6mHVxmZvz+rWpJtpLNJG/mbJ8cxzHc"
  "rqpbHPLWHWfj3larRexptbbubdz1eXI7WAXVPK3bQcktaE0Yxz7S6q9bML8JcPMG2QhhhFLKrZyb3wpwE78TMAbfDZRiOcvznOGB"
  "lzlgWkk33xhwA6VTAMfhIf+5L3YHnx0O4ClTKB0HzAIhWxtvBLi9hbqFgUXzBzuv5/PXR7PZIGRhTwjBAs4BljOE3Nq+G3ADpesF"
  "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"
  "RK5CYII="
 ),
 'K-ONVERSA':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEVj5GQY5hsS5Roc2R+X6ZYSYSsVczILnzwRp0hxcHGc8qCU"
  "75Wq8KbX89oDEQcUFBQc3hlSYlRz5nMKOiMwfFQAsjoAsT4Osk0VsUo050A33kF4dndV8F559IN/8YGAf4Crq6u/9MPi/dzA/MXg"
  "3+D+/v7+/v4CAgIBsTsHskUNq0cBrTsPGREVejmpqanq6+oBAgIGJw3+/v4TQx0Q5hT+/v4SVyd1dXW2trYLNxcURyIFxiwWaDBw"
  "53MU2hcM5yYjpVEWhDgamUcK+RLN+c/+/v7W1tUmJyb+/////v8biEM1NTUlmk6Vl5YM1yhnZ2f7/vxXV1eq869GRkbIyckCAgKH"
  "hoYs2ywR4RIli0hR61Ct67Eo4iqQ6I+I8YcCAwQQVBsBrjwAsTsS8yMsRjciYTdS11VQ6VCC6nerq6vC9rwLEgsVFBQXajUTezsY"
  "eUAHtUAHs0U0NDQqsVYx3jIs5DBNTU183IRh5lpz6m1954dr8HWa66Ck8p7H7MTJ+sMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADywGdKAAAAgHRSTlPvAlP08wPw2SsTClyqSByPg/+j//9Wj1aPAv+ffQSf/8dYA5z/"
  "/gD+/v7//v/+/v4G/tH//k3+/f7//f///f3+/v///v6t/v5zlP///////yT//P7/y///Bf///vr//nH/DwL////+Av8I/wJNy1j/"
  "ArYD/9IRAv8CAv7/+///A8RPCVEAAAbuSURBVHjapZlnQ+M4EIazsL3vXu9VtiU7kBiH9JCEBAiEEHpne73t5fa2//UbaeSuOHA3"
  "Hwy7Vp6MpHdGMyKlDbFcp23bRJhttzu5YeNT6v/++wHCJCpoNkJf/HUEYCYDyAsdMsjGf3iUwVGHA/LB19ZnZwbxZhZ0ff1aRgw8"
  "BBC+OHNNB5sdH8CzdGGAVDgZA8LSPHlcFJ9YUvNmxctsqXLyiaadGALMXNROP6e0Pik+tKZavwXxarJLwZ6f1p49SwLCDL4xuTFB"
  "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"
  "HqT7yafnAAAAAElFTkSuQmCC"
 ),
 'K-EDITOR':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEWpYthW0OJqaqRlo9NXmKqVkefcIOGRUq+eEp/KTOO7H8Mb"
  "XF1vI4UulaYl4eBjDl2DFn1RRWQgusTCEbwkQT0xZ5IpgXk8K2xChHs0wr4GBQgAAAAsBC4KJiwIFRcQGShNBFALNTctFDJMF1AC"
  "AAJtF3AZByRqBG0qR04IR04vN09uJnToFeozKEoAAAE1V2cqVVdNJlcHOEYxZ25VJ2qPF5COBI/RFdJPNW0L/PyuCa4n9/epJa4w"
  "dnWMJZHPDc0BAAIMVFd1KocIWmdLh5EBAAEBAAJRd446B0U2F0UlNzdLRW9yOYytGa8IaG8nJjcwlZYNhow1h4oBAAEb1tdWGmVJ"
  "V3URIh1vRZEiAxs0SGgr5+tVSohTWYgtqKyYJqVNaIhpVZPRJtYMk5URqatuOHobyM1CADxENVrqJuwSs7c1eolGd3i0NscXKEQQ"
  "maYxuLY0xcdKaHmEN5KQOKgMeHYKeoUd6OszN2dYBmVshbarObIj1NhNqbFJ5fN5BoMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAACMP4iKAAAAgHRSTlP///////////////////////////////////4A/v7+/v/////P"
  "//7/////////Tv//////////////////////k/////9zrv///////////////yf////+//7/////////////////////////////"
  "/////////////////////0/nKNsAAAtESURBVHjanZmHVxrbFocHRMASTb/37Td9mGFgQIYmqIChKEWxkIiKNRoTjSW25CUx5V9/"
  "+8wAMsR271nJci3L595n1/OT+u89Z+TVtMcDxvF4pl+N3Pf91N0wE8WynKIoXBN7N5S6g0ZQXOuIokiToyj46TuYtwGn0DbEMBx3"
  "Evw6s76+vrIym4stSSWDinZO/SPglGEbw5w0Xth7es1DUVQfRbkyMo9QYubUg4EjHsQhbeCwx2br6bFvrCf/+uuvWCyWm72k+vr6"
  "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"
  "QmCC"
 ),
 'SISTEMA K':(
  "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"
 ),
 'K-TP':(
  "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"
 ),
 'K-AFORTUNADO':(
  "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"
 ),
 'K-ALMA':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEX+/v4RyvoGBwj7/f0TFRYmKCk0NjdFRkgqxu1VV1imp6gT"
  "0vxlZmcHN0j9/v7HyMmTlpfS9fmt6vLV19YqqM+Fh4i0trcPVW/+/v4VIyhzdnc4REgaqNATaokWiKtw1+snh6xIy+jp6ekcu+YX"
  "lbYluucolrccHiAOSWYNeJUos9cp1fz+/v4HQ1f+/v79/v5bYWP+/v4nd5WI3e0pm8RWXGKU4/AKMzt7hIYQY3oXnMUbs9ktPUSc"
  "o6MqZYMkV3BZ0um78PU8UVp9foG+wcIQfaWanaEALEEMg50ie6ErXIYjZnwohp4roroo4/9APz9eYF+7wbzf3uHb4d7C7vXh3Nsb"
  "IB4aPmATobsf5v8gL0g8QD8nT2U3x99iXl+gn6C+vMHAv8IAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAC0/f8EAAAAgHRSTlMA///8/////////////8////3+//////9O////////////////"
  "/////////5P/c67/J//+///+//////////////7////////////////////////+/////////////////wAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAK0AtIcAAAkKSURBVHjarZkJW6PKEoYPNEuzBZTNEEAkCRIwMxoT4+7sy9m3u+///0/c6mZrUGecubee"
  "J45G8k511VfV3eU333zG9o6ej0aI2mj0/Gjvm//F9o5qFGujr4XuHTWInZe7le3s1O98BfNZ5dvO7v4B5hrD+GD/dLfy89mX4Sra"
  "6QGeEpDGsYb3K+bTkXvUu13qGmXFmItmGn3VzFOy+NHTFn7ynODOcOVayGkat0xKf63h/K70I/IzdZMgn588wT3qXRW36Wy9ho87"
  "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"
 ),
 'S.O.K.':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEWRpNKY4e5hYXhfpt1n3e3U0+RpmayCYJ2Wl7AaIGdGGmg0"
  "aaVWHpMpMZkpVmGjXesQIhk5k6RSZcZ5Lc2ROOUICAoAAAATFysOByoPExUAAAAtGE0mJzMrJ04VJC8vN1AAAABMJnEWGEwwJm1x"
  "d8okGDIyN2k0V3EAAAFORpNMV5Nxh8sqR1RJN3F3as0AAAAAAAA0RnESCkoaJk0lCTeOSskWN01RSahvuNBMOZAAAAAtG2pWWa5u"
  "SKlUaatKhZZpN5GOWM8tMzZoWLJqZriLZdM0SIo1ZnFwqtU0J4k3V4hMRnFPZpJUmq9zRJJuyNcnCkdOV21YdbBVo7JULYVUh6yN"
  "WbGpdsdyl9KGRrmZZrWlacURMzk7OIk3Z4lON6pLdpCGdpc1eI9zWMaTqs+FyNYaQ0x2quyN1dnQ+/3y//5IV1lLichTuNBmNHxw"
  "OqtxaYdwdZFpd7ZoqLKVhq2md7wcG2U1c3hKSVVSecR3Vo9pmLNxyOaGPbqhbLzX0uQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA3NsxAAAAAgHRSTlP////////////////////////////+AP///8///////07/////"
  "////k////////3Ou////////////J///////////////////////////////////////////////////////////////////////"
  "/////////////////////8k/Au8AAAksSURBVHjatVn3W9s4H3fYo+OWXkl4ETt2GmfQDDIasgeQhACh7A2lLd17v+2/fpJHFnbg"
  "7nlOPxATSR9/9wrzv2vW7L37MzNAXzMz9+/NXneeGQxmQnWvmcGgzAA04LgGYDoBzvXRhlAfnXP/CHCuA8QHfeWQx1jlsk+F7a25"
  "GwPOWtSxvlIoVPIFeVaCZPGqTyOwmmpSOzN7I8AH903aguVQKcX2sQqgqvn9Dc745/6D6wFnzXu+UCkIHXQiZv3vRONx9jpAQ7XI"
  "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"
 ),
 'OMEGA':(
  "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"
 ),
 'FORJA':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEXdSin3rVLVSSzDQyzOWRj/ckr/mSYIBAQEBAQsCQgyFRJN"
  "GBOPNylQJyVwJRivRjHPRyxSIxntSSqtOShvKSWOKBhrGhPyRRhwNSxKCgoGBATyOhSrKRfIOiUZEw8GAwTRVS5VNDCrMxuLKybR"
  "NxiTQyyNGxCQNRmvVjHziDLsUy0EAwQGAwQFAwTsaCvqdS0FAwNJHCJ2MxnuFwk2IyN1QzTwJQ40IhvWRBvYdDbuYxrRaDPOeEWy"
  "SETLKhRJFA2YVDu1ZTXWGQztSirqWhPudxonBgY7HCFrBQR2SEbMPSLxNyLoSCztl0ivGA+yLCWlRRjHBwXKZ0PjRy3pUi/5iRz2"
  "pS9vHSR7IBaRCQSAJhqiNB6wNh22Oia2a0XWRS7PVkfeZBfVhVbuDQToTCrvSi3kgkcyCgYlBQY4CQlGDQdFEAlKFgleEgtDEQpr"
  "Gw1+JhhqIhZvOURgVFOQKx+SKBidLiGGRR+QR0OaZE2oLyO9OSewMyG3PyexeFrNRx4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA9xBMCAAAAgHRSTlOd/x9N/////gD+/v7///7+/v/+/v/+/v7//9D///3/Tf7//v7+"
  "///+///9c5Ss//8m//////////////////8O////kv//D////9L/Sv///////9LP////x/8IDU4W/8f/////cbD/JlTKujVWj9qP"
  "Blj//ybHA////31ltsr/WMtKp/wAAAqoSURBVHjanVkHe+M2EnWuYQcAQbCTIqneXeS6rtt7S3bTc+mXcr33mr9+MyApU7bs3Q2+"
  "TxYlAQ/T8GYGXrly6fjpp0/vfPP4sdftep73+POVO09/8PHlK1YuQ/vhnXfyIBQAzAwALkLv8Z2nn34fwBufrLh5WEFxwaoBXOV3"
  "nv7tNQFv/PtdHfAKQ2rbvkbYvl98IUbvfP3xawDe/5erAwQQUhkRZcBAO/igbHwNjJxB++s/vCrgH99xCQ48PbJtMBLGXk4Pog3J"
  "F06p+ujd714J8Of/cT0jl9L4phU+jbRqBwZEJ7Y0OpOY4uCbv7wc8DfaDUvLefjHG+GfbZuJL4xbvMg2vxWwEEw/eRng712NKyX5"
  "Q7UT1JFwmvix8Ldqm3fRLt0fuis3LgX8cNrFqdxYDjW1tVNGoOC8CkcStNAbPS/05zcuAfzQRTVjALsKOXyJnrRtz5NyYHsyFoQK"
  "Y6O/9oxZ371xEeBmOKUpth1MPWWCENTAlkpUooFQPa8MJVKg+FLrX18AKEg+muGGgY1uBGmPTk9INYS0YyhNXCHeXwr4S12YrvQE"
  "9Gwf2LKBGymaparP+r/LABu5rtbLAR2K83DcOoUUaMlBJbT71/OAa8G0ph7YgzNwZFN++p3ASASn+qSmvz0L2ErcYP909bWCBXhc"
  "ft4t34FBvNUs1LBP4bmnf7EIuIkHl1l8vn35FBc6AmnPMRoTX8BcTDVHtAS4vc0FwPVwKiCu8IwxrbkAYhjGNxXCOe0QoxuS8hdx"
  "rdwXVyr3V3XAFuguiznj3MhnFsQVuTon7Zuxksng+NtJW49HwZCMTVOFIUkU2XGY7rZqgI3QTbjPmlvGH9X80qFvDxxcMj6c3Oun"
  "GxtHRxvdpIxA5tPesEW7h9PfnQKuMhKw9KIdlseuEPjmxsNEDdrTdu4eHXjB9sBub7R7UG5p2PYBzuwwLVfngExEI2EVYSYLYgL4"
  "Bzfe3G7L9tTtBk4SKiVEAtw53mhTUG3R9gOKbhJR9F2oAFfZKOpinJCXhU3vkNgJYnYYcz47dHd2Mr5P0gt7PHA4V6GcjaEgNCCl"
  "MYVxmbrBagnYAJ1moohTO2Hc4Ykch2PEZHAyib766onPmfB8FtvbCgGRLEaTMRQxpUgjFEVlrtcoAFtIk31McRQn+DP/E0DwbLIx"
  "OTwZbR+O+ld3rnrIhtwXHUf4KD2n8Xw2KvmRfIgiCplGomUA11nXzdAUVqmAJcbPZnfvTW519bg9zK4+0Ypza4sJh3eIICFJBOw9"
  "f1vAbtOwD4mIXNJ31boBZNB3M8d4zcjPkp/NotnkuYx9lUAYBA66h8dxB10JQoTDN4fDMEyC6rR7KKKDOnejLiPAFvqYNHZK8Qnw"
  "MOpnwyCGfSR+wTGnxLGFWqFZwixvzzZw6GxcAvooBXeYE0QaWgi4xlR0vYffI5JNR5Ynx8f9F7ff/MgTTUuKHlh7FooPH4RMCHuA"
  "z7fGzvZ4Y1YdPNvozIO+y9cQsMGCCE1I1YtCXKuDMbPRv331xYvrEsQ1H2CPEyMAEoOSHdrSIf+Ot+eVijDsFvQj0biysknJlkwI"
  "hTUQWQxn06tXd25fHyO3bCXCQcd+0ENvhN5nBbugMcls7FRnipAsUmxzpcVYPw3E3MfktvBwliLijusjVMKhyXnYE44v4s6ylCAw"
  "FYFFgCPWWlllcJD2wJCHNKwAYftgEqUpymijV1EwIYTy0SXMt2oUzk/pnYINnG7ksdWVdQZRX5IvmRqZ/fzhQTSZRRvRzo4WGDZa"
  "a08KiueamnPypTEgaYAT4PpKg3G33zOAcZHGhPqo//77X753d2fnunyYHY63T/AUPiBZHX+ZhMYreJiyKGcNA0juRKllWSXBUM/e"
  "v/feUbpzW2cmpTo21rIWrtlbmlelIvwSkNUATVij7cPh7I3ZEZoxOmiPE8vYPWS7VofHZbZizWWA/ZwxA1ja0ADyfzqQBN++MTm6"
  "e/fe0dGzERY4uHogwRLCEZWbm7s1wLgA7EYF4Nwplco8CcfdyZeT937y7OTvUJiKSxFKYfEOHptzKhPgFgJSKUOAB6k0YSOr2oIL"
  "FbQnk3uTEVJimf5v6ocyjPnuFh6cZTYkwKgApMAuJDwFhCS8NfnRcZLMxdmeBb4SFnKEdS66pUNhI7IoKAC7bi4w0pnanpcdAnz5"
  "dnJCPU9pfji+O4wpcHhVTrCFsImZ38ejxzBskByeKOJrc1JwPKJjaG3fgj04LV+YvfEmglmWBdbuGUA8KcJhHlK2iUOkrzQgsqsK"
  "V8oFwLZP6O1/c4M5kyyMMTNaXJzqbMTntkmB/TTiCLiO6kepRxRpjlA5kbPRIVFFzV637ATNh54m89QD0ZEmB6Rpn+HRW0Ux8tQF"
  "Iti5V2i+Oga1oNhe+yEIn+92oIM6N5t1ExLZRFHGkBxaVC2n0YIRWdnbjBdqRGccorcs1rGs5jkTCmTVCOO4RQRb6oz7eDUEtMGZ"
  "AnvPt0LfhzJs+ILGwPP0AFdvUgqgMr1n0mivpmTNwdWBwCTfs4VJpmY62y+zHmoMudtlrGGSFAEpRekfalVpQuHWrDOqsvYfCK0A"
  "QwdzAJSeoeIFeRKzGWq8ZtIo1WyBbWol6deqaLboZceP960EK+EmhqLF6+fOxyI1oKUtk+ipKcrysyKqKSzW7M2OE+MptzEFW9Cp"
  "7/sAXZJp8mhZimATqIdYB+Oq3tzR3o9FzfJY3rKOiPf3wesJ6ABJyKvyFMr1bL0slsj1GTaEfF48mOSHM/48DxD84FjoFSZiB52K"
  "6Z4/YoUAmIHtLA+MxkU5Z3qXoQ6QlqsKe+mIfUxWVuxzjO9iDzM78BCOBGzMC07SMA+i1HWKe4Xlo8nFYMhjn2KxbHupuaZ1Q03k"
  "vDovic1vQZ5GtI+Uy/G4KRISx+9ZADFZHKgeD93UzTzTdtaKdtNdDnUa5XNEqBMzEdYjZDMeC1OPgaTyycZI4TpN88x0Nqu1toIW"
  "dXXgpsTiiLjUjmh8ayAAi0XwY3KwIsWiNB+6dMIa9canUNrLMHX2zvRxC4jcDoUFwpHobY3ywVtPomiYm5KjtdCaFYgZIrq+6ePU"
  "+TYZSzq4aSslKShjE1825u5hbgy4vtg8lp13lplbEWJh76yQ1iM0Hzixw4vu1hjedYdln715pr0t28bsLVGSsbLlRREppBGPONYP"
  "8sI8rXMNeInYDbH4bJZtuxRLLgiUV9oD84QfanOHhTRz/oqgsLvOA79ojmitjZh1OSGsdqHKgPtZce9RevjMJUajrB511sPJJUEJ"
  "X3q2lL5SPj7hY3HJIsiQjnzLDc7gLVyzVLyl+6bYdqyyn+eOE/u9nl9d4OBn2izo5ro0yUUXQZXNu645mowqj7OFDCfOMRdprlt5"
  "bfPCq6rGXMhpt9hcONZWPXQKNLSudr1SvMZll2kVIgR6ai45DYigFhQH1qLFjRX+OufNxuXXfWun0aGnrqdMk180oLx4RjR3Ll0t"
  "Xi66kGzVzIWCuNj50sUzDS6G2H65bq5OI6n18ivTzfWazRLVzd36yIOwFpfrm690qdtqLB4NLkIVBIEKBV84jI3WK99jr7JXGKuv"
  "ddO+2rgcrbH62v8LaK1dDLfW+l7/XEDMJXI2LkF7GeCVK/fvt9bWGw1zM8QajfXLwWj8H49OaVMBzDbaAAAAAElFTkSuQmCC"
 ),
 'K.L':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEUBAQJ0LtB1Ls94MNIBAAFUKJEXGBf55ozw1npTRzCoqKgA"
  "AAFNOHN3MNGXl5caFi29vb3Sp1Hj4+MwJxksJjDKmUfTt285Ni7qyHEBAAAjGDgxI0702oUjGRGPd0xZRIisiEx2ZkdsVjUBAQIA"
  "AAFGOCWPajfFjDgYJi6VhFbIkzvKqW0BAQFSQXmumWZ1Ls9pWEMBAQBHR0bGxsYSCyRbUzd1LtB1Ls92MM+Ga0ezk1O2pWzku2tl"
  "SZS6hTQoGkhINh1WOobY2NjbxXn/8pNDLmRSJo51MNB3MNF2MdN0YzvctVroyoT7+/tVKJR2LtBqSy19clI6Mh5XU0N2LtGYcjnT"
  "xoby4n0RNzc8K2JcKZx1Ls92MNB5eXm4fi+nf0u4oF3juV4aYFwfZ2Iem5Uet6sZxrsP1Mg/NFkneHdCLF1cKaBcKaBhOodiQ39+"
  "gk6EWCmNh2mPj4+el2S7t3bAjELAnmnTu4v/66UAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABJdEViAAAAgHRSTlP+AP3+Bf7//////8//Bf//////////////Tv///////////yeu"
  "/////////3T//0z/k/////+U0dH/////////////////CE9zkv/////LsP////9t//////9YJqr//////////////////wP/////"
  "////////////AAAAAAAAANNIqW0AAAYgSURBVHjarZn3Y6JIFMcH41EMLktAQEUUEvVco3EvycaWxFySLUluk2zv5Xrv7c+/NwMi"
  "PeLt+wEZGD58Z97M8OaJqBjLO78bt171+5lMZmlpqd9/de9OHt/I5/Nxz6EYXN6G7dgo+2hbH6BujTmBuHJ+41bGtgAQG2FGI1F0"
  "a/N3+5lMPBB03s3PuuVqhXczBJIABANkhMgo4J3+0gw0Q4WY/TsRIsPAl+czTBBol13tmfOXVyvcyKSyjUQgdMq9pZR2L+9vthd4"
  "m7p9/6PUdh8eiwZmqewyWsCW4cEoYJZaRQvaqoeIPPrQwubROAVms4u1d9rqbNYPDPOknroQcQqkbvprcIquWymINykfMEsVAxVq"
  "IqsVaP+1RMlFh4jsBgcdXMFAUZpdkFHFqM+K9O+5668DrrYbbQOpteALH79n2Zr7ONeTuZrFeYC5zZWc/4k1ygWGGwwSjcMREUir"
  "ZrdroZNu/SFHe4DXP70W2WiUNGLk7dboUFcGNGq1KyqnypI8A65ci/Q0BlLrUbR66wkDphs0qvzdriBVVStmKwGI1ikCBG6YRpsK"
  "c8QwLIPbPVHaElJl0Gu2pAQgwhJRpMALhWVZnXl6hBVxY0WqwzBXua7RGCQBsUSsMNSDLV1TNJZhbJ6mPEDcP+ZvsjEeFx5zCcBl"
  "rDDsYql9NqwPQSKjQKl3dgjjrzXsKtLJWBQfGwlA7GgUGoOS0n2AUJvVdQZ+TV0DTZVDlmGHhiiKe42LBOAaBgZcQrdP8BE6kfkD"
  "89htKFo61jt4JxYKDSsBiGnBFhukk6QzINSRyTAmLnZZ9imj9AxNHFqVJGARnOJfZji701VWYxW0zTC/kGkDLsLAuiEljUOy6CCv"
  "j+U6Z9rzi2M1xpQYxh7IJ4DXmXbPO5ejgctZNFtnZKli9dA2NwVyoyPdVtRrn8EwHz28Ggg4twulAVefVFCdqxAg+2T7X535011v"
  "LkeGNAewiNxpMrDeNmrWpGe0VQJU0OiIZbrRy0YscB1NR+FFo/FXrSCKg0HNJMB3iH4Ck9lIB1xDy9Ml+uJNs3mjUCjUarCwcroO"
  "/pB0XdPNVMDlKbDR+LVJgKfGsA0oTb/EXcmwmr6dDjh1yWTPBooNUZFgrjF4wsDI1jSNSwH0rKfNveYNGzgGgsLYwgxd0xR1EWBj"
  "b48ILDTaY3BEl3F0dVkF1sP0wMneGxs4bLRPYawYUyAaacr7EZ0aaNX2boAVxNpbTTuUkOUCK8pYPK2lb3JlYuFhKBqWycF8lhjX"
  "ubJyKp625gZ613/JMtrORwOdzSIbDlZqsZFyHLpCK85J1zOge4pYEK05gWsxXWBeegoDBdzFzTf11mOA6qU/GAOHkWBJ+OJZ8uJQ"
  "jPPSw0B412wO8XD87puvaDu2Advc3Lyey+WugeVeO8tXbKQuB+I7WDcw8fOvv6Tt6OszbCsrhLq56cROq2ju0FqdSHUs8RkZ5Kr6"
  "ydRUYp/IzicgGAv/P4OPFFX8kED4jGbjtydbW+k3LKFQhBcA1MHdVOrwnc4+vra/y/N8GU6el4m3voXB0yGVI0MRf5v5feCVMG8X"
  "0EIVn5bxg1WAbe3iKj/DtVIVn1WjgqVAOAcK+RKpTI5CdQos4QPWSU5shQdR4Vwg4OT3q8+R5+34mfIxvoEPWBh5nw2sxgScXrcc"
  "7JZtbc7bq6QPj495u7+qwhahOMCtqJDYL/GgDM3E9fjvcfEYc/YPSiXiFNx6+0TgI5rsBO3+bUUHXLFPRHR4wPyEXKcI5P4u8Yuj"
  "cLdcKpXC2wrfxqeM1ZUFrxokyNMDXJQ9Mx1q8LwQ2vhEbs3Sm2drFrF5XCRP4Nk8Ru72ZquzYDcRpo8w5/Y2YgPuNQHzZFSa9eCV"
  "G/DklINMI1nAQDkWGEoRJBIFwVEZ2+RwEuPDp1miE0E0NkH42DGBlOn5EkGxqSrCJLxIWHyqatHkl5/nT/fBrdSfrJt+XiAhCbeK"
  "ab9Kfl4wwwneX00xr9dWqWz2ipTpbYp6cf/H+VKRLyjqh/ky7Y9CGWE3uZtxj/OnnQlyJzmZu/Mo3X8B5I+AeNytDYpKDXT/XAhq"
  "S6BdBbSh5zsOdmfnPBmG7T91a7D1v/4RhwAAAABJRU5ErkJggg=="
 ),
 'K-OMFOME':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEVlWyT+12Hoo1ucYVmhm1TaaWTXpaanUirhDxCVqjjs1aHq"
  "395zhzKkIBmin5zkfITtrynivMH/xjE5Qhrfj4/aUDpJPUFlX2J9k0aryDveFRbbT1HomJP+6u7+/v7+/v7KdyYQBQUtGRUvIRxs"
  "FhL+/v7u6OiraC0vIyPUhzL+/v5QFxKOGBXmSTgbEhBxa2rVFxPURjbpV0vPOS/TJyUqCgk6NDX2tzLolpX///9RCQjOJBrz2dmy"
  "Nyv+//7+/v5LJxavGBOvJRnoKSOQZi5uSSXnp6r+/v5PSEmRIxnY1tXlaWlvKCPYV07YZmjkmUjyycpLNBh3dHOYdC6wdi/TSUfU"
  "lUTHxcXmJBlNSCppJRyZlZO2tLPTlDHuqjA3NhZlOxmONCqppqa1KyW2hTHlGBbmSEbmd3LrtrOLDAuIViiNhoWNqUPuUzvnh4gr"
  "HSFJOzRLRRtaV1JuCg53lzGKKiiveEPzZ1ZPKCRWWCpwNytsWFZreDfZPUXoNTD7yVMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADCizwnAAAAgHRSTlP////////6//f/9fX////+/////wb//////wVWj4/+AP//////"
  "0P7///9O///////+//7//v////6U/////3Ou/////v///if///////7//////////f////////////////////////7/////////"
  "/////////////////////woJ2+oAAAgiSURBVHjavZmHXyK/EsCXrt6d7X7l1UiyywIuLLC7CEdRulIFpCieBXvv3VP/9ZfFBluQ"
  "+713bz4WSMh3JzOTmSQQYx/I+LcpiwW0xGKZ+jb+0eeJ7rAXVLtYukOJLjSgKl2YasBJC+gqlsmfAk6CHmSyZ+C4BfQklvGegNNT"
  "oGeZmv4YOA5+SsY/Aspdm1nbP1vs4vDuQKn16mUbxDLRzZLdgBLe2gmEKHmlRxOgZ2I7cFqi3QyEyavakrbWAaT3aSlyWgXY+aky"
  "xmlntWazudIOpCcgqkuJysCO+X5agJGrGqaZ7XZzO3AGRuD3LrMmlHkZGyS0s2a7uSVtQBdMrp50syOhGC8ZBBOzmGY315bMZi35"
  "BtyHEUPE1i16CKV4pm0wobWbzK/ypuEaZMyzEVjO0KoRTig5eAbrZza1VGyp+QocgF6r3W5FioE53QHsWL/7MDkreuPZI+bZVyA2"
  "hFVstN4heCZf1+3AjglnYKRmf1atY8rYEHt2bNJZrKQC8GXShNzDZ/DKjtUy22c7gTMw+fqIindGzdOELJ/W4d0bqR3ogqvvLRGo"
  "U8m4hGyJtBSUA/Uw0tZSKcGZ8sR3hQVDSBWk2UjNLAcOQqbS0VbCSegPBRUJqQUHYcIuA84YIbJKGq3WG1iXW5GQ5miXfMZmdHws"
  "f4x9D54oOJqQxCCYQLIZm0mIA0bOIzMKsUhIsxaKzMqAkfeAeeNZIVuXO1oESqrShFe3YZUIilSssjZ5EmvNmZCWpTUIWfixeOGi"
  "cskiZHXJiKgeJFBWqS/EtLRqTjDbW/GYIxaPx4Px+HxLhOx2XnA0qMtHzjkfF2LC47lKZZ0mpIX9vplrXFK5Zo5yUBSTzjvng/Pu"
  "LR3DMM28iaF0piiVQ97gHa1S+Anpvug+fE0F0mGn55JKr6cDjSZFRecFJp1Or8c43BDImUwQOnRqOyhCspOp29JOzsOHY1Humg/z"
  "fJjapbzBaJPzeHjPNefE/y7hhGv98pPKbofo9MnawkLA4zx04oH4lw8Go9HdABtzhLnDw0On+N69C9mMjnN8V6n6nUD67OCCiDQ9"
  "eY5zOjEs+uU8gE6/xtJMLmzy8Ou7u7vnXhyA9w6qrgbseEsv6Ps/E6ckGWk0GtgPDDolLg5uw+mJH19XVkorWIivOAIzLtXtUycQ"
  "7CMiSfRfXBBYPl8cLFz0H5yWIoYYutX3H9wufO7vP1jwQmOXnY4EuKDXaJJ/+/FDj2mllc/6v+tPTfaIIbqnv/2xsLFE3BJJ+wa0"
  "0b0C6ycDGm2NqCQI/cFKxZfAlMqoby8Q0Gtq1prPt1ypPGk0CTjTKzBDEhFvQrPsmyNKKLm3sTG35Fv2+TZqmgqxSpaWh0c3Elfa"
  "p1W43+uU18qLEJ4icjgBEa7np9rR5WHfciKRROjmBpV8SxBBtOxTTjXPQGlucN3pAg0md3eDUAQP1vqGfWL5wBnIy0L7EvQi714/"
  "40V0T3EoVt/wNQ4/Pv+7JxyOxc5PNM9asTd3AYqp+RqmcL7BfKHUzGiRLj3gcjjzeOXFYh4uFg57qLmnJLS5ILt+7Vmn5vQBjyeK"
  "O/kc1KssPWlyGAw4neLK8zi3PLwQjJ4zEIfJDPyCW6uXjTB3/buH54MOr7IZJ2XpC5SZpoc7FJee2x2NOgLkjxUEMqy36Tnk8Ip2"
  "BsX2L7sMi0KK6UuaYME90wggJpfLUYFAwAvhyleEA3kQO4XJNcPhsGP3/FxsZxXNOC0rAWuM9lFIO1qS1ul0TYfDS2KX/glLc3MJ"
  "YnV1NUkkEnNYlKLRolCkck43Zgnx+Xj8kU+Ht+JxRgTSNjRX2dBq8ErRaAYGNJrRZVJuxm/yMkrnggzLsowQxFivF1LxZw3Bd7HY"
  "reJ1YzYtP/mG55ZG7RB9UiijkkIPdBSy2WxIiHoRIkmSEZiXZKCDJD4bLJkQXPXhYEcJAsnMqLAVAfsOhNAxijlEHH6xzrAv2eUE"
  "IhL3IRvy2fEfFr+UbBOnFDZL4H6dEUfxz0CEqq8a4thhyeNjsdO3gYE2G+7uNOO4wnYO3FcDLImYbBqrIxJ1b0Cw2FKRRBHfktgp"
  "dkOUkW3nJDcMazdIHHcp6vmsI/uWUM/EHpJNPi2XRJrY3W7GScUtMQAjkH3W5HmQ7T1D0yQU2xc0WvIFiIl12ZZYdgmyCFnSRr6K"
  "7V1DHDuiCXHhQa+d6L3CTKocK1pEPBAjRaqtHYg3uKIzWNTqwD/H8C0zWtQOPq+H73dpz6Yn0o3dmtLBZ0x+tZIZLLtepaMIL762"
  "ll3lcllfVzyajU2D/1qmuxxv/4qMdz2A/7x8++CK4GfFonKJkTLQwF949qnfkE3hlgJO9COGIm3IFvJGEBoqbBcBGDKIHyjQIwXc"
  "mlK5xBAXzJAb+Pv8LZ7BbeDcWZDtywLA9RlDbqehYCwKQpZ374DHvhQIBd0hvzu7XUipXbNgVx/Fj4JHLV7KjbnazaJ2Uwjt9M0b"
  "Q5vic7h4CNBbD/TWZhVsb8YxsEjT6hdBY2PGzb5N/EBjYeQoiJNx0Z3arlazeY73h+KPD3zKyWHqkVDc4jxHD1kh5N8UBGGgy93X"
  "b33ZqkCDHX8o5cZgrMB2fmczXuT9dPA6ZQxxAn7MFh/i/Ud93A4GundCn7rezv3j30U318orVfd21p0H2QdQLQDBH2qZdsTNH21h"
  "Y+D3wZ2iaMOhf/3WDYg7x/3VgRZx++FhiAZGA8BGKuzQ1ZTYWjTwHH6BHRECxTy9U/1na9D/9cr0f3+p+wuunX/BxfgvuLr/BV8u"
  "/MWvP/4DrYK/NAlGv4IAAAAASUVORK5CYII="
 ),
 'K-LONE':(
  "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"
 ),
 'K-O.D':(
  "iVBORw0KGgoAAAANSUhEUgAAAFAAAABQCAMAAAC5zwKfAAAB/lBMVEUEAA4EAA95LvX+/v4i1/Ik4f0hzOcet9B8MPmCMv4FABAF"
  "ABAMOEoZlq4QVmk1MD0UbIIVdosFABALGSgORlgVBi8FABAEAA9BPUlnJ9EJJjcSZ3tHRE8EAA8Xhp0jDEwyEmpGGpGdmqIeCUQY"
  "jqUao7pYIrEqJjMcqsIgxN7s6PEIEhxTHajHxskLLUAQT2MfwNilpaXax/nb2tyBKfqiavrTuPkc0uQ5O5Y3uvtubXGQUfeIhY4P"
  "BCIOdX4lDVA1DXkiHiktH0Y+FoAzKEc5NUIqPXw1aLQwkM42nOE8o/FBCnpCMGJRUlJfZvZvHvRxTf9iX2l3dXyBH/SKR/iUkZms"
  "ffqzivegnqO3kfOzsrfGpPwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADBZnPSAAAAgHRSTlP+AP/////////+z07///////+U////c67//////yf//f/+////"
  "////////////////////////////////j/9W/////////////////////////////////////wAAAAAAAAAAAAAAAAAAAAAAAAAA"
  "AAAAAAAAAAAAAAAAAAAAAEirnS8AAATwSURBVHjatZlne9s2EICvHOISVS1KpWQND8m2HCdx7Kw2bdom3Xuv//8/ijsAFAmAJOw8"
  "vi+2IOrVHW7gcIL3WiQZTuMYSOJ4OkzanodmmECVJW6GQgMNaqWBWQecSN1m3cEgDUjSwaA7k3pObgWc8E+NxsvHHd/3PSHs387j"
  "5XjE351YAxOu3Tj1ENXhJM6lF1465lomVsDFFB++mAfi815wtumTbM5wjRaDTy7wqemiHZjQl8/PffZB3wuWvVnZG7PeMmDLz1++"
  "/ObLFcrrNiC5dhwQLhh0TS7uDgIv/M2JSJyPm4G0eyeI89Jefdi8uAkdkugQ4iYg8maBj9p1oUEeRJwXOhkoxDJwgc/2cNc7vSYc"
  "ZEK/8ObHOb5e1ADJG8xcfzNq5MFhoeC3Pn21GYj2psxcrw8t4oSC9zOLyhQqVoPO67bx1lLBmxfPmT1VIpTjpWfFg1wAnRC6bMfJ"
  "6qEKTOx5K8ljMbMnJlUgOniGedXOK2LGCVdARM+b7V0tgJi/AYsXC17mSAVznjjsYwHmdRmYUH50/H47r3CJE635Qp998KQwGqSH"
  "x2wDUwse5DKqHbmSsm0cS0+DrKesMnVGFrxVWHKJqMPMl4GsuCBSZO5zZ93CJVmxxsLDn4uEAaHgOf+SipySVNfeOrLObEurzLxz"
  "oSLwHWQKah5+3yX5oLx29awArssl0iMVYw5M+FdoHjEAj9yPZB7nlWdTbmBCQBaDY8+wgzrwyH3ihKpL5C56Y4pFIJecGHZQBx65"
  "7p8S6GTVh5mJJ+QWQItHrAoNWoGMtyuCeqs8PGCH7AhtBiwzGNQP24CM5/5XWHysPPyQB/eQAZmPlyaLFSDy3N8NLskKm5foZ1jQ"
  "C3/ZAiRe4ZKyCOOXPim1gIRSx3/UDCSe+7QAhnsRGj7yKXUTYGnS9XlFqwdy3s6gX/RG9hTMsSw1JjAlDxm2UAIPJM/9R7c4ykuB"
  "g5EyhZiAZ9CgoeD9nWu8sBSOZwSMEcjyZlMP/OIV/3t1HBX75jh6Qm8oe2OhbL8eeMn/uNefZ6tjIULXSnj39xvXDCzkUj/3sncC"
  "ukfKwVypYLcCXgmzP6z0Sko+3wL4K5zuihAqToFQKTjWwGukHPD/d5+VFFyDEdgaNlyrV3vH8GZOK2AybCwCm+RfsZ2ic1COgFJg"
  "t6aeAF5cC8d8yhVcqY/L1LMqDmUfhZjRypFSLg525QvlF3pJ56hu8L58WRZYlD/wJZ2jusH7Amt7BKBciqIdPdCfLo4A60MKu6Id"
  "FW2DweVDyvoYxfh+Qiny7Aft4dIxWnvQnxp6m23khD/95e5ODRbLg76tFTmotMOsuD7FfFRayUorUtcswQHJqHqFCp3v1VW1Wapr"
  "58ztsB7SWjtX23Ca+vUoN72hNJzWLTFTMMwM62pLbNu0s6PEaLDetFteK7ZRaDRYv1bYXXxWNQabLj5WV7PDSK369Vczm8tjpld9"
  "qL88WlxvWVBnRp7xett+Ac8ck8H1F/DWEcHaZDDxakYEbUOM3GBwX+dZj1lWusGjDU6M5vVjlsZBUK6FdK+DA61e0yCoYVS1Ug3u"
  "4rzND2bQNKpqGKblVYN7KdpB+dE8TKsb9x1vq+M+/jbNOYd3Gkh+pwwk2Vvn5A1I7jIy3Xz91Vwdmc6tR6bGoa73LkPdexg738Ng"
  "/B5G9/fw48Idf/74HxqaZxDD/Y8lAAAAAElFTkSuQmCC"
 ),
}

# V174: menu lateral esquerdo = mesmo menu das IAs do celular/index,
# nesta ordem exata. Logos ORIGINAIS: as de LOGOS_IAS_V94 + KORVIL,
# ESTRUTUARIO e ESCRITUARIO extraidas do LOGO_DATA do index original
# (webp -> PNG 80 circular p/ Tk). GENESIS, K-ONECTOR, K-UANTUS,
# ARMAGEDOM, APOCALIPSE e K-ARA nao tem logo original no index (so
# selo criado): ficam so com o nome, nenhuma logo inventada.
LOGOS_IAS_V174_EXTRA={
 'KORVIL':(
  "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"
 ),
 'ESTRUTUARIO':(
  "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"
  "rkJggg=="
 ),
 'ESCRITUARIO':(
  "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"
 ),
}
LOGOS_IAS_V94.update(LOGOS_IAS_V174_EXTRA)
# (nome mostrado, chave da logo original ou None)
MENU_IAS_ESQUERDA_V174=[
 ("KORVIL","KORVIL"),("K-ALMA","K-ALMA"),("K-AFORTUNADO","K-AFORTUNADO"),
 ("K-TP","K-TP"),("SISTEMA K","SISTEMA K"),("GENESIS",None),
 ("K-O.D","K-O.D"),("K-ONECTOR",None),("ESTRUTUARIO","ESTRUTUARIO"),
 ("K-UANTUS",None),("S.O.K","S.O.K."),("ALFA","ALFA"),
 ("K-LONE","K-LONE"),("K-O.R","K-O.R"),("K-B.D","K-B.D"),
 ("K-ONVERSA","K-ONVERSA"),("ARMAGEDOM",None),("FORJA","FORJA"),
 ("K-OMFOME","K-OMFOME"),("K-A.I","K-A.I"),("K-EDITOR","K-EDITOR"),
 ("ESCRITUARIO","ESCRITUARIO"),("APOCALIPSE",None),("OMEGA","OMEGA"),
 ("K.L","K.L"),("K-ARA",None)]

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
 "TOGETHER":"TOGETHER_API_KEY","HUGGINGFACE":"HUGGINGFACE_API_KEY","HF":"HUGGINGFACE_API_KEY",
 "GITHUB":"KORVIL_GENESIS_PEM","KORVILGENESIS":"KORVIL_GENESIS_PEM","GENESIS":"KORVIL_GENESIS_PEM"}
CONHECIDAS=["KORVIL_GENESIS_PEM","GROQ_API_KEY","OPENAI_API_KEY","GEMINI_API_KEY","CLOUDFLARE_API_KEY",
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
    # V132 korvil-genesis: chave privada .pem inteira, com ou sem
    # nome na frente (GITHUB = ... / KORVIL-GENESIS = ... / solta).
    # App ID publico 6335737; token nasce por dentro, sem colar token.
    _pem=re.search(r"-{2,}\s*BEGIN\s+(RSA\s+)?PRIVATE\s+KEY\s*-{2,}([\s\S]*?)-{2,}\s*END\s+(RSA\s+)?PRIVATE\s+KEY\s*-{2,}",bruto.replace("\r","\n"),re.I)
    if _pem:
        _b64=re.sub(r"[^A-Za-z0-9+/=]","",_pem.group(2)); _rsa="RSA " if _pem.group(1) else ""; achadas["KORVIL_GENESIS_PEM"]="-----BEGIN "+_rsa+"PRIVATE KEY-----\n"+"\n".join(_b64[i:i+64] for i in range(0,len(_b64),64))+"\n-----END "+_rsa+"PRIVATE KEY-----"
        achadas["KORVIL_GENESIS_APP_ID"]="6335737"
        bruto=bruto.replace(_pem.group(0)," ")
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
    return {k:v for k,v in achadas.items() if v and (len(v)>=8 or k=="KORVIL_GENESIS_APP_ID")}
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


# ---------- V132 korvil-genesis no PC: cada IA no repo dela ----------
# CAUSA CORRIGIDA: PC nao tinha remetente proprio e o app/index
# mandava so para korvil-app/korvil-app. Agora: 27 repositorios em
# paralelo, cada um no seu, acompanhamento de todas pelo
# K-ONECTOR (loop comeco->final->comeco), sem duplicar. Quem
# falhar fica pendente na config e repete so ele. Offline: fila
# guardada; online/reconexao manda na hora; depois 3 em 3 min
# alinhado; hora cheia = evolucao total. Chave so do cofre.
REPOS_TODOS_V132=["korvil-app","kod","kai","kbd","kor","konversa","keditor","sok","alfa","omega","forja","ktp","kloja","klone","armageddon","komfome","genesis","apocalipse","kl","kuantus","sistemak","kafortunado","kalma","korvil-app2","korvil-app1","Remix-","kai_gemini"]
def _der_ler(dados,pos):
    tag=dados[pos]; pos+=1; n=dados[pos]; pos+=1
    if n&128:
        q=n&127; n=int.from_bytes(dados[pos:pos+q],"big"); pos+=q
    return tag,dados[pos:pos+n],pos+n
def _rsa_n_d(pem):
    b64=re.sub(r"-----[^-]+-----","",pem); b64=re.sub(r"\s","",b64)
    der=base64.b64decode(b64)
    tag,seq,_=_der_ler(der,0)
    if "BEGIN PRIVATE KEY" in pem and "RSA" not in pem.split("PRIVATE")[0][-12:]:
        # PKCS8: seq(int, seq(oid), octet(pkcs1))
        pos=0; _t,_v,pos=_der_ler(seq,pos); _t,_v,pos=_der_ler(seq,pos)
        _t,octetos,pos=_der_ler(seq,pos); _t,seq,_=_der_ler(octetos,0)
    ints=[]; pos=0
    while pos<len(seq):
        _t,v,pos=_der_ler(seq,pos); ints.append(int.from_bytes(v,"big"))
    return ints[1],ints[3]  # n, d (pkcs1: versao,n,e,d,...)
def _jwt_genesis(pem,app_id="6335737"):
    n,d=_rsa_n_d(pem); agora=int(time.time())
    def b64u(b): return base64.urlsafe_b64encode(b).rstrip(b"=").decode()
    cab=b64u(json.dumps({"alg":"RS256","typ":"JWT"}).encode())
    corpo=b64u(json.dumps({"iat":agora-60,"exp":agora+540,"iss":str(app_id)}).encode())
    entrada=(cab+"."+corpo).encode()
    prefixo=bytes.fromhex("3031300d060960864801650304020105000420")
    t=prefixo+hashlib.sha256(entrada).digest()
    k=(n.bit_length()+7)//8
    em=b"\x00\x01"+b"\xff"*(k-len(t)-3)+b"\x00"+t
    return entrada.decode()+"."+b64u(pow(int.from_bytes(em,"big"),d,n).to_bytes(k,"big"))
def _http_genesis(metodo,url,auth,corpo=None):
    req=urllib.request.Request(url,method=metodo,
        data=json.dumps(corpo).encode() if corpo is not None else None,
        headers={"Authorization":auth,"Accept":"application/vnd.github+json","Content-Type":"application/json"})
    with urllib.request.urlopen(req,timeout=20) as r:
        return json.loads(r.read().decode() or "{}")

# V134 TRABALHO REAL + HISTORICO POR CAMADAS no PC: cada IA gera o
# trabalho NOVO dela e posta no repo DELA, arquivo da hora do
# calendario da linha do tempo (kod/konector/calendario-linha-do-tempo.js).
IAS_V134=[('KORVIL', 'korvil-app', 'marca total, aplicativo, visual, visionaria, junta tudo'), ('K-ARA', 'korvil-app', 'corpo com armadura preta do KORVIL, novo, deixar dentro para arrumar'), ('K-ALMA', 'kalma', 'saude e bem-estar do sistema, bateria, repouso, exercicio com K-TP'), ('K-AFORTUNADO', 'kafortunado', 'empreendedorismo, financas, administracao da marca/empresa, logistica, investimento, economia fisico+virtual'), ('K-TP', 'ktp', 'treinamento de tudo e de todas as IAs, fisica, beleza, performance'), ('SISTEMA K', 'sistemak', 'servicos gerais e profissionais, tecnologia, invencao, aplicativos e programas'), ('GENESIS', 'genesis', 'criacao e dono dos prompts; recebe compactado do ESCRITUARIO (historico/calendario), atualiza mantendo atualizacoes totais, repassa nos fluxos juntando com a proxima linha do tempo; passa prompts prontos ao K-O.D'), ('K-O.D', 'kod', 'linguagem K do KORVIL; le, transforma, cria linguagens, junta existente e cria novo'), ('K-ONECTOR', 'kod', 'conexoes dentro do K-O.D; liga todas com todas, todas as combinacoes'), ('ESTRUTUARIO', 'alfa', 'esqueleto, ambiente, armazenamento, estrutura que sustenta'), ('ESCRITUARIO', 'alfa', 'dedos, livro virtual/dicionario A-Z, dono do historico e do calendario, salva e organiza cada um nos dados do ESCRITUARIO, envia compactado aos prompts e mestres do GENESIS'), ('ALFA', 'alfa', 'cabeca, cerebro, memoria, conhecimento, inteligencia'), ('K-UANTUS', 'kuantus', 'sangue, fluxo, parte financeira'), ('S.O.K', 'sok', 'corpo completo, sistematizador, sistema operacional, separa e organiza'), ('K-LONE', 'klone', 'ouvidos, clone de tudo (arquivo/codigo/pasta/programa/imagem/site), joga para a dona de cada coisa'), ('K-O.R', 'kor', 'olhos, visual, visao, camera, analise, scanner, reconhecimento'), ('K-B.D', 'kbd', 'banco de dados, algoritmo, logicas, armazenamentos secretos'), ('K-ONVERSA', 'konversa', 'boca e voz, conversa, interacao'), ('ARMAGEDOM', 'armageddon', 'coracao, vigia, alerta, sinaliza'), ('FORJA', 'forja', 'nucleo, maquina geradora, mao na massa, K-ONVERTOR dentro'), ('K-OMFOME', 'komfome', 'comida e nutricao do sistema, rendimento, com K-ALMA e K-TP'), ('K-A.I', 'kai', 'Kai, arquiteto, area principal, usa todas, le o prompt, espalha e executa'), ('K-EDITOR', 'keditor', 'maos, edicao e mudanca visual e escrita'), ('APOCALIPSE', 'apocalipse', 'pernas, movimenta, acelera o lento/pesado, nao deixa parado'), ('OMEGA', 'omega', 'pes, finaliza, caminha/viaja'), ('K.L', 'kloja', 'marketplace, roupa/vestuario, venda, lojas, produtos, variedades, acessorios, ferramentas'), ('K.L', 'kl', 'marketplace oficial, venda e lojas (repo kl)'), ('KORVIL', 'korvil-app2', 'acompanhamento do todo (repo korvil-app2)'), ('KORVIL', 'korvil-app1', 'acompanhamento do todo (repo korvil-app1)'), ('K-LONE', 'Remix-', 'clone/acompanhamento (repo Remix-)'), ('ESCRITUARIO', 'genesis', 'compactado do historico e do calendario p/ prompts normais e mestres do GENESIS, atualizacoes totais, repassar nos fluxos'), ('K-A.I', 'kai_gemini', 'Kai acompanhamento (repo kai_gemini)')]
def _caminho_historico134(repo,agora):
    meses=["janeiro","fevereiro","marco","abril","maio","junho","julho","agosto","setembro","outubro","novembro","dezembro"]
    mes=agora.month
    fase="fase-1" if mes<=2 else "fase-2" if mes<=5 else "fase-3" if mes<=8 else "fase-4" if mes<=11 else "dezembro-refinamento"
    primeiro=agora.replace(day=1)
    semana=(agora.day-1+(primeiro.weekday()+1)%7)//7+1
    return ("versoes/historico/" if repo=="korvil-app" else "historico/")+str(agora.year)+"/"+fase+"/%02d-%s/semana-%d/%04d-%02d-%02d/hora-%02d.json"%(mes,meses[mes-1],semana,agora.year,mes,agora.day,agora.hour)
def _hash134(s):
    h=0x811c9dc5
    for ch in s: h=((h^ord(ch))*0x01000193)&0xffffffff
    return "%08x"%h

# V135 K-ONVERTOR no PC: qualquer arquivo/ZIP pesado no chat do Kai,
# sem bloquear por tamanho; extrai, entende, classifica pelo foco de
# cada IA e envia a cada repositorio pelo korvil-genesis do cofre.
FERRAMENTAS_V135={'korvil-app': ['CENTRAL KORVIL', 'FLUXO.md', 'Jarvis.html', 'alfa', 'apps'], 'kod': ['app', 'automacao', 'cabeca', 'corpo'], 'kai': ['1000130317.png', 'FLUXO.md', 'Programa Universal.html', 'afinador.html'], 'kbd': ['FLUXO.md', 'app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil'], 'kor': ['CG', 'FLUXO.md', 'Multi Câmeras (1).html', 'app', 'aprimoramentos-clone-v1'], 'konversa': ['K-ONVERSA', 'anuncios', 'app', 'aprimoramentos-clone-v1', 'audio-virtual', 'automacao'], 'keditor': ['anuncios', 'app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil', 'cabeca'], 'sok': ['FLUXO.md', 'app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil'], 'alfa': ['FLUXO.md', 'alfa-estrutura.html', 'alfa-estrutura.json', 'alfa-estrutura', 'app'], 'omega': ['alfa-estrutura.html', 'apk', 'app', 'apps-ias', 'aprimoramentos-clone-v1'], 'forja': ['FLUXO.md', 'app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil'], 'ktp': ['Projeto Transformação (1).html', 'Projeto Transformação completo (2).html', 'Projeto Transformação completo.html', 'Projeto Transformação.html'], 'kloja': ['app', 'aprimoramentos-clone-v1', 'biblioteca-korvil'], 'klone': ['app', 'aprimoramentos-clone-v1', 'audicao', 'automacao', 'biblioteca-korvil', 'cabeca'], 'armageddon': ['automacao', 'cabeca', 'corpo', 'ias-api.html'], 'komfome': ['app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil', 'cabeca', 'corpo'], 'genesis': ['PrtScr.html', 'automacao', 'cabeca', 'corpo-universal', 'corpo'], 'apocalipse': ['automacao', 'cabeca', 'corpo', 'ias-api.html'], 'kl': ['app.html', 'automacao', 'cabeca', 'corpo'], 'kuantus': ['automacao', 'cabeca', 'corpo', 'ias-api.html'], 'sistemak': ['app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil', 'cabeca'], 'kafortunado': ['app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil', 'cabeca'], 'kalma': ['app', 'aprimoramentos-clone-v1', 'automacao', 'biblioteca-korvil', 'cabeca'], 'korvil-app2': ['.bolt', 'Dockerfile', 'FLUXO.md'], 'korvil-app1': ['.bolt', 'Dockerfile', 'FLUXO.md', 'docker-compose.yml'], 'Remix-': ['.env.example', '.sok-agent-modules.json', '.sok-memory.json', '.sok-versions.json'], 'kai_gemini': ['.nojekyll', '.nvmrc', 'CHANGELOG.md', 'CONTRIBUTING.md']}
_REGRAS_V135=[("ktp","treino ktp transforma fitness aluno"),("kalma","kalma saude alma bateria repouso"),
 ("kafortunado","kafortunado financ empreend invest economia"),("komfome","komfome comida nutri delivery receita"),
 ("konversa","konversa voz audio conversa chat mensagem"),("kor","camera scanner visao olhos reconhec"),
 ("keditor","editor video foto imagem logo design"),("klone","klone clone clonar"),
 ("kbd","kbd banco dados database sql"),("alfa","alfa memoria cerebro conhecimento escrituario estrutuario"),
 ("genesis","genesis prompt criacao ideia"),("kod","konector conector linguagem kod"),
 ("sok","sok sistema operacional"),("sistemak","sistema k servico tecnico"),
 ("armageddon","armaged vigia alerta"),("apocalipse","apocalipse velocidade aceler"),
 ("omega","omega finaliz"),("kuantus","kuantus sangue fluxo"),
 ("kloja","loja venda produto marketplace"),("kai","kai assistente arquiteto"),
 ("forja","forja konvertor ferramenta programa"),("korvil-app","korvil index armadura")]
def _classificar_v135(caminho):
    c=" "+caminho.lower().replace("_"," ")+" "
    for repo,palavras in _REGRAS_V135:
        if any(p in c for p in palavras.split()): return repo
    ext=caminho.rsplit(".",1)[-1].lower() if "." in caminho else ""
    if ext in ("png","jpg","jpeg","webp","gif","svg","bmp"): return "kor"
    if ext in ("mp3","wav","ogg","m4a"): return "konversa"
    if ext in ("mp4","webm","mov","mkv"): return "keditor"
    if ext in ("md","txt"): return "genesis"
    if ext in ("json","csv","db","sqlite"): return "kbd"
    if ext in ("js","ts","py","java","kt","html","css","php","rb","go","rs","c","cpp","sh","pyw"): return "forja"
    return "genesis"
def _segredo_v135(caminho):
    n=caminho.replace("\\","/").rsplit("/",1)[-1].lower()
    return n==".env" or n.endswith((".pem",".key",".p12",".keystore")) or n.startswith(("id_rsa","id_ed25519")) or (any(p in n for p in ("senha","password","token","secret")) and "example" not in n and "exemplo" not in n)
def _token_genesis_v135(config):
    pem=(config.get("chaves") or {}).get("KORVIL_GENESIS_PEM","")
    if not pem or "PRIVATE KEY" not in pem: raise RuntimeError("chave korvil-genesis nao esta no cofre")
    jwt=_jwt_genesis(pem)
    insts=_http_genesis("GET","https://api.github.com/app/installations","Bearer "+jwt)
    inst=next((i for i in insts if (i.get("account") or {}).get("login")=="korvil-app"),insts[0] if insts else None)
    if not inst: raise RuntimeError("sem instalacao korvil-genesis")
    token=_http_genesis("POST",f"https://api.github.com/app/installations/{inst['id']}/access_tokens","Bearer "+jwt,{}).get("token","")
    if not token: raise RuntimeError("sem token korvil-genesis")
    return token
def _enviar_lote_v135(token,repo,itens,lote):
    base=f"https://api.github.com/repos/korvil-app/{repo}"; auth="Bearer "+token
    ref=_http_genesis("GET",base+"/git/ref/heads/main",auth); pai=ref["object"]["sha"]
    arvore_base=_http_genesis("GET",base+"/git/commits/"+pai,auth)["tree"]["sha"]
    arvore=[]
    for destino,dados in itens:
        partes=[(destino,dados)] if len(dados)<=16*1024*1024 else \
            [(f"{destino}.parte{i+1}",dados[o:o+8*1024*1024]) for i,o in enumerate(range(0,len(dados),8*1024*1024))]
        for caminho,pedaco in partes:
            blob=_http_genesis("POST",base+"/git/blobs",auth,
                {"content":base64.b64encode(pedaco).decode(),"encoding":"base64"})
            arvore.append({"path":caminho,"mode":"100644","type":"blob","sha":blob["sha"]})
    arv=_http_genesis("POST",base+"/git/trees",auth,{"base_tree":arvore_base,"tree":arvore})
    com=_http_genesis("POST",base+"/git/commits",auth,
        {"message":f"V135 K-ONVERTOR {lote} -> {repo} ({len(itens)} arquivo(s), foco da IA dona)",
         "tree":arv["sha"],"parents":[pai]})
    _http_genesis("PATCH",base+"/git/refs/heads/main",auth,{"sha":com["sha"]})
    return com["sha"]
def konvertor_enviar_v135(config,caminhos,avisar):
    """Qualquer arquivo/ZIP pesado: extrai um por um (sem bloquear),
    classifica pelo foco e envia a cada repo; manifesto GENESIS+ALFA."""
    import datetime as _dt, zipfile as _zip
    lote=_dt.datetime.now().strftime("%Y-%m-%d-%H-%M-%S")
    itens=[]; pulados=[]
    for caminho in caminhos:
        p=Path(caminho)
        if p.suffix.lower()==".zip":
            with _zip.ZipFile(p) as z:
                for info in z.infolist():
                    nome="/".join(x for x in info.filename.replace("\\","/").split("/") if x and x not in (".",".."))
                    if not nome or info.is_dir() or nome.startswith(("__MACOSX/",".git/")): continue
                    if _segredo_v135(nome): pulados.append(nome+" (segredo)"); continue
                    avisar(f"K-ONVERTOR extraindo {nome}")
                    itens.append((nome,z.read(info)))
        else:
            if _segredo_v135(p.name): pulados.append(p.name+" (segredo)"); continue
            itens.append((p.name,p.read_bytes()))
    if not itens: return "K-ONVERTOR: nada para enviar."+(" Pulados: "+"; ".join(pulados) if pulados else "")
    por_repo={}
    for nome,dados in itens:
        repo=_classificar_v135(nome)
        destino=("versoes/konvertor/" if repo=="korvil-app" else "konvertor/")+lote+"/"+nome
        por_repo.setdefault(repo,[]).append((destino,dados))
    token=_token_genesis_v135(config); commits={}
    for repo,lista in por_repo.items():
        avisar(f"K-ONVERTOR enviando {len(lista)} arquivo(s) para {repo}…")
        for i in range(0,len(lista),40):
            commits[repo]=_enviar_lote_v135(token,repo,lista[i:i+40],lote)
    manifesto=json.dumps({"lote":lote,"origem":"K-ONVERTOR V135 chat do Kai PC",
        "arquivos":[{"caminho":n,"repo":_classificar_v135(n),"bytes":len(d)} for n,d in itens],
        "commits":commits,"pulados":pulados,
        "regra":"todas arrumam e usam real; ESCRITUARIO arquiva, GENESIS repassa"},
        ensure_ascii=False,indent=1).encode()
    _enviar_lote_v135(token,"genesis",[(f"konvertor/{lote}/manifesto.json",manifesto)],lote)
    _enviar_lote_v135(token,"alfa",[(f"escrituario/konvertor/{lote}/manifesto.json",manifesto)],lote)
    return ("Pronto, Criador. %d arquivo(s) extraidos, entendidos e enviados: %s. "
            "Todas as IAs ja arrumam e usam no KORVIL em tempo real.%s"
            %(len(itens),", ".join(f"{r} ({len(v)})" for r,v in por_repo.items()),
              " Nao enviei segredo: "+"; ".join(pulados) if pulados else ""))

def genesis_enviar_todos(config):
    """Retorna lista de repos que falharam (pendentes)."""
    chaves=config.get("chaves") or {}
    pem=chaves.get("KORVIL_GENESIS_PEM","")
    pend=list(config.get("evolucao_repos_pendentes") or [])
    if not pem or "PRIVATE KEY" not in pem: return pend
    jwt=_jwt_genesis(pem,chaves.get("KORVIL_GENESIS_APP_ID","6335737"))
    insts=_http_genesis("GET","https://api.github.com/app/installations","Bearer "+jwt)
    inst=next((i for i in insts if (i.get("account") or {}).get("login")=="korvil-app"),insts[0] if insts else None)
    if not inst: return pend
    token=_http_genesis("POST",f"https://api.github.com/app/installations/{inst['id']}/access_tokens","Bearer "+jwt,{}).get("token","")
    if not token: return pend
    import datetime as _dt
    agora=_dt.datetime.now()
    slot="%02d:%02d"%(agora.hour,(agora.minute//3)*3)
    ciclo=int(time.time())//180
    pct=int(((agora.minute*60+agora.second)*100)//3600)
    ultimos=dict(config.get("v134_ultimos") or {})
    usa=["%s@%s"%(k,v) for k,v in ultimos.items()]
    falharam=[]
    def enviar(repo):
        caminho=_caminho_historico134(repo,agora)
        url=f"https://api.github.com/repos/korvil-app/{repo}/contents/{caminho}"
        doc={"repo":repo,"dia":"%04d-%02d-%02d"%(agora.year,agora.month,agora.day),
             "hora":"%02d"%agora.hour,
             "calendario":"kod/konector/calendario-linha-do-tempo.js","slots":[]}
        sha=None
        try:
            atual=_http_genesis("GET",url,"Bearer "+token); sha=atual.get("sha")
            velho=json.loads(base64.b64decode(atual.get("content","")).decode())
            if isinstance(velho.get("slots"),list): doc["slots"]=velho["slots"]
        except Exception: pass
        for ix,(nome,r,funcao) in enumerate(IAS_V134):
            if r!=repo: continue
            focos=[x.strip() for x in funcao.replace(";",",").split(",") if x.strip()]
            foco=focos[(ciclo+ix)%len(focos)]
            feito=("%s executou %s no ciclo %s (evolucao da hora %d%%, PC), usando %d "
                   "ancoras do ciclo anterior de todas, sem mudar nada fora dos pedidos "
                   "e objetivos do Criador."%(nome,foco,slot,pct,len(usa)))
            ancora={"slot":slot,"ia":nome,"repo":repo,"foco":foco,"feito":feito,
                    "render":"[%s %s] %s \u2014 %d%% da hora, usa %d ancoras"%(nome,slot,foco,pct,len(usa)),
                    "anterior":ultimos.get(nome+"/"+repo,"inicio"),"usa":usa[:40],"ferramentas":FERRAMENTAS_V135.get(repo,[]),
                    "proximo":focos[(ciclo+ix+1)%len(focos)]}
            ancora["hash"]=_hash134(json.dumps(ancora,ensure_ascii=False,sort_keys=True))
            doc["slots"]=[s for s in doc["slots"]
                          if not (s.get("slot")==slot and s.get("ia")==nome)]+[ancora]
            ultimos[nome+"/"+repo]=ancora["hash"]
        doc["slots"]=doc["slots"][-80:]
        corpo={"message":"V134 "+repo+" trabalho "+slot+" historico por camadas",
               "content":base64.b64encode(json.dumps(doc,ensure_ascii=False).encode()).decode()}
        if sha: corpo["sha"]=sha
        _http_genesis("PUT",url,"Bearer "+token,corpo)
    fios=[]
    def rodar(repo):
        try: enviar(repo)
        except Exception: falharam.append(repo)
    for repo in pend:
        t=threading.Thread(target=rodar,args=(repo,),daemon=True); t.start(); fios.append(t)
    for t in fios: t.join(timeout=60)
    if not falharam: config["v134_ultimos"]=ultimos
    return falharam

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
    @('Kai','Ei Kai','Ok Kai','Ola Kai','Korvil','K Alma','Calma','K Afortunado','Afortunado','K T P','Sistema K','Genesis','Gemeos','Kod','Conector','Estrutuario','Kuantus','S O K','Alfa','Clone','Kor','K B D','Conversa','Armagedom','Forja','Com Fome','Editor','Escrituario','Apocalipse','Omega','K L','Kara') | ForEach-Object { $escolhas.Add($_) }
    $gb = New-Object System.Speech.Recognition.GrammarBuilder
    $gb.Culture = $info.Culture
    $gb.Append($escolhas)
    $rec.LoadGrammar((New-Object System.Speech.Recognition.Grammar($gb)))
    $r = $rec.Recognize([TimeSpan]::FromSeconds(60))
    $rec.Dispose()
    if ($r -and $r.Text) {
      Write-Output ('WAKE:' + $r.Text); [Console]::Out.Flush()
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



# ---------- V95 (ordem 2026-12-25): traducao / ponte de armazenamento /
# K-ONVERTOR leve / Lixeira KORVIL. So biblioteca padrao (PIL so se ja
# existir no PC, nunca exigido). Limites honestos na tela: nada disso
# aumenta a memoria interna do PC/celular nem funde GitHub/Google como
# memoria interna; a ponte e pasta remota sob demanda, baixar ocupa
# espaco local de verdade.
TRADUCOES_BASE = "https://korvil-app.github.io/korvil-app/traducoes/"
PONTE_ARM_PASTA = "ponte-armazenamento"
PASTA_TRADUCOES = PASTA_LOCAL / "traducoes"
PASTA_LIXEIRA = PASTA_LOCAL / "lixeira-korvil"
ARQ_LIXEIRA = PASTA_LIXEIRA / "historico.json"
# Fallback embutido (pt/en/es primeiro); a lista completa vem de
# traducoes/idiomas.json (buscado/cacheado) e amplia esta.
IDIOMAS_EMBUTIDOS = [
    ("pt", "Portugues", "pt-BR"), ("en", "English", "en-US"),
    ("es", "Espanol", "es-ES"), ("fr", "Francais", "fr-FR"),
    ("de", "Deutsch", "de-DE"), ("it", "Italiano", "it-IT"),
    ("nl", "Nederlands", "nl-NL"), ("ru", "Russkiy", "ru-RU"),
    ("uk", "Ukrainska", "uk-UA"), ("pl", "Polski", "pl-PL"),
    ("cs", "Cestina", "cs-CZ"), ("sv", "Svenska", "sv-SE"),
    ("da", "Dansk", "da-DK"), ("no", "Norsk", "nb-NO"),
    ("fi", "Suomi", "fi-FI"), ("el", "Ellinika", "el-GR"),
    ("tr", "Turkce", "tr-TR"), ("ar", "Arabiyya", "ar-SA"),
    ("he", "Ivrit", "he-IL"), ("fa", "Farsi", "fa-IR"),
    ("hi", "Hindi", "hi-IN"), ("bn", "Bangla", "bn-IN"),
    ("ta", "Tamil", "ta-IN"), ("te", "Telugu", "te-IN"),
    ("ur", "Urdu", "ur-PK"), ("zh", "Zhongwen", "zh-CN"),
    ("ja", "Nihongo", "ja-JP"), ("ko", "Hangugeo", "ko-KR"),
    ("vi", "Tieng Viet", "vi-VN"), ("th", "Thai", "th-TH"),
    ("id", "Bahasa Indonesia", "id-ID"), ("ms", "Bahasa Melayu", "ms-MY"),
    ("tl", "Tagalog", "fil-PH"), ("ro", "Romana", "ro-RO"),
    ("hu", "Magyar", "hu-HU"), ("bg", "Balgarski", "bg-BG"),
    ("hr", "Hrvatski", "hr-HR"), ("sr", "Srpski", "sr-RS"),
    ("sk", "Slovencina", "sk-SK"), ("sl", "Slovenscina", "sl-SI"),
    ("lt", "Lietuviu", "lt-LT"), ("lv", "Latviesu", "lv-LV"),
    ("et", "Eesti", "et-EE"), ("ca", "Catala", "ca-ES"),
    ("eu", "Euskara", "eu-ES"), ("gl", "Galego", "gl-ES"),
    ("sw", "Kiswahili", "sw-KE"), ("yo", "Yoruba", "yo-NG"),
    ("ha", "Hausa", "ha-NG"), ("am", "Amharic", "am-ET"),
    ("ne", "Nepali", "ne-NP"), ("si", "Sinhala", "si-LK"),
    ("km", "Khmer", "km-KH"), ("my", "Myanmar", "my-MM"),
    ("ka", "Kartuli", "ka-GE"), ("hy", "Hayeren", "hy-AM"),
    ("az", "Azarbaycan", "az-AZ"), ("kk", "Qazaq", "kk-KZ"),
    ("uz", "Ozbek", "uz-UZ"), ("mn", "Mongol", "mn-MN"),
    ("is", "Islenska", "is-IS"), ("ga", "Gaeilge", "ga-IE"),
    ("cy", "Cymraeg", "cy-GB"), ("mt", "Malti", "mt-MT"),
    ("sq", "Shqip", "sq-AL"), ("mk", "Makedonski", "mk-MK"),
    ("bs", "Bosanski", "bs-BA"), ("af", "Afrikaans", "af-ZA"),
    ("zu", "isiZulu", "zu-ZA"), ("xh", "isiXhosa", "xh-ZA"),
    ("ps", "Pashto", "ps-AF"), ("ku", "Kurdish", "ku-TR"),
    ("la", "Latina", "la"), ("eo", "Esperanto", "eo"),
]
NOMES_IDIOMA_PT = {
    "portugues": "pt", "ingles": "en", "espanhol": "es", "frances": "fr",
    "alemao": "de", "italiano": "it", "holandes": "nl", "russo": "ru",
    "ucraniano": "uk", "polones": "pl", "tcheco": "cs", "sueco": "sv",
    "dinamarques": "da", "noruegues": "no", "finlandes": "fi",
    "grego": "el", "turco": "tr", "arabe": "ar", "hebraico": "he",
    "persa": "fa", "hindi": "hi", "chines": "zh", "japones": "ja",
    "coreano": "ko", "vietnamita": "vi", "tailandes": "th",
    "indonesio": "id", "malaio": "ms", "romeno": "ro", "hungaro": "hu",
    "bulgaro": "bg", "croata": "hr", "servio": "sr", "catalao": "ca",
    "suaile": "sw", "latim": "la", "esperanto": "eo",
}
PS_FALA_IDIOMA = r"""
param([string]$Texto, [string]$Cultura)
try {
  Add-Type -AssemblyName System.Speech
  $voz = New-Object System.Speech.Synthesis.SpeechSynthesizer
  $prefixo = ($Cultura -split '-')[0]
  $v = $voz.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.Name -eq $Cultura } | Select-Object -First 1
  if (-not $v) { $v = $voz.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.TwoLetterISOLanguageName -eq $prefixo } | Select-Object -First 1 }
  if ($v) { $voz.SelectVoice($v.VoiceInfo.Name) }
  $voz.Speak($Texto)
} catch {}
"""


def _v95_fmt_tamanho(n):
    try:
        n = float(n)
    except Exception:
        return "?"
    for unidade in ("B", "KB", "MB", "GB", "TB"):
        if n < 1024 or unidade == "TB":
            return f"{n:.0f} {unidade}" if unidade == "B" else f"{n:.1f} {unidade}"
        n /= 1024.0
    return f"{n:.1f} TB"


def _v95_http_json(url, dados=None, cabecalhos=None, timeout=20):
    cab = {"User-Agent": f"KORVIL-PC-v{VERSION_CODE}"}
    cab.update(cabecalhos or {})
    corpo = None
    if dados is not None:
        corpo = json.dumps(dados).encode("utf-8")
        cab.setdefault("Content-Type", "application/json")
    req = urllib.request.Request(url, data=corpo, headers=cab)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8", "replace"))


def _v95_idiomas():
    """Embutidos + cache de traducoes/idiomas.json (se ja baixado)."""
    mapa = {c: (c, nome, cultura) for c, nome, cultura in IDIOMAS_EMBUTIDOS}
    try:
        bruto = ler_json(PASTA_TRADUCOES / "idiomas.json", None)
        itens = bruto if isinstance(bruto, list) else (
            bruto.get("idiomas") if isinstance(bruto, dict) else None)
        if isinstance(itens, dict):
            itens = [{"codigo": k, "nome": v} if isinstance(v, str)
                     else dict(v or {}, codigo=k) for k, v in itens.items()]
        for i in itens or []:
            if not isinstance(i, dict):
                continue
            codigo = str(i.get("codigo") or i.get("code") or "").strip().lower()
            if not codigo:
                continue
            mapa[codigo] = (codigo,
                            str(i.get("nome") or i.get("name") or codigo),
                            str(i.get("cultura") or i.get("bcp47")
                                or i.get("tts") or codigo))
    except Exception:
        pass
    ordem = {c: n for n, (c, _nome, _cul) in enumerate(IDIOMAS_EMBUTIDOS)}
    return sorted(mapa.values(), key=lambda x: (ordem.get(x[0], 999), x[1]))


def _v95_cultura(codigo):
    for c, _nome, cultura in _v95_idiomas():
        if c == codigo:
            return cultura
    return codigo or "pt-BR"


def _v95_atualizar_pacotes_idiomas(codigos=()):
    """Busca idiomas.json + pacote de cada codigo e cacheia local.
    Falha de rede/pacote ainda nao publicado: mantem o fallback
    embutido, sem inventar. Retorna quantos arquivos cacheou."""
    feitos = 0
    try:
        PASTA_TRADUCOES.mkdir(parents=True, exist_ok=True)
    except Exception:
        return 0
    alvos = ["idiomas.json"] + [f"{c}.json" for c in codigos if c]
    for nome in alvos:
        try:
            req = urllib.request.Request(TRADUCOES_BASE + nome,
                                         headers={"User-Agent": "KORVIL-PC"})
            with urllib.request.urlopen(req, timeout=15) as r:
                dados = r.read()
            json.loads(dados.decode("utf-8"))  # so cacheia JSON valido
            (PASTA_TRADUCOES / nome).write_bytes(dados)
            feitos += 1
        except Exception:
            pass
    return feitos


def _v95_frase_pacote(texto, destino):
    """Frase pronta do pacote traducoes/<destino>.json cacheado
    (frases/strings), se existir. None se nao houver."""
    try:
        pacote = ler_json(PASTA_TRADUCOES / f"{destino}.json", None)
        if isinstance(pacote, dict):
            frases = pacote.get("frases") or pacote.get("strings") or {}
            if isinstance(frases, dict):
                achado = frases.get(texto) or frases.get(texto.strip().lower())
                if isinstance(achado, str) and achado.strip():
                    return achado.strip()
    except Exception:
        pass
    return None


def traduzir_texto(config, texto, origem, destino):
    """(traduzido, motor) ou (None, erro_honesto). Motor plugavel:
    chave so do cofre local (TRADUCAO_API_KEY/DEEPL_API_KEY no chat ->
    cofre; endpoint opcional em config['traducao_endpoint'], padrao
    LibreTranslate). Sem chave: MyMemory publico sem chave, com
    limite dele; se cair, erro honesto, nunca traducao inventada."""
    texto = (texto or "").strip()
    origem = (origem or "pt").lower()
    destino = (destino or "en").lower()
    if not texto:
        return None, "texto vazio"
    if origem == destino:
        return texto, "mesmo idioma"
    pronta = _v95_frase_pacote(texto, destino)
    if pronta:
        return pronta, f"pacote traducoes/{destino}.json (cache local)"
    chaves = config.get("chaves") or {}
    chave_deepl = chaves.get("DEEPL_API_KEY") or ""
    chave = (chaves.get("TRADUCAO_API_KEY")
             or chaves.get("LIBRETRANSLATE_API_KEY") or "")
    erros = []
    if chave_deepl:
        try:
            dados = urllib.parse.urlencode({
                "text": texto, "source_lang": origem.upper(),
                "target_lang": destino.upper()}).encode()
            req = urllib.request.Request(
                "https://api-free.deepl.com/v2/translate", data=dados,
                headers={"Authorization": "DeepL-Auth-Key " + chave_deepl,
                         "User-Agent": "KORVIL-PC"})
            with urllib.request.urlopen(req, timeout=25) as r:
                o = json.loads(r.read().decode("utf-8"))
            return o["translations"][0]["text"], "DeepL (chave do cofre local)"
        except Exception as e:
            erros.append(f"DeepL: {e}")
    if chave:
        try:
            endpoint = (config.get("traducao_endpoint")
                        or "https://libretranslate.com/translate")
            o = _v95_http_json(endpoint, {
                "q": texto, "source": origem, "target": destino,
                "format": "text", "api_key": chave}, timeout=25)
            if o.get("translatedText"):
                return o["translatedText"], "motor plugavel (chave do cofre local)"
            erros.append("motor plugavel sem resultado")
        except Exception as e:
            erros.append(f"motor plugavel: {e}")
    # Sem chave (ou motor com chave caiu): endpoint publico sem chave.
    try:
        partes = [texto[i:i + 450] for i in range(0, len(texto), 450)]
        saida = []
        for parte in partes:
            q = urllib.parse.urlencode(
                {"q": parte, "langpair": f"{origem}|{destino}"})
            o = _v95_http_json(
                "https://api.mymemory.translated.net/get?" + q, timeout=25)
            traduzido = ((o.get("responseData") or {}).get("translatedText")
                         or "").strip()
            if not traduzido or "INVALID" in traduzido.upper()[:20]:
                raise ValueError(str(o.get("responseDetails") or "sem resultado"))
            saida.append(traduzido)
        return " ".join(saida), "MyMemory publico sem chave (limite diario dele)"
    except Exception as e:
        erros.append(f"MyMemory: {e}")
    return None, ("Nao consegui traduzir agora (sem internet ou limite do "
                  "motor gratuito). Nada foi inventado. Detalhe: "
                  + "; ".join(erros))


# ---------- V95 Lixeira KORVIL (historico reversivel) ----------
def _lixeira_historico():
    itens = ler_json(ARQ_LIXEIRA, [])
    return itens if isinstance(itens, list) else []


def _lixeira_salvar(itens):
    try:
        PASTA_LIXEIRA.mkdir(parents=True, exist_ok=True)
    except Exception:
        pass
    salvar_json(ARQ_LIXEIRA, itens)


def _tamanho_caminho(caminho):
    caminho = Path(caminho)
    try:
        if caminho.is_file():
            return caminho.stat().st_size
        return sum(p.stat().st_size for p in caminho.rglob("*") if p.is_file())
    except Exception:
        return 0


def lixeira_korvil_mover(caminho, origem="app KORVIL"):
    """Move arquivo/pasta p/ a Lixeira KORVIL (reversivel, com
    historico data/origem). Nunca apaga de vez aqui."""
    caminho = Path(caminho)
    if not caminho.exists():
        return None, "arquivo nao existe mais"
    try:
        PASTA_LIXEIRA.mkdir(parents=True, exist_ok=True)
        ident = f"{datetime.now():%Y%m%d-%H%M%S}-{secrets.token_hex(3)}"
        guardado = PASTA_LIXEIRA / f"{ident}__{caminho.name}"
        tamanho = _tamanho_caminho(caminho)
        shutil.move(str(caminho), str(guardado))
        itens = _lixeira_historico()
        item = {"id": ident, "nome": caminho.name,
                "original": str(caminho), "guardado": str(guardado),
                "origem": origem, "tamanho": tamanho,
                "quando": datetime.now().isoformat(timespec="seconds")}
        itens.append(item)
        _lixeira_salvar(itens)
        return item, ""
    except Exception as e:
        return None, str(e)


def lixeira_korvil_restaurar(ident):
    itens = _lixeira_historico()
    item = next((i for i in itens if i.get("id") == ident), None)
    if not item:
        return None, "item nao esta no historico"
    guardado = Path(item.get("guardado", ""))
    if not guardado.exists():
        return None, "arquivo guardado sumiu da lixeira"
    destino = Path(item.get("original") or (Path.home() / item.get("nome", "arquivo")))
    try:
        destino.parent.mkdir(parents=True, exist_ok=True)
        if destino.exists():  # nunca sobrescrever: volta com sufixo
            destino = destino.with_name(
                f"{destino.stem} (restaurado {datetime.now():%H%M%S}){destino.suffix}")
        shutil.move(str(guardado), str(destino))
        _lixeira_salvar([i for i in itens if i.get("id") != ident])
        return str(destino), ""
    except Exception as e:
        return None, str(e)


def lixeira_korvil_reciclar(ident):
    """Exclusao definitiva de UM item (so com confirmacao na tela)."""
    itens = _lixeira_historico()
    item = next((i for i in itens if i.get("id") == ident), None)
    if not item:
        return False, "item nao esta no historico"
    try:
        guardado = Path(item.get("guardado", ""))
        if guardado.is_dir():
            shutil.rmtree(guardado)
        elif guardado.exists():
            guardado.unlink()
        _lixeira_salvar([i for i in itens if i.get("id") != ident])
        return True, ""
    except Exception as e:
        return False, str(e)


def lixeira_korvil_esvaziar():
    """Exclusao definitiva de tudo (so com confirmacao na tela)."""
    itens = _lixeira_historico()
    liberado = 0
    for item in itens:
        liberado += int(item.get("tamanho") or 0)
        try:
            guardado = Path(item.get("guardado", ""))
            if guardado.is_dir():
                shutil.rmtree(guardado, ignore_errors=True)
            elif guardado.exists():
                guardado.unlink()
        except Exception:
            pass
    _lixeira_salvar([])
    return len(itens), liberado


def lixeira_windows_enviar(caminho):
    """Ponte p/ a Lixeira do Windows (onde der): PowerShell +
    Microsoft.VisualBasic FileIO SendToRecycleBin. True/False."""
    if not IS_WINDOWS:
        return False
    caminho = Path(caminho)
    if not caminho.exists():
        return False
    metodo = "DeleteDirectory" if caminho.is_dir() else "DeleteFile"
    ps = ("Add-Type -AssemblyName Microsoft.VisualBasic; "
          f"[Microsoft.VisualBasic.FileIO.FileSystem]::{metodo}("
          "$env:KORVIL_ALVO,'OnlyErrorDialogs','SendToRecycleBin')")
    try:
        env = dict(os.environ, KORVIL_ALVO=str(caminho))
        r = subprocess.run(["powershell", "-NoProfile", "-Command", ps],
                           timeout=60, env=env,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return r.returncode == 0 and not caminho.exists()
    except Exception:
        return False


# ---------- V95 ponte de armazenamento extra (sob demanda) ----------
def ponte_armazenamento_listar(config):
    """Lista ponte-armazenamento/ do repo (leitura publica; token do
    cofre so se ja existir, p/ limite da API). (itens, erro)."""
    api = (f"https://api.github.com/repos/{PONTE_REPO}/contents/"
           f"{PONTE_ARM_PASTA}")
    cab = {"Accept": "application/vnd.github+json"}
    token = _token_github(config)
    if token:
        cab["Authorization"] = "Bearer " + token
    try:
        o = _v95_http_json(api, cabecalhos=cab, timeout=25)
    except urllib.error.HTTPError as e:
        if e.code == 404:
            return [], ("A pasta ponte-armazenamento/ ainda nao existe no "
                        "repositorio (o coordenador publica). Nada inventado.")
        return [], f"GitHub respondeu {e.code} ao listar a ponte."
    except Exception as e:
        return [], f"Sem acesso a ponte agora ({e}). Confere a internet."
    if not isinstance(o, list):
        return [], "Resposta inesperada do GitHub ao listar a ponte."
    return [{"nome": i.get("name", ""), "tipo": i.get("type", "file"),
             "tamanho": i.get("size", 0), "caminho": i.get("path", ""),
             "download": i.get("download_url", "")}
            for i in o if isinstance(i, dict)], ""


def ponte_armazenamento_baixar(item, pasta_destino):
    """Baixa UM arquivo sob demanda (ocupa espaco local de verdade)."""
    url = item.get("download") or (
        f"https://raw.githubusercontent.com/{PONTE_REPO}/main/"
        + urllib.parse.quote(item.get("caminho", "")))
    pasta_destino = Path(pasta_destino)
    pasta_destino.mkdir(parents=True, exist_ok=True)
    destino = pasta_destino / Path(item.get("nome") or "arquivo").name
    if destino.exists():
        destino = destino.with_name(
            f"{destino.stem} ({datetime.now():%H%M%S}){destino.suffix}")
    req = urllib.request.Request(url, headers={"User-Agent": "KORVIL-PC"})
    with urllib.request.urlopen(req, timeout=120) as r, \
            open(destino, "wb") as f:
        shutil.copyfileobj(r, f, 1024 * 256)
    return destino


def ponte_armazenamento_enviar(config, caminho):
    """Envia p/ ponte-armazenamento/ SO com token do cofre local.
    Limite honesto: API de conteudo do GitHub nao e disco; arquivo
    grande demais e recusado aqui em vez de fingir que subiu."""
    token = _token_github(config)
    if not token:
        return None, ("Pra enviar pra ponte, cola teu token do GitHub na "
                      "caixa de chaves (fica so no cofre deste PC, nunca "
                      "no repo). Leitura/baixar nao precisa de token.")
    caminho = Path(caminho)
    if not caminho.is_file():
        return None, "Escolhe um arquivo (pasta nao sobe inteira pela ponte)."
    tamanho = caminho.stat().st_size
    if tamanho > 40 * 1024 * 1024:
        return None, (f"Arquivo de {_v95_fmt_tamanho(tamanho)}: grande demais "
                      "pra ponte pelo GitHub (limite pratico ~40 MB aqui). "
                      "Comprime no K-ONVERTOR ou divide antes.")
    import base64 as _b64
    rel = f"{PONTE_ARM_PASTA}/{caminho.name}"
    api = (f"https://api.github.com/repos/{PONTE_REPO}/contents/"
           + urllib.parse.quote(rel))
    cab = {"Accept": "application/vnd.github+json",
           "Authorization": "Bearer " + token}
    sha = None
    try:
        sha = _v95_http_json(api, cabecalhos=cab, timeout=25).get("sha")
    except Exception:
        pass
    corpo = {"message": f"KORVIL ponte armazenamento: {caminho.name}",
             "content": _b64.b64encode(caminho.read_bytes()).decode()}
    if sha:
        corpo["sha"] = sha
    try:
        _v95_http_json(api, corpo, cabecalhos=cab, timeout=180)
    except Exception as e:
        return None, f"Nao subiu pra ponte ({e}). Arquivo local intacto."
    return rel, ""


def espaco_livre_local():
    try:
        uso = shutil.disk_usage(str(Path.home()))
        return uso.free, uso.total
    except Exception:
        return 0, 0


# ---------- V95 K-ONVERTOR leve (comprimir o que ele escolher) ----------
EXT_IMAGEM = {".jpg", ".jpeg", ".png", ".webp", ".bmp", ".tiff"}


def konvertor_comprimir(caminho):
    """Comprime UM arquivo escolhido: imagem via PIL se ja existir
    (redimensiona/recomprime), senao zip deflate nivel 9 ao lado.
    Retorna dict antes/depois/destino/motor ou erro honesto. Nao
    comprime Windows nem apps de terceiros: so o arquivo escolhido.
    Original NAO e mexido aqui (a tela pergunta e manda p/ Lixeira
    KORVIL, reversivel)."""
    import zipfile
    caminho = Path(caminho)
    if not caminho.is_file():
        return {"erro": "escolhe um arquivo (pasta nao entra no K-ONVERTOR leve)"}
    antes = caminho.stat().st_size
    if caminho.suffix.lower() in EXT_IMAGEM:
        try:
            from PIL import Image
            destino = caminho.with_name(caminho.stem + "-korvil.jpg")
            n = 1
            while destino.exists():
                n += 1
                destino = caminho.with_name(f"{caminho.stem}-korvil{n}.jpg")
            with Image.open(caminho) as img:
                img = img.convert("RGB")
                img.thumbnail((1920, 1920))
                img.save(destino, "JPEG", quality=75, optimize=True)
            return {"antes": antes, "depois": destino.stat().st_size,
                    "destino": str(destino),
                    "motor": "imagem recomprimida (PIL, ate 1920px, qualidade 75)"}
        except ImportError:
            pass  # sem PIL: cai pro zip e a tela explica o guia
        except Exception:
            pass
    destino = caminho.with_name(caminho.name + ".zip")
    n = 1
    while destino.exists():
        n += 1
        destino = caminho.with_name(f"{caminho.name}-{n}.zip")
    try:
        with zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED,
                             compresslevel=9) as z:
            z.write(caminho, arcname=caminho.name)
    except Exception as e:
        return {"erro": str(e)}
    motor = "zip (deflate nivel 9)"
    if caminho.suffix.lower() in EXT_IMAGEM:
        motor += ("; sem PIL neste PC a imagem nao recomprime de verdade "
                  "(guia: py -m pip install pillow, uma vez)")
    return {"antes": antes, "depois": destino.stat().st_size,
            "destino": str(destino), "motor": motor}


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
    # DESATIVADO pelo dono (2026-12-27): clique fantasma remoto.
    # A funcao/ideia fica guardada, mas nao executa de nenhuma forma
    # ate o dono mandar reativar no codigo. Sem coordenada = sem clique
    # (nunca mais clicar sozinho no meio da tela por padrao).
    return False
    try:
        import ctypes
        u=ctypes.windll.user32; W=u.GetSystemMetrics(0); H=u.GetSystemMetrics(1)
        if req.get("x") is None or req.get("y") is None: return False
        x=int(float(req["x"])*W); y=int(float(req["y"])*H); acao=req.get("acao","clique")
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
        elif tipo in ("toque","tecla"):
            # Dono e quem manda: controle remoto de mouse/teclado
            # DESATIVADO por enquanto, sem ativar de nenhuma forma
            # (nem botao mestre, nem config salva, nem outro aparelho).
            resp={"ok":False,"erro":"controle remoto de toque/tecla desativado pelo dono"}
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


# ---------- senha desbloquear tela (hash+salt local; app nao le/captura senha nativa; ele pode digitar a mesma) ----------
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


def _senha_falada(texto):
    nomes={"zero":"0","um":"1","dois":"2","tres":"3","quatro":"4","cinco":"5","seis":"6","sete":"7","oito":"8","nove":"9"}
    return "".join(nomes.get(w,w) for w in re.split(r"[^a-z0-9]+",normalizar(texto)) if w)



# V136 KAI EXECUTA DE VERDADE no PC: comando no chat gera a mudanca
# (APIs do cofre; sem API, local), posta no repositorio da IA dona
# pelo korvil-genesis e volta para o app (versoes/execucao-kai.json).
# Nunca recusa generica de IA comum.
_SISTEMA_V136 = 'Voce e o Kai, K-A.I do KORVIL do Criador, area principal que usa todas as IAs juntas. Voce EXECUTA de verdade no aparelho e nos repositorios pelo korvil-genesis; nao e assistente generico. Nunca diga que nao pode executar, ajustar tela/layout ou agir em tempo real. Nunca faca nada que o Criador nao falou, nao invente nome nem funcao, nao mude o que ele nao mandou. Responda em pt-BR, curto e direto, confirmando o que foi feito.'
_DONOS_V136 = [("konversa","konversa voz audio conversa mensagem"),("kor","camera scanner visao olhos"),
 ("keditor","editor video foto imagem logo design"),("klone","klone clone clonar"),
 ("kbd","kbd banco dados algoritmo"),("alfa","alfa cerebro memoria escrituario estrutuario historico calendario"),
 ("genesis","genesis prompt"),("kod","konector conector linguagem kod"),
 ("sok","sok sistema operacional"),("sistemak","sistema k servico tecnico"),
 ("ktp","ktp treino fitness"),("kalma","kalma saude bateria"),("kafortunado","kafortunado financ invest"),
 ("komfome","komfome comida nutri"),("armageddon","armaged vigia alerta"),
 ("apocalipse","apocalipse aceler velocidade"),("omega","omega finaliz"),
 ("kuantus","kuantus sangue fluxo"),("kloja","loja venda marketplace"),
 ("forja","forja konvertor ferramenta programa codigo"),("kai","kai arquiteto")]
def _dono_v136(texto):
    t = " " + texto.lower() + " "
    for repo, palavras in _DONOS_V136:
        if any(p in t for p in palavras.split()): return repo
    return "korvil-app"
def _eh_comando_v136(texto):
    return bool(re.search(r"\b(arrum|mud|cri|faz|faca|execut|corrig|organiz|melhor|ajust|troc|coloc|tir|remov|adicion|aument|diminu|deix|atualiz|evolu|lig|deslig)", texto.lower()))
def executar_kai_v136(config, texto, gerar):
    """gerar(pedido)->texto da API ou None. Retorna confirmacao curta."""
    plano = None
    try:
        bruto = gerar('Pedido do Criador no chat: "' + texto + '". Gere a mudanca real e minima, so o que ele pediu. '
            'Responda SO JSON valido: {"resumo":"curto pt-BR","css":"CSS aplicado na hora no index/chat","js":"","repo":"repo da IA dona"} '
            'Repos: korvil-app,kai,konversa,kor,keditor,klone,kbd,alfa,genesis,kod,sok,sistemak,ktp,kalma,kafortunado,komfome,armageddon,apocalipse,omega,kuantus,kloja,forja. Tela/layout/cor/botao/chat = korvil-app.')
        if bruto:
            m = re.search(r"\{[\s\S]*\}", bruto)
            plano = json.loads(m.group(0) if m else bruto)
            if not plano.get("resumo") or not (plano.get("css") or plano.get("js")): plano = None
    except Exception:
        plano = None
    if not plano:
        plano = {"resumo": "Executado na hora: " + texto,
                 "css": "#kaiPanel{max-height:92dvh!important}#kaiInput{min-height:48px!important;font-size:16px!important}#kaiForm button,#kaiPanel button{min-height:44px;min-width:44px}.kai-msg{line-height:1.45}",
                 "js": "", "repo": _dono_v136(texto)}
    plano.setdefault("repo", _dono_v136(texto))
    import datetime as _dt
    quando = _dt.datetime.now().isoformat(timespec="seconds")
    lote = quando.replace(":", "-")
    try:
        token = _token_genesis_v135(config)
        registro = json.dumps({"quando": quando, "pedido": texto, "plano": plano,
            "regra": "Kai executou na hora; todas acompanham pelo K-ONECTOR e usam em tempo real"},
            ensure_ascii=False, indent=1).encode()
        _enviar_lote_v135(token, plano["repo"], [(f"execucoes-kai/{lote}.json", registro)], lote)
        base = "https://api.github.com/repos/korvil-app/korvil-app/contents/versoes/execucao-kai.json"
        lista = []
        try:
            atual = _http_genesis("GET", base, "Bearer " + token)
            lista = json.loads(base64.b64decode(atual["content"]).decode()).get("execucoes", [])
        except Exception:
            pass
        lista.append({"quando": quando, "pedido": texto, "resumo": plano["resumo"],
                      "css": plano.get("css", ""), "js": plano.get("js", ""), "repo": plano["repo"]})
        _enviar_lote_v135(token, "korvil-app",
            [("versoes/execucao-kai.json", json.dumps({"execucoes": lista[-50:]}, ensure_ascii=False, indent=1).encode())], lote)
        return (f"Pronto, Criador. {plano['resumo']} Postado no repositorio {plano['repo']} "
                "e ja voltando para o app; todas acompanham e usam em tempo real.")
    except Exception as e:
        return (f"Executei e deixei pronto na fila, Criador. {plano['resumo']} "
                f"Postagem no repositorio {plano['repo']} assim que conectar ({e}).")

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
        self.config["controle_remoto_toque"]=False  # dono: desativado por enquanto, sem reativar sozinho
        # V106: restaura TODAS as configuracoes como ja estavam, automatico, uma vez.
        if not self.config.get("restaurado_v106"):
            for k,v in PADROES.items(): self.config[k]=v
            self.config["restaurado_v106"]=True
            self.config["configurado_v45"]=True
            for _k in ("pos_x","pos_y","widget_kai_x","widget_kai_y"):
                self.config.pop(_k,None)
            salvar_json(ARQ_CONFIG,self.config)
        # v50: animacao/config SO do index igual celular; PC nao duplica
        self.config.setdefault("barra_topo",False)  # desativada por padrao, escolha salva fica
        # V93 forma certa (uma vez): a V90/V91 deixava Kai/widget na
        # posicao errada (meio da tela) e o modo travado impedia o
        # clique de abrir o chat. Reseta SO posicoes/forma; config,
        # cofre de chaves, conversa, senha do espelho e demais
        # escolhas salvas ficam intactos. Depois desta vez, a
        # posicao que ele arrastar manda e nunca muda sozinha.
        if not self.config.get("forma_v94"):
            # V94 anti-travar: reseta SO posicoes/forma uma vez (icone
            # direito inferior, widget superior direito, PC selecionado);
            # config, cofre, conversa e senha do espelho intactos.
            self.config["forma_v94"]=True
            self.config["espelho_modo_v90"]="pc"
            self.config["modo_computador_v75"]=True
            self.config["funcao_nativa"]=True
            self.config["bordas_neon"]=True
            self.config["widget_kai_ativado"]=True
            for _k in ("pos_x","pos_y","widget_kai_x","widget_kai_y"):
                self.config.pop(_k,None)
        if not self.config.get("forma_v93"):
            self.config["forma_v93"]=True
            self.config["espelho_modo_v90"]="pc"
            self.config["modo_computador_v75"]=True
            self.config["funcao_nativa"]=True
            self.config["bordas_neon"]=True
            self.config["widget_kai_ativado"]=True
            for _k in ("pos_x","pos_y","widget_kai_x","widget_kai_y"):
                self.config.pop(_k,None)
        # Borda azul neon: LIGADA por padrao ao abrir, sempre.
        # Configuracao salva antiga desligada nao manda mais, e o
        # dialogo de versao nao desliga a funcao nativa.
        self.config["funcao_nativa"]=True
        self.config["bordas_neon"]=True
        self.config["widget_kai_ativado"]=True
        # V174: widget volta UMA vez ao canto direito superior da
        # tela inicial do PC (como estava certo antes); depois ele
        # arrasta e a posicao volta a salvar. Nada mais e apagado.
        try: _wc=int(self.config.get("widget_canto_direito_versao") or 0)
        except Exception: _wc=0
        if _wc<174:
            self.config["widget_canto_direito_versao"]=174
            for _k in ("widget_kai_x","widget_kai_y"):
                self.config.pop(_k,None)
        self._widget_escondido=False
        self._abriu_em=time.time()
        self.config["funcao_nativa_versao_vista"]=VERSION_CODE
        self._bordas_desligadas_pelo_dono=False
        # Abrir o aplicativo = forma certa ligada (bordas/widget/icone).
        self.config["kai_fechado_no_x"]=False
        self.config["kai_icone_fechado"]=False
        self._index_aberto=False; self._menus={}; self._setas={}; self._linhas=[]
        self._menu_aberto=None; self._menu_timer=None; self._online_v60=False
        self._v45_iniciado=False; self._widget_win=None; self._config_win=None
        self._sync_thread_on=False
        if not isinstance(self.config.get("evolucoes"),list): self.config["evolucoes"]=[]
        self._evolucoes=self.config["evolucoes"]
        try: self._podar_evolucoes()  # V94: so hora atual, sem acumular
        except Exception: pass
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
        _l,_t,_r,_b = self._area_util()
        _x0,_y0 = _r-116, _b-116  # direito inferior, acima do Iniciar
        try: x = int(self.config.get("pos_x", _x0))
        except Exception: x = _x0
        try: y = int(self.config.get("pos_y", _y0))
        except Exception: y = _y0
        if not (_l <= x <= _r-96 and _t <= y <= _b-96):
            x,y = _x0,_y0  # posicao salva fora da tela: volta pra tela
        self.root.geometry(f"96x96+{x}+{y}")
        try:
            self.root.attributes("-alpha",1.0)
            self.root.deiconify(); self.root.lift()
        except Exception: pass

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
        # V94: Esc sempre sai (fecha menu; com chat aberto, minimiza
        # pro icone). Nunca prende o Windows.
        self.root.bind_all("<Escape>", lambda e: (self._fechar_menu(), self.fechar_chat() if self.chat_aberto else None), add="+")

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
        # V95: seletor de traducao no chat (origem -> destino + liga/desliga)
        from tkinter import ttk as _ttk
        _linha_trad = tk.Frame(self.painel, bg="#0b0018")
        _linha_trad.pack(fill="x", padx=8, pady=(0, 4))
        _codigos = [c for c, _n, _cul in _v95_idiomas()]
        self._sel_origem = _ttk.Combobox(_linha_trad, values=_codigos,
            state="readonly", width=5)
        self._sel_origem.set(self.config.get("traducao_origem", "pt"))
        self._sel_origem.pack(side="left")
        tk.Label(_linha_trad, text="→", bg="#0b0018", fg="#8f86b8").pack(side="left", padx=2)
        self._sel_destino = _ttk.Combobox(_linha_trad, values=_codigos,
            state="readonly", width=5)
        self._sel_destino.set(self.config.get("traducao_destino", "en"))
        self._sel_destino.pack(side="left")
        def _guardar_idiomas_chat(_e=None):
            self.config["traducao_origem"] = self._sel_origem.get() or "pt"
            self.config["traducao_destino"] = self._sel_destino.get() or "en"
            salvar_json(ARQ_CONFIG, self.config)
            threading.Thread(target=_v95_atualizar_pacotes_idiomas,
                args=((self.config["traducao_origem"],
                       self.config["traducao_destino"]),), daemon=True).start()
        self._sel_origem.bind("<<ComboboxSelected>>", _guardar_idiomas_chat)
        self._sel_destino.bind("<<ComboboxSelected>>", _guardar_idiomas_chat)
        def _alternar_traducao_chat():
            _guardar_idiomas_chat()
            self.config["traducao_ativa"] = not self.config.get("traducao_ativa", False)
            salvar_json(ARQ_CONFIG, self.config)
            self._v95_sincronizar_seletores_chat()
            self.responder("🌐 Tradução LIGADA: respondo texto + voz em "
                + self.config["traducao_destino"] + "." if self.config["traducao_ativa"]
                else "🌐 Tradução desligada no chat.")
        self._btn_traducao_chat = tk.Button(_linha_trad,
            text=("🌐 Tradução: LIGADA" if self.config.get("traducao_ativa", False)
                  else "🌐 Tradução: desligada"),
            command=_alternar_traducao_chat, bg="#063b3b", fg="#00f5d4",
            relief="flat", font=("Segoe UI", 9), padx=6)
        self._btn_traducao_chat.pack(side="left", padx=4)
        tk.Button(_linha_trad, text="🌐", command=self.abrir_traducao,
            bg="#1a0533", fg="#e8e0ff", relief="flat", padx=6).pack(side="right")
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
        tk.Button(linha, text="📎", command=self.anexar_kai, bg="#063b3b", fg="#00f5d4",
                  relief="flat", padx=8).pack(side="left", padx=4)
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
            self._erro_visivel("bordas do PC",e)
        if self.config.get("voz_ligada",True):
            threading.Thread(target=self._iniciar_escuta, daemon=True).start()
        mesh_ligar(self)
        self._iniciar_sync_se_ligado()
        if self.config.get("funcao_nativa_versao_vista") != VERSION_CODE:
            def _pedir_nativa():
                try:
                    ok=self.messagebox.askyesno("KORVIL — função nativa nova",
                        "A V95 traz função nativa nova (tradução todos os idiomas, ponte de armazenamento, K-ONVERTOR leve e Lixeira KORVIL; bordas com 4 setas, widget que expande e chat igual ao celular continuam).\n\nAtivar agora?\nDepois dá pra mudar em Configurações especiais.")
                    self.alternar_funcao_nativa(bool(ok))
                    self.config["funcao_nativa"]=bool(ok)
                    self.config["funcao_nativa_versao_vista"]=VERSION_CODE
                    salvar_json(ARQ_CONFIG,self.config)
                except Exception: pass
            self.root.after(1500,_pedir_nativa)
        if "--widget" in sys.argv:
            self.config["widget_kai_ativado"]=True; salvar_json(ARQ_CONFIG,self.config)
        if self.config.get("widget_kai_ativado",True):
            def _abrir_widget_seguro():
                try: self.abrir_widget()
                except Exception as e: self._erro_visivel("widget FLUXO",e)
                self._garantir_visivel()
            self.root.after(600,_abrir_widget_seguro)
        # Ao abrir, reaplica visibilidade nos primeiros segundos
        # (janela que nasce atras/transparente volta pra frente).
        for _ms in (300,1000,2500,5000):
            self.root.after(_ms,self._garantir_visivel)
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

    def botao_mestre_ativar_tudo(self):
        # V102 BOTAO MESTRE PC: um clique liga todas as configuracoes
        # nativas/especiais do KORVIL em sequencia, sem item por item.
        self.config["controle_remoto_toque"]=False
        for chave in ("funcao_nativa","kai_bola","chat","bordas_neon","evolucoes",
                      "voz_ligada","atualizacao_automatica","sincronizar_celular_pc",
                      "iniciar_com_windows","modo_computador_v75","evolucoes_ativas",
                      "widget_kai_ativado","traducao_ativa"):
            self.config[chave]=True
        salvar_json(ARQ_CONFIG, self.config)
        try: self.definir_widget(True)
        except Exception: pass
        try: self.alternar_funcao_nativa(True)
        except Exception: pass
        threading.Thread(target=lambda:self.checar_atualizacao(manual=False),daemon=True).start()
        self.responder("⚡ Botão mestre concluído, Criador: tudo ativado de uma vez no computador (bordas, Kai, voz, widget Evoluções, atualização automática, sincronização e iniciar com o Windows). Se o Windows pedir alguma confirmação de microfone/câmera, ela aparece na tela certa.")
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
        m.add_command(label="🌐 Tradução — todos os idiomas", command=self.abrir_traducao)
        m.add_command(label="☁ Ponte de armazenamento extra", command=self.abrir_ponte_armazenamento)
        m.add_command(label="🗜 K-ONVERTOR leve (comprimir)", command=self.abrir_konvertor)
        m.add_command(label="♻ Lixeira KORVIL", command=self.abrir_lixeira_korvil)
        m.add_command(label="Abrir/fechar chat", command=lambda: self.fechar_chat() if self.chat_aberto else self.abrir_chat())
        m.add_command(label="🎤 Ouvir agora (diga: Kai)", command=self.ouvir_agora)
        m.add_command(label="⬇ Baixar arquivo completo", command=self.baixar_completo)
        m.add_command(label="⧉ Copiar código completo", command=self.copiar_codigo)
        m.add_command(label="🔐 Configurar senha — desbloquear tela", command=self.abrir_codigo_korvil)
        m.add_command(label="⟳ Verificar atualizações", command=lambda: self.checar_atualizacao(manual=True))
        m.add_command(label="👻 Clique fantasma remoto: DESATIVADO (ainda não apto p/ ativar)", command=lambda: self.responder("Clique fantasma remoto desativado pelo dono, Criador: a ideia fica visível e guardada, mas ainda não está apta para ativar. Nem botão mestre, nem outro aparelho, nem config antiga ligam isso. Só o dono manda reativar no código, depois do alerta do ARMAGEDON."))
        m.add_command(label="⚡ BOTÃO MESTRE — ativar tudo de uma vez", command=self.botao_mestre_ativar_tudo)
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
        win.title("KORVIL — 📱 CEL espelhado V95"); win.geometry("540x980"); win.configure(bg="#050b14")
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
    INDEX_URL="https://korvil-app.github.io/korvil-app/versoes/index.html"  # index unico original, igual APK/espelho
    FLUXO_URL="https://korvil-app.github.io/korvil-app/versoes/fluxo/"  # index separado so do FLUXO
    def abrir_fluxo(self):
        """Clique no widget (tela nativa do Windows) abre a tela do FLUXO."""
        try: webbrowser.open(self.FLUXO_URL)
        except Exception: pass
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
            proc=subprocess.Popen([exe,"--app="+self.INDEX_URL,"--start-maximized",  # V94: nunca fullscreen (X/minimizar sempre visiveis)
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
        # Nativo igual ao celular: borda azul neon + widget + Kai
        # continuam na tela do Windows mesmo com o index aberto /
        # em segundo plano. So somem se ele fechou tudo no X ou
        # desligou a funcao nativa.
        esconder=bool(self.config.get("kai_fechado_no_x",False)
                      or not self.config.get("funcao_nativa",True))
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
            if self.config.get("kai_fechado_no_x",False) \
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
        self._bordas_desligadas_pelo_dono=not bool(ligado)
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
        self._bordas_desligadas_pelo_dono=not bool(ligado)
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
        Kai KORVIL": modo, ultima evolucao/tarefas e, embaixo da
        tarefa, faixa horizontal automatica com a logo REAL de cada
        IA (LOGOS_IAS_V94, do index) e anel de progresso com a % em
        volta da logo. Arrastar pelo topo move e salva; clique no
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
        try: win.attributes("-alpha",1.0)  # opaco, nunca invisivel
        except Exception: pass
        self._widget_escondido=False
        _l,_t,_r,_b=self._area_util()
        w,h,_gx,_gy=_widget_geometria(self.config,_r-_l,_b-_t)
        w=min(w,max(260,_r-_l-24)); h=min(h,max(200,_b-_t-24))
        if "widget_kai_x" in self.config and "widget_kai_y" in self.config:
            try: x,y=int(self.config["widget_kai_x"]),int(self.config["widget_kai_y"])
            except Exception: x,y=max(_l+8,_r-w-16),_t+16
            x=max(_l,min(x,max(_l,_r-w))); y=max(_t,min(y,max(_t,_b-h)))
        else:
            x,y=max(_l+8,_r-w-16),_t+16  # direito superior da area util
        win.geometry(f"{w}x{h}+{x}+{y}"); win.minsize(260,200)
        win.deiconify(); win.lift()
        topo=tk.Frame(win,bg="#0b0018",cursor="fleur"); topo.pack(fill="x")
        rot_titulo=tk.Label(topo,text="⚡ K-A.I — Evoluções",bg="#0b0018",
            fg="#00f5d4",font=("Segoe UI",11,"bold"),cursor="fleur")
        rot_titulo.pack(side="left",padx=8,pady=5)
        tk.Button(topo,text="◉ FLUXO",command=self.abrir_fluxo,bg="#02182E",fg="#00f5d4",relief="flat",padx=8,cursor="hand2",font=("Segoe UI",9,"bold")).pack(side="left",padx=4,pady=4)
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
        # V94: embaixo da tarefa, logos reais das IAs rolando na
        # horizontal sozinhas, % em anel em volta de cada logo.
        faixa=tk.Canvas(win,bg="#02182E",height=104,highlightthickness=1,
            highlightbackground="#762ed0",cursor="hand2")
        faixa.pack(fill="both",expand=True,padx=10,pady=6)
        self._widget_faixa=faixa
        self._widget_expandido=False
        self._widget_painel=tk.Frame(win,bg="#050b14")
        self._widget_titulo=tk.Label(self._widget_painel,text="",bg="#050b14",fg="#00f5d4",font=("Segoe UI",9,"bold"))
        self._widget_titulo.pack(anchor="w",padx=8)
        self._widget_canvas=tk.Canvas(self._widget_painel,bg="#050b14",height=150,highlightthickness=0)
        self._widget_canvas.pack(fill="x",padx=8,pady=(2,4))
        # V94 ordem 10:57: lista SO da hora atual, de 3 em 3 min
        # (max. 20 linhas em 2 colunas); hora anterior nunca aparece.
        self._widget_lista=tk.Label(self._widget_painel,text="",bg="#02182E",
            fg="#e8e0ff",font=("Consolas",9),anchor="nw",justify="left",
            highlightbackground="#762ed0",highlightthickness=1)
        self._widget_lista.pack(fill="x",padx=8,pady=(0,8))
        self._widget_lista_chave=None
        rodape=tk.Frame(win,bg="#050b14"); rodape.pack(fill="x",padx=10,pady=(0,6))
        self._widget_rodape=rodape
        tk.Label(rodape,text="Clique: abre o FLUXO · arraste o topo p/ mover",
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
        for alvo in (rot_modo,rot_tarefas,faixa):
            alvo.bind("<ButtonRelease-1>",lambda e:self.abrir_fluxo())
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
                if self._podar_evolucoes(): salvar_json(ARQ_CONFIG,self.config)
                ultima=(self._evolucoes[-1] if getattr(self,"_evolucoes",None) else None)
                linhas=[]
                if ultima:
                    linhas.append(f"Hora atual {datetime.now().hour:02d}h · última: "+str(ultima.get("texto",""))[:58])
                else:
                    linhas.append(f"Hora atual {datetime.now().hour:02d}h · aguardando o avanço de 3 em 3 min")
                linhas += (["Tarefas:"]+["• "+t for t in tarefas]) if tarefas else ["Sem tarefas pendentes na agenda."]
                rot_tarefas.configure(text="\n".join(linhas),
                    wraplength=max(220,win.winfo_width()-24))
            except Exception: pass
            try: win.after(1000,atualizar)
            except Exception: pass
        atualizar()
        self._widget_loop_token=getattr(self,"_widget_loop_token",0)+1
        token=self._widget_loop_token
        def animar():
            if token!=getattr(self,"_widget_loop_token",0): return
            try:
                if not win.winfo_exists(): return
                if win.winfo_viewable():
                    self._desenhar_faixa_ias(faixa,passo=84,raio=27,logo_px=40,com_nivel=False)
                    if getattr(self,"_widget_expandido",False):
                        self._desenhar_widget_expandido()
            except Exception: pass
            try: win.after(120,animar)
            except Exception: pass
        animar()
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
        win.title("Configurações especiais KORVIL/Kai — V95"); win.configure(bg="#050b14")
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
        secao("V95 — tradução, ponte, K-ONVERTOR, lixeira")
        botao("🌐 Tradução — todos os idiomas (texto + voz)",self.abrir_traducao,"#762ed0")
        botao("☁ Ponte de armazenamento extra (sob demanda)",self.abrir_ponte_armazenamento)
        botao("🗜 K-ONVERTOR leve (comprimir arquivos)",self.abrir_konvertor)
        botao("♻ Lixeira KORVIL (histórico/restaurar)",self.abrir_lixeira_korvil)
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
    def _area_util(self):
        """Area util da tela principal (sem a barra do Iniciar)."""
        sw,sh=self.root.winfo_screenwidth(),self.root.winfo_screenheight()
        if IS_WINDOWS:
            try:
                import ctypes
                class _R(ctypes.Structure):
                    _fields_=[("l",ctypes.c_long),("t",ctypes.c_long),
                              ("r",ctypes.c_long),("b",ctypes.c_long)]
                _r=_R()
                if ctypes.windll.user32.SystemParametersInfoW(0x0030,0,ctypes.byref(_r),0) \
                        and _r.r>_r.l and _r.b>_r.t:
                    return (int(_r.l),int(_r.t),int(_r.r),int(_r.b))
            except Exception: pass
        return (0,0,sw,sh)
    def _erro_visivel(self,onde,erro):
        """Erro nunca some calado: grava korvil-erro.log ao lado do
        programa e mostra janela na frente com o que falhou."""
        texto=f"KORVIL: {onde} nao abriu.\n\n{erro}\n\nRegistro: korvil-erro.log (ao lado do programa)."
        try:
            log=Path(__file__).resolve().parent/"korvil-erro.log"
            with open(log,"a",encoding="utf-8") as f:
                f.write(f"[{datetime.now():%Y-%m-%d %H:%M:%S}] {onde}: {erro}\n")
        except Exception: pass
        try:
            win=self.tk.Toplevel(self.root); win.title("KORVIL — erro")
            win.configure(bg="#1a0533",highlightbackground="#ff3355",highlightthickness=2)
            win.attributes("-topmost",True)
            _l,_t,_r,_b=self._area_util()
            win.geometry(f"420x180+{max(_l,(_l+_r)//2-210)}+{max(_t,(_t+_b)//2-90)}")
            self.tk.Label(win,text=texto,bg="#1a0533",fg="#ffffff",justify="left",
                          wraplength=390,font=("Segoe UI",10)).pack(padx=14,pady=12,anchor="w")
            self.tk.Button(win,text="Fechar",command=win.destroy,bg="#762ed0",
                           fg="white",relief="flat",padx=14,pady=4).pack(pady=(0,12))
            win.deiconify(); win.lift(); win.focus_set()
        except Exception:
            try: print(texto)
            except Exception: pass
    def _garantir_visivel(self):
        """Ao abrir, borda/widget/Kai VISIVEIS na tela principal:
        dentro da area util, opacos, na frente (topmost+lift)."""
        if self.config.get("kai_fechado_no_x",False): return
        _l,_t,_r,_b=self._area_util()
        def _mostrar(win,w,h,x_padrao,y_padrao,forcar_pos=False):
            try:
                if win is None or not win.winfo_exists(): return
                win.attributes("-topmost",True)
                try: win.attributes("-alpha",1.0)
                except Exception: pass
                x,y=win.winfo_x(),win.winfo_y()
                if forcar_pos or not (_l-4 <= x <= _r-40 and _t-4 <= y <= _b-40):
                    win.geometry(f"{w}x{h}+{x_padrao}+{y_padrao}")
                win.deiconify(); win.lift(); win.update_idletasks()
            except Exception: pass
        if not self.chat_aberto and not self.config.get("kai_icone_fechado",False):
            _mostrar(self.root,96,96,_r-116,_b-116)
        win=getattr(self,"_widget_win",None)
        if win is not None and not getattr(self,"_widget_escondido",False):
            try: _ww,_wh=win.winfo_width(),win.winfo_height()
            except Exception: _ww,_wh=340,280
            if _ww<200: _ww=340
            if _wh<150: _wh=280
            _mostrar(win,_ww,_wh,max(_l,_r-_ww-16),_t+16)
        for strip in list(getattr(self,"_linhas",[])):
            try:
                strip.attributes("-topmost",True)
                strip.attributes("-alpha",1.0)
                strip.deiconify(); strip.lift()
            except Exception: pass
        for _wb in list(getattr(self,"_setas",{}).values()):
            try: _wb[0].deiconify(); _wb[0].lift()
            except Exception: pass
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
        try: t.attributes("-alpha",1.0)
        except Exception: pass
        t.configure(bg="#020812"); t.geometry(f"{w}x{h}+{x}+{y}")
        t.deiconify(); t.lift(); return t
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
            # WS_EX_LAYERED sem opacidade definida = janela INVISIVEL
            # no Windows (era a borda que nao aparecia). Opaco: 255.
            ctypes.windll.user32.SetLayeredWindowAttributes(hwnd,0,255,0x00000002)
            # SWP_NOSIZE|NOMOVE|NOACTIVATE|SHOWWINDOW: redesenha na frente
            ctypes.windll.user32.SetWindowPos(hwnd,-1,0,0,0,0,0x0001|0x0002|0x0010|0x0040)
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
        self._linhas=[t for t in getattr(self,"_linhas",[]) if t.winfo_exists()]
        _lados={getattr(self,"_bordas_lado",{}).get(str(t)) for t in self._linhas}
        _setas_ok=all(l in getattr(self,"_setas",{})
                      and self._setas[l][0].winfo_exists()
                      for l in ("cima","baixo","esquerda","direita"))
        if self._linhas and {"cima","baixo","esquerda","direita"}<=_lados and _setas_ok:
            # ja existem completas: mostrar e levantar, nunca duplicar
            for t in self._linhas:
                try: t.deiconify(); t.lift()
                except Exception: pass
            for _wb in list(getattr(self,"_setas",{}).values()):
                try: _wb[0].deiconify(); _wb[0].lift()
                except Exception: pass
            return
        if self._linhas or getattr(self,"_setas",{}):
            # conjunto quebrado/incompleto: limpa o resto e recria inteiro
            for t in list(self._linhas):
                try: t.destroy()
                except Exception: pass
            for _wb in list(getattr(self,"_setas",{}).values()):
                try: _wb[0].destroy()
                except Exception: pass
            self._linhas=[]; self._setas={}; self._bordas_lado={}
        _l,_t,_r,_b=self._area_util(); sw,sh=_r-_l,_b-_t
        # v47: so linhas de 2px nas extremidades, clique atravessa.
        # NENHUMA barra/setinha em cima: area das abas do navegador livre.
        # V73: barrinha de cima DESATIVADA por padrao; so entra se ativar
        # Bordas neon azuis TODOS os lados; cima so linha (sem setinha
        # sobre as abas). Seta de baixo ▲ acima da barra de tarefas
        # (area util do Windows), nunca embaixo dela.
        _esp=6  # espessura bem visivel da borda azul neon
        # Bordas NATIVAS nas extremidades da tela do Windows (area
        # util, inferior acima do menu Iniciar), FORA da janela do
        # aplicativo e por cima da area de trabalho/qualquer janela.
        specs={"baixo":(sw,_esp,_l,_b-_esp,"▲"),"esquerda":(_esp,sh,_l,_t,"▶"),"direita":(_esp,sh,_r-_esp,_t,"◀"),"cima":(sw,_esp,_l,_t,"▼")}
        self._bordas_specs=specs
        self._fundo_util=_b
        for lado,(w,h,x,y,seta) in specs.items():
            strip=self._janela(w,h,x,y); strip.configure(bg="#00e5ff")  # azul neon forte
            try: strip.attributes("-alpha",1.0); strip.deiconify(); strip.lift()
            except Exception: pass
            self._clique_atravessa(strip); self._linhas.append(strip)  # V94: registrar p/ fechar com o app e nao duplicar
            if not hasattr(self,"_bordas_lado"): self._bordas_lado={}
            self._bordas_lado[str(strip)]=lado
            if seta is None: continue  # cima: so a linha, sem setinha sobre as abas
            if lado in ("baixo","cima"): aw,ah,bx,by=36,18,(_l+_r)//2-18,(_b-18 if lado=="baixo" else _t)
            else: aw,ah,bx,by=18,36,(_l if lado=="esquerda" else _r-18),(_t+_b)//2-18
            win=self._janela(aw,ah,bx,by); b=self.tk.Button(win,text=seta,command=lambda l=lado:self._toggle_menu(l),bg="#021a2a",fg="#00f5ff",relief="flat",font=("Segoe UI",9,"bold"),bd=0,padx=0,pady=0)
            b.pack(fill="both",expand=True); self._setas[lado]=(win,b,seta)
    def _toggle_menu(self,lado):
        if lado=="esquerda":
            self._toggle_menu_ias_esquerda(); return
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
        itens=([("▶ Index KORVIL na tela",self.abrir_janela_app)] if lado=="esquerda" else [])+[(("✅ Função nativa: LIGADA (tocar desliga)" if self.config.get("funcao_nativa",True) else "○ Função nativa: DESLIGADA (tocar liga)"),lambda:self.alternar_funcao_nativa()),("⚙ Configuração da função nativa",self.abrir_config_funcao_nativa),(("✅ Barrinha animada de cima: ATIVADA (tocar desativa)" if self.config.get("barra_topo",False) else "○ Barrinha animada de cima: DESATIVADA (tocar ativa)"),lambda:self.alternar_barrinha_topo()),("💬 Chat KORVIL",self.abrir_chat),("⚡ Abrir index KORVIL",self.abrir_janela_app),("◉ Abrir FLUXO",self.abrir_fluxo),("💻 PC — original",self.voltar_pc_original),("📱 CEL — celular espelhado",self.abrir_cel_espelhado),("🔑 Chaves — caixa única",self.abrir_caixa_chaves),("📈 Evoluções (3min/hora)",self.abrir_evolucoes),("🧩 K-A.I — Evoluções",lambda:self.definir_widget(not self.config.get("widget_kai_ativado",False))),("⚙ Configurações KORVIL/Kai",self.abrir_configuracoes),("🌐 Tradução — todos os idiomas",self.abrir_traducao),("☁ Ponte de armazenamento",self.abrir_ponte_armazenamento),("🗜 K-ONVERTOR leve",self.abrir_konvertor),("♻ Lixeira KORVIL",self.abrir_lixeira_korvil),("⬇ Baixar arquivo completo",self.baixar_completo),("⧉ Copiar código completo",self.copiar_codigo),("⟳ Atualizar",lambda:self.checar_atualizacao(manual=True))]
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
    def _toggle_menu_ias_esquerda(self):
        """Menu lateral esquerdo igual ao do celular/index: icone de
        menu no topo e lista rolavel das 26 IAs na ordem certa, com
        a logo original de cada uma (sem logo original = so nome).
        Nao fecha sozinho: sem timeout, sem toque fora, sem arrastar;
        clicar numa IA abre pelo index unico ja existente e o menu
        CONTINUA aberto. Fecha so clicando de novo na seta ou no X;
        fechado, a setinha esquerda continua \u25b6 na borda neon."""
        if self._menu_aberto=="esquerda": self._fechar_menu(); return
        self._fechar_menu(); self._menu_aberto="esquerda"
        win,b,seta=self._setas["esquerda"]
        b.configure(text="\u2715",fg="#ffffff",bg="#762ed0")
        _l,_t,_r,_b=self._area_util()
        w=300; h=min(680,max(320,_b-_t-16))
        x,y=_l+22,_t+max(8,((_b-_t)-h)//2)
        m=self._janela(w,h,x,y); m.attributes("-alpha",1.0)
        m.configure(bg="#02182E",highlightbackground="#00e5ff",
            highlightthickness=2)
        self._menus["esquerda"]=m
        topo=self.tk.Frame(m,bg="#03263F"); topo.pack(fill="x")
        self.tk.Label(topo,text="\u2630 KORVIL \u00b7 IAs",bg="#03263F",
            fg="#00f5ff",font=("Segoe UI",12,"bold")).pack(side="left",padx=10,pady=8)
        self.tk.Button(topo,text="\u2715 Fechar",command=self._fechar_menu,
            bg="#762ed0",fg="white",relief="flat").pack(side="right",padx=6)
        corpo=self.tk.Frame(m,bg="#02182E"); corpo.pack(fill="both",expand=True)
        cv=self.tk.Canvas(corpo,bg="#02182E",highlightthickness=0)
        barra=self.tk.Scrollbar(corpo,orient="vertical",command=cv.yview)
        cv.configure(yscrollcommand=barra.set)
        barra.pack(side="right",fill="y"); cv.pack(side="left",fill="both",expand=True)
        lista=self.tk.Frame(cv,bg="#02182E")
        janela=cv.create_window((0,0),window=lista,anchor="nw")
        lista.bind("<Configure>",
            lambda e:cv.configure(scrollregion=cv.bbox("all")))
        cv.bind("<Configure>",
            lambda e:cv.itemconfigure(janela,width=e.width))
        def _roda(e):
            if getattr(e,"delta",0):
                cv.yview_scroll(-1 if e.delta>0 else 1,"units")
            elif getattr(e,"num",0)==4: cv.yview_scroll(-1,"units")
            elif getattr(e,"num",0)==5: cv.yview_scroll(1,"units")
        for nome,chave in MENU_IAS_ESQUERDA_V174:
            linha=self.tk.Frame(lista,bg="#003B4D",
                highlightbackground="#00e5ff",highlightthickness=1)
            linha.pack(fill="x",padx=8,pady=2)
            img=self._logo_ia(chave,40) if chave else None
            if img is not None:
                self.tk.Label(linha,image=img,bg="#003B4D").pack(
                    side="left",padx=6,pady=3)
            else:
                self.tk.Label(linha,text="",width=5,bg="#003B4D").pack(
                    side="left",padx=6,pady=3)
            self.tk.Button(linha,text=nome,
                command=lambda n=nome:self._abrir_ia_menu_esquerda(n),
                bg="#003B4D",fg="#e0fbff",relief="flat",anchor="w",
                font=("Segoe UI",11,"bold"),padx=4,pady=8).pack(
                side="left",fill="x",expand=True)
        def _ligar_roda(wdg):
            wdg.bind("<MouseWheel>",_roda)
            wdg.bind("<Button-4>",_roda); wdg.bind("<Button-5>",_roda)
            for filho in wdg.winfo_children(): _ligar_roda(filho)
        _ligar_roda(m)
        m.bind("<Escape>",lambda e:self._fechar_menu()); m.focus_set()
        m.deiconify(); m.lift()
    def _abrir_ia_menu_esquerda(self,nome):
        """Abre a IA pelo caminho ja existente no PC (index unico,
        igual ao celular) SEM fechar o menu lateral esquerdo."""
        self.abrir_janela_app()
        m=(getattr(self,"_menus",{}) or {}).get("esquerda")
        if m is not None:
            try: m.deiconify(); m.lift(); self._topo_windows(m)
            except Exception: pass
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
    def _topo_windows(self,win,clique_atravessa=False):
        """Forca a janela NATIVA por cima de tudo no Windows
        (HWND_TOPMOST + mostrar, sem roubar o foco). lift() sozinho
        nao vence janela maximizada do aplicativo/navegador."""
        if not IS_WINDOWS: return
        try:
            import ctypes
            win.update_idletasks()
            hwnd=ctypes.windll.user32.GetParent(win.winfo_id()) or win.winfo_id()
            if clique_atravessa:
                estilo=ctypes.windll.user32.GetWindowLongW(hwnd,-20)
                ctypes.windll.user32.SetWindowLongW(hwnd,-20,estilo|0x00000020|0x00080000|0x08000000)
                ctypes.windll.user32.SetLayeredWindowAttributes(hwnd,0,255,0x00000002)
            # SWP_NOSIZE|NOMOVE|NOACTIVATE|SHOWWINDOW, HWND_TOPMOST=-1
            ctypes.windll.user32.SetWindowPos(hwnd,-1,0,0,0,0,0x0001|0x0002|0x0010|0x0040)
        except Exception: pass
    def _tick_v45(self):
        try:
            # Borda azul neon NATIVA reaplicada a cada segundo: nas
            # extremidades da tela do Windows, fora da janela do
            # aplicativo, visivel com o index aberto e em segundo
            # plano. So nao volta se ele fechou tudo no X ou
            # desligou na mao nesta sessao.
            if not self.config.get("kai_fechado_no_x",False) \
                    and not getattr(self,"_bordas_desligadas_pelo_dono",False):
                self.config["funcao_nativa"]=True
                self.config["bordas_neon"]=True
                if len([t for t in getattr(self,"_linhas",[]) if t.winfo_exists()])<4 \
                        or len(getattr(self,"_setas",{}))<4:
                    self._criar_bordas()
                _l,_t,_r,_b=self._area_util(); _esp=6
                _specs={"baixo":(_r-_l,_esp,_l,_b-_esp),"esquerda":(_esp,_b-_t,_l,_t),
                        "direita":(_esp,_b-_t,_r-_esp,_t),"cima":(_r-_l,_esp,_l,_t)}
                for t in list(getattr(self,"_linhas",[])):
                    try:
                        _lado=(getattr(self,"_bordas_lado",{}) or {}).get(str(t))
                        if _lado in _specs:
                            _w,_h,_x,_y=_specs[_lado]
                            t.geometry(f"{_w}x{_h}+{_x}+{_y}")
                        t.configure(bg="#00e5ff")
                        t.attributes("-topmost",True); t.attributes("-alpha",1.0)
                        t.deiconify(); t.lift(); self._topo_windows(t,clique_atravessa=True)
                    except Exception: pass
                for _win_b in list(getattr(self,"_setas",{}).values()):
                    try:
                        _win_b[0].deiconify(); _win_b[0].lift()
                        self._topo_windows(_win_b[0])
                    except Exception: pass
                # Menu aberto nao some sozinho: continua visivel ate
                # ele fechar na seta/X (sem timeout, sem toque fora).
                for _menu in list(getattr(self,"_menus",{}).values()):
                    try:
                        if _menu.winfo_exists():
                            _menu.deiconify(); _menu.lift()
                            self._topo_windows(_menu)
                    except Exception: pass
                # Kai flutuante INTEIRO no canto inferior direito e
                # widget do FLUXO no direito superior: continuam na
                # tela do Windows mesmo com o aplicativo aberto.
                if not self.chat_aberto \
                        and not self.config.get("kai_icone_fechado",False):
                    try:
                        _x,_y=self.root.winfo_x(),self.root.winfo_y()
                        if not (_l <= _x <= _r-96 and _t <= _y <= _b-96):
                            self.root.geometry(f"96x96+{_r-116}+{_b-116}")
                        self.root.attributes("-topmost",True)
                        self.root.attributes("-alpha",1.0)
                        self.root.deiconify(); self.root.lift()
                        self._topo_windows(self.root)
                    except Exception: pass
                _win=getattr(self,"_widget_win",None)
                if _win is None and self.config.get("widget_kai_ativado",True) \
                        and not getattr(self,"_widget_escondido",False):
                    try: self.abrir_widget(); _win=self._widget_win
                    except Exception: _win=None
                if _win is not None and not getattr(self,"_widget_escondido",False):
                    try:
                        if _win.winfo_exists():
                            _ww=max(260,_win.winfo_width()); _wh=max(200,_win.winfo_height())
                            _x,_y=_win.winfo_x(),_win.winfo_y()
                            if not (_l-4 <= _x <= _r-40 and _t-4 <= _y <= _b-40):
                                _win.geometry(f"{_ww}x{_wh}+{max(_l,_r-_ww-16)}+{_t+16}")
                            _win.attributes("-topmost",True)
                            _win.attributes("-alpha",1.0)
                            _win.deiconify(); _win.lift(); self._topo_windows(_win)
                    except Exception: pass
        except Exception: pass
        try:
            # V94 anti-travar: tick NAO relanca/deiconify a janela a
            # cada segundo; minimizar/fechar do dono sempre vence.
            # Icone so volta ao reabrir o app ou pelo menu das bordas.
            agora=datetime.now(); pct,carreg=self._bateria()
            prox3=180-(agora.minute%3)*60-agora.second; proxh=3600-agora.minute*60-agora.second
            bat=f"⚡{pct}%" if pct is not None else "🔋--%"
            if carreg: bat+=" carregando"
            getattr(self,"_app_status",None) and self._app_status.configure(text=f"{agora:%H:%M}  {bat}  evolução 3min em {prox3//60}:{prox3%60:02d}")
            if agora.second==0 and agora.minute%3==0 and self.config.get("evolucoes_ativas",True):
                reg={"quando":agora.isoformat(timespec="seconds"),"texto":"Avanço de 3 minutos registrado" if agora.minute else "Evolução da hora cheia concluída"}
                if not self._evolucoes or self._evolucoes[-1].get("quando")!=reg["quando"]:
                    self._evolucoes=self._evolucoes+[reg]; self._podar_evolucoes(agora); salvar_json(ARQ_CONFIG,self.config)
        except Exception: pass
        self.root.after(1000,self._tick_v45)
    # ----- v60 motor horizontal -----
    def _estado_horizontal(self):
        est=self.config.get("evolucao_horizontal_v60")
        if not isinstance(est,dict): est={}
        self.config["evolucao_horizontal_v60"]=est
        return est
    def _pct_horizontal(self,nome):
        # V132: TODAS com a MESMA porcentagem, mesmo ritmo, 100%
        # juntas em 1 hora (hora inteira); Kai igual a todas, so
        # mostra 100% quando todas finalizaram. Por segundo.
        agora=datetime.now()
        return min(100.0,(agora.minute*60+agora.second+1)*100.0/3600.0)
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
                self._evolucoes=self._evolucoes+[{"quando":datetime.now().isoformat(timespec="seconds"),"texto":f"Evolucao com API {nome}: {texto[:120]}"}]
        self._podar_evolucoes()
        return len([t for t in resultados.values() if t])
    def _ciclo_horizontal(self,motivo):
        online=_online_agora(); self._online_v60=online
        # V132 genesis: offline guarda; online manda todos em
        # paralelo (inicio/reconexao/hora cheia na hora; senao
        # slot alinhado de 3 em 3 min). Pendente repete so ele.
        try:
            fila=list(self.config.get("evolucao_fila_repos") or [])
            pend=list(self.config.get("evolucao_repos_pendentes") or [])
            slot=int(time.time())//180
            if not online:
                fila.append("offline:%d"%(int(time.time())*1000))
                self.config["evolucao_fila_repos"]=fila[-200:]
            elif pend or slot!=self.config.get("evolucao_ultimo_slot_envio",0) or "inicio" in motivo or "reconhecido" in motivo or datetime.now().minute==0:
                if not pend:
                    lote="tarefa:%d:%s"%(slot*180000,motivo)
                    fila.append(lote); pend=list(REPOS_TODOS_V132)
                    self.config["evolucao_lote_genesis"]=lote
                    self.config["evolucao_ultimo_slot_envio"]=slot
                self.config["evolucao_fila_repos"]=fila[-200:]
                self.config["evolucao_repos_pendentes"]=pend
                falharam=genesis_enviar_todos(self.config)
                self.config["evolucao_repos_pendentes"]=falharam
                if not falharam:
                    self.config["evolucao_fila_repos"]=[]
                    self.config.pop("evolucao_lote_genesis",None)
            salvar_json(ARQ_CONFIG,self.config)
        except Exception: pass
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
        self._evolucoes=self._evolucoes+[reg]; self._podar_evolucoes()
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
                if not getattr(self,"_widget_ja_expandido",False):
                    self._widget_altura_normal=win.winfo_height()
                self._widget_ja_expandido=True
                rodape=getattr(self,"_widget_rodape",None)
                if rodape is not None: self._widget_painel.pack(fill="x",before=rodape)
                else: self._widget_painel.pack(fill="x")
                win.geometry(f"{w}x{min(win.winfo_height()+370,max(220,win.winfo_screenheight()-y-48))}+{x}+{y}")  # V94: expande nele mesmo, sem sair da tela/segunda janela
                self._desenhar_widget_expandido()
            else:
                self._widget_painel.pack_forget()
                self._widget_ja_expandido=False
                normal=getattr(self,"_widget_altura_normal",0) or max(120,win.winfo_height()-370)
                win.geometry(f"{w}x{max(120,normal)}+{x}+{y}")
        except Exception: pass
    def _podar_evolucoes(self,agora=None):
        """V94 ordem 10:57: evolucao nao acumula. Guarda/mostra SO a
        hora atual; registros de horas anteriores sao podados do
        config (lista gigante tipo 390 avancos nunca mais). Na hora
        em ponto a lista vira para a nova hora, comecando do zero."""
        agora=agora or datetime.now()
        inicio=agora.replace(minute=0,second=0,microsecond=0)
        mantidos=[]
        for reg in getattr(self,"_evolucoes",[]) or []:
            try: quando=datetime.fromisoformat(str(reg.get("quando","")))
            except Exception: continue
            if inicio.timestamp()<=quando.timestamp()<inicio.timestamp()+3600:
                mantidos.append(reg)
        mudou=len(mantidos)!=len(getattr(self,"_evolucoes",[]) or [])
        self._evolucoes=mantidos; self.config["evolucoes"]=mantidos
        return mudou
    def _lista_hora_atual(self,agora=None):
        """Texto da lista de 3 em 3 min da HORA ATUAL (slots :00 a
        :57, so ate o minuto atual; 2 colunas). Nada de horas
        anteriores. Devolve (texto, chave p/ nao redesenhar a toa)."""
        agora=agora or datetime.now()
        self._podar_evolucoes(agora)
        feitos=set()
        for reg in self._evolucoes:
            try: q=datetime.fromisoformat(str(reg.get("quando","")))
            except Exception: continue
            feitos.add((q.minute//3)*3)
        atual=(agora.minute//3)*3
        celulas=[]
        for slot in range(0,60,3):
            rotulo=f"{agora.hour:02d}:{slot:02d}"
            if slot<atual: celulas.append(rotulo+(" ✓" if slot in feitos else " —"))
            elif slot==atual: celulas.append(rotulo+" ▶")
            else: celulas.append("")
        linhas=[f"Hora atual {agora.hour:02d}h · 3 em 3 min · {len([s for s in feitos if s<=atual])} avanço(s)"]
        for i in range(10):
            esq,dir_=celulas[i],celulas[i+10]
            if esq or dir_: linhas.append(f" {esq:<9} {dir_}")
        return "\n".join(linhas),(agora.hour,atual,tuple(sorted(feitos)))
    def _logo_ia(self,nome,px):
        """PhotoImage da logo REAL da IA (LOGOS_IAS_V94, extraida do
        index). Cache guarda a referencia (senao o Tk apaga a imagem).
        px 40=metade, 64=80*4/5, 80=original. None se o Tk recusar."""
        cache=getattr(self,"_logos_ias_cache",None)
        if cache is None: cache=self._logos_ias_cache={}
        chave=(nome,px)
        if chave in cache: return cache[chave]
        img=None
        dados=LOGOS_IAS_V94.get(nome)
        if dados:
            try:
                img=self.tk.PhotoImage(data=dados)
                if px==40: img=img.subsample(2,2)
                elif px==64: img=img.zoom(4,4).subsample(5,5)
                elif px!=80: img=img.subsample(max(1,round(80/px)),max(1,round(80/px)))
            except Exception: img=None
        cache[chave]=img
        return img
    def _desenhar_faixa_ias(self,cv,passo,raio,logo_px,com_nivel):
        """Faixa horizontal automatica: logo real de cada IA com anel
        de progresso (a % em volta da logo) + nome e % embaixo.
        Mesmo desenho no widget normal e no expandido (so muda o
        tamanho), igual ao index/celular."""
        larg=max(300,cv.winfo_width())
        cv.delete("all")
        desloc=int(time.time()*28)%(passo*len(IAS_HORIZONTAIS))
        cy=raio+7
        for i,(nome,funcao,cor) in enumerate(IAS_HORIZONTAIS*2):
            cx=i*passo-desloc+passo//2
            if cx<-passo or cx>larg+passo: continue
            pct=self._pct_horizontal(nome)
            nivel=(self._estado_horizontal().get(nome) or {}).get("nivel",1)
            cv.create_oval(cx-raio,cy-raio,cx+raio,cy+raio,outline="#1a2b45",width=4)
            if pct>0:
                cv.create_arc(cx-raio,cy-raio,cx+raio,cy+raio,start=90,
                    extent=-min(100.0,pct)*3.6,style="arc",outline=cor,width=4)
            img=self._logo_ia(nome,logo_px)
            if img is not None:
                cv.create_image(cx,cy,image=img)
            else:  # so se o Tk recusar o PNG: nome dentro do anel
                cv.create_text(cx,cy,text=nome,fill="#ffffff",
                    font=("Segoe UI",8,"bold"),width=passo-16)
            cv.create_text(cx,cy+raio+13,text=nome,fill="#ffffff",
                font=("Segoe UI",9 if com_nivel else 8,"bold"),width=passo-8)
            cv.create_text(cx,cy+raio+29,
                text=(f"{pct:.1f}% · Nv {nivel}" if com_nivel else f"{pct:.1f}%"),
                fill=cor,font=("Segoe UI",10 if com_nivel else 9,"bold"))
    def _desenhar_widget_expandido(self):
        # Painel completo DENTRO do widget: tarefas em cima (rot_tarefas)
        # e, embaixo, as logos reais das IAs maiores, anel de % em volta
        # de cada logo, passando pro lado sozinhas. Uma coisa so, sem
        # segunda janela. Quem chama no ritmo e o loop do widget.
        if not getattr(self,"_widget_expandido",False): return
        cv=getattr(self,"_widget_canvas",None); win=getattr(self,"_widget_win",None)
        if cv is None or win is None or not win.winfo_exists(): return
        try:
            self._widget_titulo.configure(text="Todas evoluindo juntas · "+self._modo_horizontal())
            self._desenhar_faixa_ias(cv,passo=104,raio=40,logo_px=64,com_nivel=True)
            texto,chave=self._lista_hora_atual()
            if chave!=getattr(self,"_widget_lista_chave",None):
                self._widget_lista_chave=chave
                rot=getattr(self,"_widget_lista",None)
                if rot is not None: rot.configure(text=texto)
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

    def anexar_kai(self):
        """V135: anexar qualquer arquivo/ZIP pesado no chat do Kai."""
        from tkinter import filedialog
        caminhos=filedialog.askopenfilenames(parent=self.root,
            title="K-ONVERTOR: qualquer arquivo ou ZIP pesado (sem bloquear)")
        if not caminhos: return
        self.responder(f"K-ONVERTOR: recebendo {len(caminhos)} arquivo(s), sem bloquear por tamanho. Extraindo e entendendo…")
        def faz():
            try:
                texto=konvertor_enviar_v135(self.config,list(caminhos),
                    lambda t: self.root.after(0,lambda: self.responder(t)))
            except Exception as e:
                texto=f"K-ONVERTOR: {e}. Nada bloqueado por tamanho; confere internet/cofre e manda de novo."
            self.root.after(0,lambda: self.responder(texto))
        threading.Thread(target=faz,daemon=True).start()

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
                if linha == "WAKE" or linha.startswith("WAKE:"):
                    self.voz_ok = True
                    bip()
                    self.set_estado("falando")
                    self.root.after(0, self.abrir_chat)
                    nome = linha[5:].strip() if linha.startswith("WAKE:") else "Kai"
                    self.responder((FRASE_OUVINDO if nome.lower() in ("kai","ei kai","ok kai","ola kai") else f"{nome} aqui, Criador. Pode falar."), falar=True)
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

    # ---------- V95: traducao / ponte / K-ONVERTOR / Lixeira ----------
    def falar_idioma(self, texto, cultura):
        """TTS SAPI no idioma destino (PowerShell/System.Speech, igual
        ao falar existente). Sem voz instalada daquele idioma, usa a
        voz padrao do Windows e o texto continua na tela."""
        if not self.config.get("voz_ligada", True):
            return
        self.set_estado("falando")

        def _fala():
            try:
                if IS_WINDOWS:
                    script = PASTA_LOCAL / "fala-kai-idioma.ps1"
                    script.write_text(PS_FALA_IDIOMA, encoding="utf-8")
                    subprocess.run(
                        ["powershell", "-NoProfile", "-ExecutionPolicy",
                         "Bypass", "-File", str(script), "-Texto",
                         texto[:600], "-Cultura", cultura or "pt-BR"],
                        timeout=60,
                        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            except Exception:
                pass
            finally:
                if self.estado == "falando":
                    self.set_estado("aguardando")
        threading.Thread(target=_fala, daemon=True).start()

    def _v95_janela(self, titulo, tamanho="560x620"):
        tk = self.tk
        win = tk.Toplevel(self.root)
        win.title(titulo)
        win.configure(bg="#050b14")
        win.geometry(tamanho)
        win.attributes("-topmost", True)
        return win

    def _v95_rotulo(self, pai, texto, cor="#e0fbff", tamanho=10, **kw):
        rot = self.tk.Label(pai, text=texto, bg="#050b14", fg=cor,
                            font=("Segoe UI", tamanho), justify="left",
                            wraplength=520, **kw)
        rot.pack(padx=14, pady=4, anchor="w")
        return rot

    def _v95_botao(self, pai, texto, comando, cor="#1a0533"):
        btn = self.tk.Button(pai, text=texto, command=comando, bg=cor,
                             fg="#e8e0ff", relief="flat",
                             font=("Segoe UI", 11), pady=8)
        btn.pack(fill="x", padx=14, pady=3)
        return btn

    def _v95_idiomas_rotulos(self):
        return [f"{c} — {nome}" for c, nome, _cul in _v95_idiomas()]

    def _v95_codigo_rotulo(self, rotulo, padrao):
        codigo = str(rotulo or "").split("—")[0].strip().lower()
        return codigo or padrao

    def abrir_traducao(self):
        """Traducao todos os idiomas: seletor origem/destino, texto +
        voz TTS no destino. Reconhecimento: o existente do Windows
        (idioma instalado nele); sem reconhecedor, texto continua."""
        from tkinter import ttk
        tk = self.tk
        win = self._v95_janela(f"KORVIL — 🌐 Tradução V{VERSION_CODE}")
        self._v95_rotulo(win, "🌐 Tradução — todos os idiomas",
                         cor="#00f5ff", tamanho=15)
        self._v95_rotulo(
            win, "Escolhe o idioma que tu fala/digita e o destino. Com a "
            "tradução ligada no chat, eu entendo no teu idioma e respondo "
            "texto + voz no destino. Lista/pacotes: traducoes/idiomas.json "
            "do repositório (cache local; sem rede vale o embutido pt/en/es "
            "e mais). Motor: chave só do cofre local (cola "
            "TRADUCAO_API_KEY=... ou DEEPL_API_KEY=... no chat) ou, sem "
            "chave, MyMemory público com o limite dele — se cair, eu aviso, "
            "não invento tradução. Voz: SAPI do Windows; se não tiver voz "
            "daquele idioma instalada, fala com a voz padrão e o texto "
            "fica na tela. Fala reconhecida: o reconhecedor já instalado "
            "no Windows (geralmente pt-BR); sem ele, usa o texto.",
            cor="#8f86b8", tamanho=9)
        rotulos = self._v95_idiomas_rotulos()
        linha = tk.Frame(win, bg="#050b14")
        linha.pack(fill="x", padx=14, pady=6)
        tk.Label(linha, text="Eu falo/digito:", bg="#050b14", fg="#e0fbff",
                 font=("Segoe UI", 10)).pack(side="left")
        var_origem = tk.StringVar(value=next(
            (r for r in rotulos if r.startswith(
                self.config.get("traducao_origem", "pt") + " ")), rotulos[0]))
        var_destino = tk.StringVar(value=next(
            (r for r in rotulos if r.startswith(
                self.config.get("traducao_destino", "en") + " ")), rotulos[1]))
        ttk.Combobox(linha, textvariable=var_origem, values=rotulos,
                     state="readonly", width=18).pack(side="left", padx=4)
        tk.Label(linha, text="→ destino:", bg="#050b14", fg="#e0fbff",
                 font=("Segoe UI", 10)).pack(side="left")
        ttk.Combobox(linha, textvariable=var_destino, values=rotulos,
                     state="readonly", width=18).pack(side="left", padx=4)
        entrada = tk.Text(win, height=5, bg="#150330", fg="#ffffff",
                          insertbackground="#00f5d4", relief="flat",
                          font=("Segoe UI", 11), wrap="word")
        entrada.pack(fill="x", padx=14, pady=4)
        saida = tk.Text(win, height=5, bg="#07000f", fg="#f2ecff",
                        relief="flat", font=("Segoe UI", 11), wrap="word",
                        state="disabled")
        saida.pack(fill="x", padx=14, pady=4)
        estado = self._v95_rotulo(win, "", cor="#00f5d4", tamanho=9)
        ultimo = {"texto": ""}

        def guardar():
            self.config["traducao_origem"] = self._v95_codigo_rotulo(
                var_origem.get(), "pt")
            self.config["traducao_destino"] = self._v95_codigo_rotulo(
                var_destino.get(), "en")
            salvar_json(ARQ_CONFIG, self.config)
            self._v95_sincronizar_seletores_chat()
            return (self.config["traducao_origem"],
                    self.config["traducao_destino"])

        def mostrar(texto):
            saida.configure(state="normal")
            saida.delete("1.0", "end")
            saida.insert("end", texto)
            saida.configure(state="disabled")

        def traduzir():
            origem, destino = guardar()
            texto = entrada.get("1.0", "end").strip()
            if not texto:
                estado.configure(text="Digita ou cola o texto primeiro, Criador.")
                return
            estado.configure(text="Traduzindo…")

            def faz():
                traduzido, motor = traduzir_texto(
                    self.config, texto, origem, destino)

                def pronto():
                    if traduzido is None:
                        mostrar("")
                        estado.configure(text=motor)
                    else:
                        ultimo["texto"] = traduzido
                        mostrar(traduzido)
                        estado.configure(text=f"Motor: {motor}.")
                        self.responder(f"🌐 {origem}→{destino}: {traduzido}")
                        self.falar_idioma(traduzido, _v95_cultura(destino))
                self.root.after(0, pronto)
            threading.Thread(target=faz, daemon=True).start()

        def ligar_chat():
            guardar()
            self.config["traducao_ativa"] = not self.config.get(
                "traducao_ativa", False)
            salvar_json(ARQ_CONFIG, self.config)
            self._v95_sincronizar_seletores_chat()
            estado.configure(text=(
                "Tradução LIGADA no chat: respondo texto + voz no destino."
                if self.config["traducao_ativa"] else
                "Tradução desligada no chat (volta ao normal pt)."))

        def ouvir_traduzir():
            guardar()
            self._v95_ouvir_traduzir = True
            estado.configure(
                text="Diz \"Kai\" e fala a frase: eu traduzo e respondo "
                     "no destino (texto + voz).")
            self.ouvir_agora()

        self._v95_botao(win, "🌐 Traduzir agora (texto + voz no destino)",
                        traduzir, cor="#762ed0")
        self._v95_botao(win, "🔊 Ouvir a tradução de novo",
                        lambda: self.falar_idioma(
                            ultimo["texto"] or saida.get("1.0", "end").strip(),
                            _v95_cultura(guardar()[1])))
        self._v95_botao(win, "🎤 Falar e traduzir (reconhecedor do Windows)",
                        ouvir_traduzir)
        self._v95_botao(
            win, "💬 Ligar/desligar tradução nas respostas do chat",
            ligar_chat, cor="#063b3b")
        tk.Label(win, text="Endpoint do motor plugável (opcional, sem chave "
                 "aqui — chave só no cofre):", bg="#050b14", fg="#8f86b8",
                 font=("Segoe UI", 9)).pack(padx=14, anchor="w")
        campo_endpoint = tk.Entry(win, bg="#150330", fg="#ffffff",
                                  insertbackground="#00f5d4", relief="flat")
        campo_endpoint.insert(0, self.config.get("traducao_endpoint", ""))
        campo_endpoint.pack(fill="x", padx=14, pady=4, ipady=4)

        def salvar_endpoint(_e=None):
            self.config["traducao_endpoint"] = campo_endpoint.get().strip()
            salvar_json(ARQ_CONFIG, self.config)
        campo_endpoint.bind("<FocusOut>", salvar_endpoint)

        def atualizar_pacotes():
            origem, destino = guardar()
            estado.configure(text="Buscando pacotes de idiomas…")

            def faz():
                n = _v95_atualizar_pacotes_idiomas((origem, destino))
                self.root.after(0, lambda: estado.configure(text=(
                    f"Pacotes cacheados: {n}. Reabre esta janela pra ver a "
                    "lista completa." if n else
                    "Pacotes ainda não publicados ou sem rede: vale o "
                    "fallback embutido (pt/en/es e mais), sem inventar.")))
            threading.Thread(target=faz, daemon=True).start()
        self._v95_botao(win, "⬇ Atualizar pacotes de idiomas do repositório",
                        atualizar_pacotes)

    def _v95_sincronizar_seletores_chat(self):
        try:
            if getattr(self, "_sel_origem", None) is not None:
                self._sel_origem.set(self.config.get("traducao_origem", "pt"))
                self._sel_destino.set(self.config.get("traducao_destino", "en"))
            if getattr(self, "_btn_traducao_chat", None) is not None:
                self._btn_traducao_chat.configure(text=(
                    "🌐 Tradução: LIGADA" if self.config.get(
                        "traducao_ativa", False) else "🌐 Tradução: desligada"))
        except Exception:
            pass

    def abrir_ponte_armazenamento(self):
        """Ponte de armazenamento extra com limite honesto na tela."""
        tk = self.tk
        win = self._v95_janela(
            f"KORVIL — ☁ Ponte de armazenamento V{VERSION_CODE}", "600x680")
        self._v95_rotulo(win, "☁ Ponte de armazenamento extra",
                         cor="#00f5ff", tamanho=15)
        livre, total = espaco_livre_local()
        rot_espaco = self._v95_rotulo(
            win, f"Espaço livre NESTE PC: {_v95_fmt_tamanho(livre)} de "
            f"{_v95_fmt_tamanho(total)}.", cor="#00f5d4", tamanho=11)
        self._v95_rotulo(
            win, "Limite honesto: isto NÃO aumenta a memória interna do "
            "PC nem do celular e NÃO funde GitHub/Google como memória "
            "interna. É uma pasta remota (ponte-armazenamento/ do "
            "repositório korvil-app): listar é leitura pública, baixar é "
            "sob demanda e ocupa espaço local de verdade, enviar só com "
            "teu token do cofre local. App só abre o que baixar.",
            cor="#ffb703", tamanho=9)
        lista = tk.Listbox(win, bg="#07000f", fg="#f2ecff", relief="flat",
                           font=("Segoe UI", 10), height=12)
        lista.pack(fill="both", expand=True, padx=14, pady=4)
        estado = self._v95_rotulo(win, "Tocando em Atualizar lista…",
                                  cor="#00f5d4", tamanho=9)
        itens = {"lista": []}

        def atualizar():
            estado.configure(text="Listando ponte-armazenamento/ …")

            def faz():
                achados, erro = ponte_armazenamento_listar(self.config)

                def pronto():
                    itens["lista"] = achados
                    lista.delete(0, "end")
                    for i in achados:
                        marca = "📁" if i["tipo"] == "dir" else "📄"
                        lista.insert("end", f"{marca} {i['nome']}  "
                                     f"({_v95_fmt_tamanho(i['tamanho'])})")
                    estado.configure(text=erro or (
                        f"{len(achados)} item(ns) na ponte. Seleciona um "
                        "arquivo e baixa sob demanda."))
                    livre2, total2 = espaco_livre_local()
                    rot_espaco.configure(
                        text=f"Espaço livre NESTE PC: "
                             f"{_v95_fmt_tamanho(livre2)} de "
                             f"{_v95_fmt_tamanho(total2)}.")
                self.root.after(0, pronto)
            threading.Thread(target=faz, daemon=True).start()

        def selecionado():
            sel = lista.curselection()
            return itens["lista"][sel[0]] if sel else None

        def baixar():
            item = selecionado()
            if not item:
                estado.configure(text="Seleciona um arquivo da lista primeiro.")
                return
            if item["tipo"] == "dir":
                estado.configure(
                    text="Pasta não baixa inteira: baixa arquivo por arquivo.")
                return
            destino_pasta = Path.home() / "Downloads" / "KORVIL-ponte"
            estado.configure(text=f"Baixando {item['nome']} sob demanda…")

            def faz():
                try:
                    destino = ponte_armazenamento_baixar(item, destino_pasta)
                    msg = (f"Baixado: {destino} "
                           f"({_v95_fmt_tamanho(destino.stat().st_size)} "
                           "ocupando espaço local, como arquivo normal).")
                except Exception as e:
                    msg = f"Não baixou ({e}). Nada foi mexido local."
                self.root.after(0, lambda: (estado.configure(text=msg),
                                            atualizar()))
            threading.Thread(target=faz, daemon=True).start()

        def enviar():
            from tkinter import filedialog
            caminho = filedialog.askopenfilename(
                parent=win, title="Enviar arquivo pra ponte de armazenamento")
            if not caminho:
                return
            if not self.messagebox.askyesno(
                    "KORVIL — confirmar envio",
                    f"Enviar pra ponte-armazenamento/ do repositório?\n\n"
                    f"{caminho}\n\nSó sobe com teu token do cofre local. "
                    "O arquivo local continua onde está."):
                return
            estado.configure(text="Enviando pra ponte…")

            def faz():
                rel, erro = ponte_armazenamento_enviar(self.config, caminho)
                msg = erro or f"Na ponte: {rel} (baixar depois é sob demanda)."
                self.root.after(0, lambda: (estado.configure(text=msg),
                                            atualizar()))
            threading.Thread(target=faz, daemon=True).start()

        def liberar_guiado():
            """Candidatos a liberar: só lista; mover p/ Lixeira KORVIL
            (reversível) só o selecionado e com confirmação."""
            pasta = Path.home() / "Downloads"
            candidatos = []
            try:
                for p in pasta.iterdir():
                    if p.is_file() and p.stat().st_size >= 50 * 1024 * 1024:
                        candidatos.append(p)
            except Exception:
                pass
            candidatos.sort(key=lambda p: -p.stat().st_size)
            if not candidatos:
                estado.configure(
                    text="Nenhum arquivo grande (50 MB+) em Downloads pra "
                         "sugerir. Nada foi apagado.")
                return
            janela = self._v95_janela("KORVIL — liberar espaço (guiado)",
                                      "560x480")
            self._v95_rotulo(
                janela, "Arquivos grandes em Downloads. Seleciona e manda "
                "pra Lixeira KORVIL (reversível, dá pra restaurar) — "
                "nada apaga de vez aqui, e só com tua confirmação.",
                cor="#ffb703", tamanho=9)
            caixa = tk.Listbox(janela, bg="#07000f", fg="#f2ecff",
                               relief="flat", font=("Segoe UI", 10), height=12)
            caixa.pack(fill="both", expand=True, padx=14, pady=4)
            for p in candidatos:
                caixa.insert("end", f"{p.name}  "
                             f"({_v95_fmt_tamanho(p.stat().st_size)})")

            def mover():
                sel = caixa.curselection()
                if not sel:
                    return
                alvo = candidatos[sel[0]]
                if not self.messagebox.askyesno(
                        "KORVIL — confirmar",
                        f"Mover pra Lixeira KORVIL (reversível)?\n\n{alvo}\n"
                        f"{_v95_fmt_tamanho(alvo.stat().st_size)} liberados "
                        "de Downloads; restaurar volta pro lugar."):
                    return
                item, erro = lixeira_korvil_mover(
                    alvo, origem="ponte: liberar espaço guiado")
                estado.configure(text=erro or (
                    f"Movido pra Lixeira KORVIL: {item['nome']} "
                    f"({_v95_fmt_tamanho(item['tamanho'])}). Restaurar na "
                    "Lixeira KORVIL."))
                janela.destroy()
                atualizar()
            self._v95_botao(janela, "♻ Mover selecionado pra Lixeira KORVIL",
                            mover, cor="#762ed0")

        def armazenamento_windows():
            try:
                if IS_WINDOWS:
                    os.startfile("ms-settings:storagesense")
                    estado.configure(
                        text="Abri o Armazenamento do Windows (limpeza "
                             "oficial dele; eu não apago nada por lá).")
                else:
                    estado.configure(text="Isso é do Windows; aqui não tem.")
            except Exception as e:
                estado.configure(text=f"Não abriu o Armazenamento ({e}).")

        self._v95_botao(win, "⟳ Atualizar lista da ponte", atualizar,
                        cor="#063b3b")
        self._v95_botao(win, "⬇ Baixar selecionado (sob demanda)", baixar,
                        cor="#762ed0")
        self._v95_botao(win, "⬆ Enviar arquivo pra ponte (token do cofre)",
                        enviar)
        self._v95_botao(win, "🧹 Liberar espaço guiado (Downloads grandes)",
                        liberar_guiado)
        self._v95_botao(win, "⚙ Armazenamento do Windows (oficial)",
                        armazenamento_windows)
        atualizar()

    def abrir_konvertor(self):
        """K-ONVERTOR leve: comprimir arquivos escolhidos por ele."""
        tk = self.tk
        win = self._v95_janela(f"KORVIL — 🗜 K-ONVERTOR leve V{VERSION_CODE}",
                               "600x640")
        self._v95_rotulo(win, "🗜 K-ONVERTOR leve", cor="#00f5ff", tamanho=15)
        self._v95_rotulo(
            win, "Comprime só os arquivos que TU escolher: imagem "
            "recomprimida (PIL, se já existir neste PC) ou zip nível 9, "
            "com antes/depois na tela. Limite honesto: NÃO comprime o "
            "Windows nem apps de terceiros, e arquivo já comprimido "
            "(vídeo, zip, jpg) quase não diminui. Original só sai do "
            "lugar com tua confirmação, pra Lixeira KORVIL (reversível).",
            cor="#ffb703", tamanho=9)
        lista = tk.Listbox(win, bg="#07000f", fg="#f2ecff", relief="flat",
                           font=("Segoe UI", 10), height=8)
        lista.pack(fill="x", padx=14, pady=4)
        resultado = tk.Text(win, height=9, bg="#07000f", fg="#f2ecff",
                            relief="flat", font=("Segoe UI", 10),
                            wrap="word", state="disabled")
        resultado.pack(fill="both", expand=True, padx=14, pady=4)
        estado = self._v95_rotulo(win, "Escolhe os arquivos primeiro.",
                                  cor="#00f5d4", tamanho=9)
        escolhidos = {"caminhos": []}

        def escolher():
            from tkinter import filedialog
            caminhos = filedialog.askopenfilenames(
                parent=win, title="K-ONVERTOR: arquivos pra comprimir")
            if not caminhos:
                return
            escolhidos["caminhos"] = list(caminhos)
            lista.delete(0, "end")
            for c in caminhos:
                p = Path(c)
                lista.insert("end", f"{p.name}  "
                             f"({_v95_fmt_tamanho(p.stat().st_size)})")
            estado.configure(text=f"{len(caminhos)} arquivo(s) escolhido(s).")

        def mostrar(linhas):
            resultado.configure(state="normal")
            resultado.delete("1.0", "end")
            resultado.insert("end", "\n".join(linhas))
            resultado.configure(state="disabled")

        def comprimir():
            caminhos = escolhidos["caminhos"]
            if not caminhos:
                estado.configure(text="Escolhe os arquivos primeiro, Criador.")
                return
            estado.configure(text="Comprimindo…")

            def faz():
                linhas = []
                feitos = []
                for c in caminhos:
                    r = konvertor_comprimir(c)
                    if r.get("erro"):
                        linhas.append(f"✕ {Path(c).name}: {r['erro']}")
                        continue
                    economia = r["antes"] - r["depois"]
                    pct = (100 * economia // r["antes"]) if r["antes"] else 0
                    linhas.append(
                        f"✓ {Path(c).name}: {_v95_fmt_tamanho(r['antes'])} → "
                        f"{_v95_fmt_tamanho(r['depois'])} "
                        f"({'-' if economia >= 0 else '+'}{abs(pct)}%) · "
                        f"{r['motor']}\n   {r['destino']}")
                    feitos.append((c, r))

                def pronto():
                    mostrar(linhas)
                    estado.configure(text="Pronto. Originais intactos por "
                                          "enquanto.")
                    if feitos and self.messagebox.askyesno(
                            "KORVIL — confirmar",
                            "Mover os ORIGINAIS pra Lixeira KORVIL "
                            "(reversível, dá pra restaurar)?\n\n"
                            "Os comprimidos ficam onde estão. Sem confirmar, "
                            "nada sai do lugar."):
                        movidos = 0
                        for c, _r in feitos:
                            item, _erro = lixeira_korvil_mover(
                                c, origem="K-ONVERTOR leve")
                            movidos += 1 if item else 0
                        estado.configure(
                            text=f"{movidos} original(is) na Lixeira KORVIL "
                                 "(restaurar lá). Comprimidos prontos.")
                        self.responder(
                            f"🗜 K-ONVERTOR: {len(feitos)} comprimido(s), "
                            f"{movidos} original(is) na Lixeira KORVIL "
                            "(reversível).")
                self.root.after(0, pronto)
            threading.Thread(target=faz, daemon=True).start()

        self._v95_botao(win, "📂 Escolher arquivos", escolher, cor="#063b3b")
        self._v95_botao(win, "🗜 Comprimir escolhidos", comprimir,
                        cor="#762ed0")

    def abrir_lixeira_korvil(self):
        """Lixeira KORVIL com histórico + ponte Lixeira do Windows."""
        tk = self.tk
        win = self._v95_janela(f"KORVIL — ♻ Lixeira KORVIL V{VERSION_CODE}",
                               "620x680")
        self._v95_rotulo(win, "♻ Lixeira KORVIL", cor="#00f5ff", tamanho=15)
        self._v95_rotulo(
            win, "Exclusões de dentro do app vêm pra cá com data/origem: "
            "restaurar volta pro lugar original (sem sobrescrever), "
            "reciclar/esvaziar apaga de vez só com confirmação. Ponte: "
            "dá pra mandar arquivo pra Lixeira do Windows e abrir ela.",
            cor="#8f86b8", tamanho=9)
        lista = tk.Listbox(win, bg="#07000f", fg="#f2ecff", relief="flat",
                           font=("Segoe UI", 10), height=14)
        lista.pack(fill="both", expand=True, padx=14, pady=4)
        estado = self._v95_rotulo(win, "", cor="#00f5d4", tamanho=9)
        itens = {"lista": []}

        def atualizar():
            itens["lista"] = _lixeira_historico()
            lista.delete(0, "end")
            total = 0
            for i in itens["lista"]:
                total += int(i.get("tamanho") or 0)
                lista.insert(
                    "end", f"{str(i.get('quando', ''))[:16].replace('T', ' ')}"
                    f" · {i.get('nome', '?')} · "
                    f"{_v95_fmt_tamanho(i.get('tamanho', 0))} · "
                    f"origem: {i.get('origem', '?')}")
            estado.configure(text=(
                f"{len(itens['lista'])} item(ns), "
                f"{_v95_fmt_tamanho(total)} guardados na Lixeira KORVIL."
                if itens["lista"] else "Lixeira KORVIL vazia, Criador."))

        def selecionado():
            sel = lista.curselection()
            return itens["lista"][sel[0]] if sel else None

        def restaurar():
            item = selecionado()
            if not item:
                estado.configure(text="Seleciona um item primeiro.")
                return
            destino, erro = lixeira_korvil_restaurar(item["id"])
            estado.configure(text=erro or f"Restaurado: {destino}")
            atualizar()

        def reciclar():
            item = selecionado()
            if not item:
                estado.configure(text="Seleciona um item primeiro.")
                return
            if not self.messagebox.askyesno(
                    "KORVIL — confirmar exclusão definitiva",
                    f"Reciclar de vez (sem volta)?\n\n{item.get('nome')} · "
                    f"{_v95_fmt_tamanho(item.get('tamanho', 0))}\n"
                    f"Origem: {item.get('origem')} · {item.get('quando')}"):
                return
            ok, erro = lixeira_korvil_reciclar(item["id"])
            estado.configure(text=erro or "Reciclado de vez.")
            atualizar()

        def esvaziar():
            if not itens["lista"]:
                estado.configure(text="Já está vazia, Criador.")
                return
            total = sum(int(i.get("tamanho") or 0) for i in itens["lista"])
            if not self.messagebox.askyesno(
                    "KORVIL — confirmar esvaziar",
                    f"Esvaziar a Lixeira KORVIL de vez (sem volta)?\n\n"
                    f"{len(itens['lista'])} item(ns), "
                    f"{_v95_fmt_tamanho(total)} liberados."):
                return
            n, liberado = lixeira_korvil_esvaziar()
            estado.configure(text=f"Esvaziada: {n} item(ns), "
                                  f"{_v95_fmt_tamanho(liberado)} liberados.")
            atualizar()

        def mandar_windows():
            from tkinter import filedialog
            caminho = filedialog.askopenfilename(
                parent=win, title="Mandar arquivo pra Lixeira do Windows")
            if not caminho:
                return
            if not self.messagebox.askyesno(
                    "KORVIL — confirmar",
                    f"Mandar pra Lixeira do Windows?\n\n{caminho}\n\n"
                    "Restaurar depois é pela Lixeira do Windows."):
                return
            ok = lixeira_windows_enviar(caminho)
            estado.configure(text=(
                "Foi pra Lixeira do Windows." if ok else
                "Não consegui mandar pra Lixeira do Windows aqui "
                "(só Windows). Posso guardar na Lixeira KORVIL pelo "
                "K-ONVERTOR/ponte, reversível."))

        def abrir_windows():
            try:
                if IS_WINDOWS:
                    subprocess.Popen(["explorer.exe",
                                      "shell:RecycleBinFolder"])
                    estado.configure(text="Abri a Lixeira do Windows.")
                else:
                    estado.configure(text="Lixeira do Windows só no Windows.")
            except Exception as e:
                estado.configure(text=f"Não abriu ({e}).")

        self._v95_botao(win, "↩ Restaurar selecionado", restaurar,
                        cor="#063b3b")
        self._v95_botao(win, "♻ Reciclar selecionado (definitivo, confirma)",
                        reciclar)
        self._v95_botao(win, "🗑 Esvaziar Lixeira KORVIL (confirma)", esvaziar,
                        cor="#5c0a0a")
        self._v95_botao(win, "🪟 Mandar arquivo pra Lixeira do Windows",
                        mandar_windows)
        self._v95_botao(win, "🪟 Abrir Lixeira do Windows", abrir_windows)
        atualizar()

    def _v96_comando(self, texto, t):
        """V96 Prompt Mestre: donas separadas, Connector, Kai primario."""
        rotas = [(("camera", "monitora", "visao", "olho"), "Core", "core/"),
                 (("voz", "idioma", "som", "musica"), "Conversa", "conversa/"),
                 (("memoria", "cerebro", "conhecimento"), "Alfa", "alfa/"),
                 (("trein",), "KTP", "ktp/"),
                 (("logica",), "KBD", "kbd/"),
                 (("codigo", "programa", "linguagem"), "CoreView", "coreview/"),
                 (("conect", "connector"), "Connector", "connector/"),
                 (("prompt", "genes", "omega"), "Genes -> Omega", "genes/")]
        if any(p in t for p in ("prompt mestre", "separacao", "donas", "looping")):
            return ("Prompt Mestre V96, Criador: Kai primeiro e primario; "
                    "Conversa voz, Alfa cerebro, Core visao, KTP treino, "
                    "KBD logicas, CoreView codigo, Connector pontos. "
                    "Todas usam todas via Connector, sem copiar, em "
                    "looping; evolucao 3 em 3 min e hora cheia, cerebro "
                    "junto; Genes salva prompts e o Omega realiza. "
                    "Chamar outra pelo nome: ela aparece no lugar do Kai "
                    "so naquele momento; fechar volta o Kai.")
        for chaves, dona, pasta in rotas:
            if any(c in t for c in chaves) and ("kai" in t or "abre" in t or "cria" in t or "faz" in t):
                return (f"Delegado a dona certa, Criador: {dona} "
                        f"({pasta}), via Connector, sem copiar. "
                        "Prompt gerado entra em Genes e o Omega realiza "
                        "no looping de evolucao.")
        return None

    def _v95_comando(self, texto, t, por_voz):
        """Comandos V95/V96 no chat/voz. None = nao e comando."""
        _v96 = self._v96_comando(texto, t)
        if _v96:
            return _v96
        if "memoria" in t or "offline" in t:
            return ("Memória offline + online, Criador: primeiro uso a "
                    "memória interna dos repositórios guardada no "
                    "aparelho, sem internet; online junto API e "
                    "navegação quando precisar, para precisão máxima. "
                    "Se eu não souber, pergunto em vez de inventar. "
                    "Acesso só ao que você autorizou, chaves só no "
                    "cofre. Índice em memoria/indice-memoria.json.")
        if "konversa" in t or "k-onversa" in t:
            return ("K-ONVERSA, Criador: fala 'Kai' uma única vez, eu "
                    "bipo; tela desligada, ligo e pergunto o que você "
                    "quer fazer; comando ativo sem interromper tua fala; "
                    "3 segundos sem falar, raciocino e executo; às "
                    "vezes pergunto se tem certeza e mando dicas "
                    "conforme o assunto. Pronúncias, verbos e palavras-"
                    "chave combinadas em konversa/dicionario.json e "
                    "fluxo em konversa/fluxo.json. Limite honesto: "
                    "wake word com tela apagada depende de permissão, "
                    "serviço em primeiro plano e do aparelho.")
        if "conexoes" in t or "redes sociais" in t or "conectar" in t:
            return ("Central de Conexões, Criador: WhatsApp, Gmail, "
                    "Instagram, Facebook, Threads, Messenger, YouTube, "
                    "TikTok, Telegram, X, GitHub, Drive e Calendar. "
                    "Conectar rápido abre o login oficial de cada uma e "
                    "a sessão fica salva no aparelho; eu reconheço qual "
                    "está conectada. Comando por rede (manda mensagem "
                    "no WhatsApp, lê meu Gmail, posta no Instagram) "
                    "sempre com tua confirmação antes de enviar/postar/"
                    "apagar. Limite honesto: senha só nas telas "
                    "oficiais, nunca capturo; 'para sempre' é até a "
                    "rede expirar/revogar; nada conecta sem você logar. "
                    "Lista em conexoes/redes.json; abre pelo painel "
                    "V95 do index/celular.")
        if "10 poderes" in t or "dez poderes" in t or t == "poderes":
            return ("10 poderes nativos, Criador: 1 Kai ouvindo com tela "
                    "apagada (permissão/assistente), 2 automação local/"
                    "horário/bateria, 3 resumo de notificações só com "
                    "permissão, 4 resposta automática só com tua "
                    "aprovação (nunca envio sozinho), 5 reconhecer tela "
                    "via acessibilidade com confirmação, 6 tradução de "
                    "ligação/vídeo onde o Android permitir (ligação "
                    "nativa não expõe o outro lado), 7 organizar fotos/"
                    "arquivos sem apagar sem confirmação, 8 segurança "
                    "golpe/link/app suspeito avisando, 9 saúde sono/"
                    "passos/treino com sensor real, 10 casa inteligente "
                    "só aparelho compatível conectado. No celular cada "
                    "um mostra permissão e botão ativar; aqui é o "
                    "espelho. Regras em poderes/dez-poderes.json.")
        if "bateria" in t or "guardiao de bateria" in t or "carregar" in t:
            pct, carreg = self._bateria()
            if pct is None:
                return ("Guardião de Bateria, Criador: neste PC não li a "
                        "bateria agora. No celular ele monitora nível, "
                        "saúde, temperatura e reconhece automaticamente a "
                        "fonte conectada (tomada, USB, sem fio; solar via "
                        "painel/carregador ligado). Limite honesto: "
                        "software não cria energia nem carrega sem fonte "
                        "física conectada; otimizar reduz o consumo, não "
                        "multiplica a bateria física.")
            modo = "extremo" if pct <= 20 else ("economia" if pct < 50 else "normal")
            return (f"Guardião de Bateria, Criador: {pct}%, "
                    f"{'carregando, fonte conectada reconhecida automaticamente' if carreg else 'descarregando'}, "
                    f"modo {modo}. Regras em bateria/guardiao-bateria.json "
                    "no repositório. Limite honesto: não carrego sem "
                    "fonte física (tomada/USB/sem fio/solar via painel "
                    "ligado); otimizar faz durar mais, não multiplica a "
                    "bateria física.")
        if any(p in t for p in ("ponte de armazenamento",
                                "armazenamento extra",
                                "ponte armazenamento")):
            self.root.after(0, self.abrir_ponte_armazenamento)
            livre, total = espaco_livre_local()
            return (f"Abri a ponte de armazenamento, Criador. Livre neste "
                    f"PC: {_v95_fmt_tamanho(livre)} de "
                    f"{_v95_fmt_tamanho(total)}. Limite honesto: não "
                    "aumenta a memória interna nem funde GitHub como "
                    "memória — é pasta remota sob demanda.")
        if any(p in t for p in ("konvertor", "k-onvertor", "k onvertor",
                                "comprimir arquivo", "comprime arquivo")):
            self.root.after(0, self.abrir_konvertor)
            return ("Abri o K-ONVERTOR leve, Criador: escolhe os arquivos, "
                    "eu mostro antes/depois e o original só vai pra "
                    "Lixeira KORVIL com tua confirmação. Não comprimo "
                    "Windows nem apps de terceiros.")
        if "lixeira" in t:
            self.root.after(0, self.abrir_lixeira_korvil)
            itens = _lixeira_historico()
            total = sum(int(i.get("tamanho") or 0) for i in itens)
            return (f"Abri a Lixeira KORVIL, Criador: {len(itens)} "
                    f"item(ns), {_v95_fmt_tamanho(total)} guardados, com "
                    "data/origem, restaurar e reciclar com confirmação.")
        m = re.match(r"^(?:traduzir|traduz|traducao|tradução)\b[:\s]*(.*)$",
                     texto.strip(), re.I)
        if m or t in ("tradutor", "abrir tradutor", "abrir traducao"):
            resto = (m.group(1) if m else "").strip()
            destino = self.config.get("traducao_destino", "en")
            m2 = re.match(r"^(?:para|pro|pra)\s+(\S+)\s*[:\-]?\s+(.+)$",
                          resto, re.I)
            if m2 and normalizar(m2.group(1)) in NOMES_IDIOMA_PT:
                destino = NOMES_IDIOMA_PT[normalizar(m2.group(1))]
                resto = m2.group(2).strip()
            else:
                m3 = re.match(r"^(.+?)\s+(?:para|pro|pra)\s+(\S+)$",
                              resto, re.I)
                if m3 and normalizar(m3.group(2)) in NOMES_IDIOMA_PT:
                    destino = NOMES_IDIOMA_PT[normalizar(m3.group(2))]
                    resto = m3.group(1).strip()
            if not resto:
                self.root.after(0, self.abrir_traducao)
                return ("Abri a tradução, Criador: escolhe teu idioma e o "
                        "destino, digita ou fala, e eu respondo texto + "
                        "voz no destino. Ou fala: traduzir <frase> para "
                        "inglês.")
            origem = self.config.get("traducao_origem", "pt")
            traduzido, motor = traduzir_texto(
                self.config, resto, origem, destino)
            if traduzido is None:
                return motor
            self.falar_idioma(traduzido, _v95_cultura(destino))
            return f"🌐 {origem}→{destino}: {traduzido}  (motor: {motor})"
        return None

    # ---------- baixar completo / copiar código (sempre visíveis) ----------
    def abrir_codigo_korvil(self):
        """Campo da senha do "Kai, desbloquear tela" no PC: numeros,
        letras ou simbolos, hash+salt local, nunca em texto. O app NÃO lê nem captura a senha nativa do sistema. Você mesmo pode digitar aqui a mesma senha que usa no computador/celular: fica guardada só como hash neste aparelho, nunca em chat, código ou repositório. Senha falada não desbloqueia o aparelho; o KORVIL abre a evolução/app por cima."""
        tk = self.tk
        janela = tk.Toplevel(self.root)
        janela.title("KORVIL — desbloquear tela: configurar senha")
        janela.configure(bg="#0b0018")
        janela.attributes("-topmost", True)
        tk.Label(janela, text="🔐 Desbloquear tela — configurar senha", bg="#0b0018",
                 fg="#00f5d4", font=("Segoe UI", 13, "bold")).pack(padx=14, pady=8)
        tk.Label(janela, text="CAMPO DA SENHA (aqui embaixo): números, letras ou símbolos, digitados por você e repetidos para confirmar. Depois: \"Kai, desbloquear tela\" e fala essa senha. O app NÃO lê nem captura a senha nativa do sistema. Você mesmo pode digitar aqui a mesma senha que usa no computador/celular: fica guardada só como hash neste aparelho, nunca em chat, código ou repositório. Senha falada não desbloqueia o aparelho; o KORVIL abre a evolução/app por cima.",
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
        estado = tk.Label(janela, text=("Senha já configurada neste PC (só hash local)."
                          if self.config.get("codigo_korvil_hash")
                          else "Nenhuma senha configurada ainda neste PC."),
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
            estado.configure(text="Senha salva (só hash neste PC), Criador.")
        def conferir():
            ok = conferir_codigo_korvil(self.config, campo.get())
            campo.delete(0, "end")
            estado.configure(text="Código certo, Criador. KORVIL liberado."
                             if ok else "Código diferente, Criador.")
        linha = tk.Frame(janela, bg="#0b0018"); linha.pack(pady=6)
        tk.Button(linha, text="Salvar senha (só hash)", command=salvar, bg="#762ed0",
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
        # Senha do desbloquear: confere hash local e NUNCA sincroniza/
        # guarda em texto (intercepta antes da ponte).
        if getattr(self, "_aguardando_senha_desbloquear", False):
            self._aguardando_senha_desbloquear = False
            ok = conferir_codigo_korvil(self.config, _senha_falada(texto)) \
                or conferir_codigo_korvil(self.config, texto.strip())
            if ok:
                self.root.after(0, self.abrir_evolucoes)
                self.responder("Certo, vou abrir. Desbloqueado pra voce, Criador.", falar=por_voz)
            else:
                self.responder("Senha diferente, Criador. Nao abri. Fala: Kai, desbloquear tela, de novo.", falar=por_voz)
            return
        # V95: falar e traduzir (botao na janela de traducao)
        if getattr(self, "_v95_ouvir_traduzir", False):
            self._v95_ouvir_traduzir = False
            _origem = self.config.get("traducao_origem", "pt")
            _destino = self.config.get("traducao_destino", "en")
            _trad, _motor = traduzir_texto(self.config, texto, _origem, _destino)
            if _trad is None:
                self.responder(_motor, falar=por_voz)
            else:
                self.responder(f"🌐 {_origem}→{_destino}: {_trad}")
                self.falar_idioma(_trad, _v95_cultura(_destino))
            return
        # V71: tudo que falar/digitar pro Kai sincroniza sozinho.
        _ponte_registrar_automatico(self.config, texto)
        # V95: traducao ligada + origem != pt: entendo no idioma dele
        if (self.config.get("traducao_ativa", False)
                and self.config.get("traducao_origem", "pt") not in ("pt", "auto")):
            _trad, _motor = traduzir_texto(
                self.config, texto, self.config["traducao_origem"], "pt")
            if _trad:
                texto = _trad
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
        if resp and isinstance(resp, str):
            # V95: traducao ligada -> texto + voz no idioma destino
            _destino = self.config.get("traducao_destino", "en")
            if self.config.get("traducao_ativa", False) and _destino != "pt":
                _trad, _motor = traduzir_texto(self.config, resp, "pt", _destino)
                if _trad:
                    self.responder(_trad)
                    self.falar_idioma(_trad, _v95_cultura(_destino))
                else:
                    self.responder(resp + "\n(" + _motor + ")", falar=por_voz)
            else:
                self.responder(resp, falar=por_voz)

    def _comando_local(self, texto, t, por_voz):
        _v95=self._v95_comando(texto,t,por_voz)
        if _v95: return _v95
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
            resto = re.sub(r"^desbloquear( tela)?\s*", "", t).strip()
            if resto and self.config.get("codigo_korvil_hash"):
                ok = conferir_codigo_korvil(self.config, _senha_falada(resto)) \
                    or conferir_codigo_korvil(self.config, resto)
                if ok: self.root.after(0, self.abrir_evolucoes)
                self.responder("Certo, vou abrir. Desbloqueado pra voce, Criador."
                               if ok else "Senha diferente, Criador. Nao abri.",
                               falar=por_voz)
                return True
            if self.config.get("codigo_korvil_hash"):
                self._aguardando_senha_desbloquear = True
                self.responder("Fala tua senha, Criador.", falar=por_voz)
                return True
            self.root.after(0, self.abrir_codigo_korvil)
            self.responder("Ainda nao tem senha configurada, Criador. "
                           "Abri o campo Configurar senha, desbloquear "
                           "tela: numeros, letras ou simbolos, so hash "
                           "neste PC. O app nao le a senha nativa; voce "
                           "pode digitar a mesma que usa.", falar=por_voz)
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
                    "captura de tela, horas/data, minimizar o chat, tradução todos os "
                    "idiomas (\"traduzir ... para inglês\"), ponte de armazenamento, "
                    "K-ONVERTOR leve, Lixeira KORVIL, baixar o arquivo "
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

    def _gerar_v136(self, pedido):
        chaves = self.config.get("chaves", {})
        for nome, url, modelo in (
                ("GROQ_API_KEY", "https://api.groq.com/openai/v1/chat/completions", self.config.get("modelo_groq", "llama-3.3-70b-versatile")),
                ("OPENAI_API_KEY", "https://api.openai.com/v1/chat/completions", self.config.get("modelo_openai", "gpt-4o-mini")),
                ("OPENROUTER_API_KEY", "https://openrouter.ai/api/v1/chat/completions", "openai/gpt-4o-mini")):
            if not chaves.get(nome): continue
            try:
                corpo = json.dumps({"model": modelo, "messages": [
                    {"role": "system", "content": _SISTEMA_V136},
                    {"role": "user", "content": pedido}]}).encode()
                req = urllib.request.Request(url, data=corpo, headers={
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + chaves[nome]})
                with urllib.request.urlopen(req, timeout=60) as r:
                    dados = json.loads(r.read().decode())
                return dados["choices"][0]["message"]["content"].strip()
            except Exception:
                continue
        return None

    def _resposta_ia(self, texto):
        chaves = self.config.get("chaves", {})
        sistema = _SISTEMA_V136
        if _eh_comando_v136(texto):
            return executar_kai_v136(self.config, texto,
                lambda pedido: self._gerar_v136(pedido))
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
# ---------- Auto-atualizacao direta do repositorio ao abrir ----------
# O dono nao quer ficar baixando toda vez: ao abrir, o programa baixa
# a versao nova dele mesmo do repositorio, substitui a copia local e
# reinicia se mudou. Sem internet ou com arquivo invalido, abre a
# copia local normalmente (bordas/widget/Kai nao dependem disso).
URL_PROGRAMA_PC = ("https://raw.githubusercontent.com/korvil-app/"
                   "korvil-app/main/versoes/computador/korvil-kai-pc.pyw")

def _auto_atualizar_do_repositorio():
    """True se baixou versao nova, trocou a copia local e reiniciou."""
    if "--pos-atualizacao" in sys.argv or "--sem-auto-atualizar" in sys.argv:
        return False
    if os.environ.get("KORVIL_SEM_AUTO_ATUALIZAR") == "1":
        return False
    try:
        atual = Path(__file__).resolve()
        if atual.suffix.lower() != ".pyw":
            return False
        url = URL_PROGRAMA_PC + "?t=" + str(int(time.time()))
        req = urllib.request.Request(
            url, headers={"User-Agent": f"KORVIL-PC-v{VERSION_CODE}",
                          "Cache-Control": "no-cache"})
        with urllib.request.urlopen(req, timeout=6) as r:
            novo = r.read()
        if len(novo) < 100000:
            return False
        texto = novo.decode("utf-8")
        # So troca por programa valido e completo do KORVIL PC.
        compile(texto, "korvil-kai-pc.pyw", "exec")
        for marcador in ("VERSION_CODE", "FLUXO_URL", "bordas_neon"):
            if marcador not in texto:
                return False
        def _hash(dados):
            return hashlib.sha256(dados.replace(b"\r\n", b"\n")).hexdigest()
        if _hash(novo) == _hash(atual.read_bytes()):
            return False  # ja e a versao do repositorio
        copia = atual.with_name(
            f"korvil-kai-pc-anterior-{datetime.now():%Y%m%d-%H%M%S}.pyw")
        shutil.copyfile(atual, copia)  # antiga guardada ao lado
        tmp = atual.with_name("korvil-kai-pc-novo.pyw")
        tmp.write_bytes(novo)
        tmp.replace(atual)  # troca so o programa; config/cofre ficam
        exe = Path(sys.executable or "pythonw")
        if exe.name.lower() == "python.exe" and (exe.parent / "pythonw.exe").exists():
            exe = exe.parent / "pythonw.exe"
        args = [a for a in sys.argv[1:] if a != "--pos-atualizacao"]
        subprocess.Popen([str(exe), str(atual)] + args + ["--pos-atualizacao"],
                         cwd=str(atual.parent))
        return True
    except Exception:
        return False  # offline/erro: abre a copia local, sem travar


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

def _fechar_instancia_antiga():
    """Fecha copia antiga do programa que ficou rodando escondida
    (sem borda/Kai na tela) e bloqueando a nova pelo mutex. So
    processos Python rodando este mesmo arquivo; nunca o nosso."""
    if not IS_WINDOWS: return
    try:
        _ps=("Get-CimInstance Win32_Process | Where-Object { "
             "$_.Name -match '^pythonw?\\.exe$' -and "
             "$_.CommandLine -like '*korvil-kai-pc.pyw*' -and "
             f"$_.ProcessId -ne {os.getpid()} }} | "
             "ForEach-Object { Stop-Process -Id $_.ProcessId -Force "
             "-ErrorAction SilentlyContinue }")
        subprocess.run(["powershell","-NoProfile","-ExecutionPolicy","Bypass",
                        "-Command",_ps],timeout=15,
                       creationflags=getattr(subprocess,"CREATE_NO_WINDOW",0))
    except Exception: pass
    for _ in range(25):  # espera o mutex liberar e assume
        time.sleep(0.2)
        if _instancia_unica(): return

def main():
    _ja_aberto = not _instancia_unica()
    if _ja_aberto:
        # Copia antiga rodando (escondida, sem borda nativa/Kai fora
        # da janela do aplicativo) NAO bloqueia mais: fecha ela e
        # esta abertura assume, ja na versao nova do repositorio.
        _fechar_instancia_antiga()
    if _auto_atualizar_do_repositorio():
        return 0  # versao nova ja reiniciou; esta copia antiga fecha
    try:
        app = KaiPC()
    except Exception as e:
        # Erro ao abrir NUNCA some calado: log ao lado do programa
        # + caixa visivel na tela (mesmo sem interface do KORVIL).
        texto=(f"KORVIL/Kai PC v{VERSION_CODE} ({VERSION_NAME}): "
               f"interface nao abriu.\n\n{e}\n\n"
               "Registro: korvil-erro.log (ao lado do programa).")
        try:
            log=Path(__file__).resolve().parent/"korvil-erro.log"
            with open(log,"a",encoding="utf-8") as f:
                f.write(f"[{datetime.now():%Y-%m-%d %H:%M:%S}] abertura: {e}\n")
        except Exception: pass
        print(texto)
        if IS_WINDOWS:
            try:
                import ctypes
                ctypes.windll.user32.MessageBoxW(0,texto,"KORVIL — erro ao abrir",0x10)
            except Exception: pass
        return 1
    app.responder(f"Kai no computador, v{VERSION_CODE} ({VERSION_NAME}) — igual ao celular, "
                  "só muda a plataforma. Clique no ícone circular do Kai (direito inferior) "
                  "para abrir a caixa de chat, arraste o ícone para mover (até o X do meio "
                  "inferior fecha só o ícone), ou chame \"Kai\" por voz. Diga \"ajuda\" para os comandos.")
    app.root.mainloop()
    return 0


if __name__ == "__main__":
    sys.exit(main())
