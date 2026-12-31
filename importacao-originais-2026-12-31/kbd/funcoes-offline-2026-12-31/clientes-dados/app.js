'use strict';
(function () {
  var $ = function (id) { return document.getElementById(id); };
  var lista = KBD.carregar(localStorage), editando = null;
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function aviso(t, erro) { $('aviso').textContent = t; $('aviso').className = erro ? 'erro' : 'ok'; }
  function persistir() { KBD.salvar(lista, localStorage); desenhar(); }
  function desenhar() {
    var visiveis = KBD.buscar(lista, $('busca').value);
    $('total').textContent = lista.length + ' cliente(s) neste aparelho · mostrando ' + visiveis.length;
    $('lista').innerHTML = visiveis.length ? visiveis.map(function (c) {
      return '<div class="item"><b>' + esc(c.nome) + '</b> <span class="mut">' + esc(c.status) + '</span>' +
        (c.contato ? '<div>' + esc(c.contato) + '</div>' : '') +
        (c.servico ? '<div class="mut">' + esc(c.servico) + '</div>' : '') +
        (c.observacao ? '<div class="mut">' + esc(c.observacao) + '</div>' : '') +
        '<div>' + c.tags.map(function (t) { return '<span class="tag">' + esc(t) + '</span>'; }).join('') + '</div>' +
        '<div class="linha"><button data-editar="' + c.id + '">Editar</button>' +
        '<button class="perigo" data-apagar="' + c.id + '">Apagar</button></div></div>';
    }).join('') : '<p class="mut">Nenhum cliente ainda. Cadastre acima — fica salvo neste aparelho, sem internet.</p>';
  }
  function lerForm() {
    return KBD.normalizar({ id: editando || undefined, nome: $('nome').value, contato: $('contato').value,
      servico: $('servico').value, status: $('status').value, tags: $('tags').value, observacao: $('obs').value });
  }
  $('salvar').onclick = function () {
    var c = lerForm(), erros = KBD.validar(c);
    if (erros.length) return aviso(erros.join('; '), true);
    if (editando) lista = lista.map(function (x) { return x.id === editando ? c : x; });
    else lista.push(c);
    editando = null; $('form').reset(); $('salvar').textContent = 'Salvar cliente';
    persistir(); aviso('Salvo neste aparelho.');
  };
  $('cancelar').onclick = function () { editando = null; $('form').reset(); $('salvar').textContent = 'Salvar cliente'; };
  $('busca').oninput = desenhar;
  $('lista').onclick = function (e) {
    var ed = e.target.getAttribute('data-editar'), ap = e.target.getAttribute('data-apagar');
    if (ed) { var c = lista.filter(function (x) { return x.id === ed; })[0]; if (!c) return;
      editando = ed; $('nome').value = c.nome; $('contato').value = c.contato; $('servico').value = c.servico;
      $('status').value = c.status; $('tags').value = c.tags.join(', '); $('obs').value = c.observacao;
      $('salvar').textContent = 'Salvar edição'; window.scrollTo(0, 0); }
    if (ap && confirm('Apagar este cliente deste aparelho?')) {
      lista = lista.filter(function (x) { return x.id !== ap; }); persistir(); aviso('Apagado.'); }
  };
  $('exportar').onclick = function () {
    var blob = new Blob([KBD.exportarJSON(lista)], { type: 'application/json' });
    var a = document.createElement('a'); a.href = URL.createObjectURL(blob);
    a.download = 'kbd-clientes.json'; a.click(); setTimeout(function () { URL.revokeObjectURL(a.href); }, 2000);
  };
  $('importar').onchange = function () {
    var f = $('importar').files[0]; if (!f) return;
    f.text().then(function (txt) {
      try { var r = KBD.importarJSON(txt, lista); lista = r.lista; persistir();
        aviso('Importados ' + r.adicionados + ', ignorados ' + r.ignorados + ' (duplicado/inválido).'); }
      catch (err) { aviso('Não importou: ' + err.message, true); }
      $('importar').value = '';
    });
  };
  desenhar();
})();
