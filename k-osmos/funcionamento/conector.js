// K-ONECTOR do K-OSMOS: acesso total de navegação para todas as guias e IAs.
// Qualquer página liga assim:
// <script src="https://korvil-app.github.io/korvil-app/k-osmos/funcionamento/conector.js"></script>
// Depois usa: KOSMOS.buscar(url), KOSMOS.baixar(url), KOSMOS.renderizar(url, iframe, caixaCodigo)
// Outra guia também pode pedir pelo canal: new BroadcastChannel('korvil-k-osmos').postMessage({tipo:'baixar',url:'...'})
(function(){
  var atual = document.currentScript;
  var base = atual && atual.src ? atual.src.replace(/conector\.js.*$/, '') : 'https://korvil-app.github.io/korvil-app/k-osmos/funcionamento/';
  var pronto = null;
  function carregarMotor(){
    if(window.KOSMOS) return Promise.resolve(window.KOSMOS);
    if(pronto) return pronto;
    pronto = new Promise(function(resolve, reject){
      var s = document.createElement('script');
      s.src = base + 'motor.js';
      s.onload = function(){ resolve(window.KOSMOS); };
      s.onerror = reject;
      document.head.appendChild(s);
    });
    return pronto;
  }
  window.KOSMOS_PRONTO = carregarMotor();
  try{
    var canal = new BroadcastChannel('korvil-k-osmos');
    canal.onmessage = async function(ev){
      var msg = ev.data || {};
      if(!msg.url) return;
      var motor = await carregarMotor();
      try{
        if(msg.tipo === 'baixar') await motor.baixar(msg.url);
        else if(msg.tipo === 'buscar'){
          var arq = await motor.buscar(msg.url);
          canal.postMessage({ tipo:'buscado', id:msg.id || '', url:arq.url, nome:arq.nome, texto:arq.texto, via:arq.via });
        }
      }catch(e){
        canal.postMessage({ tipo:'erro', id:msg.id || '', url:msg.url, erro:String(e && e.message || e) });
      }
    };
  }catch(e){}
})();
