// K-OSMOS — abre rápido e funciona sem internet na tela inicial.
// Só guarda os arquivos do próprio K-OSMOS, nunca as páginas visitadas.
const CACHE = "k-osmos-v2";
const ARQUIVOS = ["./", "./index.html", "./atalhos.js", "./icone.svg", "./manifest.webmanifest", "./funcionamento/conector.js", "./funcionamento/motor.js"];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ARQUIVOS)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) => {
  e.waitUntil(
    caches.keys()
      .then((nomes) => Promise.all(nomes.filter((n) => n !== CACHE).map((n) => caches.delete(n))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== self.location.origin) return; // site de fora: direto da internet
  e.respondWith(
    caches.match(e.request).then((guardado) => guardado || fetch(e.request))
  );
});
