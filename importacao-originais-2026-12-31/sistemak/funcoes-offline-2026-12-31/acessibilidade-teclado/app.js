'use strict';
(function () {
  var T = SISTEMAK_TECLADO, $ = function (id) { return document.getElementById(id); };
  var prefs;
  try { prefs = T.normalizarPrefs(JSON.parse(localStorage.getItem(T.CHAVE) || 'null')); }
  catch (e) { prefs = T.prefsPadrao(); }
  var maiusculas = false, timer = null;
  function salvar() { prefs.texto = $('texto').value; localStorage.setItem(T.CHAVE, JSON.stringify(prefs)); }
  function aviso(t) { $('aviso').textContent = t; }
  function aplicarPrefs() {
    document.documentElement.style.setProperty('--fonte', prefs.fonte + 'px');
    $('teclado').style.gap = prefs.espacamento + 'px';
    document.body.classList.toggle('contraste', prefs.contraste);
    $('fonte').value = prefs.fonte; $('espacamento').value = prefs.espacamento;
    $('permanencia').value = prefs.permanenciaMs; $('contraste').checked = prefs.contraste;
  }
  function tecla(k) {
    if (k === 'maiusculas') { maiusculas = !maiusculas; desenhar(); return; }
    $('texto').value = T.aplicarTecla($('texto').value, k, maiusculas);
    salvar(); $('texto').focus();
  }
  function botao(rotulo, k, classe) {
    var b = document.createElement('button');
    b.type = 'button'; b.textContent = rotulo; b.className = 'tecla ' + (classe || '');
    b.setAttribute('aria-label', rotulo);
    b.onclick = function () { if (!prefs.permanenciaMs) tecla(k); };
    b.onmouseenter = b.ontouchstart = function () {
      if (!prefs.permanenciaMs) return;
      clearTimeout(timer); timer = setTimeout(function () { tecla(k); }, prefs.permanenciaMs);
    };
    b.onmouseleave = b.ontouchend = function () { clearTimeout(timer); };
    return b;
  }
  function desenhar() {
    var area = $('teclado'); area.innerHTML = '';
    T.FILEIRAS.forEach(function (fileira) {
      var div = document.createElement('div'); div.className = 'fileira';
      div.style.gap = prefs.espacamento + 'px';
      fileira.forEach(function (k) { div.appendChild(botao(maiusculas ? k.toUpperCase() : k, k)); });
      area.appendChild(div);
    });
    var div = document.createElement('div'); div.className = 'fileira';
    div.style.gap = prefs.espacamento + 'px';
    div.appendChild(botao(maiusculas ? 'ABC ligado' : 'abc → ABC', 'maiusculas', 'larga'));
    div.appendChild(botao('espaço', 'espaco', 'espaco'));
    div.appendChild(botao('⌫ apagar', 'apagar', 'larga'));
    div.appendChild(botao('apagar palavra', 'apagar-palavra', 'larga'));
    div.appendChild(botao('enter', 'enter', 'larga'));
    area.appendChild(div);
  }
  $('fonte').oninput = function () { prefs.fonte = +$('fonte').value; aplicarPrefs(); salvar(); };
  $('espacamento').oninput = function () { prefs.espacamento = +$('espacamento').value; aplicarPrefs(); desenhar(); salvar(); };
  $('permanencia').onchange = function () { prefs.permanenciaMs = +$('permanencia').value; salvar();
    aviso(prefs.permanenciaMs ? 'Permanência ligada: segure o olhar/cursor na tecla.' : 'Toque direto ligado.'); };
  $('contraste').onchange = function () { prefs.contraste = $('contraste').checked; aplicarPrefs(); salvar(); };
  $('texto').oninput = salvar;
  $('copiar').onclick = function () {
    $('texto').select();
    if (navigator.clipboard) navigator.clipboard.writeText($('texto').value).then(function () { aviso('Copiado.'); });
    else { document.execCommand('copy'); aviso('Copiado.'); }
  };
  $('falar').onclick = function () {
    if (!('speechSynthesis' in window)) return aviso('Este navegador não tem voz local.');
    speechSynthesis.cancel();
    var u = new SpeechSynthesisUtterance($('texto').value || 'nada escrito ainda');
    u.lang = 'pt-BR'; speechSynthesis.speak(u);
  };
  $('baixar').onclick = function () {
    var a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([$('texto').value], { type: 'text/plain;charset=utf-8' }));
    a.download = 'sistemak-texto.txt'; a.click();
    setTimeout(function () { URL.revokeObjectURL(a.href); }, 2000);
  };
  $('limpar').onclick = function () { if (confirm('Limpar o texto?')) { $('texto').value = ''; salvar(); } };
  $('texto').value = prefs.texto;
  aplicarPrefs(); desenhar();
})();
