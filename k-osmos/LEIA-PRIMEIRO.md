# K-OSMOS

Navegador do KORVIL. Fica em pasta própria dentro do repositório do KORVIL, ligado por ponte, sem pesar no KORVIL APP.

## Partes

1. `index.html` — tela do navegador: colar link, ir, baixar por link, abrir fora. Clicar num link dentro da página renderizada baixa o arquivo dele.
2. `funcionamento/motor.js` — motor: busca o arquivo do link, renderiza o original com imagens, CSS e scripts do endereço certo e baixa o original. Tenta direto primeiro; se o site bloquear, usa o Puter.
3. `funcionamento/conector.js` — K-ONECTOR do K-OSMOS: acesso total de navegação para todas as guias, clones e IAs, sem duplicar código.

## Ligar em qualquer guia, clone ou IA

```html
<script src="https://korvil-app.github.io/korvil-app/k-osmos/funcionamento/conector.js"></script>
<script>
  const motor = await window.KOSMOS_PRONTO;
  await motor.renderizar(url, iframe, caixaCodigo);
  await motor.baixar(url);
</script>
```

Outra guia também pode pedir pelo canal `korvil-k-osmos` com `{tipo:'baixar', url}` ou `{tipo:'buscar', url}`.

## Limite real

Site que bloqueia leitura e também bloqueia o Puter abre pelo link, fora da tela. Login de banco, Google e rede social pode pedir abrir fora.
