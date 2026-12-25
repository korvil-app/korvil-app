#!/usr/bin/env python3
"""PONTE-RESUMO KORVIL - automatico um passando outro, sem manual.
Uso: python3 programa.py [comprimir|abrir|conexoes|fila|proximo|verificar|ancoras]
Sem chaves/senhas/e-mails/dados alunos. Clone copia, nunca move/apaga."""
import gzip,base64,sys,pathlib,json,hashlib
p=pathlib.Path(__file__).parent
def comprimir():
 data=(p/"resumo-geral.md").read_bytes(); out=base64.b64encode(gzip.compress(data,9))
 (p/"resumo-geral.bin.txt").write_bytes(out); print(f"comprimido {len(data)} -> {len(out)}"); return out
def abrir():
 txt=gzip.decompress(base64.b64decode((p/"resumo-geral.bin.txt").read_text())).decode()
 assert txt==(p/"resumo-geral.md").read_text(), "divergiu"
 print(txt); print("OK abrir identico",len(txt))
def ancoras():
 itens=[]
 for f in sorted(p.rglob("*")):
  if f.is_file() and f.name!="ancoras.json":
   b=f.read_bytes(); itens.append({"arquivo":str(f.relative_to(p)),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()})
 (p/"ancoras.json").write_text(json.dumps(itens,ensure_ascii=False,indent=2)+"\n"); print("ancoras",len(itens))
def fila():
 d=json.loads((p/"fila-automatica.json").read_text()); print(json.dumps(d,ensure_ascii=False,indent=2))
def proximo():
 d=json.loads((p/"fila-automatica.json").read_text())
 for x in d["pares"]:
  if "pendente" in x["estado"]: print("PROXIMO AUTOMATICO:",x["de"],"->",x["para"],"- passar ponte-resumo+pedidos, confirmar, passar adiante")
def verificar():
 comprimir(); abrir(); ancoras(); proximo(); print("PONTE OK")
cmd=sys.argv[1] if len(sys.argv)>1 else "verificar"
{"comprimir":comprimir,"abrir":abrir,"conexoes":lambda:print((p/"conexoes-automaticas.json").read_text()),"fila":fila,"proximo":proximo,"verificar":verificar,"ancoras":ancoras}.get(cmd,verificar)()
