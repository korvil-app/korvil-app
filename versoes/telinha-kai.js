/* KORVIL V121 - UM unico arquivo da telinha do Kai.
   Correcao: SEM telinha/borda azul por fora em volta do chat.
   Fica so a caixinha do chat do Kai, como era. Botaozinho X para
   sair, minimizar e maximizar. Botaozinhos de baixo ficam.
   Mesmo arquivo para celular e computador, so muda visualizacao. */
(function(){
  "use strict";
  var VERSAO=121;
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
