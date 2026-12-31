'use strict';
/* K-ALMA — registro local saúde/beleza. Só registro pessoal, sem diagnóstico. */
(function (global) {
  var CHAVE = 'korvil.kalma.registro.v1';
  function hoje(d) { d = d || new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); }
  function vazio() { return { medidas: [], habitos: [], feitos: {}, lembretes: [] }; }
  function carregar(storage) {
    try { var v = JSON.parse(storage.getItem(CHAVE) || 'null');
      if (!v || typeof v !== 'object') return vazio();
      return { medidas: v.medidas || [], habitos: v.habitos || [], feitos: v.feitos || {}, lembretes: v.lembretes || [] };
    } catch (e) { return vazio(); }
  }
  function salvar(estado, storage) { storage.setItem(CHAVE, JSON.stringify(estado)); }
  function novaMedida(tipo, valor, data) {
    var n = Number(String(valor).replace(',', '.'));
    if (!String(tipo || '').trim()) throw new Error('escolha o tipo de medida');
    if (!isFinite(n) || n <= 0) throw new Error('valor deve ser número maior que zero');
    return { id: 'm' + Date.now().toString(36), tipo: String(tipo).trim(), valor: n, data: data || hoje() };
  }
  function variacao(medidas, tipo) { /* diferença entre as 2 últimas do tipo, só aritmética */
    var doTipo = medidas.filter(function (m) { return m.tipo === tipo; })
      .sort(function (a, b) { return a.data < b.data ? -1 : 1; });
    if (doTipo.length < 2) return null;
    return Math.round((doTipo[doTipo.length - 1].valor - doTipo[doTipo.length - 2].valor) * 100) / 100;
  }
  function alternarFeito(estado, habito, data) {
    data = data || hoje(); estado.feitos[data] = estado.feitos[data] || {};
    estado.feitos[data][habito] = !estado.feitos[data][habito];
    return estado.feitos[data][habito];
  }
  function sequencia(estado, habito, aPartirDe) { /* dias seguidos até a data, contagem simples */
    var d = aPartirDe ? new Date(aPartirDe + 'T12:00:00') : new Date(), n = 0;
    while (estado.feitos[hoje(d)] && estado.feitos[hoje(d)][habito]) { n++; d.setDate(d.getDate() - 1); }
    return n;
  }
  function lembretesAgora(lembretes, agora) {
    agora = agora || new Date();
    var hhmm = String(agora.getHours()).padStart(2, '0') + ':' + String(agora.getMinutes()).padStart(2, '0');
    return lembretes.filter(function (l) { return l.ativo && l.hora === hhmm; });
  }
  function exportarJSON(estado) {
    return JSON.stringify({ app: 'KORVIL K-ALMA', tipo: 'registro-local', versao: 1,
      exportadoEm: new Date().toISOString(), registro: estado }, null, 2);
  }
  function importarJSON(texto) {
    var obj = JSON.parse(texto), r = obj && obj.registro;
    if (!r || !Array.isArray(r.medidas)) throw new Error('arquivo não é um registro K-ALMA');
    return { medidas: r.medidas, habitos: r.habitos || [], feitos: r.feitos || {}, lembretes: r.lembretes || [] };
  }
  var api = { CHAVE: CHAVE, hoje: hoje, vazio: vazio, carregar: carregar, salvar: salvar,
    novaMedida: novaMedida, variacao: variacao, alternarFeito: alternarFeito,
    sequencia: sequencia, lembretesAgora: lembretesAgora, exportarJSON: exportarJSON, importarJSON: importarJSON };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  global.KALMA = api;
})(typeof window !== 'undefined' ? window : globalThis);
