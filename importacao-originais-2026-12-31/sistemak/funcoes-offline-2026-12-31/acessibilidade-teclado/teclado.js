'use strict';
/* SISTEMA K — acessibilidade/teclado local. Conceito do teclado holográfico v7
   (tecnologia/acessibilidade/teclado-holografico/v7), aqui por toque/mouse;
   câmera/mão é função do K-O.R, não duplicada aqui. Sem logo inventada. */
(function (global) {
  var CHAVE = 'korvil.sistemak.teclado.v1';
  var FILEIRAS = [
    ['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'],
    ['q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'],
    ['a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l', 'ç'],
    ['z', 'x', 'c', 'v', 'b', 'n', 'm', ',', '.', '?'],
    ['á', 'é', 'í', 'ó', 'ú', 'ã', 'õ', 'â', 'ê', 'ô']
  ];
  function aplicarTecla(texto, tecla, maiusculas) {
    texto = String(texto || '');
    if (tecla === 'apagar') return texto.slice(0, -1);
    if (tecla === 'apagar-palavra') return texto.replace(/\s*\S+\s*$/, '');
    if (tecla === 'espaco') return texto + ' ';
    if (tecla === 'enter') return texto + '\n';
    return texto + (maiusculas ? tecla.toUpperCase() : tecla);
  }
  function prefsPadrao() { return { fonte: 20, contraste: false, espacamento: 6, permanenciaMs: 0, texto: '' }; }
  function normalizarPrefs(p) {
    var d = prefsPadrao(); p = p || {};
    return {
      fonte: Math.min(40, Math.max(14, Number(p.fonte) || d.fonte)),
      contraste: !!p.contraste,
      espacamento: Math.min(16, Math.max(2, Number(p.espacamento) || d.espacamento)),
      permanenciaMs: Math.min(3000, Math.max(0, Number(p.permanenciaMs) || 0)),
      texto: String(p.texto || '')
    };
  }
  var api = { CHAVE: CHAVE, FILEIRAS: FILEIRAS, aplicarTecla: aplicarTecla,
    prefsPadrao: prefsPadrao, normalizarPrefs: normalizarPrefs };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  global.SISTEMAK_TECLADO = api;
})(typeof window !== 'undefined' ? window : globalThis);
