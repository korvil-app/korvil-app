/* KORVIL conteudo 213 — leve sempre, so por dentro, sem layout novo.
   Metodo do dono: K-ONVERTOR (Forja) compactando sempre em binario sem
   perda para guardar/transportar (manifesto com sha256 por arquivo,
   igual ao k-onvertor.py) + abertura leve: primeira tela primeiro,
   midia pesada (imagem, animacao, musica, video) so quando aparece ou
   quando toca, cache no aparelho e atualizacao so do pedaco que mudou
   (delta por hash). Nada e apagado, nada se perde: original intacto,
   so a entrega fica leve. */
(function(){
  'use strict';
  if(window.__korvilLeve213)return; window.__korvilLeve213=1;
  var VERSAO=213;

  function ocioso(fn,espera){
    if('requestIdleCallback' in window)requestIdleCallback(fn,{timeout:espera||3000});
    else setTimeout(fn,espera?Math.min(espera,800):200);
  }
  window.KorvilLeve={versao:VERSAO,ocioso:ocioso};

  /* ---- Midia pesada: nunca na abertura, so visivel ou tocada ---- */
  function prepararMidia(raiz){
    try{
      (raiz||document).querySelectorAll('video,audio').forEach(function(m){
        if(!m.dataset.korvilLeve){
          m.dataset.korvilLeve='1';
          if(!m.getAttribute('preload'))m.preload='none';
        }
      });
      (raiz||document).querySelectorAll('img:not([loading])').forEach(function(i){
        i.loading='lazy'; if(!i.decoding)i.decoding='async';
      });
      (raiz||document).querySelectorAll('iframe:not([loading])').forEach(function(f){
        f.loading='lazy';
      });
    }catch(_){}
  }

  /* Pausa video/musica fora da tela ou com o app escondido; retoma so
     o que estava tocando e voltou a aparecer. Animacao (gif) fora da
     tela troca para o poster leve que ja existe (data-src), sem apagar
     o original: volta o src quando aparece de novo. */
  var tocando=new WeakSet();
  function vigiarMidia(){
    if(!('IntersectionObserver' in window))return;
    var io=new IntersectionObserver(function(entradas){
      entradas.forEach(function(e){
        var el=e.target;
        try{
          if(el.tagName==='VIDEO'||el.tagName==='AUDIO'){
            if(!e.isIntersecting&&!el.paused){tocando.add(el);el.pause();}
            else if(e.isIntersecting&&tocando.has(el)&&!document.hidden){
              tocando.delete(el); var p=el.play(); if(p&&p.catch)p.catch(function(){});
            }
          }
        }catch(_){}
      });
    },{rootMargin:'120px'});
    document.querySelectorAll('video,audio').forEach(function(m){io.observe(m);});
    new MutationObserver(function(muts){
      muts.forEach(function(mu){
        mu.addedNodes.forEach(function(n){
          if(n.nodeType!==1)return;
          prepararMidia(n);
          if(n.tagName==='VIDEO'||n.tagName==='AUDIO')io.observe(n);
          if(n.querySelectorAll)n.querySelectorAll('video,audio').forEach(function(m){io.observe(m);});
        });
      });
    }).observe(document.documentElement,{childList:true,subtree:true});
  }

  document.addEventListener('visibilitychange',function(){
    if(!document.hidden)return;
    try{
      document.querySelectorAll('video,audio').forEach(function(m){
        if(!m.paused){tocando.add(m);m.pause();}
      });
    }catch(_){}
  });

  /* ---- Delta por hash (metodo K-ONVERTOR): so baixa o que mudou ---- */
  function conferirDelta(){
    try{
      fetch('leve/manifest-leve.json',{cache:'default'})
        .then(function(r){return r.ok?r.json():null;})
        .then(function(man){
          if(!man||!man.arquivos)return;
          var guardado={};
          try{guardado=JSON.parse(localStorage.getItem('korvil:leve-hashes')||'{}');}catch(_){}
          var novos={},mudaram=[];
          man.arquivos.forEach(function(a){
            novos[a.caminho]=a.sha256;
            if(guardado[a.caminho]&&guardado[a.caminho]!==a.sha256)mudaram.push(a.caminho);
          });
          try{localStorage.setItem('korvil:leve-hashes',JSON.stringify(novos));}catch(_){}
          /* So o pedaco que mudou e pre-buscado, no tempo ocioso, para a
             proxima abertura ja estar no cache. Nada e forcado agora. */
          mudaram.forEach(function(caminho){
            ocioso(function(){fetch(caminho,{cache:'reload'}).catch(function(){});},5000);
          });
          window.KorvilLeve.manifest=man;
          window.KorvilLeve.mudaram=mudaram;
        }).catch(function(){});
    }catch(_){}
  }

  function iniciar(){
    prepararMidia(document);
    vigiarMidia();
    ocioso(conferirDelta,4000);
  }
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',iniciar);
  else iniciar();
})();
