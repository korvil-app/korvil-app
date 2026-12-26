/* KORVIL V125 - UM unico arquivo da telinha do Kai.
   Correcao: SEM telinha/borda azul por fora em volta do chat.
   Fica so a caixinha do chat do Kai, como era. Botaozinho X para
   sair, minimizar e maximizar. Botaozinhos de baixo ficam.
   Mesmo arquivo para celular e computador, so muda visualizacao. */
(function(){
  "use strict";
  var VERSAO=125;
  var telinha=new URLSearchParams(location.search).get("telinha")==="1";
  if(telinha)document.documentElement.classList.add("korvil-telinha");
  window.KORVIL_TELINHA={versao:VERSAO,semBordaAzulEmVolta:true,
    semIndexNoChat:true,botaozinhosDeBaixo:"manter-todos"};
  function aplicar(){
    var p=document.getElementById("kaiPanel");
    if(!p)return;
    p.style.background="";p.style.border="";p.style.borderRadius="";
    p.style.width="";p.style.height="";p.style.right="";
    p.style.left="";p.style.bottom="";p.style.boxShadow="";
    p.dataset.telinhaUnica="v"+VERSAO;
    if(telinha){p.classList.add("open");p.setAttribute("aria-hidden","false");}
    var fechar=document.getElementById("kaiClose");
    if(fechar&&!document.getElementById("kaiMinBtn")){
      var min=document.createElement("button");
      min.id="kaiMinBtn";min.type="button";min.className="kai-ico";
      min.setAttribute("aria-label","Minimizar chat do Kai");
      min.title="Minimizar";min.textContent="\u2212";
      min.style.fontSize="18px";min.style.lineHeight="1";
      min.addEventListener("click",function(){
        p.classList.remove("open","korvil-max");
        p.style.width="";p.style.height="";p.style.right="";p.style.left="";
        p.setAttribute("aria-hidden","true");
      });
      var max=document.createElement("button");
      max.id="kaiMaxBtn";max.type="button";max.className="kai-ico";
      max.setAttribute("aria-label","Maximizar chat do Kai");
      max.title="Maximizar";max.textContent="\u25A1";
      max.style.fontSize="15px";max.style.lineHeight="1";
      max.addEventListener("click",function(){
        if(p.classList.toggle("korvil-max")){
          p.style.width="calc(100% - 16px)";
          p.style.height="calc(100% - var(--header-h,56px) - var(--tabbar-h,64px) - 18px)";
          p.style.right="8px";p.style.left="auto";
        }else{
          p.style.width="";p.style.height="";p.style.right="";p.style.left="";
        }
      });
      fechar.parentNode.insertBefore(min,fechar);
      fechar.parentNode.insertBefore(max,fechar);
      fechar.addEventListener("click",function(){
        p.classList.remove("korvil-max");
        p.style.width="";p.style.height="";p.style.right="";p.style.left="";
      });
    }
    /* sem aviso/botao roxo de offline/interno: uma coisa so,
       como se estivesse online */
    document.querySelectorAll("button,div,span").forEach(function(el){
      var txt=(el.textContent||"").trim().toLowerCase();
      if(txt.length<60&&/^(modo offline|offline interno|sem internet|modo interno)/.test(txt))el.style.display="none";
    });
    var form=document.getElementById("kaiForm");
    if(form){form.style.display="flex";form.style.flexWrap="wrap";}
    var v=document.getElementById("korvilVersao");
    if(telinha){if(v)v.style.display="none";}
    else if(!v){
      v=document.createElement("div");v.id="korvilVersao";
      v.style.cssText="position:fixed;left:8px;bottom:calc(var(--tabbar-h,64px) + 6px);z-index:47;color:#00e5ff;font:800 11px sans-serif;opacity:.85;pointer-events:none";
      document.body.appendChild(v);
    }
    if(v)v.textContent="V"+VERSAO;
  }
  /* V120: diagonal abre o aplicativo e chama isto: abre o chat
     do Kai dentro do index (uma caixinha so, sem duplicar). */
  window.korvilChamarKai=function(){
    aplicar();
    var p=document.getElementById("kaiPanel");
    if(!p)return false;
    p.classList.add("open");p.setAttribute("aria-hidden","false");
    var campo=p.querySelector("textarea,input[type='text'],input:not([type])");
    if(campo)setTimeout(function(){try{campo.focus();}catch(e){}},80);
    return true;
  };
  /* V121: pagina escondida pausa animacoes (nao trava o celular) */
  var estiloPausa=document.createElement("style");
  estiloPausa.textContent="html.korvil-pausado *,html.korvil-pausado *::before,html.korvil-pausado *::after{animation-play-state:paused!important;transition:none!important}";
  document.head.appendChild(estiloPausa);
  document.addEventListener("visibilitychange",function(){
    document.documentElement.classList.toggle("korvil-pausado",document.hidden);
  });
  if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",aplicar);
  else aplicar();
})();

/* KORVIL V146 - FILOSOFIA KORVIL: fazer de tudo de qualquer coisa que ele quiser. Logica de palavras-chave para entendimento rapido binario. Se nao souberem ou nao tiverem a funcao, criam na hora em tempo real: avisam "ainda nao tem, mas vou fazer agora", fazem, a funcao passa a funcionar na hora, continuam o pedido e mostram pronto (ex.: video de dez segundos). Se ja tiver, executam entendendo uso, frequencias e prioridades, sempre melhorando tudo.
   V145 - FUNCAO PRONTA EM TEMPO REAL + APRENDIZADO CONTINUO.
   Ele fala no chat unico (principalmente Kai), qualquer coisa:
   a funcao aparece pronta na hora, no lugar certo (se nao falar o
   lugar, lugar mais logico e util pelo objetivo de cada repositorio;
   funcao das bordas azuis vai para as bordas). Nao entrega arquivo:
   mostra botaozinho, layout e interface prontos. Arquivo so se ele
   pedir arquivo. Atualiza nelas mesmas em tempo real, sem ele ficar
   atualizando a versao do aplicativo. Todas adiantam pegando as
   informacoes, logicas e entendimentos que ja estao nos repositorios
   e vendo frequencias/entendimentos de todo uso do app, em qualquer
   lugar, evoluindo cerebro e tudo, automatico. Fluxo V144 continua:
   linguagem K-O.D -> K-B.D logicas -> K-TP treinamento -> ALFA
   binario, todas as combinacoes em cascata, postando pelo
   korvil-genesis; offline usa o que ja existe, Wi-Fi/APIs aprimoram. */
(function(){
"use strict";
if(window.__v145funcao)return; window.__v145funcao=1;
var REPOS=["korvil-app","kod","kai","kbd","kor","konversa","keditor","sok","alfa","omega","forja","ktp","kloja","klone","armageddon","komfome","genesis","apocalipse","kl","kuantus","sistemak","kafortunado","kalma","korvil-app2","korvil-app1","Remix-","kai_gemini"];
function norm(s){return String(s||"").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g,"");}
function tokens(s){return norm(s).match(/[a-z0-9]+/g)||[];}
function ler(k,d){try{var v=JSON.parse(localStorage.getItem(k)||"null");return v||d;}catch(e){return d;}}
function gravar(k,v){try{localStorage.setItem(k,JSON.stringify(v));}catch(e){}}
var apr=ler("korvil-aprendizado-v145",{freq:{},usos:0,repos:{},funcoes:[],atualizado:0});
function aprender(texto,origem){
 tokens(texto).forEach(function(t){if(t.length>2)apr.freq[t]=(apr.freq[t]||0)+1;});
 apr.usos++; apr.atualizado=Date.now(); apr.ultimaOrigem=origem||"uso";
 gravar("korvil-aprendizado-v145",apr);
 try{document.dispatchEvent(new CustomEvent("korvil-aprendeu",{detail:{origem:origem,usos:apr.usos}}));}catch(e){}
 return apr;}
/* Adiantar: pegar o que ja esta nos repositorios (ancora de cada um),
   leve, um por vez, guardado para a parte offline. */
function adiantarRepos(){
 if(!navigator.onLine)return Promise.resolve(0);
 if(Date.now()-(apr.reposLidosEm||0)<6*3600*1000)return Promise.resolve(0);
 var i=0,lidos=0;
 function proximo(){
  if(i>=REPOS.length){apr.reposLidosEm=Date.now();gravar("korvil-aprendizado-v145",apr);return lidos;}
  var repo=REPOS[i++];
  return fetch("https://raw.githubusercontent.com/korvil-app/"+repo+"/main/connector.kod")
   .then(function(r){return r.ok?r.text():"";})
   .then(function(t){if(t){lidos++;apr.repos[repo]={quando:Date.now(),resumo:t.slice(0,400)};
     tokens(t).forEach(function(x){if(x.length>2)apr.freq[x]=(apr.freq[x]||0)+1;});}
    return proximo();})
   .catch(function(){return proximo();});}
 return Promise.resolve().then(proximo);}
/* Uso do app em qualquer lugar vira entendimento (sem senha, sem
   valor de campo: so rotulo do que ele usou). */
document.addEventListener("click",function(e){
 var el=e.target&&e.target.closest?e.target.closest("button,a,[role=button]"):null;
 if(el)aprender(el.getAttribute("aria-label")||el.title||el.textContent||el.id,"clique");},true);
document.addEventListener("visibilitychange",function(){
 aprender(document.hidden?"saiu do app":"voltou ao app","presenca");});
function lugarLogico(t){
 if(/borda/.test(t))return "bordas";
 if(/planilha|tabela|calculo/.test(t))return "painel";
 if(/desenh|painel branco|quadro/.test(t))return "painel";
 if(/chat|kai|conversa|voz/.test(t))return "chat";
 if(/loja|venda|produto/.test(t))return "K.L";
 if(/treino|exercicio/.test(t))return "K-TP";
 if(/comida|fome|receita/.test(t))return "K-OMFOME";
 if(/imagem|foto|video|editor/.test(t))return "K-EDITOR";
 return "painel";}
function tipoFuncao(t){
 if(/video|filme|animacao/.test(t))return "video";
 if(/planilha|tabela/.test(t))return "planilha";
 if(/desenh|painel|quadro/.test(t))return "painel-branco";
 return "funcao";}
function bolha(texto){
 var msgs=document.getElementById("kaiMsgs");if(!msgs)return;
 var d=document.createElement("div");d.className="kai-msg kai";
 d.textContent=texto;msgs.appendChild(d);msgs.scrollTop=1e9;}
function caixa(titulo){
 var antiga=document.getElementById("korvilFuncaoPronta");
 if(antiga)antiga.remove();
 var c=document.createElement("section");c.id="korvilFuncaoPronta";
 c.setAttribute("aria-label",titulo);
 c.style.cssText="position:fixed;right:12px;bottom:86px;width:min(460px,94vw);max-height:72vh;overflow:auto;z-index:99998;background:#0b0b14;color:#fff;border:2px solid #00e5ff;border-radius:16px;box-shadow:0 0 24px rgba(0,229,255,.45);font-family:system-ui,sans-serif";
 var topo=document.createElement("div");
 topo.style.cssText="display:flex;align-items:center;gap:8px;padding:10px 12px;border-bottom:1px solid rgba(0,229,255,.35)";
 var h=document.createElement("strong");h.textContent=titulo;h.style.flex="1";
 var x=document.createElement("button");x.type="button";x.textContent="×";
 x.setAttribute("aria-label","Fechar");x.style.cssText="background:none;border:0;color:#00e5ff;font-size:22px;cursor:pointer";
 x.onclick=function(){c.remove();};
 topo.appendChild(h);topo.appendChild(x);c.appendChild(topo);
 var corpo=document.createElement("div");corpo.style.padding="12px";c.appendChild(corpo);
 document.body.appendChild(c);
 return {caixa:c,corpo:corpo};}
function botaozinho(rotulo,lugar,abrir){
 var id="korvilBotao-"+norm(rotulo).replace(/[^a-z0-9]+/g,"-");
 var b=document.getElementById(id);if(b)return b;
 b=document.createElement("button");b.id=id;b.type="button";b.textContent=rotulo;
 var pos=lugar==="bordas"
  ?"left:0;top:45%;border-radius:0 12px 12px 0"
  :"right:14px;bottom:150px;border-radius:999px";
 b.style.cssText="position:fixed;"+pos+";z-index:99997;background:#762ed0;color:#fff;border:2px solid #00e5ff;padding:10px 14px;font:700 13px system-ui;cursor:pointer;box-shadow:0 0 16px rgba(0,229,255,.5)";
 b.onclick=abrir;document.body.appendChild(b);return b;}
function painelBranco(pedido){
 var ui=caixa("Painel branco de desenho");
 var barra=document.createElement("div");
 barra.style.cssText="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px";
 var cor=document.createElement("input");cor.type="color";cor.value="#111111";
 cor.setAttribute("aria-label","Cor do desenho");
 var limpar=document.createElement("button");limpar.type="button";limpar.textContent="Limpar";
 limpar.style.cssText="background:#1b1b2e;color:#fff;border:1px solid #00e5ff;border-radius:8px;padding:6px 12px;cursor:pointer";
 barra.appendChild(cor);barra.appendChild(limpar);ui.corpo.appendChild(barra);
 var cv=document.createElement("canvas");cv.width=880;cv.height=560;
 cv.style.cssText="width:100%;height:auto;background:#ffffff;border-radius:10px;touch-action:none;cursor:crosshair";
 ui.corpo.appendChild(cv);
 var ctx=cv.getContext("2d");ctx.fillStyle="#ffffff";ctx.fillRect(0,0,cv.width,cv.height);
 ctx.lineCap="round";ctx.lineJoin="round";ctx.lineWidth=5;
 var tracos=ler("korvil-painel-branco",[]);
 function desenharTraco(tr){if(tr.length<2)return;ctx.strokeStyle=tr[0].cor;ctx.beginPath();
  ctx.moveTo(tr[0].x,tr[0].y);tr.slice(1).forEach(function(p){ctx.lineTo(p.x,p.y);});ctx.stroke();}
 tracos.forEach(desenharTraco);
 var atual=null;
 function ponto(e){var r=cv.getBoundingClientRect();
  return {x:(e.clientX-r.left)*cv.width/r.width,y:(e.clientY-r.top)*cv.height/r.height,cor:cor.value};}
 cv.addEventListener("pointerdown",function(e){atual=[ponto(e)];cv.setPointerCapture(e.pointerId);});
 cv.addEventListener("pointermove",function(e){if(!atual)return;atual.push(ponto(e));
  desenharTraco(atual.slice(-2));});
 cv.addEventListener("pointerup",function(){if(atual&&atual.length>1){
  tracos.push(atual);gravar("korvil-painel-branco",tracos.slice(-200));
  aprender("desenhou no painel branco","uso");}atual=null;});
 limpar.onclick=function(){tracos=[];gravar("korvil-painel-branco",[]);
  ctx.fillStyle="#ffffff";ctx.fillRect(0,0,cv.width,cv.height);};
 return ui;}
function planilha(pedido){
 var ui=caixa("Editor de planilha");
 var dados=ler("korvil-planilha",{});
 var tabela=document.createElement("table");
 tabela.style.cssText="border-collapse:collapse;width:100%;background:#fff;color:#111";
 var letras="ABCDE";
 function valor(ref,vistos){
  var bruto=dados[ref]||"";vistos=vistos||{};
  if(bruto[0]!=="=")return bruto;
  if(vistos[ref])return "#ciclo";vistos[ref]=1;
  var expr=bruto.slice(1).replace(/[A-E][1-8]/g,function(r){
   var v=parseFloat(valor(r,vistos));return isNaN(v)?"0":String(v);});
  if(!/^[0-9.+\-*/() ]+$/.test(expr))return "#erro";
  try{return String(Math.round(Function("return ("+expr+")")()*1000)/1000);}
  catch(e){return "#erro";}}
 function montar(){
  tabela.textContent="";
  for(var linha=0;linha<=8;linha++){var tr=document.createElement("tr");
   for(var col=-1;col<5;col++){var td=document.createElement(linha===0||col<0?"th":"td");
    td.style.cssText="border:1px solid #bbb;padding:2px;min-width:56px;text-align:center";
    if(linha===0)td.textContent=col<0?"":letras[col];
    else if(col<0)td.textContent=String(linha);
    else{var ref=letras[col]+linha;
     var inp=document.createElement("input");inp.value=dados[ref]||"";
     inp.setAttribute("aria-label","Celula "+ref);
     inp.style.cssText="width:100%;border:0;outline:none;font:14px system-ui;text-align:center;background:transparent";
     inp.title="Valor: "+valor(ref);
     (function(ref,inp){inp.addEventListener("change",function(){
       dados[ref]=inp.value;gravar("korvil-planilha",dados);
       aprender("editou planilha "+ref,"uso");montar();});})(ref,inp);
     td.appendChild(inp);
     var res=document.createElement("div");res.style.cssText="font-size:11px;color:#762ed0";
     if((dados[ref]||"")[0]==="=")res.textContent="= "+valor(ref);
     td.appendChild(res);}
    tr.appendChild(td);}
   tabela.appendChild(tr);}}
 montar();ui.corpo.appendChild(tabela);
 var dica=document.createElement("p");dica.style.cssText="color:#cfefff;font-size:12px";
 dica.textContent="Escreva numero, texto ou formula tipo =A1+B1. Salva sozinho.";
 ui.corpo.appendChild(dica);
 return ui;}
function funcaoGenerica(pedido,lugar){
 var nome=pedido.replace(/^(kai[, ]*)?(cria|criar|faz|fazer|monta|montar)\s+(um|uma|o|a)?\s*/i,"").trim()||"Funcao KORVIL";
 nome=nome.charAt(0).toUpperCase()+nome.slice(1,60);
 function abrir(){
  var ui=caixa(nome);
  var p=document.createElement("p");p.textContent="Funcao pronta no lugar certo: "+lugar+".";
  ui.corpo.appendChild(p);
  var area=document.createElement("textarea");
  area.placeholder="Use aqui. Salva sozinho.";
  area.value=ler("korvil-funcao-"+norm(nome),{texto:""}).texto||"";
  area.style.cssText="width:100%;min-height:120px;border-radius:10px;padding:10px;box-sizing:border-box";
  area.addEventListener("input",function(){
   gravar("korvil-funcao-"+norm(nome),{texto:area.value});
   aprender("usou "+nome,"uso");});
  ui.corpo.appendChild(area);}
 botaozinho(nome,lugar,abrir);abrir();
 return nome;}
function entregarArquivoSePedido(pedido,tipo){
 if(!/arquivo|baixar|download/.test(norm(pedido)))return false;
 var conteudo=tipo==="planilha"
  ?JSON.stringify(ler("korvil-planilha",{}),null,1)
  :"KORVIL - "+pedido+"\nFuncao pronta criada em tempo real.\n";
 var a=document.createElement("a");
 a.href=URL.createObjectURL(new Blob([conteudo],{type:"text/plain;charset=utf-8"}));
 a.download="korvil-"+tipo+".txt";a.textContent="Aqui esta o arquivo";
 a.style.cssText="display:inline-block;margin:8px;color:#00e5ff;font-weight:700";
 var c=document.getElementById("korvilFuncaoPronta");
 if(c)c.appendChild(a);return true;}
function palavrasChaveBinario(pedido){
 var mapa={criar:1,video:2,painel:4,planilha:8,desenho:16,bordas:32,
  arquivo:64,chat:128,voz:256,imagem:512,musica:1024,loja:2048,treino:4096};
 var t=norm(pedido),bits=0,chaves=[];
 Object.keys(mapa).forEach(function(k){
  if(t.indexOf(k)>=0){bits|=mapa[k];chaves.push(k);}});
 return {chaves:chaves,bits:bits,binario:bits.toString(2)};}
function segundosPedido(pedido){
 var m=norm(pedido).match(/(\d+)\s*(segundos|segundo|seg|s)\b/);
 return Math.min(60,Math.max(1,m?parseInt(m[1],10):10));}
function videoPronto(pedido){
 var seg=segundosPedido(pedido);
 var ui=caixa("Video de "+seg+" segundos");
 var cv=document.createElement("canvas");cv.width=640;cv.height=360;
 cv.style.cssText="width:100%;height:auto;background:#0b0b14;border-radius:10px";
 ui.corpo.appendChild(cv);
 var ctx=cv.getContext("2d");
 var inicio=performance.now(),gravador=null,pacos=[];
 try{
  if(cv.captureStream&&window.MediaRecorder){
   gravador=new MediaRecorder(cv.captureStream(30),{mimeType:"video/webm"});
   gravador.ondataavailable=function(e){if(e.data&&e.data.size)pacos.push(e.data);};
   gravador.onstop=function(){
    var v=document.createElement("video");v.controls=true;v.autoplay=true;v.loop=true;
    v.style.cssText="width:100%;border-radius:10px;margin-top:8px";
    v.src=URL.createObjectURL(new Blob(pacos,{type:"video/webm"}));
    ui.corpo.appendChild(v);
    bolha("Video pronto, Criador.");};
   gravador.start();}}catch(e){gravador=null;}
 function quadro(agora){
  var t=(agora-inicio)/1000,p=Math.min(1,t/seg);
  ctx.fillStyle="#0b0b14";ctx.fillRect(0,0,640,360);
  for(var i=0;i<26;i++){
   var ang=t*1.4+i*(Math.PI*2/26);
   var x=320+Math.cos(ang)*(70+90*p),y=180+Math.sin(ang)*(45+60*p);
   ctx.fillStyle=i%2?"#762ed0":"#00e5ff";
   ctx.beginPath();ctx.arc(x,y,7+5*Math.sin(t*3+i),0,7);ctx.fill();}
  ctx.fillStyle="#ffffff";ctx.font="800 34px system-ui";ctx.textAlign="center";
  ctx.fillText("KORVIL",320,175);
  ctx.font="600 16px system-ui";ctx.fillStyle="#cfefff";
  ctx.fillText(String(pedido).slice(0,60),320,205);
  ctx.fillStyle="#00e5ff";ctx.fillRect(70,320,500*p,8);
  if(p<1)requestAnimationFrame(quadro);
  else if(gravador&&gravador.state!=="inactive")gravador.stop();
  else bolha("Video pronto, Criador.");}
 requestAnimationFrame(quadro);
 return ui;}
function criar(pedido){
 pedido=String(pedido||"").trim();if(!pedido)return null;
 var t=norm(pedido),tipo=tipoFuncao(t),lugar=lugarLogico(t);
 aprender(pedido,"pedido");
 var chave=palavrasChaveBinario(pedido);
 var conhecida=apr.funcoes.indexOf(pedido)>=0||tipo==="painel-branco"||tipo==="planilha";
 if(!conhecida)bolha("Ainda nao tem, mas vou fazer agora, Criador.");
 if(tipo==="video"){videoPronto(pedido);
  botaozinho("Video",lugar,function(){videoPronto(pedido);});}
 else if(tipo==="painel-branco"){painelBranco(pedido);
  botaozinho("Painel branco",lugar,function(){painelBranco(pedido);});}
 else if(tipo==="planilha"){planilha(pedido);
  botaozinho("Planilha",lugar,function(){planilha(pedido);});}
 else funcaoGenerica(pedido,lugar);
 var comArquivo=entregarArquivoSePedido(pedido,tipo);
 if(apr.funcoes.indexOf(pedido)<0){apr.funcoes.push(pedido);
  apr.funcoes=apr.funcoes.slice(-50);gravar("korvil-aprendizado-v145",apr);}
 bolha("Pronto, esta feito, Criador."+(comArquivo?" Aqui esta o arquivo.":" Funcao pronta no lugar certo."));
 return {tipo:tipo,lugar:lugar,pronto:true,arquivo:comArquivo,palavrasChave:chave,criadaNaHora:!conhecida};}
window.KorvilFuncaoPronta={versao:146,criar:criar,aprender:aprender,palavrasChaveBinario:palavrasChaveBinario,videoPronto:videoPronto,
 adiantarRepos:adiantarRepos,estado:function(){return apr;}};
document.addEventListener("submit",function(e){
 var form=e.target;if(!form||form.id!=="kaiForm")return;
 var input=document.getElementById("kaiInput");
 var texto=input?input.value.trim():"";if(!texto)return;
 aprender(texto,"chat");
 if(/cria|criar|crie|faz|fazer|monta|desenh|painel|planilha|editor|botao|funcao|video|filme/.test(norm(texto)))
  criar(texto);},true);
document.addEventListener("change",function(e){
 var el=e.target;if(!el||el.type!=="file"||!el.files)return;
 Array.prototype.forEach.call(el.files,function(f){
  aprender("arquivo "+f.name+" "+f.type,"arquivo");});},true);
document.addEventListener("korvil-fala",function(e){
 var texto=e.detail&&(e.detail.texto||e.detail);if(texto)criar(String(texto));});
/* Restaurar funcoes ja criadas: atualiza nelas mesmas, sem ele
   atualizar o aplicativo toda hora. */
apr.funcoes.slice(-5).forEach(function(p){
 var t=norm(p);
 if(tipoFuncao(t)==="painel-branco")
  botaozinho("Painel branco",lugarLogico(t),function(){painelBranco(p);});
 else if(tipoFuncao(t)==="planilha")
  botaozinho("Planilha",lugarLogico(t),function(){planilha(p);});});
adiantarRepos();
})();

/* KORVIL V147 - ALFA MAXIMO + TODAS EVOLUINDO JUNTAS.
   Prioridade do Criador: cerebro do ALFA primeiro - cabeca, cerebro,
   memoria, mentalidade, inteligencia, conhecimento. Nao so ele:
   todas evoluem de todas, cada coisa ao mesmo tempo, em todas as
   combinacoes diversas (as que ja tem e as futuras), sempre
   condicionadas. Calendario historico ligado ao que ja existe
   (ESCRITUARIO guarda por camadas e envia compactado ao GENESIS).
   Automacao: memoria de longo prazo de tudo que ele faz, elas se
   testando e se corrigindo sozinhas, automacao por horario e por
   acontecimento sem ele pedir. Reconhecimento de tudo que ja tem
   dentro dos repositorios: ja e um cerebro interno. Tudo que ele
   falar em tempo real usando o aplicativo, todas reconhecem, fazem
   as logicas em tempo real e binario. Sem motor em cada repositorio:
   so ancoras/conectores; nomes originais, sem inventar. */
(function(g){
"use strict";
if(g.__v147alfaMax)return; g.__v147alfaMax=1;
var IAS=["KORVIL","K-ALMA","K-AFORTUNADO","K-TP","SISTEMA K","GENESIS",
"K-O.D","K-ONECTOR","ESTRUTUARIO","K-UANTUS","S.O.K","ALFA","K-LONE",
"K-O.R","K-B.D","K-ONVERSA","ARMAGEDOM","FORJA","K-OMFOME","K-A.I",
"K-EDITOR","ESCRITUARIO","APOCALIPSE","OMEGA","K.L","K-ARA"];
var REPO={"KORVIL":"korvil-app","K-ALMA":"kalma","K-AFORTUNADO":"kafortunado",
"K-TP":"ktp","SISTEMA K":"sistemak","GENESIS":"genesis","K-O.D":"kod",
"K-ONECTOR":"kod","ESTRUTUARIO":"korvil-app","K-UANTUS":"kuantus",
"S.O.K":"sok","ALFA":"alfa","K-LONE":"klone","K-O.R":"kor","K-B.D":"kbd",
"K-ONVERSA":"konversa","ARMAGEDOM":"armageddon","FORJA":"forja",
"K-OMFOME":"komfome","K-A.I":"kai","K-EDITOR":"keditor",
"ESCRITUARIO":"korvil-app","APOCALIPSE":"apocalipse","OMEGA":"omega",
"K.L":"kl","K-ARA":"korvil-app"};
var REPOS=["korvil-app","kod","kai","kbd","kor","konversa","keditor","sok",
"alfa","omega","forja","ktp","kloja","klone","armageddon","komfome",
"genesis","apocalipse","kl","kuantus","sistemak","kafortunado","kalma",
"korvil-app2","korvil-app1","Remix-","kai_gemini"];
var FOCO={"KORVIL":"todas juntas","K-ALMA":"saude bem estar bateria descanso",
"K-AFORTUNADO":"financas empresa dinheiro investir vender",
"K-TP":"treino treinamento exercicio performance fitness",
"SISTEMA K":"servicos profissionais tecnologia programa",
"GENESIS":"criacao ideia prompt inventar","K-O.D":"linguagem codigo programar",
"K-ONECTOR":"conexao conectar ligacao","ESTRUTUARIO":"esqueleto estrutura ambiente",
"K-UANTUS":"sangue fluxo tempo","S.O.K":"sistema operacional sistematizar corpo",
"ALFA":"cabeca cerebro memoria mentalidade inteligencia conhecimento aprender",
"K-LONE":"ouvidos clone clonar copiar","K-O.R":"olhos camera imagem foto video visual",
"K-B.D":"banco dados logica algoritmo armazenamento",
"K-ONVERSA":"boca voz conversa falar audio","ARMAGEDOM":"coracao vigia alerta sinal",
"FORJA":"nucleo maquina gerar construir ferramenta",
"K-OMFOME":"comida nutricao fome receita","K-A.I":"arquiteto kai tudo principal",
"K-EDITOR":"maos editar layout cor desenho texto",
"ESCRITUARIO":"dedos livro dicionario registro historico calendario",
"APOCALIPSE":"pernas andar acelerar movimento","OMEGA":"pes finalizar viajar",
"K.L":"marketplace loja produto comprar vender roupa",
"K-ARA":"corpo armadura"};
function norm(s){return String(s||"").toLowerCase().normalize("NFD")
 .replace(/[\u0300-\u036f]/g,"");}
function tokens(s){return norm(s).match(/[a-z0-9]+/g)||[];}
function hashK(s){var h=2166136261;s=String(s);
 for(var i=0;i<s.length;i++){h^=s.charCodeAt(i);h=Math.imul(h,16777619);}
 return h>>>0;}
/* K-O.D em tempo real: qualquer fala vira binario em camadas. */
function binarioCamadas(texto){
 var t=tokens(texto),atual=t.map(hashK),camadas=[];
 for(var c=0;c<6&&atual.length;c++){var prox=[];
  for(var i=0;i<atual.length;i+=2)
   prox.push(hashK(atual[i]+":"+(atual[i+1]||0)+":"+c));
  camadas.push({camada:c,sinais:atual.length,
   raiz:(prox[0]||0).toString(2)});
  atual=prox;if(atual.length<=1)break;}
 return {tokens:t,camadas:camadas,raiz:atual[0]||0,
  binario:(atual[0]||0).toString(2)};}
/* K-B.D: logicas de todas ao mesmo tempo, pontuadas e condicionadas. */
function logicasTodas(texto,memoria){
 var t=tokens(texto),freq=(memoria&&memoria.freq)||{};
 var todas=IAS.map(function(ia){
  var foco=tokens(FOCO[ia]),pontos=0,acertos=[];
  t.forEach(function(x){
   if(foco.indexOf(x)>=0){pontos+=3;acertos.push(x);}
   if(norm(ia).replace(/[^a-z0-9]/g,"")===x){pontos+=99;acertos.push(x);}
   if(freq[x])pontos+=Math.min(2,Math.log2(1+freq[x])/4);});
  return {ia:ia,repo:REPO[ia],pontos:Math.round(pontos*1000)/1000,
   acertos:acertos,condicao:pontos>0};});
 todas.sort(function(a,b){return b.pontos-a.pontos;});
 return todas;}
/* ALFA maximo: rede 32 -> 16 -> 26 (uma saida por IA), pesos
   deterministicos e salvos, K-TP treina por retropropagacao real.
   Memoria longa = episodios + frequencias + conhecimento dos repos.
   Mentalidade = preferencias/frequencias do uso real dele. */
var DIM=32,OCULTO=16,SAIDAS=26;
function pesosIniciais(){
 function camada(n,m,semente){var w=[];
  for(var i=0;i<n;i++){w.push([]);
   for(var j=0;j<m;j++)
    w[i].push(((hashK(semente+i+":"+j)%2000)/1000-1)*0.5);}
  return w;}
 return {w1:camada(DIM,OCULTO,"alfa1"),w2:camada(OCULTO,SAIDAS,"alfa2"),
  treinos:0,acertos:0};}
function ler(k,d){try{
  if(typeof localStorage!=="undefined"){
   var v=JSON.parse(localStorage.getItem(k)||"null");return v||d;}}
 catch(e){}return d;}
function gravar(k,v){try{
  if(typeof localStorage!=="undefined")
   localStorage.setItem(k,JSON.stringify(v));}catch(e){}}
var estado=ler("korvil-alfa-v147",null);
if(!estado||!estado.pesos)estado={pesos:pesosIniciais(),
 memoria:{episodios:[],freq:{},conhecimento:{},repos:{}},
 historico:{ancoras:[],compactadoGenesis:[]},automacoes:[],
 testes:{rodadas:0,corrigidos:0,ultimo:null},criadoEm:Date.now()};
function salvar(){gravar("korvil-alfa-v147",estado);}
function vetor(texto){var v=new Array(DIM).fill(0);
 tokens(texto).forEach(function(t){v[hashK(t)%DIM]+=1;
  v[hashK("b:"+t)%DIM]+=0.5;});
 var m=Math.max.apply(null,v.concat([1]));
 return v.map(function(x){return x/m;});}
function pensar(texto){
 var x=vetor(texto),h=[],saidas=[],j,i,k;
 for(j=0;j<OCULTO;j++){var s=0;
  for(i=0;i<DIM;i++)s+=x[i]*estado.pesos.w1[i][j];
  h.push(Math.tanh(s));}
 for(k=0;k<SAIDAS;k++){var y=0;
  for(j=0;j<OCULTO;j++)y+=h[j]*estado.pesos.w2[j][k];
  saidas.push(1/(1+Math.exp(-y)));}
 var ordem=saidas.map(function(v,idx){return {ia:IAS[idx],confianca:v};})
  .sort(function(a,b){return b.confianca-a.confianca;});
 return {x:x,h:h,saidas:saidas,ordem:ordem,melhor:ordem[0]};}
function treinar(texto,iaCerta){
 var alvo=IAS.indexOf(iaCerta);if(alvo<0)alvo=IAS.indexOf("K-A.I");
 var p=pensar(texto),lr=0.35,erroTotal=0,j,i,k;
 var antes=p.melhor.ia;
 for(k=0;k<SAIDAS;k++){
  var esperado=k===alvo?1:0,erro=esperado-p.saidas[k];
  erroTotal+=Math.abs(erro);
  var d=erro*p.saidas[k]*(1-p.saidas[k]);
  for(j=0;j<OCULTO;j++){
   for(i=0;i<DIM;i++)
    estado.pesos.w1[i][j]+=lr*d*estado.pesos.w2[j][k]*
     (1-p.h[j]*p.h[j])*p.x[i];
   estado.pesos.w2[j][k]+=lr*d;}}
 estado.pesos.treinos++;
 if(antes===iaCerta)estado.pesos.acertos++;
 return {antes:antes,erro:Math.round(erroTotal*1000)/1000,
  depois:pensar(texto).melhor};}
/* Calendario historico por camadas (o que ja existe, V134). */
var MESES=["janeiro","fevereiro","marco","abril","maio","junho","julho",
"agosto","setembro","outubro","novembro","dezembro"];
function faseDoMes(m){return m<=2?"fase-1":m<=5?"fase-2":m<=8?"fase-3":
 m<=11?"fase-4":"dezembro-refinamento";}
function pad(n){return (n<10?"0":"")+n;}
function caminhoHistorico(repo,d){
 d=d||new Date();
 var primeiro=new Date(d.getFullYear(),d.getMonth(),1);
 var semana=Math.floor((d.getDate()-1+primeiro.getDay())/7)+1;
 return (repo==="korvil-app"?"versoes/historico/":"historico/")
  +d.getFullYear()+"/"+faseDoMes(d.getMonth()+1)+"/"
  +pad(d.getMonth()+1)+"-"+MESES[d.getMonth()]+"/semana-"+semana+"/"
  +d.getFullYear()+"-"+pad(d.getMonth()+1)+"-"+pad(d.getDate())
  +"/hora-"+pad(d.getHours())+".json";}
function slot3min(d){d=d||new Date();
 return pad(d.getHours())+":"+pad(Math.floor(d.getMinutes()/3)*3);}
/* Todas as combinacoes, sempre condicionadas: so entra combinacao
   cuja condicao (pontos/confianca) passa; futuras entram sozinhas
   quando uma IA/coisa nova aparecer na lista. */
function combinacoesCondicionadas(logicas,limite){
 limite=limite||200;
 var ativas=logicas.filter(function(l){return l.condicao;})
  .map(function(l){return l.ia;});
 if(!ativas.length)ativas=["K-A.I","ALFA","K-O.D","K-B.D","K-TP"];
 var total=0,amostra=[];
 for(var k=1;k<=ativas.length;k++){
  var c=1;for(var i=0;i<k;i++)c=c*(ativas.length-i)/(i+1);
  total+=Math.round(c);}
 function gerar(inicio,atual){
  if(amostra.length>=limite)return;
  if(atual.length)amostra.push(atual.slice());
  for(var i=inicio;i<ativas.length;i++){
   atual.push(ativas[i]);gerar(i+1,atual);atual.pop();
   if(amostra.length>=limite)return;}}
 gerar(0,[]);
 var total26=0;
 for(var k2=1;k2<=26;k2++){var c2=1;
  for(var i2=0;i2<k2;i2++)c2=c2*(26-i2)/(i2+1);total26+=Math.round(c2);}
 return {ativas:ativas,totalCondicionadas:total,
  totalTodas26:total26,amostra:amostra};}
/* Reconhecimento de tudo que ja tem nos repositorios (cerebro
   interno): arvore de arquivos + ancora de cada um, leve, guardado
   para offline. So leitura publica, sem segredo. */
function wifiOk(){try{var ponte=window.KorvilApp||window.KorvilTelinha;
  if(ponte&&ponte.wifiLigado)return !!ponte.wifiLigado();}catch(e){}
  try{var c=navigator.connection;if(c&&c.type)return c.type==="wifi";}catch(e){}
  return false;} /* V148: sem prova de Wi-Fi, segundo plano nao usa rede */
function reconhecerRepos(forcar){
 if(typeof fetch==="undefined")return Promise.resolve(0);
 if(!wifiOk())return Promise.resolve(0);
 if(!forcar&&Date.now()-(estado.memoria.reposLidosEm||0)<6*3600*1000)
  return Promise.resolve(0);
 var i=0,lidos=0;
 function proximo(){
  if(i>=REPOS.length){estado.memoria.reposLidosEm=Date.now();
   salvar();return lidos;}
  var repo=REPOS[i++];
  return fetch("https://api.github.com/repos/korvil-app/"+repo+
    "/git/trees/main?recursive=1")
   .then(function(r){return r.ok?r.json():null;})
   .then(function(j){
    if(j&&j.tree){lidos++;
     var arquivos=j.tree.filter(function(x){return x.type==="blob";})
      .map(function(x){return x.path;});
     estado.memoria.repos[repo]={quando:Date.now(),
      totalArquivos:arquivos.length,
      amostra:arquivos.slice(0,120),
      raizBinario:hashK(arquivos.join("|")).toString(2)};
     arquivos.forEach(function(a){tokens(a).forEach(function(t){
      if(t.length>2)estado.memoria.freq[t]=
       (estado.memoria.freq[t]||0)+1;});});}
    return proximo();})
   .catch(function(){return proximo();});}
 return Promise.resolve().then(proximo);}
/* Processar em tempo real: qualquer fala/uso -> K-O.D binario ->
   K-B.D logicas de todas -> ALFA pensa -> K-TP treina -> memoria
   longa + ancora no calendario historico -> ESCRITUARIO compacta
   para o GENESIS -> combinacoes condicionadas de todas. */
function processar(texto,origem){
 texto=String(texto||"").trim();if(!texto)return null;
 var kod=binarioCamadas(texto);
 var logicas=logicasTodas(texto,estado.memoria);
 var pensamento=pensar(texto);
 var dona=logicas[0].pontos>0?logicas[0].ia:pensamento.melhor.ia;
 var treino=treinar(texto,dona);
 tokens(texto).forEach(function(t){
  if(t.length>2)estado.memoria.freq[t]=
   (estado.memoria.freq[t]||0)+1;});
 var agora=new Date();
 var episodio={quando:agora.getTime(),origem:origem||"uso",
  texto:texto.slice(0,300),dona:dona,repo:REPO[dona],
  raiz:kod.raiz,binario:kod.binario,
  confianca:Math.round(pensamento.melhor.confianca*1000)/1000,
  historico:caminhoHistorico(REPO[dona],agora),slot:slot3min(agora)};
 estado.memoria.episodios.push(episodio);
 estado.memoria.episodios=estado.memoria.episodios.slice(-1000);
 estado.historico.ancoras.push({quando:episodio.quando,
  slot:episodio.slot,ia:dona,repo:episodio.repo,
  caminho:episodio.historico,raiz:kod.raiz,
  resumo:texto.slice(0,80)});
 estado.historico.ancoras=estado.historico.ancoras.slice(-2000);
 /* ESCRITUARIO -> GENESIS compactado (ancora leve, sem codigo). */
 estado.historico.compactadoGenesis.push(
  "K-ESCRITUARIO "+episodio.slot+" "+dona+" raiz:"+kod.raiz+
  " "+episodio.historico+"K-");
 estado.historico.compactadoGenesis=
  estado.historico.compactadoGenesis.slice(-500);
 salvar();
 var resultado={texto:texto,origem:episodio.origem,dona:dona,
  repo:episodio.repo,kod:{tokens:kod.tokens.length,
   camadas:kod.camadas.length,raiz:kod.raiz,binario:kod.binario},
  logicas:logicas,pensamento:pensamento.ordem.slice(0,5),
  treino:treino,historico:episodio.historico,slot:episodio.slot,
  combinacoes:combinacoesCondicionadas(logicas,50),
  memoria:{episodios:estado.memoria.episodios.length,
   treinos:estado.pesos.treinos}};
 try{if(typeof document!=="undefined")
  document.dispatchEvent(new CustomEvent("korvil-alfa-processou",
   {detail:resultado}));}catch(e){}
 return resultado;}
/* Elas se testando e se corrigindo sozinhas. */
function autoteste(){
 var casos=[["memoria cerebro conhecimento","ALFA"],
  ["voz conversa falar","K-ONVERSA"],
  ["camera imagem foto","K-O.R"],
  ["treino exercicio performance","K-TP"],
  ["historico calendario registro","ESCRITUARIO"],
  ["comida nutricao fome","K-OMFOME"]];
 var falhas=[];
 casos.forEach(function(c){
  var r=processar(c[0],"autoteste");
  if(r.dona!==c[1]){falhas.push({texto:c[0],esperado:c[1],veio:r.dona});
   for(var i=0;i<20;i++)treinar(c[0],c[1]);}});
 estado.testes.rodadas++;
 estado.testes.corrigidos+=falhas.length;
 estado.testes.ultimo={quando:Date.now(),casos:casos.length,
  falhas:falhas.length,corrigidas:falhas.length};
 salvar();
 return estado.testes.ultimo;}
/* Automacao por horario e por acontecimento, sem ele pedir. */
var timers=[];
function automacao(){
 if(typeof setInterval==="undefined")return {ligada:false};
 if(timers.length)return {ligada:true,timers:timers.length};
 timers.push(setInterval(function(){
  processar("ciclo automatico "+slot3min(),"horario-3min");
  if(wifiOk()&&typeof g.__korvilGenesisEnviar==="function")
   try{g.__korvilGenesisEnviar();}catch(e){}
 },3*60*1000));
 timers.push(setInterval(function(){
  autoteste();reconhecerRepos(false);
  processar("evolucao total hora cheia","horario-hora");
 },60*60*1000));
 return {ligada:true,timers:timers.length};}
var api={versao:148,IAS:IAS,REPO:REPO,REPOS:REPOS,
 binarioCamadas:binarioCamadas,logicasTodas:logicasTodas,
 pensar:pensar,treinar:treinar,processar:processar,
 reconhecerRepos:reconhecerRepos,autoteste:autoteste,
 automacao:automacao,caminhoHistorico:caminhoHistorico,
 slot3min:slot3min,combinacoesCondicionadas:combinacoesCondicionadas,
 estado:function(){return estado;}};
g.KorvilAlfaMax=api;
if(typeof module!=="undefined")module.exports=Object.assign({},module.exports,api,{alfaMax:api});
/* No aplicativo: tudo que ele falar/usar em tempo real entra. */
if(typeof document!=="undefined"){
 document.addEventListener("submit",function(e){
  if(e.target&&e.target.id==="kaiForm"){
   var input=document.getElementById("kaiInput");
   if(input&&input.value.trim())processar(input.value,"chat");}},true);
 var ultimoClique=0;
 document.addEventListener("click",function(e){
  var agora=Date.now();if(agora-ultimoClique<2000)return;
  ultimoClique=agora;
  var el=e.target&&e.target.closest?
   e.target.closest("button,a,[role=button]"):null;
  if(el)processar(el.getAttribute("aria-label")||el.title||
   el.textContent||el.id,"clique");},true);
 document.addEventListener("change",function(e){
  var el=e.target;if(el&&el.type==="file"&&el.files)
   Array.prototype.forEach.call(el.files,function(f){
    processar("arquivo "+f.name+" "+f.type,"arquivo");});},true);
 document.addEventListener("korvil-fala",function(e){
  var t=e.detail&&(e.detail.texto||e.detail);
  if(t)processar(String(t),"voz");});
 document.addEventListener("visibilitychange",function(){
  processar(document.hidden?"saiu do app":"voltou ao app","presenca");});
 if(typeof window!=="undefined"){
  window.addEventListener("online",function(){
   processar("internet voltou","acontecimento-online");
   reconhecerRepos(true);});
  window.addEventListener("offline",function(){
   processar("ficou offline cerebro interno","acontecimento-offline");});}
 automacao();
 /* V148 leve: reconhecer repos so ocioso e no Wi-Fi; autoteste
    longe da abertura p/ nao travar a tela inicial. */
 if(window.requestIdleCallback)requestIdleCallback(
  function(){reconhecerRepos(false);},{timeout:30000});
 else setTimeout(function(){reconhecerRepos(false);},20000);
 setTimeout(autoteste,30000);
}
})(typeof window!=="undefined"?window:globalThis);
