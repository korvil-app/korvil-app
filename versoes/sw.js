/* KORVIL PWA: cache offline do index/celular/computador/painel. Rede primeiro, cache se offline. */
var CACHE='korvil-pwa-v3';
var ARQUIVOS=['./index.html','./app/celular.html','./app/computador.html','./painel.html','./manifest.webmanifest','./celular.webmanifest','./computador.webmanifest','./icon.svg','./ativacao.js'];
self.addEventListener('install',function(e){e.waitUntil(caches.open(CACHE).then(function(c){return c.addAll(ARQUIVOS);}).then(function(){return self.skipWaiting();}));});
self.addEventListener('activate',function(e){e.waitUntil(caches.keys().then(function(ks){return Promise.all(ks.filter(function(k){return k!==CACHE;}).map(function(k){return caches.delete(k);}));}).then(function(){return self.clients.claim();}));});
self.addEventListener('fetch',function(e){
 if(e.request.method!=='GET')return;
 e.respondWith(fetch(e.request).then(function(r){
   var copia=r.clone();
   caches.open(CACHE).then(function(c){c.put(e.request,copia);});
   return r;
 }).catch(function(){return caches.match(e.request,{ignoreSearch:true});}));
});

self.addEventListener('notificationclick',function(e){
 e.notification.close();
 var url=(e.notification.data&&e.notification.data.url)||'./index.html?ativar=1';
 e.waitUntil(clients.matchAll({type:'window',includeUncontrolled:true}).then(function(cs){
  for(var i=0;i<cs.length;i++){if('focus' in cs[i]){cs[i].navigate(url);return cs[i].focus();}}
  return clients.openWindow(url);
 }));
});
