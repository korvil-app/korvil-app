/* KORVIL PWA conteudo 213: leve sempre, abertura instantanea.
   Antes era rede-primeiro com no-store em tudo: cada abertura rebaixava
   o index inteiro e travava. Agora: cache primeiro (abre na hora do
   aparelho), rede atualiza por tras so o que mudou (delta), e a
   conferencia de versao continua fresca no index (atualizacao.json
   fora daqui). Com ?v=NNN na URL (atualizacao mandada pelo index),
   busca da rede para pegar a versao nova na hora. Offline: cache. */
var CACHE='korvil-pwa-v213';
var ARQUIVOS=['./index.html','./app/celular.html','./app/computador.html','./painel.html','./manifest.webmanifest','./celular.webmanifest','./computador.webmanifest','./icon.svg','./ativacao.js','./leve/leve.js','./leve/manifest-leve.json','./escrituario/escrituario.js','./escrituario/remoto.js','./escrituario/fluxo-kriador.js'];
self.addEventListener('install',function(e){
  e.waitUntil(caches.open(CACHE).then(function(c){
    return Promise.all(ARQUIVOS.map(function(u){
      return fetch(u).then(function(r){if(r.ok)return c.put(u,r);}).catch(function(){});
    }));
  }).then(function(){return self.skipWaiting();}));
});
self.addEventListener('activate',function(e){
  e.waitUntil(caches.keys().then(function(ks){
    return Promise.all(ks.filter(function(k){return k!==CACHE;})
      .map(function(k){return caches.delete(k);}));
  }).then(function(){return self.clients.claim();}));
});
self.addEventListener('message',function(e){
  if(e.data==='korvil:limpar-cache'){
    e.waitUntil(caches.keys().then(function(ks){
      return Promise.all(ks.map(function(k){return caches.delete(k);}));
    }));
  }
  if(e.data==='korvil:assumir-agora')self.skipWaiting();
});
function guardar(req,resp){
  if(resp&&resp.ok){
    var copia=resp.clone();
    caches.open(CACHE).then(function(c){c.put(req,copia);}).catch(function(){});
  }
  return resp;
}
self.addEventListener('fetch',function(e){
  if(e.request.method!=='GET')return;
  var url=new URL(e.request.url);
  if(url.origin!==self.location.origin)return;
  if(/atualizacao\.json$/.test(url.pathname)||/versao[^/]*\.json$/.test(url.pathname)){
    e.respondWith(fetch(e.request,{cache:'no-store'}).catch(function(){
      return caches.match(e.request,{ignoreSearch:true});
    }));
    return;
  }
  var forcado=url.searchParams.has('v');
  if(forcado){
    e.respondWith(fetch(e.request).then(function(r){return guardar(e.request,r);})
      .catch(function(){return caches.match(e.request,{ignoreSearch:true});}));
    return;
  }
  e.respondWith(caches.match(e.request,{ignoreSearch:true}).then(function(cache){
    var rede=fetch(e.request).then(function(r){return guardar(e.request,r);})
      .catch(function(){return cache;});
    return cache||rede;
  }));
});
self.addEventListener('notificationclick',function(e){
  e.notification.close();
  var url=(e.notification.data&&e.notification.data.url)||'./index.html?ativar=1';
  e.waitUntil(clients.matchAll({type:'window',includeUncontrolled:true}).then(function(cs){
    for(var i=0;i<cs.length;i++){if('focus' in cs[i]){cs[i].navigate(url);return cs[i].focus();}}
    return clients.openWindow(url);
  }));
});
