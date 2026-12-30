/* KORVIL — Widget Evoluções restaurado (conteúdo 199).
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
  if (window.__korvilWidgetEvolucoes199) return;
  window.__korvilWidgetEvolucoes199 = true;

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
    return Promise.all([
      buscarJson(BASE + caminhoHistorico(agora)),
      buscarJson(BASE + "escrituario/fila-remota.json")
    ]).then(function (res) {
      registros = {
        slots: (res[0] && Array.isArray(res[0].slots)) ? res[0].slots : [],
        execucoes: (res[1] && Array.isArray(res[1].execucoes)) ? res[1].execucoes : [],
        pedidos: (res[1] && Array.isArray(res[1].pedidos)) ? res[1].pedidos : []
      };
      desenhar();
    });
  }
  /* % real da hora atual; null = sem dado real, sem porcentagem. */
  function porcentagem(nome) {
    if (!registros) return null;
    var agora = new Date();
    var slotsPassados = Math.floor(agora.getMinutes() / 3) + 1;
    var meus = {};
    registros.slots.forEach(function (s) {
      if (s && s.ia === nome && s.slot) meus[s.slot] = true;
    });
    var feitos = Object.keys(meus).length;
    if (!feitos) return null;
    return Math.min(100, Math.round(feitos * 100 / slotsPassados));
  }
  function logoSrc(arquivo) {
    var img = document.querySelector('img[data-logo="' + arquivo + '"]');
    return img ? img.src : "";
  }

  var faixa = null;
  function desenhar() {
    if (!faixa) return;
    faixa.innerHTML = IAS.map(function (ia) {
      var pct = porcentagem(ia[0]);
      var src = logoSrc(ia[1]);
      var anel = pct === null ? "#1B2A3A"
        : "conic-gradient(" + ia[2] + " " + (pct * 3.6) + "deg,#1B2A3A 0deg)";
      return "<div style=\"flex:0 0 auto;text-align:center;width:64px\">" +
        "<div style=\"width:52px;height:52px;margin:0 auto;border-radius:50%;padding:4px;background:" + anel + "\">" +
        (src ? "<img src=\"" + src + "\" alt=\"Logo original " + ia[0] +
          "\" style=\"width:100%;height:100%;border-radius:50%;object-fit:cover;display:block\">" : "") +
        "</div><div style=\"font:700 10px system-ui;color:#eef4ff\">" + ia[0] +
        (pct === null ? "" : " " + pct + "%") + "</div></div>";
    }).join("");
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
      if (registros.slots.length) {
        linhas.push("<h4>Slots da hora atual (histórico)</h4>");
        registros.slots.slice().sort(function (a, b) {
          return String(a.slot) < String(b.slot) ? -1 : 1;
        }).forEach(function (s) {
          linhas.push("<div>" + (s.slot || "") + " · " + (s.ia || "") + " · " +
            String(s.foco || s.feito || "").slice(0, 140) + "</div>");
        });
      } else linhas.push("<p>Sem slot registrado nesta hora ainda.</p>");
      if (registros.execucoes.length) {
        linhas.push("<h4>Execuções do Escrituário físico (fila)</h4>");
        registros.execucoes.slice().reverse().forEach(function (e) {
          linhas.push("<div>" + (e.em || "") + " · " + (e.nome || e.id || "") +
            " · " + (e.estado || "") + "</div>");
        });
      } else linhas.push("<p>Sem execução registrada na fila ainda.</p>");
    }
    linhas.push("<p><button type=\"button\" id=\"korvilWidgetFechar\" style=\"border:1px solid #00e5ff;" +
      "background:#02182e;color:#eef4ff;border-radius:999px;padding:11px 18px;font:700 15px system-ui\">Voltar</button></p>");
    tela.innerHTML = linhas.join("");
    document.body.appendChild(tela);
    tela.querySelector("#korvilWidgetFechar").addEventListener("click", function () { tela.remove(); });
  }

  function montar() {
    if (document.getElementById("korvilWidgetEvolucoes")) return;
    var caixa = document.createElement("div");
    caixa.id = "korvilWidgetEvolucoes";
    caixa.title = "Evoluções — tocar abre o que foi executado";
    caixa.style.cssText = "position:fixed;left:8px;right:8px;z-index:99950;" +
      "bottom:calc(var(--tabbar-h,62px) + 8px);background:rgba(2,24,46,.94);" +
      "border:1px solid #762ed0;border-radius:14px;padding:6px 4px;cursor:pointer";
    faixa = document.createElement("div");
    faixa.style.cssText = "display:flex;gap:6px;overflow-x:auto;scrollbar-width:none";
    caixa.appendChild(faixa);
    caixa.addEventListener("click", abrirLista);
    document.body.appendChild(caixa);
    desenhar();
    /* Rolando na horizontal sozinha, como na V94. */
    setInterval(function () {
      if (!faixa || faixa.scrollWidth <= faixa.clientWidth) return;
      faixa.scrollLeft += 70;
      if (faixa.scrollLeft + faixa.clientWidth >= faixa.scrollWidth - 4)
        faixa.scrollLeft = 0;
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
  window.KorvilWidgetEvolucoes = { abrirLista: abrirLista, porcentagem: porcentagem };
})();
