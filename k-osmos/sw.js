// K-OSMOS — service worker 2026-12-30.3
// Rede primeiro para a página: nunca prende no cache antigo (era isso que
// mantinha a versão velha com buscador externo). Cache só de reserva offline.
const CACHE = "k-osmos-v2026-12-30-3";
const ARQUIVOS = ["./", "./index.html", "./icone.svg", "./manifest.webmanifest", "./funcionamento/conector.js", "./funcionamento/motor.js", "./versao.json"];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ARQUIVOS)).catch(() => {}).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) => {
  e.waitUntil((async () => {
    const nomes = await caches.keys();
    const tinhaVelho = nomes.some((n) => n !== CACHE);
    await Promise.all(nomes.filter((n) => n !== CACHE).map((n) => caches.delete(n)));
    await self.clients.claim();
    // Se veio de cache antigo, recarrega as janelas uma vez pra já mostrar o novo.
    if (tinhaVelho) {
      const janelas = await self.clients.matchAll({ type: "window" });
      for (const j of janelas) { try { await j.navigate(j.url); } catch (err) {} }
    }
  })());
});

self.addEventListener("message", (e) => {
  if (e.data && e.data.type === "SKIP_WAITING") self.skipWaiting();
});

self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== self.location.origin) return;
  const ehPagina = e.request.mode === "navigate" || /index\.html$/.test(url.pathname) || url.pathname.endsWith("/k-osmos/") || /versao\.json$/.test(url.pathname);
  if (ehPagina) {
    // rede primeiro, sem cache velho; reserva offline só se a rede falhar
    e.respondWith(
      fetch(e.request, { cache: "no-store" })
        .then((r) => {
          const copia = r.clone();
          caches.open(CACHE).then((c) => c.put(e.request, copia)).catch(() => {});
          return r;
        })
        .catch(() => caches.match(e.request))
    );
    return;
  }
  e.respondWith(
    caches.match(e.request).then((guardado) => guardado || fetch(e.request))
  );
});
