/* KORVIL PWA V166: rede-primeiro sempre, sem travas de cache anterior.
   Service worker novo assume na hora (skipWaiting + clients.claim),
   caches antigos apagados, conteudo buscado com no-store furando o
   cache HTTP; cache so como reserva offline. */
var CACHE='korvil-pwa-v166';
var ARQUIVOS=['./index.html','./app/celular.html','./app/computador.html','./painel.html','./manifest.webmanifest','./celular.webmanifest','./computador.webmanifest','./icon.svg','./ativacao.js'];
self.addEventListener('install',function(e){
  e.waitUntil(caches.open(CACHE).then(function(c){
    return Promise.all(ARQUIVOS.map(function(u){
      return fetch(u,{cache:'no-store'}).then(function(r){if(r.ok)return c.put(u,r);}).catch(function(){});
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
self.addEventListener('fetch',function(e){
  if(e.request.method!=='GET')return;
  var url=new URL(e.request.url);
  if(url.origin!==self.location.origin)return;
  /* Rede-primeiro furando cache: nunca servir versao antiga online. */
  e.respondWith(fetch(e.request,{cache:'no-store'}).then(function(r){
    if(r.ok){var copia=r.clone();
      caches.open(CACHE).then(function(c){c.put(e.request,copia);});}
    return r;
  }).catch(function(){
    return caches.match(e.request,{ignoreSearch:true});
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
