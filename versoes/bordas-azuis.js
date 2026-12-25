/* KORVIL V118 - UM unico arquivo das bordas azuis neon.
   Bordas sao so FORA do app/index, nas bordas da tela do aparelho.
   NUNCA em volta da caixinha do chat do Kai e nunca dentro do index.
   Todos os lados com seta: cima, baixo, esquerda e direita.
   Celular: seta de baixo no finalzinho, nativo normal.
   Windows: seta de baixo um pouco ACIMA da barra do Iniciar. */
(function(){
  "use strict";
  window.KORVIL_BORDAS={versao:118,cor:"#00E5FF",
    onde:"so-fora-do-app-nas-bordas-da-tela",
    chatDoKai:"sem-borda-azul-em-volta",
    setas:{cima:"\u25BC",baixo:"\u25B2",esquerda:"\u25B6",direita:"\u25C0"},
    celular:{baixo:"finalzinho-nativo"},
    windows:{baixo:"acima-da-barra-do-iniciar"}};
})();
