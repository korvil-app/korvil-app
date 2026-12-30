# K-ONECTOR:cerebro-offline-loop:sincronizar — ALFA cérebro, K-TP treina todas, ESCRITUARIO atualiza/envia
import json,gzip,base64,hashlib,math,re,unicodedata,os,itertools
AQUI=os.path.dirname(os.path.abspath(__file__))
def norm(s):
 s=unicodedata.normalize('NFKD',str(s).lower());return ''.join(c for c in s if not unicodedata.combining(c))
def feats(s):
 t=re.findall(r'[a-z0-9]+',norm(s));return t+[a+'_'+b for a,b in zip(t,t[1:])]
class CerebroAlfa:
 def __init__(self,base=AQUI):
  self.base=base;self.manifesto=self.mapa=self.pesos=self.memoria=self.evolucao=None
 def carregar_camada(self,n): # só a camada necessária, leve
  if n==0 and not self.manifesto:self.manifesto=json.load(open(f'{self.base}/camada-0-manifesto.json'))
  if n==1 and not self.mapa:self.mapa=json.load(open(f'{self.base}/camada-1-mapa.json'))
  if n==2 and not self.pesos:self.pesos=json.loads(gzip.decompress(base64.b64decode(open(f'{self.base}/camada-2-pesos.json.gz.b64').read())))
  if n==3 and not self.memoria:self.memoria=[json.loads(l) for l in gzip.decompress(base64.b64decode(open(f'{self.base}/camada-3-memoria.jsonl.gz.b64').read())).decode().splitlines()]
  if n==4 and not self.evolucao:self.evolucao=json.loads(gzip.decompress(base64.b64decode(open(f'{self.base}/camada-4-evolucao.json.gz.b64').read())))
  return self
 def classificar(self,texto):
  self.carregar_camada(2);vec={}
  for f in feats(texto):
   if f in self.pesos['idf']:vec[f]=vec.get(f,0)+1
  vec={f:(1+math.log(n))*self.pesos['idf'][f] for f,n in vec.items()}
  nv=math.sqrt(sum(v*v for v in vec.values())) or 1
  return sorted(((c,sum(v*w.get(f,0) for f,v in vec.items())/(nv*(math.sqrt(sum(x*x for x in w.values())) or 1))) for c,w in self.pesos['centroides'].items()),key=lambda x:-x[1])
 def detectar_diferenca(self,texto):
  r=self.classificar(texto);return {'dona':r[0][0],'confianca':round(r[0][1],4),'fora_da_logica':r[0][1]<0.15 or r[0][1]-r[1][1]<0.03}
 def corrigir(self,texto,dona):
  self.carregar_camada(2);w=self.pesos['centroides'].setdefault(dona,{})
  for f in feats(texto):self.pesos['idf'].setdefault(f,2);w[f]=w.get(f,0)+3
  raw=gzip.compress(json.dumps(self.pesos,ensure_ascii=False).encode(),9)
  open(f'{self.base}/camada-2-pesos.json.gz.b64','w').write(base64.b64encode(raw).decode());return hashlib.sha256(raw).hexdigest()
 def treinar_todas(self,rodadas=1): # K-TP: serviços, lógica, ideias, todas as coisas, todo mundo
  self.carregar_camada(4)
  for _ in range(rodadas):
   for ia in self.evolucao['ias']:ia['nivel']=min(50,round(ia['nivel']+ia['taxa'],4))
  self.evolucao['rodadas']=self.evolucao.get('rodadas',0)+rodadas
  raw=gzip.compress(json.dumps(self.evolucao,ensure_ascii=False).encode(),9)
  open(f'{self.base}/camada-4-evolucao.json.gz.b64','w').write(base64.b64encode(raw).decode())
  return {'ias':len(self.evolucao['ias']),'combinacoes':self.evolucao['combinacoes_total'],'rodadas':self.evolucao['rodadas']}
 def combinar(self,texto,k=3):
  r=[c for c,_ in self.classificar(texto)[:6]];return list(itertools.combinations(r,2))[:k]
 def sincronizar(self,outro):
  self.carregar_camada(0);novo=json.load(open(f'{outro}/camada-0-manifesto.json'))
  atual={c['arquivo']:c['sha256'] for c in self.manifesto['camadas']}
  return [c['arquivo'] for c in novo['camadas'] if atual.get(c['arquivo'])!=c['sha256']]
if __name__=='__main__':
 c=CerebroAlfa().carregar_camada(0).carregar_camada(1).carregar_camada(4)
 for t in ['arquivo de voz e conversa','camera scanner painel','prompt que cria prompts','cofre senha seguranca','clonar site copia']:
  print(t,'->',c.detectar_diferenca(t),c.combinar(t,2))
 print('evolucao',c.evolucao['combinacoes_total'],'combinacoes; ias',len(c.evolucao['ias']))
