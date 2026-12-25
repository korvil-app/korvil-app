/* KORVIL V117 - UM unico arquivo da telinha do Kai.
   A telinha que aparece fora, em segundo plano no celular (a que
   funciona melhor), e a MESMA dentro do index unico
   (versoes/index.html) e no computador (cantao da tela/desktop).
   So adaptacao leve de visual: os botaozinhos de baixo da caixinha
   (novas funcoes) FICAM, nada e tirado, nada e inventado.
   Celular e Windows leem esta mesma definicao. */
(function(){
  "use strict";
  var VERSAO=117;
  window.KORVIL_TELINHA={versao:VERSAO,largura:340,altura:540,
    fundo:"linear-gradient(135deg,rgba(2,42,68,.70),rgba(0,18,31,.60),rgba(10,30,74,.70))",
    borda:"2px solid #00E5FF",raio:"16px",canto:"inferior-direito",
    botaozinhosDeBaixo:"manter-todos"};
  function aplicar(){
    var p=document.getElementById("kaiPanel");
    if(!p)return;
    /* mesma caixa do segundo plano: painel nativo Ui.painel() */
    p.style.background=window.KORVIL_TELINHA.fundo;
    p.style.border=window.KORVIL_TELINHA.borda;
    p.style.borderRadius=window.KORVIL_TELINHA.raio;
    p.style.width="min(340px,calc(100% - 16px))";
    p.style.height="min(540px,calc(100% - 90px))";
    p.style.right="8px"; p.style.left="auto";
    /* cantao: no celular no finalzinho; no computador idem,
       so muda a visualizacao conforme o aparelho */
    var pc=window.matchMedia&&window.matchMedia("(min-width:900px)").matches;
    p.style.bottom=pc?"calc(var(--tabbar-h,64px) + 8px)":"calc(var(--tabbar-h,64px) + 8px)";
    p.dataset.telinhaUnica="v"+VERSAO;
    /* botaozinhos de baixo: garantir visiveis, sem tirar nenhum */
    var form=document.getElementById("kaiForm");
    if(form){form.style.display="flex";form.style.flexWrap="wrap";}
    if(!document.getElementById("korvilVersao")){
      var v=document.createElement("div");v.id="korvilVersao";
      v.textContent="V"+VERSAO;
      v.style.cssText="position:fixed;left:8px;bottom:calc(var(--tabbar-h,64px) + 6px);z-index:47;color:#00e5ff;font:800 11px sans-serif;opacity:.85;pointer-events:none";
      document.body.appendChild(v);
    }
  }
  if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",aplicar);
  else aplicar();
  /* tempo real: confere a versao nas versoes/ sem cache; se sair
     versao nova, recarrega uma vez para usar na hora */
  function conferir(){
    fetch("atualizacao.json?t="+Date.now(),{cache:"no-store"})
      .then(function(r){return r.json();})
      .then(function(j){
        var vc=(j&&(j.versionCode||(j.celular&&j.celular.versionCode)))||0;
        if(vc>VERSAO&&!sessionStorage.getItem("korvil-v"+vc)){
          sessionStorage.setItem("korvil-v"+vc,"1");location.reload();
        }
      }).catch(function(){});
  }
  setInterval(conferir,60000);
})();
