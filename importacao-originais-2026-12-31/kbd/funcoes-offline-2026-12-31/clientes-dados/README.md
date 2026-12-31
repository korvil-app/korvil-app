# K-B.D — clientes-dados (offline)

Função única do K-B.D: dados/clientes. Cadastro, edição, busca, apagar,
exportar/importar JSON. Tudo em `localStorage` neste aparelho, sem rede/API.

- `../index.html` — tela executável offline
- `dados.js` — lógica pura (validar/buscar/importar/exportar), testável em Node
- `app.js` — interface · `estilo.css` — visual dark neon

Limite honesto: localStorage é por navegador/aparelho; trocar de aparelho =
exportar JSON aqui e importar lá. Sem sincronização (isso exigiria servidor/conta).
