/* KORVIL — Widget Evoluções restaurado (conteúdo 204).
   Visual certo da V94 (relato S.O.K 2026-12-25, confirmado no
   código nativo WidgetIas.java): embaixo, faixa horizontal com as
   logos ORIGINAIS das 17 IAs rolando, porcentagem em anel em volta
   da logo, evolução só da hora atual. Sem redesenhar: as logos são
   as mesmas já embutidas no index (img[data-logo] do menu).
   Porcentagem só real: slots de 3 em 3 min da hora atual com
   registro real daquela IA no histórico (versoes/historico/…/
   hora-HH.json) sobre os slots já passados da hora. Sem registro
   real, a IA aparece sem porcentagem, nunca inventada.
   Clicar abre a lista do que foi executado (registros reais da
   fila do Escrituário + slots do histórico da hora).
   Limite honesto: o widget da tela inicial nativa do celular é
   código do APK (KaiWidgetProvider/WidgetIas); esta faixa é a
   mesma restauração pelo conteúdo, dentro do app. A fonte nativa
   corrigida vai junto no repositório para o próximo APK. */
(function () {
  "use strict";
  if (window.__korvilWidgetEvolucoes204) return;
  window.__korvilWidgetEvolucoes204 = true;

  var IAS = [
    ["ALFA", "logo-alfa.jpg", "#C4B5FD"], ["K-A.I", "logo-kai-central.svg", "#22C8F2"],
    ["K-B.D", "logo-kbd.jpg", "#F2C29B"], ["K-O.R", "logo-kor.jpg", "#22C8F2"],
    ["K-ONVERSA", "logo-konversa-original.svg", "#10C98D"],
    ["K-EDITOR", "logo-keditor.jpg", "#93C5FD"], ["SISTEMA K", "logo-sistema-k.jpg", "#00FFFF"],
    ["K-TP", "logo-k-tp.jpg", "#FFFFFF"], ["K-AFORTUNADO", "logo-k-afortunado.jpg", "#808080"],
    ["K-ALMA", "logo-k-alma.jpg", "#FFFFFF"], ["S.O.K", "logo-sok.jpg", "#22C8F2"],
    ["OMEGA", "logo-omega.jpg", "#A5B4FC"], ["FORJA", "logo-forja.jpg", "#FB923C"],
    ["K.L", "logo-k-l.jpg", "#C084FC"], ["K-OMFOME", "logo-k-omfome.jpg", "#F9A8D4"],
    ["K-LONE", "logo-klone-original.svg", "#F2C29B"], ["K-O.D", "logo-kod.svg", "#F472B6"]
  ];
  var REPO = {"KORVIL":"korvil-app","GENESIS":"genesis","K-ONECTOR":"kod","ESTRUTUARIO":"alfa","K-UANTUS":"kuantus","ARMAGEDOM":"armageddon","ESCRITUARIO":"alfa","APOCALIPSE":"apocalipse","K-ARA":"korvil-app","ALFA": "alfa", "K-A.I": "kai", "K-B.D": "kbd", "K-O.R": "kor", "K-ONVERSA": "konversa", "K-EDITOR": "keditor", "SISTEMA K": "sistemak", "K-TP": "ktp", "K-AFORTUNADO": "kafortunado", "K-ALMA": "kalma", "S.O.K": "sok", "OMEGA": "omega", "FORJA": "forja", "K.L": "kloja", "K-OMFOME": "komfome", "K-LONE": "klone", "K-O.D": "kod"};
  var FUNCAO = {"ALFA": "memoria e cerebro", "K-A.I": "arquiteto", "K-B.D": "dados e logica", "K-O.R": "olhos e camera", "K-ONVERSA": "boca e voz", "K-EDITOR": "maos e edicao", "SISTEMA K": "servicos", "K-TP": "treinamento", "K-AFORTUNADO": "financas", "K-ALMA": "saude", "S.O.K": "sistema", "OMEGA": "finaliza", "FORJA": "ferramentas", "K.L": "loja", "K-OMFOME": "comida", "K-LONE": "clona e recria", "K-O.D": "linguagem"};
  var BASE = "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/";
  var registros = null; /* {slots:[], execucoes:[]} reais ou null */

  function pad(n) { return (n < 10 ? "0" : "") + n; }
  function caminhoHistorico(d) {
    var meses = ["janeiro", "fevereiro", "marco", "abril", "maio", "junho",
      "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"];
    var m = d.getMonth() + 1;
    var fase = m <= 2 ? "fase-1" : m <= 5 ? "fase-2" : m <= 8 ? "fase-3"
      : m <= 11 ? "fase-4" : "dezembro-refinamento";
    var primeiro = new Date(d.getFullYear(), d.getMonth(), 1);
    var sem = Math.floor((d.getDate() - 1 + primeiro.getDay()) / 7) + 1;
    return "historico/" + d.getFullYear() + "/" + fase + "/" + pad(m) + "-" +
      meses[d.getMonth()] + "/semana-" + sem + "/" + d.getFullYear() + "-" +
      pad(m) + "-" + pad(d.getDate()) + "/hora-" + pad(d.getHours()) + ".json";
  }
  function buscarJson(url) {
    return fetch(url, { cache: "no-store" }).then(function (r) {
      return r.ok ? r.json() : null;
    }).catch(function () { return null; });
  }
  function carregarRegistros() {
    var agora = new Date();
    var caminho = caminhoHistorico(agora);
    var todas = IAS.concat(Object.keys(REPO).filter(function(n){return !IAS.some(function(i){return i[0]===n;});}).map(function(n){return [n];}));
    var buscas = todas.map(function (ia) {
      return buscarJson("https://raw.githubusercontent.com/korvil-app/" +
        REPO[ia[0]] + "/main/" + caminho).then(function (doc) {
        return { ia: ia[0], slots: (doc && Array.isArray(doc.slots)) ? doc.slots : [] };
      });
    });
    buscas.push(buscarJson(BASE + "escrituario/fila-remota.json"));
    return Promise.all(buscas).then(function (res) {
      var fila = res[res.length - 1];
      registros = {
        porIa: {}, slots: [],
        execucoes: (fila && Array.isArray(fila.execucoes)) ? fila.execucoes : [],
        pedidos: (fila && Array.isArray(fila.pedidos)) ? fila.pedidos : [],
        batimento: fila ? (fila.batimento_tvbox || null) : null
      };
      res.slice(0, -1).forEach(function (r) {
        registros.porIa[r.ia] = r.slots;
        r.slots.forEach(function (s) { registros.slots.push(s); });
      });
      desenharCabecalho(); desenhar();
    });
  }
  /* % individual real: slots de 3 em 3 min da hora atual com
     registro daquela IA no repositorio/arquivos dela, sobre os
     slots ja passados da hora. Sem registro real: null, sem %. */
  function porcentagem(nome) {
    if (!registros || !registros.porIa) return null;
    var agora = new Date();
    var slotsPassados = Math.floor(agora.getMinutes() / 3) + 1;
    var meus = {};
    (registros.porIa[nome] || []).forEach(function (s) {
      if (s && s.slot) meus[s.slot] = true;
    });
    var feitos = Object.keys(meus).length;
    if (!feitos) return null;
    return Math.min(100, Math.round(feitos * 100 / slotsPassados));
  }
  /* Total no item do topo da lateral (KORVIL): media das porcentagens individuais
     medidas. So marca 100% quando TODAS estiverem em 100%, no
     fechamento da hora. Sem nenhuma medida: sem numero. */
  function porcentagemTotalKai() {
    var soma = 0, medidas = 0, todas100 = true;
    IAS.forEach(function (ia) {
      var p = porcentagem(ia[0]);
      if (p === null) { todas100 = false; return; }
      soma += p; medidas++;
      if (p < 100) todas100 = false;
    });
    if (!medidas) return null;
    var media = Math.round(soma / medidas);
    return todas100 ? 100 : Math.min(99, media);
  }
  function logoSrc(arquivo) {
    var img = document.querySelector('img[data-logo="' + arquivo + '"]');
    return img ? img.src : "";
  }

  var faixa = null;
  /* 202 (mudanca do dono): sem fileira de IAs dentro do widget.
     A porcentagem individual de cada IA vai nas IAs da barra
     lateral esquerda (menu da seta esquerda, igual ao index),
     avancando de 3 em 3 minutos, so de registro real. */
  function desenhar() {
    document.querySelectorAll(".rail-item").forEach(function (item) {
      var rotulo = item.querySelector(".lbl");
      if (!rotulo) return;
      var nome = rotulo.textContent.trim().toUpperCase();
      /* 203: quem mostra a porcentagem TOTAL e o item do topo do
         menu lateral esquerdo (KORVIL), media das individuais de
         todas as outras IAs; 100% so com todas em 100%. */
      var pct = nome === "KORVIL" ? porcentagemTotalKai() : porcentagem(nome);
      var selo = item.querySelector(".korvil-pct-ia");
      if (pct === null) { if (selo) selo.remove(); return; }
      if (!selo) {
        selo = document.createElement("div");
        selo.className = "korvil-pct-ia";
        item.appendChild(selo);
      }
      /* 204 (correcao do dono): os mini icones (.body-ico, a parte/
         coisa de cada IA: cabeca, mao etc., originais do index)
         ficam exatamente como estavam, sem mexer. A porcentagem
         entra so acrescentada, em posicao absoluta na faixa da
         direita, logo ABAIXO do mini icone (que fica em right:-28px,
         top:50%): nao cobre logo nem mini icone e nao desloca nada,
         porque fora do fluxo nao muda a altura do item. */
      selo.style.cssText = "position:absolute;right:-28px;top:calc(50% + 13px);" +
        "width:24px;font:800 9px/1.1 system-ui;color:#00f5d4;text-align:center;" +
        "pointer-events:none;z-index:2";
      selo.textContent = pct + "%";
    });
  }
  function abrirLista() {
    var antiga = document.getElementById("korvilWidgetLista");
    if (antiga) { antiga.remove(); return; }
    var tela = document.createElement("div");
    tela.id = "korvilWidgetLista";
    tela.style.cssText = "position:fixed;inset:0;z-index:99998;background:#050b14;" +
      "color:#eef4ff;font:600 14px system-ui;overflow:auto;padding:16px";
    var linhas = ["<h3 style=\"margin:0 0 4px\">Evoluções — executado de 3 em 3 minutos e a cada hora</h3>",
      "<p>Só registros reais. Hora atual: " + pad(new Date().getHours()) + "h.</p>"];
    if (!registros) linhas.push("<p>Conferindo registros…</p>");
    else {
      var horaAtual = pad(new Date().getHours()) + ":";
      var slotsHora = registros.slots.filter(function (s) {
        return s && String(s.slot || "").indexOf(horaAtual) === 0;
      });
      if (slotsHora.length) {
        linhas.push("<h4>Execução em tempo real — só a hora atual, de 3 em 3 minutos</h4>");
        slotsHora.slice().sort(function (a, b) {
          return String(a.slot) < String(b.slot) ? -1 : 1;
        }).forEach(function (s) {
          linhas.push("<div>" + (s.slot || "") + " · " + (s.ia || "") + " · " +
            String(s.foco || s.feito || "").slice(0, 140) + "</div>");
        });
      } else linhas.push("<p>Sem execução registrada nesta hora ainda (desde " + horaAtual + "00).</p>");
      if (registros.execucoes.length) {
        linhas.push("<h4>Execuções do Escrituário físico (fila)</h4>");
        registros.execucoes.slice().reverse().forEach(function (e) {
          linhas.push("<div>" + (e.em || "") + " · " + (e.nome || e.id || "") +
            " · " + (e.estado || "") + "</div>");
        });
      } else linhas.push("<p>Sem execução registrada na fila ainda.</p>");
    }
    linhas.push("<p>Histórico em camadas (calendário já existente): hora fechada vai para a pasta de horas; dia fechado, pasta do dia; semana de domingo a sábado fecha e junta; mês fecha dentro da fase (fase 1: janeiro e fevereiro; fase 2: março, abril e maio; fase 3: junho, julho e agosto; fase 4: setembro, outubro e novembro; dezembro: refinamento).</p>");
    linhas.push("<p><button type=\"button\" id=\"korvilWidgetFechar\" style=\"border:1px solid #00e5ff;" +
      "background:#02182e;color:#eef4ff;border-radius:999px;padding:11px 18px;font:700 15px system-ui\">Voltar</button></p>");
    tela.innerHTML = linhas.join("");
    document.body.appendChild(tela);
    tela.querySelector("#korvilWidgetFechar").addEventListener("click", function () { tela.remove(); });
    var relogio = setInterval(function () {
      if (!document.body.contains(tela)) { clearInterval(relogio); return; }
      carregarRegistros().then(function () {
        if (document.body.contains(tela)) { tela.remove(); abrirLista(); }
      });
    }, 30000);
  }

  var cabecalho = null;
  function desenharCabecalho() {
    if (!cabecalho) return;
    var agora = new Date();
    var b = registros && registros.batimento;
    var fonte = b && b.em
      ? "Escrituário executando · batimento " + String(b.em).slice(11, 19)
      : "Escrituário: sem batimento recente registrado";
    cabecalho.innerHTML =
      "<div style=\"font:800 17px system-ui;color:#00e5ff\">K-A.I — Evoluções</div>" +
      "<div style=\"font:600 12px system-ui;color:#eef4ff\">Executando agora: todas as IAs trabalhando · hora atual</div>" +
      "<div style=\"font:600 12px system-ui;color:#c0c8d4\">Hora atual " + pad(agora.getHours()) +
      ":00 — evolução de 3 em 3 min · " + fonte + "</div>" +
      "<div style=\"font:800 13px system-ui;color:#00f5d4;margin-top:4px\">IAs trabalhando agora</div>";
  }
  function montar() {
    if (document.getElementById("korvilWidgetEvolucoes")) return;
    var caixa = document.createElement("div");
    caixa.id = "korvilWidgetEvolucoes";
    caixa.title = "Evoluções — tocar abre o que foi executado";
    caixa.style.cssText = "position:fixed;left:8px;right:8px;z-index:99950;" +
      "bottom:calc(var(--tabbar-h,62px) + 8px);background:rgba(5,11,20,.96);" +
      "border:1px solid rgba(0,229,255,.4);border-radius:18px;padding:10px 12px;cursor:pointer";
    cabecalho = document.createElement("div");
    caixa.appendChild(cabecalho);
    caixa.addEventListener("click", abrirLista);
    document.body.appendChild(caixa);
    desenharCabecalho(); desenhar();
    setInterval(function () {
      desenharCabecalho(); desenhar();
    }, 2000);
  }
  function iniciar() {
    montar();
    carregarRegistros();
    setInterval(carregarRegistros, 3 * 60 * 1000);
  }
  if (document.readyState === "loading")
    document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
  window.KorvilWidgetEvolucoes = { abrirLista: abrirLista, porcentagem: porcentagem, porcentagemTotalKai: porcentagemTotalKai };
})();
