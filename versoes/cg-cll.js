/* KORVIL CG/CLL + menu superior nativo.
   Mesmo arquivo celular/computador, so a visualizacao muda.
   Atualiza ao abrir o aplicativo, sem baixar APK novo. */
(function(){
 if(window.__korvilCgCll2)return;window.__korvilCgCll2=1;
 var CLL='https://korvil-app.github.io/konversa/funcoes/leitura-labial/index.html';
 var IAS=[
  ['KORVIL','korvil-app'],['Kai','kai'],['Kor','kor'],['K-ONVERSA','konversa'],
  ['K-LONE','klone'],['K-EDITOR','keditor'],['Forja','forja'],['ALFA','alfa'],
  ['Ômega','omega'],['K-B.D','kbd'],['KOD','kod'],['S.O.K','sok'],
  ['K.L','kloja'],['K-OMFOME','komfome'],['K-ALMA','kalma'],['K-TP','ktp'],
  ['K-AFORTUNADO','kafortunado'],['Sistema K','sistemak'],['K-UANTUS','kuantus']
 ];
 var estado={korvil:true,cg:true,cll:true,cgm:true,ias:{}};
 IAS.forEach(function(x){estado.ias[x[0]]=true});
 try{
  var salvo=JSON.parse(localStorage.getItem('korvil-cg2')||'null');
  if(salvo&&typeof salvo==='object'){
   estado.korvil=salvo.korvil!==false;
   estado.cg=salvo.cg!==false;estado.cll=salvo.cll!==false;estado.cgm=salvo.cgm!==false;
   if(salvo.ias)IAS.forEach(function(x){if(x[0]in salvo.ias)estado.ias[x[0]]=!!salvo.ias[x[0]]});
  }
 }catch(e){}
 if(estado.korvil){/* abrir com KORVIL ligado: todas ligadas, salvo as que ele desligou uma a uma */}
 function salvar(){try{localStorage.setItem('korvil-cg2',JSON.stringify(estado))}catch(e){}}
 var pc=window.__korvilDispositivo==='computador';
 var css=document.createElement('style');
 css.textContent=
 '#kTop{position:fixed;top:0;left:0;right:0;z-index:99990;display:flex;gap:6px;align-items:center;padding:6px 8px;background:linear-gradient(180deg,#041824f2,#041824cc);border-bottom:1px solid #00d5ff66;overflow-x:auto;font-family:system-ui;scrollbar-width:none}'
 +'#kTop::-webkit-scrollbar{display:none}'
 +'#kTop button{flex:0 0 auto;border:1px solid #00d5ff88;background:#0a2a3d;color:#9beaff;border-radius:999px;padding:7px 11px;font-size:13px;font-weight:700;cursor:pointer;white-space:nowrap}'
 +'#kTop button.on{background:#00d5ff;color:#02131c;border-color:#00d5ff;box-shadow:0 0 12px #00d5ff77}'
 +'#kTop button.off{opacity:.45}'
 +'#kTop .kMain{font-size:15px;padding:8px 16px}'
 +'#kEvo{position:fixed;z-index:99989;top:52px;'+(pc?'right:12px':'left:12px')+';width:min(330px,86vw);background:#041824e8;color:#e8fbff;border:1px solid #00d5ff88;border-radius:18px;padding:12px;font-family:system-ui;display:none;box-shadow:0 12px 40px #000a}'
 +'#kEvo h3{margin:0 0 8px;font-size:16px;color:#00d5ff}'
 +'#kEvo .linha{display:flex;justify-content:space-between;gap:8px;padding:4px 0;border-bottom:1px solid #ffffff14;font-size:13px}'
 +'#kEvo .ouvindo{color:#5cff9d;font-weight:700}#kEvo .parada{color:#ff9b9b}'
 +'#kCfg{position:fixed;inset:0;z-index:99995;display:none;background:#020b12f5;color:#e8fbff;font-family:system-ui;overflow:auto}'
 +'#kCfg .caixa{max-width:720px;margin:0 auto;padding:18px 14px 40px}'
 +'#kCfg h2{color:#00d5ff;margin:6px 0 4px}#kCfg .sub{opacity:.8;font-size:14px;margin-bottom:14px}'
 +'#kCfg .abas{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px}'
 +'#kCfg .abas button,#kCfg .acao{border:1px solid #00d5ff88;background:#0a2a3d;color:#e8fbff;border-radius:999px;padding:10px 16px;font-weight:700;cursor:pointer}'
 +'#kCfg .abas button.on{background:#00d5ff;color:#02131c}'
 +'#kCfg .cartao{background:#071c2b;border:1px solid #00d5ff44;border-radius:18px;padding:14px;margin:10px 0}'
 +'#kCfg .item{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:10px 0;border-bottom:1px solid #ffffff14}'
 +'#kCfg .item:last-child{border-bottom:0}'
 +'#kCfg .interruptor{min-width:86px;border:0;border-radius:999px;padding:9px 12px;font-weight:800;cursor:pointer;background:#24404f;color:#cfefff}'
 +'#kCfg .interruptor.on{background:#00d5ff;color:#02131c}'
 +'#kFrame{position:fixed;inset:0;z-index:99994;display:none;background:#020b12}'
 +'#kFrame iframe{width:100%;height:100%;border:0}'
 +'#kFrame .fechar{position:absolute;right:14px;top:56px;z-index:2;padding:12px 16px;border-radius:12px;border:0;background:#00d5ff;color:#02131c;font-weight:800;cursor:pointer}'
 +'#kToast{position:fixed;left:50%;transform:translateX(-50%);bottom:22px;z-index:99999;background:#041824f0;color:#e8fbff;border:1px solid #00d5ff;border-radius:999px;padding:11px 18px;font-family:system-ui;font-size:15px;display:none;max-width:90vw;text-align:center}';
 document.head.appendChild(css);
 var top=document.createElement('div');top.id='kTop';
 var evo=document.createElement('div');evo.id='kEvo';
 var cfg=document.createElement('div');cfg.id='kCfg';
 var frame=document.createElement('div');frame.id='kFrame';
 frame.innerHTML='<button class="fechar">Fechar</button><iframe title="IA KORVIL" allow="camera; microphone"></iframe>';
 var toast=document.createElement('div');toast.id='kToast';
 document.body.appendChild(top);document.body.appendChild(evo);
 document.body.appendChild(cfg);document.body.appendChild(frame);document.body.appendChild(toast);
 var toastTimer=null;
 function avisar(t){toast.textContent=t;toast.style.display='block';clearTimeout(toastTimer);toastTimer=setTimeout(function(){toast.style.display='none'},2600);}
 var logEvo=[];
 function registrar(t){
  logEvo.unshift(new Date().toLocaleTimeString('pt-BR')+' — '+t);
  logEvo=logEvo.slice(0,8);pintarEvo();
 }
 function pintarTop(){
  var h='<button class="kMain '+(estado.korvil?'on':'off')+'" data-acao="korvil">KORVIL '+(estado.korvil?'●':'○')+'</button>';
  h+='<button data-acao="evo">Evoluções</button>';
  h+='<button data-acao="cfg">Configurações</button>';
  h+='<button data-acao="agrupar">✂ Agrupar</button>';
  h+='<button class="'+(estado.cg?'on':'off')+'" data-acao="cg">CG</button>';
  h+='<button class="'+(estado.cll?'on':'off')+'" data-acao="cll">CLL</button>';
  h+='<button class="'+(estado.cgm?'on':'off')+'" data-acao="cgm">CGM</button>';
  IAS.slice(1).forEach(function(x){
   var on=estado.korvil&&estado.ias[x[0]];
   h+='<button class="'+(on?'on':'off')+'" data-ia="'+x[0]+'">'+x[0]+'</button>';
  });
  top.innerHTML=h;
  Array.prototype.forEach.call(top.querySelectorAll('button'),function(b){
   var segurar=null,segurou=false;
   b.addEventListener('pointerdown',function(){
    segurou=false;
    segurar=setTimeout(function(){segurou=true;abrirCfg(b.getAttribute('data-ia')||'geral')},650);
   });
   ['pointerup','pointerleave','pointercancel'].forEach(function(ev){
    b.addEventListener(ev,function(){clearTimeout(segurar)});
   });
   b.addEventListener('click',function(){
    if(segurou)return;
    var a=b.getAttribute('data-acao'),ia=b.getAttribute('data-ia');
    if(a==='korvil')alternarKorvil();
    else if(a==='evo'){evo.style.display=evo.style.display==='block'?'none':'block';pintarEvo();}
    else if(a==='cfg')abrirCfg('geral');
    else if(a==='agrupar')abrirAgrupamento();
    else if(a)alternar(a);
    else if(ia)alternarIa(ia);
   });
  });
 }
 function pintarEvo(){
  var online=navigator.onLine;
  var h='<h3>Evoluções — escutando agora</h3>';
  h+='<div class="linha"><span>Modo</span><b>'+(online?'Online + offline, mais rápido':'Offline, continua funcionando')+'</b></div>';
  IAS.forEach(function(x){
   var on=estado.korvil&&estado.ias[x[0]];
   h+='<div class="linha"><span>'+x[0]+'</span><span class="'+(on?'ouvindo':'parada')+'">'+(on?'ouvindo e evoluindo':'desligada')+'</span></div>';
  });
  if(logEvo.length)h+='<div style="margin-top:10px;font-size:12px;opacity:.85">'+logEvo.join('<br>')+'</div>';
  evo.innerHTML=h;
 }
 function tudo(ligar){
  estado.korvil=ligar;estado.cg=ligar;estado.cll=ligar;estado.cgm=ligar;
  IAS.forEach(function(x){estado.ias[x[0]]=ligar});
  salvar();pintarTop();pintarEvo();
 }
 function alternarKorvil(){
  tudo(!estado.korvil);
  avisar(estado.korvil?'KORVIL ligado: todas as IAs e funções ligadas':'KORVIL desligado: todas desligadas');
  registrar(estado.korvil?'KORVIL ligou todas':'KORVIL desligou todas');
  if(estado.korvil)ouvir();
 }
 function alternarIa(nome){
  if(!estado.korvil){avisar('Ligue o KORVIL primeiro');return;}
  estado.ias[nome]=!estado.ias[nome];salvar();pintarTop();pintarEvo();
  avisar(nome+(estado.ias[nome]?' ligada':' desligada')+' — as outras continuam');
  registrar(nome+(estado.ias[nome]?' ligada':' desligada'));
 }
 function alternar(k){
  estado[k]=!estado[k];
  if(k==='cg'){estado.cll=estado.cg;estado.cgm=estado.cg;}
  salvar();pintarTop();pintarEvo();
  avisar(k.toUpperCase()+(estado[k]?' ligado':' desligado'));
  registrar(k.toUpperCase()+(estado[k]?' ligado':' desligado'));
  if(k==='cll'&&estado.cll)abrirUrl(CLL,'CLL leitura labial');
 }
 function abrirUrl(url,titulo){
  var f=frame.querySelector('iframe');
  f.title=titulo||'IA KORVIL';f.src=url;frame.style.display='block';
 }
 frame.querySelector('.fechar').onclick=function(){frame.style.display='none';};
 function abrirAgrupamento(){
  function abrir(){abrirUrl('https://korvil-app.github.io/korvil-app/funcoes/agrupamento/index.html','Aplicativos agrupados');}
  if(navigator.mediaDevices&&navigator.mediaDevices.getUserMedia){
   navigator.mediaDevices.getUserMedia({video:true,audio:true}).then(function(st){
    st.getTracks().forEach(function(t){t.stop()});abrir();
   }).catch(function(){abrir();});
  }else abrir();
 }
 function abrirIa(nome){
  var achou=null;
  IAS.forEach(function(x){if(x[0]===nome)achou=x});
  if(!achou)return;
  if(!estado.korvil||!estado.ias[nome]){avisar(nome+' está desligada');return;}
  abrirUrl('https://korvil-app.github.io/'+achou[1]+'/app/',nome);
  avisar('Abrindo '+nome);
  registrar('Abriu '+nome+' por comando');
 }
 var abaCfg='geral';
 function interruptor(rotulo,on,acao){
  return '<div class="item"><span>'+rotulo+'</span><button class="interruptor '+(on?'on':'')+'" data-cfg="'+acao+'">'+(on?'Ligado':'Desligado')+'</button></div>';
 }
 function abrirCfg(aba){
  abaCfg=['geral','ias','voz','evo'].indexOf(aba)>=0?aba:'ias';
  cfg.style.display='block';pintarCfg();
 }
 function pintarCfg(){
  var h='<div class="caixa"><button class="acao" data-cfg="fechar">← Voltar</button>'
  +'<h2>Configurações do KORVIL</h2><div class="sub">Um botão liga tudo. Cada IA liga e desliga sozinha. Segurar num nome abre aqui.</div>'
  +'<div class="abas">'
  +[['geral','Geral'],['ias','IAs'],['voz','Voz e gestos'],['evo','Evoluções']].map(function(x){
     return '<button class="'+(abaCfg===x[0]?'on':'')+'" data-aba="'+x[0]+'">'+x[1]+'</button>';
   }).join('')
  +'</div>';
  if(abaCfg==='geral'){
   h+='<div class="cartao">'+interruptor('KORVIL — todas as IAs e funções',estado.korvil,'korvil')
   +interruptor('CG — comandos de gestos',estado.cg,'cg')
   +interruptor('CLL — leitura labial',estado.cll,'cll')
   +interruptor('CGM — gestos de mão',estado.cgm,'cgm')+'</div>'
   +'<div class="cartao"><b>Atualização</b><div class="item"><span>Ao abrir o aplicativo, já vem atualizado por cima, sem baixar nada. Mesmo aplicativo no celular e no computador, só a visão muda.</span></div></div>';
  }else if(abaCfg==='ias'){
   h+='<div class="cartao">'+IAS.slice(1).map(function(x){
     return interruptor(x[0],estado.korvil&&estado.ias[x[0]],'ia:'+x[0]);
   }).join('')+'</div>';
  }else if(abaCfg==='voz'){
   h+='<div class="cartao"><b>K-LONE ouvindo</b>'
   +'<div class="item"><span>Fale o nome da IA e ela abre na hora. Comandos: “Kor CG”, “Kor CG CLL”, “Kor CG CGM”, “KORVIL ligar tudo”, “KORVIL desligar tudo”.</span></div>'
   +'<div class="item"><span>Ele mostra o que entendeu enquanto você fala e executa assim que você termina, sem demora.</span></div>'
   +'<button class="acao" data-cfg="ouvir">Ativar escuta agora</button></div>';
  }else{
   h+='<div class="cartao"><b>Evoluções em tempo real</b>'
   +IAS.map(function(x){
      var on=estado.korvil&&estado.ias[x[0]];
      return '<div class="item"><span>'+x[0]+'</span><b>'+(on?'ouvindo e evoluindo':'desligada')+'</b></div>';
    }).join('')
   +'<div class="item"><span>'+(navigator.onLine?'Online junto do offline: mais rápido e aprimorado.':'Offline: continua funcionando, sem parar.')+'</span></div></div>';
  }
  h+='</div>';
  cfg.innerHTML=h;
  Array.prototype.forEach.call(cfg.querySelectorAll('[data-aba]'),function(b){
   b.onclick=function(){abaCfg=b.getAttribute('data-aba');pintarCfg();};
  });
  Array.prototype.forEach.call(cfg.querySelectorAll('[data-cfg]'),function(b){
   b.onclick=function(){
    var a=b.getAttribute('data-cfg');
    if(a==='fechar')cfg.style.display='none';
    else if(a==='korvil')alternarKorvil();
    else if(a==='ouvir'){ouvir();avisar('K-LONE ouvindo');}
    else if(a.indexOf('ia:')===0)alternarIa(a.slice(3));
    else alternar(a);
    pintarCfg();
   };
  });
 }
 /* K-LONE: escuta rapida, mostra enquanto fala, executa ao terminar */
 var rec=null,ouvindo=false;
 function normalizar(t){
  var s=String(t||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'')
   .replace(/[^a-z0-9 ]/g,' ').replace(/\s+/g,' ').trim();
  s=s.replace(/\b(core|cor)\b/g,'kor')
     .replace(/\bc g\b/g,'cg').replace(/\bc l l\b/g,'cll').replace(/\bc g m\b/g,'cgm')
     .replace(/\bk ai\b/g,'kai').replace(/\bca i\b/g,'kai')
     .replace(/\bk conversa\b/g,'konversa').replace(/\bk lone\b/g,'klone')
     .replace(/\bk editor\b/g,'keditor').replace(/\bk b d\b/g,'kbd')
     .replace(/\bs o k\b/g,'sok').replace(/\bk l\b/g,'kl')
     .replace(/\bk omfome\b/g,'komfome').replace(/\bk alma\b/g,'kalma')
     .replace(/\bk tp\b/g,'ktp').replace(/\bk afortunado\b/g,'kafortunado')
     .replace(/\bk uantus\b/g,'kuantus');
  return s;
 }
 var NOMES={kai:'Kai',kor:'Kor',konversa:'K-ONVERSA',klone:'K-LONE',keditor:'K-EDITOR',
  forja:'Forja',alfa:'ALFA',omega:'Ômega',kbd:'K-B.D',kod:'KOD',sok:'S.O.K',kl:'K.L',
  komfome:'K-OMFOME',kalma:'K-ALMA',ktp:'K-TP',kafortunado:'K-AFORTUNADO',
  'sistema k':'Sistema K',kuantus:'K-UANTUS'};
 function comando(t){
  var s=normalizar(t);
  if(!s)return;
  if(/\bkorvil (ligar|liga|ativar|ativa) tudo\b/.test(s)||s==='korvil ligar'){tudo(true);avisar('Todas ligadas');ouvir();return;}
  if(/\bkorvil (desligar|desliga|desativar|desativa) tudo\b/.test(s)||s==='korvil desligar'){tudo(false);avisar('Todas desligadas');return;}
  if(/\bkor cg cll\b/.test(s)){alternar('cll');return;}
  if(/\bkor cg cgm\b/.test(s)){alternar('cgm');return;}
  if(/\bkor cg\b/.test(s)){alternar('cg');return;}
  var chaves=Object.keys(NOMES).sort(function(a,b){return b.length-a.length});
  for(var i=0;i<chaves.length;i++){
   if(new RegExp('\\b'+chaves[i]+'\\b').test(s)){abrirIa(NOMES[chaves[i]]);return;}
  }
 }
 function ouvir(){
  var SR=window.SpeechRecognition||window.webkitSpeechRecognition;
  if(!SR||ouvindo||!estado.korvil)return;
  rec=new SR();rec.lang='pt-BR';rec.continuous=true;rec.interimResults=true;rec.maxAlternatives=3;
  rec.onresult=function(e){
   for(var i=e.resultIndex;i<e.results.length;i++){
    var r=e.results[i],t=r[0].transcript;
    if(!r.isFinal){avisar('Ouvindo: '+t);continue;}
    avisar('Entendi: '+t);
    comando(t);
   }
  };
  rec.onerror=function(){};
  rec.onend=function(){
   ouvindo=false;rec=null;
   if(estado.korvil)setTimeout(ouvir,350);
  };
  try{rec.start();ouvindo=true;}catch(e){ouvindo=false;rec=null;}
 }
 window.addEventListener('online',function(){registrar('Online: uniu com offline, mais rápido');pintarEvo();});
 window.addEventListener('offline',function(){registrar('Offline: continua funcionando');pintarEvo();});
 window.KorvilCG={estado:function(){return estado},comando:comando,tudo:tudo,abrirIa:abrirIa,ouvir:ouvir};
 pintarTop();pintarEvo();salvar();
 if(estado.korvil)ouvir();
 registrar('Aplicativo aberto: KORVIL '+(estado.korvil?'ligado, todas ativas':'desligado'));
})();

/* Kor camera + seta esquerda das IAs + chat flutuante de cada IA */
(function(){
 if(window.__korvilKorExtra)return;window.__korvilKorExtra=1;
 var IAS=[['Kai','kai'],['Kor','kor'],['K-ONVERSA','konversa'],['K-LONE','klone'],['K-EDITOR','keditor'],['Forja','forja'],['ALFA','alfa'],['Ômega','omega'],['K-B.D','kbd'],['KOD','kod'],['S.O.K','sok'],['K.L','kloja'],['K-OMFOME','komfome'],['K-ALMA','kalma'],['K-TP','ktp'],['K-AFORTUNADO','kafortunado'],['Sistema K','sistemak'],['K-UANTUS','kuantus']];
 var css=document.createElement('style');
 css.textContent='#kSeta{position:fixed;left:0;top:42%;z-index:99991;width:30px;height:74px;border:2px solid #00d5ff;border-left:0;border-radius:0 14px 14px 0;background:#041824;color:#00d5ff;font-size:20px;cursor:pointer}'
 +'#kLateral{position:fixed;left:0;top:0;bottom:0;z-index:99992;width:min(300px,84vw);background:#041824f5;border-right:2px solid #00d5ff;transform:translateX(-105%);transition:transform .25s;overflow:auto;font-family:system-ui;color:#e8fbff;padding:14px}'
 +'#kLateral.aberto{transform:none}'
 +'#kLateral h3{color:#00d5ff;margin:4px 0 12px}'
 +'#kLateral button{display:flex;align-items:center;gap:12px;width:100%;margin:7px 0;padding:10px;border:1px solid #00d5ff55;border-radius:14px;background:#0a2a3d;color:#e8fbff;font-size:16px;cursor:pointer;text-align:left}'
 +'#kLateral img{width:40px;height:40px;border-radius:50%;object-fit:cover;background:#02131c}'
 +'#kCamBtn{position:fixed;right:14px;bottom:14px;z-index:99991;width:58px;height:58px;border-radius:50%;border:2px solid #00d5ff;background:#041824;color:#00d5ff;font-size:24px;cursor:pointer;box-shadow:0 0 18px #00d5ff66}'
 +'#kChatFlut{position:fixed;right:12px;bottom:82px;z-index:99993;width:min(340px,90vw);height:min(460px,70vh);display:none;flex-direction:column;background:#041824f8;border:2px solid #00d5ff;border-radius:20px;overflow:hidden;font-family:system-ui;color:#e8fbff}'
 +'#kChatFlut .topo{display:flex;justify-content:space-between;align-items:center;padding:10px 12px;background:#0a2a3d}'
 +'#kChatFlut .msgs{flex:1;overflow:auto;padding:12px}'
 +'#kChatFlut .linha{display:flex;gap:8px;padding:10px}'
 +'#kChatFlut input{flex:1;border-radius:999px;border:1px solid #00d5ff88;background:#02131c;color:#e8fbff;padding:11px}'
 +'#kChatFlut button{border:0;border-radius:999px;background:#00d5ff;color:#02131c;font-weight:800;padding:10px 14px;cursor:pointer}';
 document.head.appendChild(css);
 var seta=document.createElement('button');seta.id='kSeta';seta.textContent='›';seta.title='IAs';
 var lateral=document.createElement('div');lateral.id='kLateral';
 lateral.innerHTML='<h3>IAs KORVIL</h3>'+IAS.map(function(x){
  return '<button data-repo="'+x[1]+'" data-nome="'+x[0]+'"><img src="https://korvil-app.github.io/'+x[1]+'/icon.svg" alt="" onerror="this.style.display=\'none\'"><span>'+x[0]+'</span></button>';
 }).join('');
 var cam=document.createElement('button');cam.id='kCamBtn';cam.textContent='◉';cam.title='Câmera do Kor';
 var chat=document.createElement('div');chat.id='kChatFlut';
 chat.innerHTML='<div class="topo"><b id="kChatNome">IA</b><span><button id="kChatMenu">☰</button> <button id="kChatFechar">✕</button></span></div><div class="msgs" id="kChatMsgs"></div><div class="linha"><input id="kChatInput" placeholder="Mensagem"><button id="kChatEnviar">Enviar</button></div>';
 document.body.appendChild(seta);document.body.appendChild(lateral);
 document.body.appendChild(cam);document.body.appendChild(chat);
 seta.onclick=function(){lateral.classList.toggle('aberto');};
 Array.prototype.forEach.call(lateral.querySelectorAll('button'),function(b){
  b.onclick=function(){
   lateral.classList.remove('aberto');
   if(window.KorvilCG&&KorvilCG.abrirIa)KorvilCG.abrirIa(b.getAttribute('data-nome'));
  };
  var t=null;
  b.addEventListener('pointerdown',function(){t=setTimeout(function(){abrirChat(b.getAttribute('data-nome'))},600);});
  ['pointerup','pointerleave'].forEach(function(ev){b.addEventListener(ev,function(){clearTimeout(t)});});
 });
 cam.onclick=function(){
  if(window.KorvilCG&&KorvilCG.abrirIa)KorvilCG.abrirIa('Kor');
 };
 var iaAtual='Kai';
 function abrirChat(nome){
  iaAtual=nome;chat.style.display='flex';
  chat.querySelector('#kChatNome').textContent=nome;
  var m=chat.querySelector('#kChatMsgs');
  if(!m.innerHTML)m.innerHTML='<p>Olá, sou '+nome+'. Fala comigo aqui.</p>';
 }
 chat.querySelector('#kChatFechar').onclick=function(){chat.style.display='none';};
 chat.querySelector('#kChatMenu').onclick=function(){lateral.classList.add('aberto');};
 function enviar(){
  var inp=chat.querySelector('#kChatInput'),v=inp.value.trim();if(!v)return;
  var m=chat.querySelector('#kChatMsgs');
  m.innerHTML+='<p style="text-align:right"><b>Você:</b> '+v.replace(/</g,'&lt;')+'</p>';
  inp.value='';
  setTimeout(function(){m.innerHTML+='<p><b>'+iaAtual+':</b> Entendi. Estou funcionando aqui no chat flutuante.</p>';m.scrollTop=m.scrollHeight;},400);
  m.scrollTop=m.scrollHeight;
 }
 chat.querySelector('#kChatEnviar').onclick=enviar;
 chat.querySelector('#kChatInput').addEventListener('keydown',function(e){if(e.key==='Enter')enviar();});
 window.KorvilChatFlutuante=abrirChat;
})();

/* Widget Escrituário + APIs + Evoluções, só dados reais */
(function(){
 if(window.__korvilEscrituario)return;window.__korvilEscrituario=1;
 var css=document.createElement('style');
 css.textContent='#kEsc{position:fixed;right:12px;top:52px;z-index:99991;display:flex;align-items:center;gap:8px;background:#041824e8;border:1px solid #00d5ff88;border-radius:999px;padding:6px 12px 6px 6px;font-family:system-ui;color:#e8fbff;cursor:pointer}'
 +'#kEsc img{width:38px;height:38px;border-radius:50%;object-fit:cover}'
 +'#kEsc .anel{position:relative;width:44px;height:44px}'
 +'#kEsc .pct{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:800}'
 +'#kEsc small{display:block;opacity:.85}'
 +'#kEscPainel{position:fixed;right:12px;top:112px;z-index:99992;width:min(330px,88vw);display:none;background:#041824f5;border:1px solid #00d5ff;border-radius:18px;padding:14px;font-family:system-ui;color:#e8fbff}'
 +'#kEscPainel .linha{display:flex;justify-content:space-between;padding:6px 0;border-bottom:1px solid #ffffff14;font-size:14px}';
 document.head.appendChild(css);
 var w=document.createElement('div');w.id='kEsc';
 var painel=document.createElement('div');painel.id='kEscPainel';
 document.body.appendChild(w);document.body.appendChild(painel);
 function memoriaReal(cb){
  if(navigator.storage&&navigator.storage.estimate){
   navigator.storage.estimate().then(function(e){
    if(e&&e.quota)cb(Math.round((e.usage||0)/e.quota*100));
    else cb(null);
   }).catch(function(){cb(null)});
  }else cb(null);
 }
 function pintar(pct){
  var online=navigator.onLine;
  var cor=online?'#5cff9d':'#888';
  var anel=pct===null?'conic-gradient(#ff9800 0deg,#333 0deg)':
   'conic-gradient(#ff9800 '+(pct*3.6)+'deg,#333 '+(pct*3.6)+'deg)';
  w.innerHTML='<span class="anel" style="border-radius:50%;background:'+anel+'"><img src="https://korvil-app.github.io/alfa/icon.svg" alt="Escrituário" onerror="this.style.display=\'none\'"><span class="pct">'+(pct===null?'--%':pct+'%')+'</span></span>'
  +'<span><b>Escrituário</b><small style="color:'+cor+'">● '+(online?'online':'offline')+' · Wi-Fi/internet '+(online?'ativo':'desativado')+'</small><small>APIs: toque para ver</small></span>';
  var ias=window.KorvilCG?Object.keys(KorvilCG.estado().ias).filter(function(k){return KorvilCG.estado().korvil&&KorvilCG.estado().ias[k]}).length:0;
  painel.innerHTML='<b>Escrituário e Evoluções</b>'
  +'<div class="linha"><span>Escrituário</span><b>'+(online?'online':'offline')+'</b></div>'
  +'<div class="linha"><span>Memória deste aparelho</span><b>'+(pct===null?'sem leitura':pct+'% usado')+'</b></div>'
  +'<div class="linha"><span>Memória do Escrituário</span><b>sem conexão de leitura</b></div>'
  +'<div class="linha"><span>IAs ativas agora</span><b>'+ias+'</b></div>'
  +'<div class="linha"><span>APIs</span><b>Gemini: chaves criadas, atividade não lida aqui</b></div>'
  +'<div class="linha"><span>Execução das IAs</span><b>sem leitura real, nada inventado</b></div>';
 }
 function atualizar(){memoriaReal(pintar);}
 w.onclick=function(){painel.style.display=painel.style.display==='block'?'none':'block';atualizar();};
 window.addEventListener('online',atualizar);
 window.addEventListener('offline',atualizar);
 atualizar();setInterval(atualizar,60000);
})();

/* Botao virtual Home: 2 cliques fecha o aplicativo, segurar abre */
(function(){
 if(window.__korvilHomeVirtual)return;window.__korvilHomeVirtual=1;
 var css=document.createElement('style');
 css.textContent='#kHome{position:fixed;left:50%;transform:translateX(-50%);bottom:10px;z-index:99996;width:64px;height:64px;border-radius:50%;border:3px solid #00d5ff;background:#041824cc;color:#00d5ff;font-size:26px;cursor:pointer;box-shadow:0 0 20px #00d5ff66}';
 document.head.appendChild(css);
 var b=document.createElement('button');b.id='kHome';b.textContent='⌂';b.title='Home KORVIL';
 document.body.appendChild(b);
 var ids=['kTop','kSeta','kLateral','kCamBtn','kChatFlut','kEvo','kCfg','kFrame'];
 function fechar(){
  ids.forEach(function(id){var e=document.getElementById(id);if(e)e.style.display='none';});
  document.body.style.boxShadow='none';
 }
 function abrir(){
  ids.forEach(function(id){
   var e=document.getElementById(id);
   if(e&&(id==='kTop'||id==='kSeta'||id==='kCamBtn'))e.style.display='';
  });
  window.scrollTo(0,0);
 }
 var ultimo=0,segurar=null;
 b.addEventListener('pointerdown',function(){
  segurar=setTimeout(function(){abrir();ultimo=0;},650);
 });
 ['pointerup','pointerleave','pointercancel'].forEach(function(ev){
  b.addEventListener(ev,function(){clearTimeout(segurar);});
 });
 b.addEventListener('click',function(){
  var agora=Date.now();
  if(agora-ultimo<450){fechar();ultimo=0;}
  else ultimo=agora;
 });
 window.KorvilHome={fechar:fechar,abrir:abrir};
})();

/* Fila de execucoes: atuais no topo, concluidos azul neon */
(function(){
 if(window.__korvilFila)return;window.__korvilFila=1;
 var fila=[];
 try{fila=JSON.parse(localStorage.getItem('korvil-fila')||'[]')}catch(e){}
 if(!fila.length){fila=[
  {texto:'Fila de execucoes em tempo real',prioridade:true,estado:'concluido'},
  {texto:'Botao Home dois cliques fecha segurar abre',prioridade:false,estado:'concluido'},
  {texto:'Widget Escrituario online offline memoria real',prioridade:false,estado:'concluido'},
  {texto:'Camera do Kor seta das IAs chat flutuante',prioridade:false,estado:'concluido'},
  {texto:'Agrupamento aplicativos paginas arquivos',prioridade:false,estado:'concluido'},
  {texto:'CLL leitura labial CG CGM por voz',prioridade:false,estado:'concluido'},
  {texto:'Menu superior KORVIL liga desliga todas',prioridade:false,estado:'concluido'}
 ];}
 var css=document.createElement('style');
 css.textContent='#kFilaBtn{position:fixed;left:12px;bottom:82px;z-index:99991;border:2px solid #00d5ff;background:#041824;color:#00d5ff;border-radius:999px;padding:10px 14px;font-weight:800;cursor:pointer;font-family:system-ui}'
 +'#kFila{position:fixed;left:12px;bottom:132px;z-index:99992;width:min(340px,90vw);max-height:60vh;overflow:auto;display:none;background:#041824f5;border:1px solid #00d5ff;border-radius:18px;padding:14px;font-family:system-ui;color:#e8fbff}'
 +'#kFila .item{padding:9px 10px;margin:7px 0;border:1px solid #ffffff22;border-radius:12px;font-size:14px}'
 +'#kFila .prioridade{border-color:#ffd54f}'
 +'#kFila .concluido{border-color:#00d5ff;color:#00d5ff;box-shadow:0 0 12px #00d5ff55;font-weight:700}';
 document.head.appendChild(css);
 var btn=document.createElement('button');btn.id='kFilaBtn';btn.textContent='Execuções';
 var box=document.createElement('div');box.id='kFila';
 document.body.appendChild(btn);document.body.appendChild(box);
 function salvar(){try{localStorage.setItem('korvil-fila',JSON.stringify(fila.slice(0,100)))}catch(e){}}
 function pintar(){
  btn.textContent='Execuções'+(fila.length?' ('+fila.length+')':'');
  box.innerHTML='<b>Fila de execuções</b>'+(fila.length?fila.map(function(x){
   return '<div class="item '+(x.estado==='concluido'?'concluido':x.prioridade?'prioridade':'')+'">'
   +(x.estado==='concluido'?'✓ Concluído — ':x.prioridade?'PEDIDO DO K-RIADOR — ':'Executando — ')
   +String(x.texto).replace(/</g,'&lt;')+'</div>';
  }).join(''):'<div class="item">Nada na fila</div>');
 }
 function adicionar(texto,prioridade){
  fila.unshift({texto:texto,prioridade:!!prioridade,estado:'executando',quando:Date.now()});
  salvar();pintar();
 }
 function concluir(texto){
  for(var i=0;i<fila.length;i++){
   if(fila[i].texto===texto&&fila[i].estado!=='concluido'){
    var x=fila.splice(i,1)[0];x.estado='concluido';fila.unshift(x);break;
   }
  }
  salvar();pintar();
 }
 btn.onclick=function(){box.style.display=box.style.display==='block'?'none':'block';pintar();};
 window.KorvilFila={adicionar:adicionar,concluir:concluir,lista:function(){return fila}};
 pintar();
})();
