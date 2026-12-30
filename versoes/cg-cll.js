/* KORVIL CG/CLL: comandos de gestos e leitura labial.
   Mesmo arquivo no celular e no computador; so a visualizacao muda.
   Atualiza ao abrir o aplicativo, sem baixar APK novo. */
(function(){
 if(window.__korvilCgCll)return;window.__korvilCgCll=1;
 var CLL='https://korvil-app.github.io/konversa/funcoes/leitura-labial/index.html';
 var estado={cg:false,cll:false,cgm:false};
 try{estado=Object.assign(estado,JSON.parse(localStorage.getItem('korvil-cg')||'{}'))}catch(e){}
 function salvar(){try{localStorage.setItem('korvil-cg',JSON.stringify(estado))}catch(e){}}
 var pc=window.__korvilDispositivo==='computador';
 var css=document.createElement('style');
 css.textContent='#korvilCgBtn{position:fixed;left:14px;bottom:14px;z-index:99999;width:58px;height:58px;border-radius:50%;background:#041824;color:#00d5ff;border:2px solid #00d5ff;font-weight:800;box-shadow:0 0 18px #00d5ff88;cursor:pointer}'
 +'#korvilCgMenu{position:fixed;left:14px;bottom:82px;z-index:99999;display:none;background:#041824ee;color:#e8fbff;border:1px solid #00d5ff;border-radius:16px;padding:12px;font-family:system-ui;max-width:82vw}'
 +'#korvilCgMenu button{display:block;width:100%;margin:6px 0;padding:12px;border-radius:12px;border:1px solid #00d5ff;background:#0a2a3d;color:#e8fbff;font-size:16px;cursor:pointer;text-align:left}'
 +'#korvilCgMenu button.on{background:#00d5ff;color:#02131c;font-weight:800}'
 +'#korvilCllFrame{position:fixed;inset:0;z-index:99998;display:none;background:#020b12}'
 +'#korvilCllFrame iframe{width:100%;height:100%;border:0}'
 +'#korvilCllFechar{position:absolute;right:14px;top:14px;z-index:2;padding:12px 16px;border-radius:12px;border:0;background:#00d5ff;color:#02131c;font-weight:800;cursor:pointer}';
 document.head.appendChild(css);
 var btn=document.createElement('button');btn.id='korvilCgBtn';btn.textContent='CG';btn.title='Comandos de gestos';
 var menu=document.createElement('div');menu.id='korvilCgMenu';
 var frame=document.createElement('div');frame.id='korvilCllFrame';
 frame.innerHTML='<button id="korvilCllFechar">Fechar CLL</button><iframe title="CLL leitura labial" allow="camera; microphone"></iframe>';
 document.body.appendChild(btn);document.body.appendChild(menu);document.body.appendChild(frame);
 function pintar(){
  menu.innerHTML='<b>CG — comandos de gestos</b>'
  +'<button data-k="cg" class="'+(estado.cg?'on':'')+'">CG total: '+(estado.cg?'ligado':'desligado')+'</button>'
  +'<button data-k="cll" class="'+(estado.cll?'on':'')+'">CLL leitura labial: '+(estado.cll?'ligado':'desligado')+'</button>'
  +'<button data-k="cgm" class="'+(estado.cgm?'on':'')+'">CGM gestos de mão: '+(estado.cgm?'ligado':'desligado')+'</button>'
  +'<div style="font-size:13px;opacity:.85">Fale: “Kor CG”, “Kor CG CLL” ou “Kor CG CGM”. '+(pc?'Computador':'Celular')+', mesmo arquivo.</div>';
  Array.prototype.forEach.call(menu.querySelectorAll('button'),function(b){
   b.onclick=function(){alternar(b.getAttribute('data-k'))};
  });
  btn.style.background=estado.cg||estado.cll||estado.cgm?'#00d5ff':'#041824';
  btn.style.color=estado.cg||estado.cll||estado.cgm?'#02131c':'#00d5ff';
 }
 function abrirCll(){
  var f=frame.querySelector('iframe');
  if(!f.src)f.src=CLL;
  frame.style.display='block';
 }
 function alternar(k){
  estado[k]=!estado[k];
  if(k==='cg'){estado.cll=estado.cg;estado.cgm=estado.cg;}
  salvar();pintar();
  if(k==='cll'&&estado.cll)abrirCll();
  if(k==='cll'&&!estado.cll)frame.style.display='none';
 }
 btn.onclick=function(){menu.style.display=menu.style.display==='block'?'none':'block';pintar();ouvir();};
 frame.querySelector('#korvilCllFechar').onclick=function(){frame.style.display='none';};
 var rec=null;
 function ouvir(){
  var SR=window.SpeechRecognition||window.webkitSpeechRecognition;
  if(!SR||rec)return;
  rec=new SR();rec.lang='pt-BR';rec.continuous=true;rec.interimResults=false;
  rec.onresult=function(e){
   var t='';for(var i=e.resultIndex;i<e.results.length;i++)t+=e.results[i][0].transcript;
   comando(t);
  };
  rec.onend=function(){rec=null;};
  try{rec.start()}catch(e){rec=null;}
 }
 function comando(t){
  var s=String(t||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').replace(/[^a-z0-9 ]/g,' ').replace(/\s+/g,' ').trim();
  s=s.replace(/\b(core|cor)\b/g,'kor').replace(/\bc g\b/g,'cg').replace(/\bc l l\b/g,'cll').replace(/\bc g m\b/g,'cgm');
  if(/\bkor cg cll\b/.test(s))alternar('cll');
  else if(/\bkor cg cgm\b/.test(s))alternar('cgm');
  else if(/\bkor cg\b/.test(s))alternar('cg');
 }
 window.KorvilCG={estado:function(){return estado},comando:comando,alternar:alternar,abrirCll:abrirCll};
 pintar();
})();
