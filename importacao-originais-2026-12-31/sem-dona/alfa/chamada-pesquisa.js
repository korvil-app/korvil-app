// alfa — chamada leve, sem duplicar o motor. Nicho: memória e guarda da fonte.
export function pedirPesquisa(assunto) {
  return { comando: 'pesquisa-combinada', iaPedido: 'alfa', nicho: 'memória e guarda da fonte', assunto };
}
