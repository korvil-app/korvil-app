# -*- coding: utf-8 -*-
"""Mobile espelhada KORVIL: clicar neste arquivo instala/atualiza o
KORVIL do computador (normal) e ja abre espelhando o celular conectado,
sem clique extra. So espelha se o app ja estiver instalado e aberto no
celular, mesmo Wi-Fi e pareado uma vez. Sem segredos."""
import sys, urllib.request
URL="https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/setup/Setup-KORVIL.pyw"
codigo=urllib.request.urlopen(urllib.request.Request(URL,headers={"User-Agent":"KORVIL-Espelho"}),timeout=30).read().decode("utf-8")
sys.argv=[sys.argv[0],"--espelho-celular"]
exec(compile(codigo,"Setup-KORVIL.pyw","exec"),{"__name__":"__main__"})
