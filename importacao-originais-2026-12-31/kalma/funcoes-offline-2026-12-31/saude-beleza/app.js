'use strict';
(function () {
  var $ = function (id) { return document.getElementById(id); };
  var est = KALMA.carregar(localStorage);
  function esc(s) { return String(s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function aviso(t, e) { $('aviso').textContent = t; $('aviso').className = e ? 'erro' : 'ok'; }
  function persistir() { KALMA.salvar(est, localStorage); desenhar(); }
  function desenhar() {
    var ultimas = est.medidas.slice().sort(function (a, b) { return a.data < b.data ? 1 : -1; }).slice(0, 12);
    $('medidas').innerHTML = ultimas.length ? ultimas.map(function (m) {
      var v = KALMA.variacao(est.medidas, m.tipo);
      return '<div class="item"><b>' + esc(m.tipo) + '</b> ' + m.valor +
        ' <span class="mut">' + esc(m.data) + (v === null ? '' : ' · variação vs anterior: ' + (v > 0 ? '+' : '') + v) + '</span>' +
        ' <button class="perigo" data-apagar-medida="' + m.id + '">Apagar</button></div>';
    }).join('') : '<p class="mut">Sem medidas ainda.</p>';
    var hoje = KALMA.hoje();
    $('habitos').innerHTML = est.habitos.length ? est.habitos.map(function (h) {
      var feito = !!(est.feitos[hoje] && est.feitos[hoje][h]);
      return '<div class="item"><label style="font-size:15px;color:#e8e6ff;margin:0">' +
        '<input type="checkbox" style="width:auto" data-habito="' + esc(h) + '"' + (feito ? ' checked' : '') + '> ' + esc(h) +
        '</label> <span class="mut">sequência: ' + KALMA.sequencia(est, h) + ' dia(s)</span></div>';
    }).join('') : '<p class="mut">Sem hábitos ainda. Ex.: beber água, skincare, treino, dormir cedo.</p>';
    $('lembretes').innerHTML = est.lembretes.length ? est.lembretes.map(function (l, i) {
      return '<div class="item"><b>' + esc(l.hora) + '</b> ' + esc(l.texto) +
        ' <span class="mut">' + (l.ativo ? 'ligado' : 'desligado') + '</span>' +
        ' <button data-alternar-lembrete="' + i + '">' + (l.ativo ? 'Desligar' : 'Ligar') + '</button>' +
        ' <button class="perigo" data-apagar-lembrete="' + i + '">Apagar</button></div>';
    }).join('') : '<p class="mut">Sem lembretes. Eles avisam com esta página aberta (limite do navegador sem servidor).</p>';
  }
  $('add-medida').onclick = function () {
    try { est.medidas.push(KALMA.novaMedida($('tipo').value, $('valor').value, $('data').value || undefined));
      $('valor').value = ''; persistir(); aviso('Medida registrada neste aparelho.'); }
    catch (e) { aviso(e.message, true); }
  };
  $('add-habito').onclick = function () {
    var h = $('novo-habito').value.trim(); if (!h) return aviso('Escreva o hábito.', true);
    if (est.habitos.indexOf(h) < 0) est.habitos.push(h);
    $('novo-habito').value = ''; persistir();
  };
  $('add-lembrete').onclick = function () {
    if (!$('hora').value || !$('texto-lembrete').value.trim()) return aviso('Hora e texto do lembrete.', true);
    est.lembretes.push({ hora: $('hora').value, texto: $('texto-lembrete').value.trim(), ativo: true });
    $('texto-lembrete').value = ''; persistir(); aviso('Lembrete salvo.');
  };
  document.body.addEventListener('click', function (e) {
    var am = e.target.getAttribute('data-apagar-medida');
    var al = e.target.getAttribute('data-alternar-lembrete');
    var dl = e.target.getAttribute('data-apagar-lembrete');
    if (am) { est.medidas = est.medidas.filter(function (m) { return m.id !== am; }); persistir(); }
    if (al !== null && al !== undefined && est.lembretes[+al]) { est.lembretes[+al].ativo = !est.lembretes[+al].ativo; persistir(); }
    if (dl !== null && dl !== undefined && est.lembretes[+dl]) { est.lembretes.splice(+dl, 1); persistir(); }
  });
  document.body.addEventListener('change', function (e) {
    var h = e.target.getAttribute && e.target.getAttribute('data-habito');
    if (h) { KALMA.alternarFeito(est, h); persistir(); }
  });
  $('notificacao').onclick = function () {
    if (!('Notification' in window)) return aviso('Este navegador não tem notificação.', true);
    Notification.requestPermission().then(function (p) { aviso('Notificação: ' + p); });
  };
  var ultimoAviso = '';
  setInterval(function () { /* lembrete local: só com a página aberta, dito na tela */
    var agora = new Date(), chave = KALMA.hoje(agora) + agora.getHours() + ':' + agora.getMinutes();
    if (chave === ultimoAviso) return;
    var devidos = KALMA.lembretesAgora(est.lembretes, agora);
    if (devidos.length) { ultimoAviso = chave;
      devidos.forEach(function (l) {
        aviso('Lembrete: ' + l.texto);
        if ('Notification' in window && Notification.permission === 'granted')
          new Notification('K-ALMA', { body: l.texto });
      }); }
  }, 20000);
  $('exportar').onclick = function () {
    var a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([KALMA.exportarJSON(est)], { type: 'application/json' }));
    a.download = 'kalma-registro.json'; a.click();
    setTimeout(function () { URL.revokeObjectURL(a.href); }, 2000);
  };
  $('importar').onchange = function () {
    var f = $('importar').files[0]; if (!f) return;
    f.text().then(function (t) {
      try { est = KALMA.importarJSON(t); persistir(); aviso('Registro importado (substitui o atual).'); }
      catch (e) { aviso('Não importou: ' + e.message, true); }
      $('importar').value = '';
    });
  };
  $('data').value = KALMA.hoje();
  desenhar();
})();
