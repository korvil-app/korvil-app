/* KORVIL V117 - UM unico arquivo das bordas azuis neon.
   Todos os lados com seta: cima, baixo, esquerda e direita.
   Celular: seta de baixo no finalzinho, nativo normal.
   Windows: seta de baixo um pouco ACIMA da barra do Iniciar
   (area util do Windows), nunca la embaixo/atras dela.
   Dentro do index NAO desenha (borda e so fora do app); este
   arquivo e a definicao unica que celular e PC seguem. */
(function(){
  "use strict";
  window.KORVIL_BORDAS={versao:117,cor:"#00E5FF",
    setas:{cima:"\u25BC",baixo:"\u25B2",esquerda:"\u25B6",direita:"\u25C0"},
    celular:{baixo:"finalzinho-nativo"},
    windows:{baixo:"acima-da-barra-do-iniciar"}};
})();
