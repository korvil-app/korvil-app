#!/usr/bin/env python3
# Ponte-resumo: comprimir/descomprimir resumo zero perda
import gzip,base64,sys,pathlib,json
p=pathlib.Path(__file__).parent
if len(sys.argv)>1 and sys.argv[1]=="abrir":
 print(gzip.decompress(base64.b64decode((p/"resumo-geral.bin.txt").read_text())).decode())
else:
 data=(p/"resumo-geral.md").read_bytes(); out=base64.b64encode(gzip.compress(data,9))
 (p/"resumo-geral.bin.txt").write_bytes(out); print(len(data),"->",len(out))

if len(sys.argv)>1 and sys.argv[1]=="conexoes":
 print((p/"conexoes-automaticas.json").read_text())
