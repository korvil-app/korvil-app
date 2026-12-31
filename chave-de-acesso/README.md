# Chave de acesso KORVIL — uma função, uma permissão para tudo

O código de acesso do KORVIL conectado no GitHub, do jeito que o Criador mandou:
uma única função e uma única permissão para tudo, permitir tudo de uma vez só.

## Como funciona

- Comando com a chave deles, com traços: `K- conteúdo -K`
  Exemplo: `K- cria uma imagem de anúncio -K`
- O nó reconhece a dona (ou a combinação), chama pelo K-ONECTOR e executa.
- **Permissão permanente registrada:** falar direto já é permitir. Não pede
  aceitação de novo dentro do KORVIL.
- **Offline é o principal:** sem internet executa e guarda na fila do aparelho;
  com internet sincroniza sozinho e volta melhor para o offline.
- Índice em `index.json`: cada IA dona, o repositório dela e o destino de extração.

## Verdade sobre acesso

- **Acesso interno é o próprio código** (nó programado, K-O.D híbrido + K-ONECTOR):
  sem chave nem token para o interno.
- **Serviços externos continuam exigindo a chave deles** (GitHub, APIs): salva
  uma vez no aparelho do dono, nunca neste código, nunca em repositório.

## Arquivos

- `korvil-no-codigo-chave.js` — a função completa (comando, donas, canal, fila).
- `index.json` — índice das donas e destinos.
- `teste-offline.mjs` — teste sem rede: `node teste-offline.mjs`
