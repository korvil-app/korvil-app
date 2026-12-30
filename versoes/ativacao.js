/* KORVIL — ativação real no aparelho.
   Desenho do dono: nada de configurar manualmente em telas de
   configurações. Ao abrir/atualizar, se houver permissão nova faltando,
   o KORVIL avisa na tela e manda notificação chamando para ativar.
   Um toque em "Ativar tudo" pede as permissões em sequência pelas APIs
   reais do aparelho (o próprio celular/navegador pergunta a ele).
   O que já foi permitido nunca é pedido de novo (acesso direto); só
   pede o que falta quando surge configuração nova. Notificação não
   repete toda hora: só quando aparece permissão nova.
   Limite honesto: sobreposição, acessibilidade e tiles são do Android
   nativo; a web não ativa isso sozinha. Nesses casos o botão abre
   direto na tela certa do Android (intent) ou chama a ponte do
   aplicativo instalado, sem fingir que ativou.

   Registro digital (desenho do dono): cada ativação gera uma
   impressão (hash) do conjunto permitido + aparelho + data, como uma
   chave fotografada/linkada, móvel e própria de cada pessoa. Não há segredo nenhum dentro — é só a
   impressão, então não fica sensível nem copiada errada: qualquer
   cópia confere pelo hash. Cada registro novo aponta para a impressão
   anterior (corrente), linkando com as ativações já permitidas. A
   impressão fica guardada no aparelho e entra no mapa do acesso
   direto/connect (mapaParaConnect). Trocando de versão ou de celular,
   a assinatura antiga é reconhecida (reconhecerRegistro), linkada às
   ativações já permitidas, e só se pede o que falta de verdade no
   aparelho novo — a assinatura reconhece, quem concede continua sendo
   o dono no pedido do celular. */
(function () {
  "use strict";
  if (window.__korvilAtivacao) return;

  var BASE = (function () {
    try {
      var src = document.currentScript && document.currentScript.src;
      if (src) return src.replace(/ativacao\.js.*$/, "");
    } catch (e) {}
    return "";
  })();
  var CH = "korvil:ativacao:v1";
  var CH_NOTIF = "korvil:ativacao:notificado";
  var CH_ADIADO = "korvil:ativacao:adiado";
  var CH_REGISTRO = "korvil:registro-digital:v1";
  var CH_APARELHO = "korvil:registro-digital:aparelho";

  function ler() { try { return JSON.parse(localStorage.getItem(CH) || "{}"); } catch (e) { return {}; } }
  function gravar(v) { try { localStorage.setItem(CH, JSON.stringify(v)); } catch (e) {} }
  function registrar(id, estado) {
    var f = ler(); f[id] = { estado: estado, quando: new Date().toISOString() }; gravar(f);
  }

  /* --- Registro digital: impressão linkada, sem segredo --- */

  function hashTexto(texto) {
    if (window.crypto && crypto.subtle && crypto.subtle.digest && window.TextEncoder) {
      return crypto.subtle.digest("SHA-256", new TextEncoder().encode(texto)).then(function (buf) {
        return Array.prototype.map.call(new Uint8Array(buf), function (b) {
          return ("0" + b.toString(16)).slice(-2);
        }).join("");
      });
    }
    /* Reserva sem crypto.subtle (contexto não seguro): cyrb53 duplo.
       Continua sendo só impressão de conferência, sem segredo. */
    function cyrb(str, seed) {
      var h1 = 0xdeadbeef ^ seed, h2 = 0x41c6ce57 ^ seed;
      for (var i = 0; i < str.length; i++) {
        var ch = str.charCodeAt(i);
        h1 = Math.imul(h1 ^ ch, 2654435761);
        h2 = Math.imul(h2 ^ ch, 1597334677);
      }
      h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
      h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
      return (h2 >>> 0).toString(16).padStart(8, "0") + (h1 >>> 0).toString(16).padStart(8, "0");
    }
    return Promise.resolve(cyrb(texto, 1) + cyrb(texto, 2) + cyrb(texto, 3) + cyrb(texto, 4));
  }

  function aparelho() {
    var id = null;
    try { id = localStorage.getItem(CH_APARELHO); } catch (e) {}
    if (!id) {
      id = "ap-" + Math.random().toString(36).slice(2, 10) + Date.now().toString(36);
      try { localStorage.setItem(CH_APARELHO, id); } catch (e) {}
    }
    /* Rótulo do aparelho só como impressão curta, nunca o texto cru. */
    var cru = (navigator.platform || "") + "|" + (navigator.userAgent || "");
    return hashTexto(cru).then(function (h) { return { id: id, rotulo: h.slice(0, 16) }; });
  }

  function lerRegistros() {
    try {
      var v = JSON.parse(localStorage.getItem(CH_REGISTRO) || "[]");
      return Array.isArray(v) ? v : [];
    } catch (e) { return []; }
  }
  function gravarRegistros(lista) {
    try { localStorage.setItem(CH_REGISTRO, JSON.stringify(lista.slice(-50))); } catch (e) {}
  }

  function textoCanonico(r) {
    return "KORVIL-REGISTRO-v1" +
      "|aparelho=" + r.aparelho.id + ":" + r.aparelho.rotulo +
      "|permitidas=" + r.permitidas.map(function (p) { return p.id + "@" + p.quando; }).sort().join(",") +
      "|anterior=" + (r.anterior || "-") +
      "|geradoEm=" + r.geradoEm;
  }

  /* Gera (ou reaproveita) a impressão do conjunto permitido atual.
     Mesmo conjunto + mesmo aparelho = mesma impressão, sem duplicar. */
  function gerarRegistro() {
    var guardado = ler();
    var permitidas = Object.keys(guardado)
      .filter(function (id) { return guardado[id] && guardado[id].estado === "aceita"; })
      .sort()
      .map(function (id) { return { id: id, quando: guardado[id].quando || "" }; });
    if (!permitidas.length) return Promise.resolve(null);
    var lista = lerRegistros();
    var ultimo = lista[lista.length - 1] || null;
    var conjunto = permitidas.map(function (p) { return p.id; }).join(",");
    if (ultimo && ultimo.permitidas.map(function (p) { return p.id; }).sort().join(",") === conjunto) {
      return Promise.resolve(ultimo);
    }
    return aparelho().then(function (ap) {
      var r = {
        tipo: "registro-digital-ativacao", versao: 1,
        aparelho: ap, permitidas: permitidas,
        anterior: ultimo ? ultimo.impressao : null,
        geradoEm: new Date().toISOString(), impressao: null
      };
      return hashTexto(textoCanonico(r)).then(function (h) {
        r.impressao = h;
        lista.push(r); gravarRegistros(lista);
        return r;
      });
    });
  }

  /* Mapa sem segredo para o acesso direto/connect: só impressões,
     ids permitidos e datas. Nada sensível, nada para copiar errado. */
  function mapaParaConnect() {
    var lista = lerRegistros();
    return {
      modulo: "registro digital de ativação",
      limite: "impressão reconhece e linka; quem concede permissão é o dono, no pedido do aparelho",
      atual: lista.length ? lista[lista.length - 1].impressao : null,
      registros: lista.map(function (r) {
        return { impressao: r.impressao, anterior: r.anterior,
          aparelho: r.aparelho, geradoEm: r.geradoEm,
          permitidas: r.permitidas.map(function (p) { return p.id; }) };
      })
    };
  }

  /* Troca de versão/celular: confere a assinatura antiga pelo hash,
     linka na corrente deste aparelho e devolve só o que falta pedir
     de verdade aqui. Assinatura adulterada não é reconhecida. */
  function reconhecerRegistro(r) {
    if (!r || r.tipo !== "registro-digital-ativacao" || !r.impressao ||
        !r.aparelho || !Array.isArray(r.permitidas)) {
      return Promise.resolve({ reconhecido: false, motivo: "formato não reconhecido" });
    }
    return hashTexto(textoCanonico(r)).then(function (h) {
      if (h !== r.impressao) return { reconhecido: false, motivo: "impressão não confere" };
      var lista = lerRegistros();
      var jaLinkado = lista.some(function (x) { return x.impressao === r.impressao; });
      if (!jaLinkado) { lista.push(r); gravarRegistros(lista); }
      return verificar().then(function (v) {
        var faltandoIds = v.faltando.map(function (p) { return p.id; });
        return {
          reconhecido: true, impressao: r.impressao, jaLinkado: jaLinkado,
          jaPermitidas: r.permitidas.map(function (p) { return p.id; }),
          /* Só pede o que falta de verdade neste aparelho. */
          pedirAqui: faltandoIds,
          jaAtivasAqui: v.aceitas.map(function (p) { return p.id; })
        };
      });
    });
  }

  function pararTracks(s) { try { s.getTracks().forEach(function (t) { t.stop(); }); } catch (e) {} }

  var PERMISSOES = [
    { id: "notificacoes", nome: "Notificações (ARMAGEDOM avisa você)",
      consulta: "notifications",
      estadoReal: function () {
        if (!("Notification" in window)) return Promise.resolve("indisponivel");
        return Promise.resolve(Notification.permission === "granted" ? "aceita"
          : Notification.permission === "denied" ? "negada" : "falta");
      },
      pedir: function () {
        if (!("Notification" in window)) return Promise.reject(new Error("sem notificações neste aparelho"));
        return Notification.requestPermission().then(function (p) {
          if (p !== "granted") throw new Error(p);
        });
      } },
    { id: "microfone", nome: "Microfone — K-LONE ouve você",
      consulta: "microphone",
      pedir: function () {
        if (!navigator.mediaDevices) return Promise.reject(new Error('sem microfone neste contexto'));
        return navigator.mediaDevices.getUserMedia({ audio: true }).then(pararTracks);
      } },
    { id: "camera", nome: "Câmera — olhos do K-O.R",
      consulta: "camera",
      pedir: function () {
        if (!navigator.mediaDevices) return Promise.reject(new Error('sem câmera neste contexto'));
        return navigator.mediaDevices.getUserMedia({ video: true }).then(pararTracks);
      } },
    { id: "localizacao", nome: "Localização — OMEGA",
      consulta: "geolocation",
      pedir: function () {
        return new Promise(function (res, rej) {
          if (!navigator.geolocation) return rej(new Error("sem localização"));
          navigator.geolocation.getCurrentPosition(function () { res(); }, rej, { timeout: 15000 });
        });
      } }
  ];

  /* Só Android nativo: a web não ativa sozinha. O botão abre direto na
     tela certa do Android, ou chama a ponte do aplicativo instalado. */
  var NATIVAS = [
    { id: "sobreposicao", nome: "Aparecer sobre outros aplicativos (ícone do Kai e borda neon)",
      intent: "intent:#Intent;action=android.settings.action.MANAGE_OVERLAY_PERMISSION;end" }
  ];

  function estadoDe(p) {
    var guardado = ler()[p.id];
    if (guardado && guardado.estado === "aceita") return Promise.resolve("aceita");
    /* Uma vez so: se ja foi pedido (aceito ou negado), nao volta a
       pedir sozinho nem reabre o pop-up em loop. */
    var real = p.estadoReal ? p.estadoReal()
      : (navigator.permissions && navigator.permissions.query
        ? navigator.permissions.query({ name: p.consulta }).then(function (r) {
            return r.state === "granted" ? "aceita" : r.state === "denied" ? "negada" : "falta";
          }).catch(function () { return "falta"; })
        : Promise.resolve("falta"));
    return real.then(function (e) {
      if (e === "aceita") { registrar(p.id, "aceita"); return e; }
      if (guardado) return guardado.estado === "negada" ? "negada" : "aceita";
      if (e === "negada") registrar(p.id, "negada");
      return e;
    });
  }

  function verificar() {
    return Promise.all(PERMISSOES.map(function (p) {
      return estadoDe(p).then(function (e) { return { permissao: p, estado: e }; });
    })).then(function (lista) {
      return {
        faltando: lista.filter(function (x) { return x.estado === "falta"; }).map(function (x) { return x.permissao; }),
        negadas: lista.filter(function (x) { return x.estado === "negada"; }).map(function (x) { return x.permissao; }),
        aceitas: lista.filter(function (x) { return x.estado === "aceita"; }).map(function (x) { return x.permissao; })
      };
    });
  }

  function assinatura(faltando) {
    return faltando.map(function (p) { return p.id; }).sort().join(",");
  }

  function notificar(titulo, corpo) {
    return Promise.resolve(false); /* dono 2026-12-27: sem notificacao/toque automatico */
    if (!("Notification" in window) || Notification.permission !== "granted") return Promise.resolve(false);
    var opcoes = { body: corpo, tag: "korvil-ativacao", renotify: true,
      requireInteraction: true, vibrate: [200, 100, 200],
      icon: BASE + "icon.svg", data: { url: BASE + "index.html?ativar=1" } };
    if ("serviceWorker" in navigator) {
      /* Notificacao do sistema de verdade (PC e celular): pelo service
         worker pronto, que e o caminho que o Android/Windows aceita. */
      return navigator.serviceWorker.ready.then(function (reg) {
        if (reg && reg.showNotification) return reg.showNotification(titulo, opcoes).then(function () { return true; });
        new Notification(titulo, opcoes); return true;
      }).catch(function () {
        try { new Notification(titulo, opcoes); return true; } catch (e) { return false; }
      });
    }
    try { new Notification(titulo, opcoes); return Promise.resolve(true); }
    catch (e) { return Promise.resolve(false); }
  }

  function caixa() {
    var antiga = document.getElementById("korvilAtivacao");
    if (antiga) antiga.remove();
    var d = document.createElement("div");
    d.id = "korvilAtivacao";
    /* Pop-up no meio da tela (pedido do dono), nunca barra embaixo. */
    d.setAttribute("style", "position:fixed;left:50%;top:50%;transform:translate(-50%,-50%);" +
      "width:min(420px,calc(100vw - 24px));max-height:calc(100dvh - 32px);overflow-y:auto;" +
      "z-index:2147483002;background:rgba(3,20,29,.98);border:2px solid #22c8f2;" +
      "border-radius:16px;color:#dffaff;padding:18px;font:15px/1.5 system-ui,sans-serif;" +
      "box-shadow:0 0 0 100vmax rgba(0,0,0,.55),0 12px 40px rgba(0,0,0,.7)");
    document.body.appendChild(d);
    return d;
  }
  function botao(texto, principal, onclick) {
    var b = document.createElement("button");
    b.textContent = texto;
    b.setAttribute("style", "background:" + (principal ? "#0b5a73" : "#07303f") +
      ";color:#dffaff;border:1px solid #22c8f2;border-radius:8px;padding:11px 16px;" +
      "margin:10px 8px 0 0;cursor:pointer;font:15px system-ui,sans-serif" +
      (principal ? ";font-weight:800" : ""));
    b.onclick = onclick;
    return b;
  }

  function mostrarAviso(faltando, negadas) {
    var d = caixa();
    var nomes = faltando.map(function (p) { return "• " + p.nome; }).join("<br>");
    d.innerHTML = "<b style='color:#22c8f2'>KORVIL quer ativar no seu aparelho</b><br>" +
      "Falta ativar:<br>" + nomes + "<br>" +
      "Um toque e o próprio aparelho pede cada permissão para você escolher. " +
      "Sem configurar nada manualmente." +
      (negadas.length ? "<br>Negadas antes no aparelho (só o Android libera de novo): " +
        negadas.map(function (p) { return p.nome; }).join("; ") : "") + "<br>";
    d.appendChild(botao("Ativar tudo", true, function () { ativarTudo(); }));
    d.appendChild(botao("Agora não", false, function () {
      try { localStorage.setItem(CH_ADIADO, assinatura(faltando)); } catch (e) {}
      d.remove();
    }));
  }

  function ativarTudo() {
    var d = caixa();
    d.innerHTML = "<b style='color:#22c8f2'>Ativando…</b><br>O aparelho vai pedir cada permissão. É só aceitar.";
    return verificar().then(function (r) {
      var fila = r.faltando.slice();
      var feitos = [], falhos = [];
      function passo(i) {
        if (i >= fila.length) return fim();
        var p = fila[i];
        d.innerHTML = "<b style='color:#22c8f2'>Ativando " + (i + 1) + " de " + fila.length +
          "</b><br>" + p.nome + "<br> Aceita no pedido do aparelho.";
        return Promise.resolve().then(function () { return p.pedir(); }).then(function () {
          registrar(p.id, "aceita"); feitos.push(p.nome);
        }).catch(function () {
          registrar(p.id, "negada"); falhos.push(p.nome);
        }).then(function () { return passo(i + 1); });
      }
      function fim() {
        try { localStorage.setItem(CH_ADIADO, assinatura(PERMISSOES)); } catch (e) {}
        var html = "<b style='color:#22c8f2'>Ativação terminada</b><br>";
        if (feitos.length) html += "Ativado: " + feitos.join("; ") + ".<br>";
        if (falhos.length) html += "Não ativado: " + falhos.join("; ") +
          ". O aparelho negou; quando quiser, toca em Ativar tudo de novo.<br>";
        if (!feitos.length && !falhos.length) html += "Nada faltando. Tudo já ativado.<br>";
        var android = /android/i.test(navigator.userAgent || "");
        if (android) {
          html += "O que só o Android ativa (a web não ativa sozinha): os botões abaixo " +
            "abrem direto na tela certa do Android para você ligar.<br>";
        }
        d.innerHTML = html;
        if (android) {
          /* Uma vez so: o que ele ja aplicou fica salvo/registrado e
             nao pede de novo. Vale tambem o aceite das telas antigas. */
          try {
            ["korvil:v165:permissoes", "korvil:v162:permissoes"].forEach(function (k) {
              var antigo = JSON.parse(localStorage.getItem(k) || "{}");
              NATIVAS.forEach(function (n) {
                if (antigo[n.id] === "aceita") registrar(n.id, "aceita");
              });
            });
          } catch (e) {}
          NATIVAS.filter(function (n) {
            var g = ler()[n.id]; return !(g && g.estado === "aceita");
          }).forEach(function (n) {
            var b = botao(n.nome, false, function () {
              registrar(n.id, "aceita");
              b.textContent = "Registrado — nao pede de novo";
              b.disabled = true;
              setTimeout(function () { d.remove(); }, 400);
              try {
                if (window.KorvilApp && KorvilApp.pedirPermissao) { KorvilApp.pedirPermissao(n.id); return; }
              } catch (e) {}
              location.href = n.intent;
            });
            d.appendChild(b);
          });
        }
        d.appendChild(botao("Fechar", true, function () { d.remove(); }));
        if (feitos.length) {
          notificar("KORVIL ativado", "Ativado no seu aparelho: " + feitos.join("; ") + ".");
        }
        /* Registro digital da ativação: impressão linkada, sem segredo. */
        return gerarRegistro().then(function (reg) {
          if (reg) {
            var p = document.createElement("div");
            p.textContent = "Registro digital: " + reg.impressao.slice(0, 8) + "…" +
              reg.impressao.slice(-4) + " (linkado às suas ativações)";
            d.insertBefore(p, d.lastChild);
          }
          return { feitos: feitos, falhos: falhos, registro: reg };
        });
      }
      return passo(0);
    });
  }

  function iniciar() {
    /* Correção visual do dono: nada de barra amarela embaixo nem
       autorização de cima (Atualizar agora/Permissões novas/Fechar).
       Permissão só neste pop-up. As barras V162/V164/V165 e o botão
       solto V164 são removidos sempre que tentarem aparecer. */
    var VELHAS = ["v162Barra", "v164Barra", "v165Barra", "v162Perm", "v165Perm", "v164Btn"];
    function limparVelhas() {
      VELHAS.forEach(function (id) {
        var e = document.getElementById(id);
        if (e) e.remove();
      });
    }
    limparVelhas();
    if (window.MutationObserver && document.body) {
      new MutationObserver(limparVelhas).observe(document.body, { childList: true });
    }
    if (window.__korvilV165) {
      window.__korvilV165.mostrarAviso = function () {};
      window.__korvilV165.mostrarPermissoes = function () { ativarTudo(); };
    }
    if (window.__korvilV164) window.__korvilV164.mostrar = function () {};
    if (window.__korvilV162) window.__korvilV162.mostrarPermissoes = function () { ativarTudo(); };

    var forcado = /[?&]ativar=1/.test(location.search);
    /* Mantém a impressão em dia com o conjunto já permitido. */
    gerarRegistro().catch(function () {});
    verificar().then(function (r) {
      if (!r.faltando.length) return;
      var sig = assinatura(r.faltando);
      var adiado = null, notificado = null;
      try {
        adiado = localStorage.getItem(CH_ADIADO);
        notificado = localStorage.getItem(CH_NOTIF);
      } catch (e) {}
      var jaMostrou=false;try{jaMostrou=!!localStorage.getItem("korvil:ativacao:uma-vez");if(!jaMostrou)localStorage.setItem("korvil:ativacao:uma-vez","1");}catch(e){}
      /* dono: caixa de ativacao NUNCA aparece sozinha; fica ativo normal, sem mostrar toda hora */
      /* Notificação só quando surge permissão nova, nunca toda hora.
         Sem permissão de notificação ainda, quem chama é o aviso na
         tela; depois de ativar, a notificação passa a funcionar. */
      var partes = String(notificado || "").split("|");
      var ultimaNotif = parseInt(partes[1], 10) || 0;
      if (forcado && (partes[0] !== sig || Date.now() - ultimaNotif > 24 * 60 * 60 * 1000)) {
        notificar("KORVIL quer ativar no seu aparelho",
          "Falta ativar: " + r.faltando.map(function (p) { return p.nome; }).join("; ") +
          ". Toca para ativar tudo de uma vez.").then(function (enviou) {
          if (enviou) { try { localStorage.setItem(CH_NOTIF, sig + "|" + Date.now()); } catch (e) {} }
        });
      }
    }).catch(function () {});
  }

  window.__korvilAtivacao = { verificar: verificar, ativarTudo: ativarTudo, permissoes: PERMISSOES,
    registroDigital: gerarRegistro, reconhecerRegistro: reconhecerRegistro,
    mapaParaConnect: mapaParaConnect };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
})();

/* KORVIL atualizar por cima (correcao do dono): dentro do aplicativo
   ja instalado o botao do canto esquerdo inferior e so "Atualizar":
   atualiza o conteudo na hora no proprio aplicativo, puxando do
   repositorio, sem abrir setup, sem baixar APK, sem instalar nada.
   So quem ainda nao tem o aplicativo instalado ve "Instalar". */
(function () {
  "use strict";
  if (window.__korvilAtualizarPorCima) return;
  window.__korvilAtualizarPorCima = 1;

  function instalado() {
    try {
      if (window.KorvilApp || window.KorvilTelinha || window.Android) return true;
      if (window.matchMedia && matchMedia("(display-mode: standalone)").matches) return true;
      if (window.matchMedia && matchMedia("(display-mode: fullscreen)").matches) return true;
      if (window.matchMedia && matchMedia("(display-mode: minimal-ui)").matches) return true;
      if (navigator.standalone) return true;
      if (document.referrer && document.referrer.indexOf("android-app://") === 0) return true;
    } catch (e) {}
    return false;
  }
  if (!instalado()) return; /* nao instalado: botao segue "Instalar" */

  function rotular() {
    var b = document.getElementById("korvilInstalarAtualizar");
    if (!b) return;
    if (b.textContent !== "ATUALIZAR") b.textContent = "ATUALIZAR";
    b.title = "Atualizar por cima, direto neste aplicativo";
  }

  function atualizarAgora(btn) {
    if (btn) { btn.textContent = "ATUALIZANDO…"; btn.disabled = true; }
    var passos = [];
    try {
      if ("serviceWorker" in navigator) {
        passos.push(navigator.serviceWorker.getRegistrations().then(function (regs) {
          return Promise.all(regs.map(function (r) { return r.update().catch(function () {}); }));
        }).catch(function () {}));
      }
      if (window.caches && caches.keys) {
        passos.push(caches.keys().then(function (ks) {
          return Promise.all(ks.map(function (k) { return caches.delete(k); }));
        }).catch(function () {}));
      }
    } catch (e) {}
    Promise.all(passos).then(function () {
      var u = new URL(location.href);
      u.searchParams.set("atualizado", String(Date.now()));
      location.replace(u.toString()); /* rede-primeiro: puxa do repositorio */
    });
  }

  /* Captura antes de qualquer manipulador antigo: nenhum caminho do
     botao, ja instalado, cai no setup nem no download do APK. */
  document.addEventListener("click", function (e) {
    var btn = e.target && e.target.closest ? e.target.closest("#korvilInstalarAtualizar") : null;
    if (!btn) return;
    e.preventDefault();
    e.stopPropagation();
    e.stopImmediatePropagation();
    atualizarAgora(btn);
  }, true);

  function iniciar() {
    rotular();
    /* Scripts antigos tentam renomear para "INSTALAR APP": desfaz. */
    try {
      new MutationObserver(rotular).observe(document.body,
        { childList: true, subtree: true, characterData: true });
    } catch (e) {}
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
})();

/* KORVIL V166 sem travas de cache (correcao do dono): para todo mundo,
   todo lugar. Service worker novo assume na hora, caches antigos
   apagados, conteudo rede-primeiro com carimbo, versao exibida e a
   atual. Nada de ficar preso na versao antiga e baguncada. */
(function () {
  "use strict";
  if (window.__korvilSemTravaCache) return;
  window.__korvilSemTravaCache = 1;
  var VERSAO_ATUAL = "V168";

  function rotuloVersao() {
    try {
      var ver = document.querySelector("#cloneVerWrap .ver");
      if (ver && ver.textContent !== VERSAO_ATUAL) ver.textContent = VERSAO_ATUAL;
    } catch (e) {}
  }

  function limparCachesAntigos() {
    if (!window.caches || !caches.keys) return Promise.resolve();
    return caches.keys().then(function (ks) {
      return Promise.all(ks.filter(function (k) { return k !== "korvil-pwa-v166"; })
        .map(function (k) { return caches.delete(k); }));
    }).catch(function () {});
  }

  function assumirServiceWorkerNovo() {
    if (!("serviceWorker" in navigator)) return;
    /* Quando o SW novo assume, recarrega uma vez ja no conteudo novo. */
    var recarregou = false;
    try { recarregou = sessionStorage.getItem("korvil:sw-v166") === "1"; } catch (e) {}
    navigator.serviceWorker.addEventListener("controllerchange", function () {
      if (recarregou) return;
      try { sessionStorage.setItem("korvil:sw-v166", "1"); } catch (e) {}
      var u = new URL(location.href);
      u.searchParams.set("atualizado", String(Date.now()));
      location.replace(u.toString());
    });
    var base = location.pathname.indexOf("/app/") >= 0 ? "../sw.js" : "./sw.js";
    navigator.serviceWorker.register(base, { updateViaCache: "none" })
      .then(function (reg) {
        if (reg.waiting) reg.waiting.postMessage("korvil:assumir-agora");
        reg.addEventListener("updatefound", function () {
          var novo = reg.installing;
          if (!novo) return;
          novo.addEventListener("statechange", function () {
            if (novo.state === "installed" && navigator.serviceWorker.controller)
              novo.postMessage("korvil:assumir-agora");
          });
        });
        return reg.update();
      }).catch(function () {});
  }

  function iniciar() {
    rotuloVersao();
    try {
      new MutationObserver(rotuloVersao).observe(document.body,
        { childList: true, subtree: true, characterData: true });
    } catch (e) {}
    limparCachesAntigos();
    assumirServiceWorkerNovo();
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
})();

/* KORVIL — voz por nome no chat do Kai, igual Alexa (2026-12-26):
   falar o nome de qualquer uma das 26 IAs, direto sem sinal, bipa e
   sinaliza que ativou ("estou te ouvindo"); só o nome aguarda ele
   continuar o comando; nome + comando manda pro chat do Kai executar
   ao mesmo tempo em que responde. Nome comum pelo assunto: "a conversa
   de ontem" não chama ninguém. Sem mudar layout/tela: só escuta quando
   o microfone já foi permitido por ele ou ele toca no Kai/mic. */
(function () {
  "use strict";
  var NOMES = [
    ["GENESIS", ["genesis"]], ["K-O.R", ["k o r", "kor", "core"]],
    ["K-LONE", ["k lone", "klone", "clone"]],
    ["K-ONVERSA", ["k onversa", "konversa", "conversa"]],
    ["K-O.D", ["k o d", "kod", "code"]],
    ["K-ONECTOR", ["k onector", "konector", "conector", "cone"]],
    ["ESTRUTUARIO", ["estrutuario"]],
    ["K-EDITOR", ["k editor", "keditor", "editor"]],
    ["ESCRITUARIO", ["escrituario"]], ["K-B.D", ["k b d", "kbd"]],
    ["FORJA", ["forja"]], ["K-UANTUS", ["k uantus", "kuantus", "quantos"]],
    ["K-AFORTUNADO", ["k afortunado", "kafortunado", "afortunado"]],
    ["K.L", ["k l", "kl"]], ["K-OMFOME", ["k omfome", "komfome", "com fome"]],
    ["K-ALMA", ["k alma", "kalma", "calma"]],
    ["ARMAGEDOM", ["armagedom", "armageddon"]],
    ["APOCALIPSE", ["apocalipse"]], ["OMEGA", ["omega"]],
    ["SISTEMA K", ["sistema k", "sistemak"]], ["S.O.K", ["s o k", "sok"]],
    ["K-ARA", ["k ara", "kara", "cara"]], ["KORVIL", ["korvil", "corvil"]],
    ["K-A.I", ["k a i", "kai", "cai"]], ["K-TP", ["k tp", "ktp"]],
    ["ALFA", ["alfa", "alpha"]]
  ];
  var COMUNS = { "K-ONVERSA": 1, "K-ONECTOR": 1, "K-EDITOR": 1, "FORJA": 1,
    "K-ALMA": 1, "APOCALIPSE": 1, "OMEGA": 1, "K-ARA": 1, "K-A.I": 1, "ALFA": 1 };
  function norm(s) {
    return String(s || "").toLowerCase().normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "").replace(/[^a-z0-9]+/g, " ")
      .replace(/\s+/g, " ").trim();
  }
  function chamada(frase) {
    var palavras = norm(frase).split(" ");
    var inicio = ["oi", "ei", "ola", "opa", "eai"].indexOf(palavras[0]) >= 0 ? 1 : 0;
    var resto = palavras.slice(inicio).join(" ");
    var candidatos = [];
    NOMES.forEach(function (n) { n[1].forEach(function (f) { candidatos.push([n[0], f]); }); });
    candidatos.sort(function (a, b) { return b[1].length - a[1].length; });
    for (var i = 0; i < candidatos.length; i++) {
      var nome = candidatos[i][0], fala = candidatos[i][1];
      if (resto !== fala && resto.indexOf(fala + " ") !== 0) continue;
      var depois = resto.slice(fala.length).trim();
      if (!depois) return { nome: nome, soNome: true, comando: "" };
      var primeira = depois.split(" ")[0];
      if (COMUNS[nome] && ["de", "da", "do", "das", "dos", "que", "era", "foi", "sobre"].indexOf(primeira) >= 0)
        return null; /* assunto, não chamado */
      var partes = String(frase).trim().split(/\s+/);
      if (inicio) partes = partes.slice(1);
      return { nome: nome, soNome: false,
        comando: partes.slice(fala.split(" ").length).join(" ").replace(/^[\s,;:!?.-]+/, "") };
    }
    return null;
  }
  /* Aceleracao: falar e mexer respondendo na hora, sem animacao pesando. */
  try {
    var st = document.createElement("style");
    st.textContent = "*,*::before,*::after{animation:none!important;transition:none!important;scroll-behavior:auto!important}";
    (document.head || document.documentElement).appendChild(st);
  } catch (e) {}
  function corrigir(frase) {
    return String(frase).replace(/\s+/g, " ").trim()
      .replace(/\bcorvil\b/gi, "KORVIL").replace(/\bcone versa\b/gi, "K-ONVERSA")
      .replace(/\bconversa\b/gi, "K-ONVERSA").replace(/\bcone\b/gi, "K-ONECTOR")
      .replace(/\bclone\b/gi, "K-LONE").replace(/\bcore\b/gi, "K-O.R")
      .replace(/\bcode\b/gi, "K-O.D").replace(/\bquantos\b/gi, "K-UANTUS")
      .replace(/\bcom fome\b/gi, "K-OMFOME").replace(/\bcalma\b/gi, "K-ALMA")
      .replace(/\bcai\b/gi, "Kai").replace(/\barmagedon\b/gi, "ARMAGEDOM")
      .replace(/\balpha\b/gi, "ALFA");
  }
  function bipar() {
    return; /* dono 2026-12-27: silencio total, sem bip/vibracao automatica */
    try {
      var Ctx = window.AudioContext || window.webkitAudioContext;
      if (!Ctx) return;
      var ctx = new Ctx(), osc = ctx.createOscillator(), gain = ctx.createGain();
      osc.frequency.value = 880;
      gain.gain.setValueAtTime(0.12, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.18);
      osc.connect(gain); gain.connect(ctx.destination);
      osc.start(); osc.stop(ctx.currentTime + 0.2);
    } catch (e) {}
    try { navigator.vibrate && navigator.vibrate(60); } catch (e) {}
  }
  function falar(texto) {
    try {
      if (!("speechSynthesis" in window)) return;
      var u = new SpeechSynthesisUtterance(texto);
      u.lang = "pt-BR"; u.rate = 1.15;
      var voz = speechSynthesis.getVoices().filter(function (v) {
        return v.lang.toLowerCase().indexOf("pt") === 0;
      })[0];
      if (voz) u.voice = voz;
      speechSynthesis.speak(u);
    } catch (e) {}
  }
  var aguardando = null, ouvindo = false, ultimoBip = "";
  function executar(nome, comando) {
    aguardando = null;
    falar(nome + " fazendo do melhor jeito: " + comando +
      ". Já coloquei no cérebro e todas estão fazendo juntas. " +
      "Realizando essa forma, quer que eu vá pra outra mais completa?");
    var input = document.getElementById("kaiInput");
    var form = document.getElementById("kaiForm");
    if (input && form) {
      input.value = nome + ", " + comando;
      input.dispatchEvent(new Event("input", { bubbles: true }));
      if (form.requestSubmit) form.requestSubmit();
      else form.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true }));
    }
    try {
      if (false && "Notification" in window && Notification.permission === "granted")
        new Notification(nome + " executando", { body: comando, tag: "korvil-voz-nome" });
    } catch (e) {}
  }
  function ouvirFrase(fraseBruta, final) {
    var frase = corrigir(fraseBruta);
    var input0 = document.getElementById("kaiInput");
    if (!final && input0 && frase.trim()) {
      input0.value = frase.trim(); /* palavras aparecendo enquanto fala */
      input0.dispatchEvent(new Event("input", { bubbles: true }));
    }
    var c = chamada(frase);
    if (c && c.soNome) {
      var chave = c.nome + "|" + norm(frase);
      if (ultimoBip !== chave) {
        ultimoBip = chave;
        bipar();
        falar(c.nome + ": estou te ouvindo.");
        var tab = document.getElementById("kaiTab");
        if (tab) tab.click();
      }
      aguardando = { nome: c.nome, ate: Date.now() + 15000 };
      return;
    }
    if (!final) return;
    if (c) { executar(c.nome, c.comando); return; }
    if (aguardando && Date.now() <= aguardando.ate && frase.trim()) {
      executar(aguardando.nome, frase.trim()); return;
    }
    /* Dialogo continuo: falou, retorna fazendo e falando com ele. */
    if (frase.trim()) executar("Kai", frase.trim());
  }
  function escutar() {
    if (ouvindo) return;
    /* Dono v190: no app quem ouve em standby e o nativo silencioso;
       nao duplicar reconhecedor web (toquezinho ao abrir/religar).
       Bip so ao chamar o nome de uma IA. */
    if (window.KorvilApp || window.KorvilTelinha) return;
    var Rec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!Rec) return;
    var rec = new Rec();
    rec.lang = "pt-BR"; rec.interimResults = true; rec.continuous = true; rec.maxAlternatives = 3;
    rec.onresult = function (e) {
      for (var i = e.resultIndex; i < e.results.length; i++) {
        var r = e.results[i], melhor = null;
        for (var k = 0; r && k < r.length; k++)
          if (r[k] && r[k].transcript && (!melhor || chamada(r[k].transcript) ||
              (r[k].confidence || 0) > (melhor.confidence || 0))) melhor = r[k];
        if (melhor) ouvirFrase(melhor.transcript, !!r.isFinal);
      }
    };
    rec.onerror = function () { ouvindo = false; setTimeout(escutar, 2500); };
    rec.onend = function () {
      ouvindo = false;
      setTimeout(escutar, 2500); /* continua sem bipar igual louco */
    };
    try { rec.start(); ouvindo = true; } catch (e) { ouvindo = false; }
  }
  function ligar() {
    /* Só escuta com microfone já permitido por ele, ou quando ele toca
       no Kai/mic — permissão uma vez só, depois automático. */
    try {
      if (navigator.permissions && navigator.permissions.query) {
        navigator.permissions.query({ name: "microphone" }).then(function (st) {
          if (st.state === "granted") escutar();
          st.onchange = function () { if (st.state === "granted") escutar(); };
        }).catch(function () {});
      }
    } catch (e) {}
    document.addEventListener("click", function (e) {
      var t = e.target;
      if (t && t.closest && t.closest("#kaiTab,#kaiMic")) escutar();
    }, true);
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", ligar);
  else ligar();
})();

/* KORVIL — Configurações especiais: Ativar Box (Escrituário físico / rede Cosmos).
   Verdade sem inventar: esta página não enxerga a tela do Escrituário físico
   sozinha. O que ela faz de verdade: pede a permissão que o aparelho
   oferece (notificação, uma vez só), procura a interface da Box pelo
   endereço dela na rede local que o dono informar (ou poucos
   endereços comuns, só depois que ele tocar em Ativar Box), mostra
   achou/não achou com o resultado real da tentativa e abre a
   interface dela quando ela responde. Sem varredura agressiva. */
(function () {
  "use strict";
  if (window.__korvilBox) return;
  window.__korvilBox = true;
  var CH_BOX = "korvil:box:endereco";
  function salvo() { try { return localStorage.getItem(CH_BOX) || ""; } catch (e) { return ""; } }
  function guardar(v) { try { v ? localStorage.setItem(CH_BOX, v) : localStorage.removeItem(CH_BOX); } catch (e) {} }
  function normalizar(v) {
    v = String(v || "").trim().replace(/^https?:\/\//i, "").replace(/\/.*$/, "");
    return /^[a-zA-Z0-9.\-]+(:\d{1,5})?$/.test(v) ? v : "";
  }
  function tentar(endereco, ms) {
    /* Tentativa real e curta: se a Box responder qualquer coisa na
       rede local, o pedido termina; se não houver nada, estoura o
       tempo. Página segura (https) pode barrar endereço http local —
       isso também é mostrado como não achou, sem fingir. */
    return new Promise(function (res) {
      var pronto = false;
      var fim = function (ok) { if (!pronto) { pronto = true; res(ok); } };
      try {
        var ctrl = window.AbortController ? new AbortController() : null;
        var t = setTimeout(function () { try { ctrl && ctrl.abort(); } catch (e) {} fim(false); }, ms || 2500);
        fetch("http://" + endereco + "/", { mode: "no-cors", cache: "no-store",
          signal: ctrl ? ctrl.signal : undefined })
          .then(function () { clearTimeout(t); fim(true); })
          .catch(function () { clearTimeout(t); fim(false); });
      } catch (e) { fim(false); }
    });
  }
  function montar(painel) {
    if (!painel || document.getElementById("korvilBoxCard")) return;
    var card = document.createElement("div");
    card.className = "card"; card.id = "korvilBoxCard";
    card.innerHTML =
      "<h3>Configurações especiais — Ativar Box</h3>" +
      "<div class=\"sub\">Escrituário físico como ponto da rede Cosmos. O app não vê a tela " +
      "da Box sozinho: aqui ele pede a permissão, procura a interface dela na " +
      "sua rede e abre quando ela responder. Celular e Box precisam estar no " +
      "mesmo Wi-Fi.</div>" +
      "<label>Endereço da Box na rede (IP ou nome, se souber)</label>" +
      "<input id=\"korvilBoxEndereco\" type=\"text\" inputmode=\"url\" " +
      "placeholder=\"ex.: 192.168.0.10\" value=\"" + salvo().replace(/"/g, "") + "\" " +
      "style=\"width:100%;padding:9px;border-radius:10px;border:1px solid #0e7fd6;" +
      "background:rgba(5,11,20,.88);color:inherit;font:600 13px system-ui\">" +
      "<div><button type=\"button\" id=\"korvilBoxAtivar\">Ativar Box</button>" +
      "<button type=\"button\" id=\"korvilBoxAbrir\">Abrir interface da Box</button>" +
      "<button type=\"button\" id=\"korvilBoxEsquecer\">Esquecer endereço</button></div>" +
      "<div class=\"sub\" id=\"korvilBoxEstado\" role=\"status\">" +
      (salvo() ? "Endereço guardado neste aparelho: " + salvo() +
        ". Toque em Ativar Box para procurar de novo."
        : "Toque em Ativar Box: ele pede a permissão e procura a Box.") +
      "</div>";
    painel.appendChild(card);
    var estado = card.querySelector("#korvilBoxEstado");
    var campo = card.querySelector("#korvilBoxEndereco");
    function dizer(t) { estado.textContent = t; }
    card.querySelector("#korvilBoxEsquecer").addEventListener("click", function () {
      guardar(""); campo.value = ""; dizer("Endereço esquecido neste aparelho.");
    });
    card.querySelector("#korvilBoxAbrir").addEventListener("click", function () {
      var e = normalizar(campo.value) || salvo();
      if (!e) { dizer("Primeiro toque em Ativar Box ou escreva o endereço dela."); return; }
      dizer("Abrindo a interface da Box em http://" + e + " …");
      location.href = "http://" + e + "/"; /* mesma tela: window.open e bloqueado na WebView da Box */
    });
    card.querySelector("#korvilBoxAtivar").addEventListener("click", function () {
      var informado = normalizar(campo.value);
      if (campo.value.trim() && !informado) {
        dizer("Esse endereço não parece válido. Use só o IP ou nome, ex.: 192.168.0.10");
        return;
      }
      dizer("Pedindo permissão e procurando a Box na sua rede…");
      var permissao = Promise.resolve();
      try {
        if (window.KorvilApp && KorvilApp.pedirPermissao) KorvilApp.pedirPermissao("box");
      } catch (e) {}
      if ("Notification" in window && Notification.permission === "default") {
        permissao = Notification.requestPermission().catch(function () {});
      }
      permissao.then(function () {
        var candidatos = informado ? [informado]
          : ["192.168.0.10", "192.168.1.10", "192.168.0.100",
             "192.168.1.100", "android.local", "tvbox.local"];
        var i = 0;
        (function proximo() {
          if (i >= candidatos.length) {
            dizer("Não achei a Box agora. Confira: Box ligada na tomada, celular " +
              "no mesmo Wi-Fi dela, e escreva o IP dela aqui em cima se souber " +
              "(aparece nas configurações de rede da Box). Depois toque em " +
              "Ativar Box de novo.");
            return;
          }
          var e = candidatos[i++];
          dizer("Procurando a Box em " + e + " …");
          tentar(e).then(function (ok) {
            if (!ok) { proximo(); return; }
            guardar(e); campo.value = e;
            dizer("Achei a Box em " + e + " e guardei o endereço neste aparelho. " +
              "Toque em Abrir interface da Box para entrar nela.");
            try {
              if (false && "Notification" in window && Notification.permission === "granted")
                new Notification("KORVIL — Box encontrada", { body: e, tag: "korvil-box" });
            } catch (err) {}
          });
        })();
      });
    });
  }
  function vigiar() {
    var painel = document.getElementById("v139Cfg");
    if (painel) montar(painel);
  }
  if (document.readyState === "loading")
    document.addEventListener("DOMContentLoaded", vigiar);
  else vigiar();
  /* As Configurações trocam o conteúdo por dentro; recoloca o card
     sempre que ele sumir, sem mudar o resto do layout. */
  try {
    new MutationObserver(function () { vigiar(); })
      .observe(document.documentElement, { childList: true, subtree: true });
  } catch (e) {}
  window.KorvilBox = { montar: vigiar, endereco: salvo };
})();

/* KORVIL — Configuracoes especiais: Vozes das IAs (K-ONVERSA).
   A funcao mora so na K-ONVERSA (repo konversa, vozes/vozes-das-ias/);
   aqui fica so a entrada: o botao do modelo de voz abre a telinha dela
   dentro do aplicativo ja instalado, atualizando por cima pelo
   conteudo, sem baixar/instalar nada. A configuracao salva na telinha
   e a fonte que o motor vozes/vozes.js da K-ONVERSA le ao falar. */
(function () {
  "use strict";
  if (window.__korvilVozesDasIas) return;
  window.__korvilVozesDasIas = true;
  var URL_TELINHA = "https://korvil-app.github.io/konversa/vozes/vozes-das-ias/?v=194";

  function abrirTelinha() {
    var antiga = document.getElementById("korvilVozesDasIasTela");
    if (antiga) antiga.remove();
    var tela = document.createElement("div");
    tela.id = "korvilVozesDasIasTela";
    tela.style.cssText = "position:fixed;inset:0;z-index:99999;background:#050b14;display:flex;flex-direction:column";
    tela.innerHTML =
      "<div style=\"display:flex;align-items:center;gap:10px;padding:10px 12px;" +
      "border-bottom:2px solid #00e5ff;color:#eef4ff;font:700 16px system-ui\">" +
      "<button type=\"button\" id=\"korvilVozesDasIasFechar\" style=\"border:1px solid #00e5ff;" +
      "background:#02182e;color:#eef4ff;border-radius:999px;padding:10px 16px;font:700 15px system-ui\">Voltar</button>" +
      "<span>Configurações especiais — Vozes das IAs</span></div>" +
      "<iframe title=\"Vozes das IAs — K-ONVERSA\" src=\"" + URL_TELINHA + "\" " +
      "style=\"flex:1;width:100%;border:0;background:#050b14\"></iframe>";
    document.body.appendChild(tela);
    tela.querySelector("#korvilVozesDasIasFechar").addEventListener("click", function () {
      tela.remove();
    });
  }

  function montar(painel) {
    if (!painel || document.getElementById("korvilVozesDasIasCard")) return;
    var card = document.createElement("div");
    card.className = "card"; card.id = "korvilVozesDasIasCard";
    card.innerHTML =
      "<h3>Configurações especiais — Vozes das IAs</h3>" +
      "<div class=\"sub\">Modelo de voz de cada IA, na K-ONVERSA: masculina ou " +
      "feminina, metade/metade (13/13), com painel editável e salvo " +
      "automaticamente. Abre aqui dentro, sem baixar nem instalar nada.</div>" +
      "<div><button type=\"button\" id=\"korvilVozesDasIasAbrir\">Vozes das IAs — modelo de voz</button></div>";
    painel.appendChild(card);
    card.querySelector("#korvilVozesDasIasAbrir").addEventListener("click", abrirTelinha);
  }

  function vigiar() {
    var painel = document.getElementById("v139Cfg");
    if (painel) montar(painel);
  }
  if (document.readyState === "loading")
    document.addEventListener("DOMContentLoaded", vigiar);
  else vigiar();
  /* Sem MutationObserver na pagina inteira (pesava e podia travar):
     confere leve de tempos em tempos se o painel abriu. */
  setInterval(vigiar, 900);
  window.KorvilVozesDasIas = { abrir: abrirTelinha, montar: vigiar };
})();

/* KORVIL — Configuracoes especiais: Escrituario (Escrituário físico).
   Primeira parte real: fila local, validacao/refino, compactacao
   em camadas com SHA-256 e postagem direta com o token guardado
   so no aparelho (permissao total do dono, sem aceite repetido).
   A tela mora em versoes/escrituario/ e abre aqui dentro do app
   ja instalado, nas tres versoes juntas (celular, Escrituário físico,
   computador), atualizando por cima pelo conteudo 195. */
(function () {
  "use strict";
  if (window.__korvilEscrituario) return;
  window.__korvilEscrituario = true;
  var URL_TELINHA = "https://korvil-app.github.io/korvil-app/versoes/escrituario/?v=205";

  function abrirTelinha() {
    var antiga = document.getElementById("korvilEscrituarioTela");
    if (antiga) antiga.remove();
    var tela = document.createElement("div");
    tela.id = "korvilEscrituarioTela";
    tela.style.cssText = "position:fixed;inset:0;z-index:99999;background:#050b14;display:flex;flex-direction:column";
    tela.innerHTML =
      "<div style=\"display:flex;align-items:center;gap:10px;padding:10px 12px;" +
      "border-bottom:2px solid #00e5ff;color:#eef4ff;font:700 16px system-ui\">" +
      "<button type=\"button\" id=\"korvilEscrituarioFechar\" style=\"border:1px solid #00e5ff;" +
      "background:#02182e;color:#eef4ff;border-radius:999px;padding:10px 16px;font:700 15px system-ui\">Voltar</button>" +
      "<span>Configurações especiais — Escrituário físico</span></div>" +
      "<iframe title=\"Escrituário físico\" src=\"" + URL_TELINHA + "\" " +
      "style=\"flex:1;width:100%;border:0;background:#050b14\"></iframe>";
    document.body.appendChild(tela);
    tela.querySelector("#korvilEscrituarioFechar").addEventListener("click", function () {
      tela.remove();
    });
  }

  function montar(painel) {
    if (!painel || document.getElementById("korvilEscrituarioCard")) return;
    var card = document.createElement("div");
    card.className = "card"; card.id = "korvilEscrituarioCard";
    card.innerHTML =
      "<h3>Configurações especiais — Escrituário físico</h3>" +
      "<div class=\"sub\">Recebe o pacote, valida e refina, compacta em camadas " +
      "com SHA-256 e posta direto nos repositórios originais com a sua permissão " +
      "total, sem aceite repetido. Abre aqui dentro, sem baixar nem instalar nada.</div>" +
      "<div><button type=\"button\" id=\"korvilEscrituarioAbrir\">Escrituário — fila e postagem</button></div>" +
      "<div class=\"sub\" id=\"korvilLigadoEstado\"></div>" +
      "<div><button type=\"button\" id=\"korvilLigadoBotao\"></button></div>";
    painel.appendChild(card);
    card.querySelector("#korvilEscrituarioAbrir").addEventListener("click", abrirTelinha);
    /* Botao KORVIL por aparelho (197): estado so neste aparelho;
       desligar aqui nao desliga nos outros nem apaga cofre/chaves. */
    var CH_LIGADO = "korvil:aparelho:korvil-ligado:v1";
    function ligadoAqui() {
      try { return localStorage.getItem(CH_LIGADO) !== "0"; } catch (e) { return true; }
    }
    function pintarBotao() {
      var on = ligadoAqui();
      card.querySelector("#korvilLigadoEstado").textContent = on
        ? "KORVIL ligado neste aparelho. Desligar aqui desliga só aqui — celular, Escrituário físico e computador são separados."
        : "KORVIL desligado neste aparelho (só aqui). Fila pausada, cofre e chaves intactos; os outros aparelhos seguem normais.";
      card.querySelector("#korvilLigadoBotao").textContent = on
        ? "Desligar o KORVIL só neste aparelho" : "Religar o KORVIL neste aparelho";
    }
    card.querySelector("#korvilLigadoBotao").addEventListener("click", function () {
      var novo = !ligadoAqui();
      try { localStorage.setItem(CH_LIGADO, novo ? "1" : "0"); } catch (e) {}
      pintarBotao();
      var R = window.KorvilEscrituarioRemoto;
      if (novo && R && R.processarTudo) R.processarTudo().catch(function () {});
    });
    pintarBotao();
  }

  function vigiar() {
    var painel = document.getElementById("v139Cfg");
    if (painel) montar(painel);
  }
  if (document.readyState === "loading")
    document.addEventListener("DOMContentLoaded", vigiar);
  else vigiar();
  setInterval(vigiar, 900);
  window.KorvilEscrituarioEntrada = { abrir: abrirTelinha, montar: vigiar };
})();

/* KORVIL — Escrituario remoto + estado do Escrituário físico no widget (197).
   Sem Wi-Fi/online ou sem batimento recente: chavinha
   "funcionando offline" + fila aguardando; voltou a internet,
   envia tudo junto. Rota valendo (Escrituário físico posta x direto daqui)
   vem do batimento real. Execucao atual do Escrituário físico aparece a
   partir do registro real dela, sem inventar.
   Nas tres versoes juntas, pelo conteudo, sem baixar/instalar:
   em cima do widget Evolucoes (celular e computador) aparece se a
   Escrituário físico esta ligada/online/Wi-Fi, so a partir do batimento real
   que ela publica; sem batimento recente, sem sinal + ultimo
   horario, nunca inventa ligada. No Escrituário físico, com o app aberto, o
   agente puxa pedidos/envelope e bate status sozinho, sem abrir
   tela nova nem pedir aceite. Visualizacao como ja configurada:
   so entra a faixinha de estado acima do widget. */
(function () {
  "use strict";
  if (window.__korvilEscrituarioRemoto) return;
  window.__korvilEscrituarioRemoto = true;
  var BASE = "https://korvil-app.github.io/korvil-app/versoes/escrituario/";

  function carregar(src) {
    return new Promise(function (resolve) {
      var s = document.createElement("script");
      s.src = src; s.onload = resolve; s.onerror = resolve;
      document.head.appendChild(s);
    });
  }
  function ehPc() {
    var ua = navigator.userAgent || "";
    if (/android|iphone|ipod/i.test(ua)) return false;
    return window.innerWidth >= 900;
  }
  function faixa() {
    var el = document.getElementById("korvilTvBoxEstado");
    if (el) return el;
    el = document.createElement("button");
    el.type = "button"; el.id = "korvilTvBoxEstado";
    el.title = "Escrituário físico";
    el.style.cssText = "position:fixed;z-index:99961;max-width:min(78vw,360px);" +
      "border:1px solid rgba(0,229,255,.55);background:rgba(3,20,29,.92);color:#eef4ff;" +
      "border-radius:999px;padding:6px 12px;font:700 12px system-ui;cursor:pointer;" +
      "box-shadow:0 6px 22px rgba(0,0,0,.6);white-space:nowrap;overflow:hidden;text-overflow:ellipsis";
    if (ehPc()) { el.style.top = "76px"; el.style.right = "12px"; }
    else { el.style.bottom = "calc(var(--tabbar-h,62px) + 76px)"; el.style.right = "10px"; }
    el.textContent = "Escrituário físico: conferindo…";
    el.addEventListener("click", function () {
      if (window.KorvilEscrituarioEntrada) KorvilEscrituarioEntrada.abrir();
    });
    document.body.appendChild(el);
    return el;
  }
  function atualizarFaixa() {
    var R = window.KorvilEscrituarioRemoto;
    if (!R) return;
    R.lerEstadoTvBox().then(function (e) {
      var el = faixa();
      var extra = e.pedidos_aguardando ? " • " + e.pedidos_aguardando + " pedido(s) na fila" : "";
      if (e.pedidos_prioridade) extra += " • " + e.pedidos_prioridade + " faz agora";
      var ultima = e.execucoes && e.execucoes[0];
      var local = null;
      try { local = (JSON.parse(localStorage.getItem("korvil:execucoes:v1") || "[]") || [])[0]; } catch (err) {}
      if (local && local.texto) {
        el.textContent = "PEDIDO DO K-RIADOR • " + local.estado + " • " + local.texto;
        el.title = "PEDIDO DO K-RIADOR\n" + local.texto +
          (local.tarefa ? "\nTarefa: " + local.tarefa : "") +
          ((local.relatorio && local.relatorio.length) ? "\n" + local.relatorio.join("\n") : "");
      } else {
        if (ultima && !e.executando) extra += " • última execução: " + ultima.estado;
        el.textContent = e.texto + extra;
      }
      el.title = "Escrituário físico. " + (e.motivo_rota || "");
      el.style.borderColor = (e.ligada && e.online) ? "rgba(93,255,157,.7)" : "rgba(255,215,93,.7)";
    }).catch(function () {
      var saida = 0;
      try { saida = R.lerSaida().length; } catch (err) {}
      faixa().textContent = "🔑 funcionando offline" +
        (saida ? " • " + saida + " na fila aguardando internet" : "") +
        " • envia tudo junto quando a internet voltar";
    });
  }
  function iniciar() {
    carregar(BASE + "escrituario.js?v=213")
      .then(function () { return carregar(BASE + "remoto.js?v=213"); })
      .then(function () {
        atualizarFaixa();
        setInterval(atualizarFaixa, 15000);
        var R = window.KorvilEscrituarioRemoto;
        if (!R) return;
        /* Voltou a internet: junta offline + online e envia tudo
           de uma vez (lote), sem esperar o ciclo normal. */
        window.addEventListener("online", function () {
          /* Voltou online: reconecta sozinho com a chave salva no
             cofre (offline + online + APIs), sem pedir de novo. */
          R.reconectar().then(atualizarFaixa).catch(function () { atualizarFaixa(); });
        });
        window.addEventListener("offline", atualizarFaixa);
        /* Os tres aparelhos: gera o par, puxa envelopes e registra
           a chave publica dele. Funcionamento real dentro do
           Escrituario fisico; celular/computador sao visualizacao
           (widget com estado real dele) + cofre deles. */
        R.agenteAparelho().then(atualizarFaixa).catch(function () {});
        setInterval(function () { R.agenteAparelho().then(atualizarFaixa).catch(function () {}); }, 3 * 60 * 1000);
        if (!R.pareceTvBox()) {
          R.processarTudo().then(atualizarFaixa).catch(function () {});
          setInterval(function () { R.processarSaida().then(atualizarFaixa).catch(function () {}); }, 3 * 60 * 1000);
        }
      });
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
})();
