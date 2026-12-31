'use strict';
/* K-B.D — clientes/dados, offline. Lógica pura (testável em Node), sem rede. */
(function (global) {
  var CHAVE = 'korvil.kbd.clientes.v1';
  function novoId() { return 'c' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8); }
  function limpar(v) { return String(v == null ? '' : v).trim(); }
  function normalizar(c) {
    c = c || {};
    return {
      id: limpar(c.id) || novoId(),
      nome: limpar(c.nome), contato: limpar(c.contato),
      servico: limpar(c.servico), status: limpar(c.status) || 'ativo',
      tags: Array.isArray(c.tags) ? c.tags.map(limpar).filter(Boolean)
        : limpar(c.tags).split(',').map(limpar).filter(Boolean),
      observacao: limpar(c.observacao),
      criadoEm: limpar(c.criadoEm) || new Date().toISOString(),
      atualizadoEm: new Date().toISOString()
    };
  }
  function validar(c) {
    var erros = [];
    if (!limpar(c && c.nome)) erros.push('nome é obrigatório');
    if (c && c.contato && !/[@\d]/.test(c.contato)) erros.push('contato deve ter telefone ou e-mail');
    return erros;
  }
  function buscar(lista, termo) {
    var t = limpar(termo).toLowerCase();
    if (!t) return lista.slice();
    return lista.filter(function (c) {
      return [c.nome, c.contato, c.servico, c.status, c.observacao, (c.tags || []).join(' ')]
        .join(' ').toLowerCase().indexOf(t) >= 0;
    });
  }
  function salvar(lista, storage) { storage.setItem(CHAVE, JSON.stringify(lista)); }
  function carregar(storage) {
    try { var v = JSON.parse(storage.getItem(CHAVE) || '[]'); return Array.isArray(v) ? v.map(normalizar) : []; }
    catch (e) { return []; }
  }
  function exportarJSON(lista) {
    return JSON.stringify({ app: 'KORVIL K-B.D', tipo: 'clientes', versao: 1,
      exportadoEm: new Date().toISOString(), clientes: lista }, null, 2);
  }
  function importarJSON(texto, listaAtual) {
    var obj = JSON.parse(texto);
    var novos = Array.isArray(obj) ? obj : obj.clientes;
    if (!Array.isArray(novos)) throw new Error('arquivo sem lista de clientes');
    var ids = {}; (listaAtual || []).forEach(function (c) { ids[c.id] = 1; });
    var aceitos = [], ignorados = 0;
    novos.forEach(function (c) {
      var n = normalizar(c);
      if (validar(n).length || ids[n.id]) { ignorados++; return; }
      ids[n.id] = 1; aceitos.push(n);
    });
    return { lista: (listaAtual || []).concat(aceitos), adicionados: aceitos.length, ignorados: ignorados };
  }
  var api = { CHAVE: CHAVE, normalizar: normalizar, validar: validar, buscar: buscar,
    salvar: salvar, carregar: carregar, exportarJSON: exportarJSON, importarJSON: importarJSON };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  global.KBD = api;
})(typeof window !== 'undefined' ? window : globalThis);
