# KORVIL WhatsApp v1 — nova versão separada

Criada em 2026-12-15 a pedido do dono.
**Não altera** nenhuma versão, arquivo ou repositório já existente.
É a recriação máxima permitida dentro do WhatsApp a partir da CENTRAL KORVIL:
cards pretos com logos/cores/textos originais + menus, botões e telinhas do WhatsApp.

## Conteúdo
- `menus.json` — Central, SETORES, SERVIÇOS, ECOSSISTEMA e todas as IAs (listas de até 10).
- `fluxo-projeto-transformacao.json` — telinhas de acesso (e-mail + ID), inscrição e cronograma/ADM.
- `roteador-ias.json` — chamar cada IA pelo menu, texto ou áudio; execução fica com a IA dona.
- `worker.js` — ponte separada (webhook) para ligar no WhatsApp Business API. Sem chaves no código.
- `cards/` — imagens dos cards da Central, K-TP e Projeto Transformação.

## Limites do WhatsApp (não é falta de código)
- O `index.html`/app não roda dentro da conversa; botão abre no navegador.
- Fundo, topo e botões do chat são do WhatsApp.
- Logo dentro de imagem não clica; quem clica é botão/menu/card.
- Câmera ao vivo, gesto de mão e telas completas ficam fora do WhatsApp.

## Para ativar de verdade
1. Número/perfil no WhatsApp Business Platform (API oficial).
2. Publicar o `worker.js` (ex.: Cloudflare Workers) com segredos fora do código.
3. Apontar o webhook da Meta para essa ponte.
Nada disso mexe nas versões atuais; é uma versão nova, separada.
