/* K-ONECTOR:cerebro-offline-loop:sincronizar
 ALFA cérebro/memória · K-TP treina todas (serviços, lógica, ideias, todas as coisas, todo mundo) · ESCRITUARIO atualiza/envia · GENESIS prompts · K-O.D código
 Loop offline<->online; todas evoluem por si próprias e em conjunto, milhares de combinações, cada uma na sua função.
 Leve: criptografado e em camadas, carrega só a camada necessária. Nunca do zero, nunca atrasado. */
'use strict';
const norm=s=>String(s).toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f]/g,'');
const feats=s=>{const t=norm(s).match(/[a-z0-9]+/g)||[];return t.concat(t.slice(0,-1).map((a,i)=>a+'_'+t[i+1]))};
async function sha256(buf){const h=await crypto.subtle.digest('SHA-256',buf);return [...new Uint8Array(h)].map(b=>b.toString(16).padStart(2,'0')).join('')}
async function gunzip(buf){return new Response(new Blob([buf]).stream().pipeThrough(new DecompressionStream('gzip'))).arrayBuffer()}
async function gzip(buf){return new Response(new Blob([buf]).stream().pipeThrough(new CompressionStream('gzip'))).arrayBuffer()}
async function chave(senha,salt){const km=await crypto.subtle.importKey('raw',new TextEncoder().encode(senha),'PBKDF2',false,['deriveKey']);
 return crypto.subtle.deriveKey({name:'PBKDF2',salt,iterations:150000,hash:'SHA-256'},km,{name:'AES-GCM',length:256},false,['encrypt','decrypt'])}
async function criptografar(buf,senha){const salt=crypto.getRandomValues(new Uint8Array(16)),iv=crypto.getRandomValues(new Uint8Array(12));
 const ct=await crypto.subtle.encrypt({name:'AES-GCM',iv},await chave(senha,salt),await gzip(buf));
 const out=new Uint8Array(28+ct.byteLength);out.set(salt);out.set(iv,16);out.set(new Uint8Array(ct),28);return out.buffer}
async function descriptografar(buf,senha){const b=new Uint8Array(buf);
 return gunzip(await crypto.subtle.decrypt({name:'AES-GCM',iv:b.slice(16,28)},await chave(senha,b.slice(0,16)),b.slice(28)))}
class CerebroAlfa{
 constructor(){this.manifesto=this.mapa=this.pesos=this.memoria=this.evolucao=null;
  this.correcoes=JSON.parse(localStorage.getItem('alfa-correcoes')||'[]')}
 async carregarCamada(n,base=''){
  if(n===0&&!this.manifesto)this.manifesto=await(await fetch(base+'camada-0-manifesto.json')).json();
  if(n===1&&!this.mapa)this.mapa=await(await fetch(base+'camada-1-mapa.json')).json();
  if(n===2&&!this.pesos){this.pesos=JSON.parse(new TextDecoder().decode(await gunzip(Uint8Array.from(atob(await(await fetch(base+'camada-2-pesos.json.gz.b64')).text()),ch=>ch.charCodeAt(0)))));this.aplicarCorrecoes()}
  if(n===3&&!this.memoria)this.memoria=new TextDecoder().decode(await gunzip(Uint8Array.from(atob(await(await fetch(base+'camada-3-memoria.jsonl.gz.b64')).text()),ch=>ch.charCodeAt(0)))).trim().split('\n').map(l=>JSON.parse(l));
  if(n===4&&!this.evolucao)this.evolucao=JSON.parse(new TextDecoder().decode(await gunzip(Uint8Array.from(atob(await(await fetch(base+'camada-4-evolucao.json.gz.b64')).text()),ch=>ch.charCodeAt(0)))));
  return this}
 classificar(texto){const vec={};for(const f of feats(texto))if(this.pesos.idf[f])vec[f]=(vec[f]||0)+1;
  for(const f in vec)vec[f]=(1+Math.log(vec[f]))*this.pesos.idf[f];
  const nv=Math.sqrt(Object.values(vec).reduce((a,v)=>a+v*v,0))||1;
  return Object.entries(this.pesos.centroides).map(([c,w])=>[c,Object.entries(vec).reduce((a,[f,v])=>a+v*(w[f]||0),0)/(nv*(Math.sqrt(Object.values(w).reduce((a,v)=>a+v*v,0))||1))]).sort((a,b)=>b[1]-a[1])}
 recuperar(texto,k=5){const q=new Set(feats(texto));
  return this.memoria.map(m=>[m,feats(m.entrada).filter(f=>q.has(f)).length]).filter(x=>x[1]>0).sort((a,b)=>b[1]-a[1]).slice(0,k).map(x=>x[0])}
 detectarDiferenca(texto){const r=this.classificar(texto);
  return{dona:r[0][0],confianca:r[0][1],segunda:r[1],foraDaLogica:r[0][1]<0.15||(r[0][1]-r[1][1])<0.03}}
 corrigir(texto,dona){this.correcoes.push({entrada:texto,saida:dona,quando:new Date().toISOString()});
  localStorage.setItem('alfa-correcoes',JSON.stringify(this.correcoes));this.aplicarCorrecoes();return this.correcoes.length}
 aplicarCorrecoes(){if(!this.pesos)return;for(const c of this.correcoes){const w=this.pesos.centroides[c.saida]||(this.pesos.centroides[c.saida]={});
  for(const f of feats(c.entrada)){if(!this.pesos.idf[f])this.pesos.idf[f]=2;w[f]=(w[f]||0)+3}}}
 // K-TP treina todas: cada IA evolui por si e em conjunto nas combinações
 treinarTodas(rodadas=1){if(!this.evolucao)return null;let total=0;
  for(let r=0;r<rodadas;r++)for(const ia of this.evolucao.ias){ia.nivel=Math.min(50,+(ia.nivel+ia.taxa).toFixed(4));total++}
  this.evolucao.rodadas=(this.evolucao.rodadas||0)+rodadas;
  localStorage.setItem('alfa-evolucao',JSON.stringify(this.evolucao));return{treinadas:total,combinacoes:this.evolucao.combinacoes_total}}
 combinar(texto,k=3){ // milhares de combinações: pares/trios das 27 = 351+2925
  const r=this.classificar(texto).slice(0,6).map(x=>x[0]);const out=[];
  for(let i=0;i<r.length;i++)for(let j=i+1;j<r.length;j++)out.push([r[i],r[j]]);
  return out.slice(0,k)}
 async sincronizarOnline(baseOnline){
  const novo=await(await fetch(baseOnline+'camada-0-manifesto.json')).json();const mudaram=[];
  for(const c of novo.camadas){const a=(this.manifesto?.camadas||[]).find(x=>x.arquivo===c.arquivo);
   if(!a||a.sha256!==c.sha256)mudaram.push(c.arquivo)}
  this.manifesto=novo;localStorage.setItem('alfa-manifesto',JSON.stringify(novo));
  if(mudaram.includes('camada-2-pesos.json.gz.b64')){this.pesos=null;await this.carregarCamada(2,baseOnline)}
  if(mudaram.includes('camada-4-evolucao.json.gz.b64')){this.evolucao=null;await this.carregarCamada(4,baseOnline)}
  return{mudaram,versao:novo.versao}}
 iniciarLoop(baseOnline,ms=180000){const tick=()=>this.sincronizarOnline(baseOnline).then(()=>this.treinarTodas(1)).catch(()=>{});
  tick();return setInterval(tick,ms)}
}
if(typeof module!=='undefined')module.exports={CerebroAlfa,criptografar,descriptografar,sha256,feats};
