// Atalhos da página inicial do K-OSMOS — só sites reais.
// Para trocar um atalho, mude nome e endereco aqui. Emoji é só o desenho do botão.
window.KOSMOS_ATALHOS = [
  { nome: "KORVIL",    endereco: "https://github.com/korvil-app",        emoji: "🐦‍⬛" },
  { nome: "YouTube",   endereco: "https://www.youtube.com",              emoji: "▶️" },
  { nome: "Google",    endereco: "https://www.google.com",               emoji: "🔎" },
  { nome: "WhatsApp",  endereco: "https://web.whatsapp.com",             emoji: "💬" },
  { nome: "Instagram", endereco: "https://www.instagram.com",            emoji: "📷" },
  { nome: "Facebook",  endereco: "https://www.facebook.com",             emoji: "👍" },
  { nome: "GitHub",    endereco: "https://github.com",                   emoji: "🐙" },
  { nome: "Gmail",     endereco: "https://mail.google.com",              emoji: "✉️" },
  { nome: "Mapas",     endereco: "https://www.google.com/maps",          emoji: "🗺️" },
  { nome: "Wikipédia", endereco: "https://pt.wikipedia.org",             emoji: "📚" }
];

// Buscadores que a barra de endereço pode usar (Ajustes troca).
// Bing é o padrão porque abre dentro da página; Google bloqueia abrir dentro.
window.KOSMOS_BUSCADORES = {
  bing:       { nome: "Bing",       url: "https://www.bing.com/search?q=" },
  duckduckgo: { nome: "DuckDuckGo", url: "https://duckduckgo.com/?q=" },
  google:     { nome: "Google",     url: "https://www.google.com/search?q=" },
  youtube:    { nome: "YouTube",    url: "https://www.youtube.com/results?search_query=" },
  wikipedia:  { nome: "Wikipédia",  url: "https://pt.wikipedia.org/w/index.php?search=" }
};
