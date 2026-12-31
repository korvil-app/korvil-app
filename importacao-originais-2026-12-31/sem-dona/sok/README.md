# KORVIL — Pesquisa Rápida Combinada v1

Regra: cada coisa fica individual no repositório da IA dona. Função combinada só conecta por comandos, sem duplicar código nem salvar conteúdo inteiro no repositório.

## Exemplo K-B.D + K-LONE
1. K-B.D pesquisa rápido e acha as fontes (`repos/kbd/pesquisa-rapida/`).
2. K-LONE extrai e limpa o conteúdo da página, sem plágio (`repos/klone/extrair-conteudo/`).
3. Kai resume como especialista/professor (`repos/kai/resumir-especialista/`).
4. K-ONVERSA entrega em texto e voz (`repos/konversa/entregar-voz/`).
5. Cache guarda só link, resumo curto e data.

Qualquer outra IA entra pela chamada leve dela em `repos/<ia>/chamada-pesquisa.js`, pedindo o assunto do nicho dela. O motor não é copiado.

## Teste
Abra `combinado/exemplo-kbd-klone.html` num servidor local ou no GitHub Pages. A busca padrão usa a Wikipedia (sem chave). Para pesquisa geral na internet, ligue `buscaEndpoint` e `iaEndpoint` no config do comando central, com as chaves fora do repositório público.
