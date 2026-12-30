/* KORVIL — Cofre, dois modos (conteúdo 200).
   Modo 1 (senha do cofre): ao abrir, campo da senha logo no começo;
   ele digita só a senha e todas as chaves já guardadas são puxadas e
   ativadas, sem redigitar chave nenhuma. Criptografia real: PBKDF2
   (WebCrypto) deriva a chave da senha e AES-GCM cifra o cofre;
   senha errada não abre. Primeira vez: ele cria a senha uma vez e o
   cofre existente é cifrado sem perder nada.
   Modo 2 (automático): sem digitar senha, desbloqueio pelo aparelho
   (chave AES-GCM não extraível guardada no IndexedDB; reserva
   honesta em armazenamento local quando o aparelho não tiver
   IndexedDB/WebCrypto) e chaves ativas sozinhas ao abrir/atualizar.
   Regra dura do dono: token/chaves/cofre nunca desativam, excluem
   ou resetam em nenhuma versão. Nenhuma chave de armazenamento
   existente é renomeada ou apagada aqui; as chaves novas
   (korvil:cofre:v199 e afins) só somam. Trocar de modo recifra o
   mesmo conteúdo, nunca perde chave. Senha nunca vai para chat,
   repositório ou código, e nunca aparece em claro na tela.
   Ao abrir, as APIs já estão lá: a chavinha das APIs nasce ligada a
   cada atualização (uma vez por conteúdo) e ele pode clicar para
   desligar. A engrenagem abre onde colocar chaves, que vão para o
   cofre. A contagem mostra só o que existir de verdade no cofre. */
(function (raiz) {
  "use strict";
  if (raiz.__korvilCofre199) return;
  raiz.__korvilCofre199 = true;

  var CONTEUDO = 200;
  var CH_COFRE = "korvil:cofre:v199";            /* novo, só soma */
  var CH_RESERVA = "korvil:cofre:aparelho-reserva:v199";
  var CH_CHAVINHA = "korvil:cofre:chavinha:v" + CONTEUDO;
  /* Chaves que já existiam: intactas, nunca renomeadas/apagadas. */
  var CH_APIS = "korvil-kai-api";
  var CH_TOKEN = "korvil:escrituario:token";
  var CH_GH = "korvil-v87-cofre-github";
  var ITERACOES = 210000;

  function ls() { try { return raiz.localStorage || null; } catch (e) { return null; } }
  function lerLocal(ch) { var s = ls(); if (!s) return null; try { return s.getItem(ch); } catch (e) { return null; } }
  function gravarLocal(ch, v) {
    if (v === null || v === undefined || v === "") return; /* nunca apaga */
    var s = ls(); if (!s) return;
    try { s.setItem(ch, String(v)); } catch (e) {}
  }
  function sutil() {
    if (!(raiz.crypto && raiz.crypto.subtle)) throw new Error("Este aparelho não tem WebCrypto: cofre cifrado indisponível aqui.");
    return raiz.crypto.subtle;
  }
  function b64(bytes) {
    var s = "", b = new Uint8Array(bytes);
    for (var i = 0; i < b.length; i++) s += String.fromCharCode(b[i]);
    return raiz.btoa(s);
  }
  function deB64(t) {
    var s = raiz.atob(t), b = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) b[i] = s.charCodeAt(i);
    return b;
  }
  function aleatorio(n) { var b = new Uint8Array(n); raiz.crypto.getRandomValues(b); return b; }

  /* ---- O que já existe no cofre deste aparelho (de verdade) ---- */
  function lerApis() {
    try { var c = JSON.parse(lerLocal(CH_APIS) || "null"); return (c && typeof c === "object") ? c : null; }
    catch (e) { return null; }
  }
  function coletar() {
    var itens = {};
    [CH_APIS, CH_TOKEN, CH_GH].forEach(function (ch) {
      var v = lerLocal(ch); if (v) itens[ch] = v;
    });
    /* Ponte nativa (celular): chaves salvas no aparelho entram junto,
       sem sobrescrever o que já está aqui. */
    try {
      var ponte = raiz.KorvilApp || raiz.KorvilTelinha;
      if (ponte && ponte.chavesSalvas) {
        var doNativo = JSON.parse(ponte.chavesSalvas() || "null");
        if (doNativo && doNativo.apis) {
          var atual = lerApis() || { active: false, apis: {} };
          atual.apis = atual.apis || {};
          var mudou = false;
          Object.keys(doNativo.apis).forEach(function (id) {
            var c = doNativo.apis[id];
            if (c && c.key && !(atual.apis[id] && atual.apis[id].key)) {
              atual.apis[id] = Object.assign({}, atual.apis[id] || {}, c); mudou = true;
            }
          });
          if (doNativo.genesis && doNativo.genesis.pem && !(atual.genesis && atual.genesis.pem)) {
            atual.genesis = doNativo.genesis; mudou = true;
          }
          if (mudou) { gravarLocal(CH_APIS, JSON.stringify(atual)); itens[CH_APIS] = JSON.stringify(atual); }
        }
      }
    } catch (e) {}
    return itens;
  }
  function contar(itens) {
    itens = itens || coletar();
    var apis = 0, tokens = 0, nomes = [];
    var cfg = null;
    try { cfg = JSON.parse(itens[CH_APIS] || "null"); } catch (e) {}
    if (cfg && cfg.apis) Object.keys(cfg.apis).forEach(function (id) {
      var c = cfg.apis[id];
      if (c && c.key) { apis++; nomes.push(id); }
    });
    if (cfg && cfg.genesis && cfg.genesis.pem) tokens++;
    if (itens[CH_TOKEN]) tokens++;
    if (itens[CH_GH]) tokens++;
    return { apis: apis, tokens: tokens, nomes: nomes, vazio: apis === 0 && tokens === 0 };
  }

  /* Puxa/ativa tudo que está no cofre: preenche o que falta neste
     aparelho, liga as APIs com chave, nunca sobrescreve nem apaga
     o que já existe. */
  function ativar(itens) {
    if (itens[CH_TOKEN] && !lerLocal(CH_TOKEN)) gravarLocal(CH_TOKEN, itens[CH_TOKEN]);
    if (itens[CH_GH] && !lerLocal(CH_GH)) gravarLocal(CH_GH, itens[CH_GH]);
    var guardado = null;
    try { guardado = JSON.parse(itens[CH_APIS] || "null"); } catch (e) {}
    var atual = lerApis() || { active: false, apis: {} };
    atual.apis = atual.apis || {};
    if (guardado && guardado.apis) Object.keys(guardado.apis).forEach(function (id) {
      var c = guardado.apis[id];
      if (c && c.key && !(atual.apis[id] && atual.apis[id].key))
        atual.apis[id] = Object.assign({}, atual.apis[id] || {}, c);
    });
    if (guardado && guardado.genesis && guardado.genesis.pem && !(atual.genesis && atual.genesis.pem))
      atual.genesis = guardado.genesis;
    var temChave = Object.keys(atual.apis).some(function (id) { return atual.apis[id] && atual.apis[id].key; });
    if (temChave) {
      atual.active = true;
      Object.keys(atual.apis).forEach(function (id) { if (atual.apis[id].key) atual.apis[id].on = true; });
    }
    gravarLocal(CH_APIS, JSON.stringify(atual));
    try {
      var ponte = raiz.KorvilApp || raiz.KorvilTelinha;
      if (ponte && ponte.salvarChaves && temChave) ponte.salvarChaves(JSON.stringify(atual));
    } catch (e) {}
    return contar();
  }

  /* ---- Cifra/decifra ---- */
  function cifrarCom(chaveAes, texto) {
    var iv = aleatorio(12);
    return sutil().encrypt({ name: "AES-GCM", iv: iv }, chaveAes, new TextEncoder().encode(texto))
      .then(function (dados) { return { iv: b64(iv), dados: b64(dados) }; });
  }
  function decifrarCom(chaveAes, caixa) {
    return sutil().decrypt({ name: "AES-GCM", iv: deB64(caixa.iv) }, chaveAes, deB64(caixa.dados))
      .then(function (claro) { return new TextDecoder().decode(claro); });
  }
  function chaveDaSenha(senha, salt) {
    return sutil().importKey("raw", new TextEncoder().encode(senha), "PBKDF2", false, ["deriveKey"])
      .then(function (base) {
        return sutil().deriveKey(
          { name: "PBKDF2", salt: salt, iterations: ITERACOES, hash: "SHA-256" },
          base, { name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
      });
  }

  /* Chave do aparelho (modo automático): não extraível no IndexedDB
     quando der; reserva honesta guardada local quando não der. */
  function idb() {
    return new Promise(function (res, rej) {
      if (!raiz.indexedDB) return rej(new Error("sem IndexedDB"));
      var req = raiz.indexedDB.open("korvil-cofre", 1);
      req.onupgradeneeded = function () { req.result.createObjectStore("chaves"); };
      req.onsuccess = function () { res(req.result); };
      req.onerror = function () { rej(req.error); };
    });
  }
  function idbLer(db) {
    return new Promise(function (res, rej) {
      var req = db.transaction("chaves").objectStore("chaves").get("aparelho");
      req.onsuccess = function () { res(req.result || null); };
      req.onerror = function () { rej(req.error); };
    });
  }
  function idbGravar(db, chave) {
    return new Promise(function (res, rej) {
      var req = db.transaction("chaves", "readwrite").objectStore("chaves").put(chave, "aparelho");
      req.onsuccess = function () { res(); };
      req.onerror = function () { rej(req.error); };
    });
  }
  var reservaUsada = false;
  function chaveDoAparelho() {
    return idb().then(function (db) {
      return idbLer(db).then(function (existente) {
        if (existente) return existente;
        return sutil().generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"])
          .then(function (nova) { return idbGravar(db, nova).then(function () { return nova; }); });
      });
    }).catch(function () {
      reservaUsada = true;
      var salvo = lerLocal(CH_RESERVA);
      var bruto = salvo ? deB64(salvo) : aleatorio(32);
      if (!salvo) gravarLocal(CH_RESERVA, b64(bruto));
      return sutil().importKey("raw", bruto, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
    });
  }

  /* ---- Estado do cofre cifrado ---- */
  function lerCaixa() {
    try { var c = JSON.parse(lerLocal(CH_COFRE) || "null"); return (c && c.modo) ? c : null; }
    catch (e) { return null; }
  }
  function gravarCaixa(caixa) {
    caixa.conteudo = CONTEUDO;
    caixa.atualizado_em = new Date().toISOString();
    gravarLocal(CH_COFRE, JSON.stringify(caixa));
  }
  var aberto = null; /* itens decifrados em memória, só nesta sessão */

  function guardarComSenha(senha, itens) {
    var salt = aleatorio(16);
    return chaveDaSenha(senha, salt).then(function (chave) {
      return cifrarCom(chave, JSON.stringify({ v: CONTEUDO, itens: itens }));
    }).then(function (caixaCifrada) {
      gravarCaixa({ modo: "senha", salt: b64(salt), iteracoes: ITERACOES,
        iv: caixaCifrada.iv, dados: caixaCifrada.dados });
      aberto = itens;
      return contar(itens);
    });
  }
  function guardarAutomatico(itens) {
    return chaveDoAparelho().then(function (chave) {
      return cifrarCom(chave, JSON.stringify({ v: CONTEUDO, itens: itens }));
    }).then(function (caixaCifrada) {
      gravarCaixa({ modo: "automatico", reserva: reservaUsada,
        iv: caixaCifrada.iv, dados: caixaCifrada.dados });
      aberto = itens;
      return contar(itens);
    });
  }
  /* Recifra o estado atual (já mesclado com o que o aparelho tem),
     para chave nova que entrou pelo envelope/engrenagem ficar
     guardada também, sem perder nada. */
  function recifrarAtual(senha) {
    var itens = coletar();
    if (aberto) Object.keys(aberto).forEach(function (ch) { if (!itens[ch]) itens[ch] = aberto[ch]; });
    var caixa = lerCaixa();
    if (caixa && caixa.modo === "senha") {
      if (!senha) return Promise.resolve(contar(itens));
      return guardarComSenha(senha, itens);
    }
    return guardarAutomatico(itens);
  }

  function abrirComSenha(senha) {
    var caixa = lerCaixa();
    if (!caixa || caixa.modo !== "senha")
      return Promise.reject(new Error("sem-senha-definida"));
    return chaveDaSenha(senha, deB64(caixa.salt)).then(function (chave) {
      return decifrarCom(chave, caixa);
    }).then(function (texto) {
      var pacote = JSON.parse(texto);
      aberto = pacote.itens || {};
      var r = ativar(aberto);
      return recifrarAtual(senha).then(function () { return r; });
    }).catch(function (e) {
      if (e && e.message === "sem-senha-definida") throw e;
      throw new Error("senha-errada");
    });
  }
  function abrirAutomatico() {
    var caixa = lerCaixa();
    if (!caixa || caixa.modo !== "automatico")
      return Promise.reject(new Error("sem-modo-automatico"));
    return chaveDoAparelho().then(function (chave) {
      return decifrarCom(chave, caixa);
    }).then(function (texto) {
      var pacote = JSON.parse(texto);
      aberto = pacote.itens || {};
      var r = ativar(aberto);
      return recifrarAtual().then(function () { return r; });
    });
  }
  /* Trocar de modo recifra o mesmo conteúdo: para sair do modo senha
     precisa ter aberto com a senha; para entrar nele, cria a senha. */
  function trocarParaAutomatico(senha) {
    var caixa = lerCaixa();
    if (caixa && caixa.modo === "senha" && !aberto) {
      if (!senha) return Promise.reject(new Error("precisa-senha"));
      return abrirComSenha(senha).then(function () { return guardarAutomatico(coletarMesclado()); });
    }
    return guardarAutomatico(coletarMesclado());
  }
  function trocarParaSenha(senhaNova) {
    if (!senhaNova) return Promise.reject(new Error("precisa-senha"));
    var caixa = lerCaixa();
    if (caixa && caixa.modo === "automatico" && !aberto)
      return abrirAutomatico().then(function () { return guardarComSenha(senhaNova, coletarMesclado()); });
    return guardarComSenha(senhaNova, coletarMesclado());
  }
  function coletarMesclado() {
    var itens = coletar();
    if (aberto) Object.keys(aberto).forEach(function (ch) { if (!itens[ch]) itens[ch] = aberto[ch]; });
    return itens;
  }

  /* Guardar chave nova pela engrenagem: vai para o cofre de verdade
     (mesmas chaves de armazenamento de sempre) e recifra. */
  function guardarChaveNova(nome, valor, senha) {
    nome = String(nome || "").trim().toLowerCase();
    valor = String(valor || "").trim();
    if (!nome || !valor) return Promise.reject(new Error("nome-e-chave"));
    if (nome === "github" || nome === "token" || nome === "token-github")
      gravarLocal(CH_TOKEN, valor);
    else {
      var atual = lerApis() || { active: false, apis: {} };
      atual.apis = atual.apis || {};
      atual.apis[nome] = Object.assign({}, atual.apis[nome] || {}, { key: valor, on: true });
      atual.active = true;
      gravarLocal(CH_APIS, JSON.stringify(atual));
    }
    ativar(coletar());
    return recifrarAtual(senha).then(function () { return contar(); });
  }

  /* Chavinha das APIs: nasce ligada a cada atualização (uma vez por
     conteúdo); depois ele clica e desliga se quiser, sem a página
     religar sozinha na mesma versão. */
  function chavinhaNasceLigada() {
    if (lerLocal(CH_CHAVINHA)) return false;
    gravarLocal(CH_CHAVINHA, "1");
    ativar(coletar());
    return true;
  }

  var api = {
    CONTEUDO: CONTEUDO, coletar: coletar, contar: contar, ativar: ativar,
    lerCaixa: lerCaixa, abrirComSenha: abrirComSenha, abrirAutomatico: abrirAutomatico,
    trocarParaAutomatico: trocarParaAutomatico, trocarParaSenha: trocarParaSenha,
    guardarChaveNova: guardarChaveNova, chavinhaNasceLigada: chavinhaNasceLigada,
    estaAberto: function () { return !!aberto; }
  };
  raiz.KorvilCofre = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;

  /* ================= Tela (só no navegador) ================= */
  if (typeof document === "undefined") return;

  var estilo = "background:rgba(5,11,20,.96);color:#eef4ff;border:2px solid #00e5ff;" +
    "border-radius:16px;padding:18px;font:600 15px system-ui;max-width:430px;width:calc(100vw - 32px)";
  var botao = "border:1px solid #00e5ff;background:#02182e;color:#eef4ff;border-radius:999px;" +
    "padding:11px 18px;font:700 15px system-ui;margin:6px 6px 0 0;cursor:pointer";
  var campo = "width:100%;box-sizing:border-box;padding:11px;border-radius:10px;" +
    "border:1px solid #0e7fd6;background:rgba(5,11,20,.88);color:#eef4ff;font:600 15px system-ui;margin-top:8px";

  function textoContagem(r) {
    if (r.vazio) return "Cofre vazio neste aparelho: nenhuma API nem token guardado aqui ainda. " +
      "Se outro aparelho seu tem, o envelope entre os três preenche este aqui.";
    return r.apis + (r.apis === 1 ? " API ativa" : " APIs ativas") + " · " +
      r.tokens + (r.tokens === 1 ? " token ativo" : " tokens ativos") + " no cofre deste aparelho.";
  }

  function telaInicial() {
    if (document.getElementById("korvilCofreTela")) return;
    var caixa = lerCaixa();
    var contagem = contar();
    var tela = document.createElement("div");
    tela.id = "korvilCofreTela";
    tela.style.cssText = "position:fixed;inset:0;z-index:100000;background:rgba(2,8,16,.82);" +
      "display:flex;align-items:center;justify-content:center";
    var miolo = "<h3 style=\"margin:0 0 8px\">Cofre do KORVIL</h3>" +
      "<div id=\"korvilCofreEstado\" role=\"status\">" + textoContagem(contagem) + "</div>";
    if (!caixa) {
      miolo += "<p>Como você quer abrir o cofre a cada atualização?</p>" +
        "<p><b>Modo 1 — senha do cofre:</b> ao abrir, você digita só a senha e " +
        "todas as chaves já guardadas ligam sozinhas, sem redigitar chave nenhuma.</p>" +
        "<input id=\"korvilCofreSenha\" type=\"password\" autocomplete=\"new-password\" " +
        "placeholder=\"Crie a senha do cofre\" style=\"" + campo + "\">" +
        "<div><button type=\"button\" id=\"korvilCofreCriarSenha\" style=\"" + botao + "\">Usar senha do cofre</button></div>" +
        "<p><b>Modo 2 — automático:</b> sem digitar senha, o aparelho desbloqueia " +
        "sozinho e as chaves já nascem ativas.</p>" +
        "<div><button type=\"button\" id=\"korvilCofreAuto\" style=\"" + botao + "\">Usar automático</button>" +
        "<button type=\"button\" id=\"korvilCofreDepois\" style=\"" + botao + "\">Decidir depois</button></div>";
    } else if (caixa.modo === "senha") {
      miolo += "<p>Digite a senha do cofre para ligar todas as chaves já guardadas.</p>" +
        "<input id=\"korvilCofreSenha\" type=\"password\" autocomplete=\"current-password\" " +
        "placeholder=\"Senha do cofre\" style=\"" + campo + "\">" +
        "<div><button type=\"button\" id=\"korvilCofreAbrir\" style=\"" + botao + "\">Abrir cofre</button>" +
        "<button type=\"button\" id=\"korvilCofreDepois\" style=\"" + botao + "\">Agora não</button></div>";
    } else {
      return; /* automático: abre sozinho, sem tela no caminho */
    }
    tela.innerHTML = "<div style=\"" + estilo + "\">" + miolo + "</div>";
    document.body.appendChild(tela);
    var estado = tela.querySelector("#korvilCofreEstado");
    var senhaEl = tela.querySelector("#korvilCofreSenha");
    function fechar() { tela.remove(); atualizarTela(); }
    function erro(e) {
      estado.textContent = e && e.message === "senha-errada"
        ? "Senha errada: o cofre não abriu. Tente de novo."
        : "Não abriu agora: " + (e && e.message ? e.message : e);
    }
    var depois = tela.querySelector("#korvilCofreDepois");
    if (depois) depois.addEventListener("click", fechar);
    var criar = tela.querySelector("#korvilCofreCriarSenha");
    if (criar) criar.addEventListener("click", function () {
      if (!senhaEl.value) { estado.textContent = "Escreva a senha do cofre primeiro."; return; }
      trocarParaSenha(senhaEl.value).then(function (r) {
        estado.textContent = "Senha criada e cofre cifrado sem perder nada. " + textoContagem(r);
        setTimeout(fechar, 900);
      }).catch(erro);
    });
    var auto = tela.querySelector("#korvilCofreAuto");
    if (auto) auto.addEventListener("click", function () {
      trocarParaAutomatico().then(function (r) {
        estado.textContent = "Modo automático ligado. " + textoContagem(r);
        setTimeout(fechar, 900);
      }).catch(erro);
    });
    var abrir = tela.querySelector("#korvilCofreAbrir");
    if (abrir) abrir.addEventListener("click", function () {
      abrirComSenha(senhaEl.value).then(function (r) {
        estado.textContent = "Cofre aberto: tudo ligado. " + textoContagem(r);
        setTimeout(fechar, 900);
      }).catch(erro);
    });
    if (senhaEl) senhaEl.focus();
  }

  /* Card em Configurações especiais > Cofre: alternância dos dois
     modos, contagem real e engrenagem para colocar chaves. */
  function montarCard(painel) {
    if (!painel || document.getElementById("korvilCofreCard")) return;
    var card = document.createElement("div");
    card.className = "card"; card.id = "korvilCofreCard";
    card.innerHTML =
      "<h3>Configurações especiais — Cofre</h3>" +
      "<div class=\"sub\" id=\"korvilCofreCardEstado\" role=\"status\"></div>" +
      "<div><button type=\"button\" id=\"korvilCofreModoSenha\">Modo 1: senha do cofre</button>" +
      "<button type=\"button\" id=\"korvilCofreModoAuto\">Modo 2: automático</button></div>" +
      "<input id=\"korvilCofreCardSenha\" type=\"password\" autocomplete=\"current-password\" " +
      "placeholder=\"Senha do cofre (só para abrir ou trocar de modo)\" style=\"" + campo + "\">" +
      "<div class=\"sub\">⚙ Colocar chave nova no cofre (fica guardada para sempre, " +
      "nunca aparece em claro):</div>" +
      "<input id=\"korvilCofreNome\" type=\"text\" placeholder=\"Nome: groq, openai, gemini, github…\" style=\"" + campo + "\">" +
      "<input id=\"korvilCofreValor\" type=\"password\" autocomplete=\"off\" placeholder=\"Chave ou token\" style=\"" + campo + "\">" +
      "<div><button type=\"button\" id=\"korvilCofreGuardar\">Guardar no cofre</button></div>";
    painel.appendChild(card);
    var estado = card.querySelector("#korvilCofreCardEstado");
    var senhaEl = card.querySelector("#korvilCofreCardSenha");
    function dizer(t) { estado.textContent = t; }
    function erro(e) {
      dizer(e && e.message === "senha-errada" ? "Senha errada: o cofre não abriu."
        : e && e.message === "precisa-senha" ? "Digite a senha do cofre para trocar de modo sem perder nada."
        : "Não deu agora: " + (e && e.message ? e.message : e));
    }
    card.querySelector("#korvilCofreModoAuto").addEventListener("click", function () {
      trocarParaAutomatico(senhaEl.value || undefined).then(function (r) {
        dizer("Modo automático ligado, sem apagar nada do cofre. " + textoContagem(r));
        atualizarTela();
      }).catch(erro);
    });
    card.querySelector("#korvilCofreModoSenha").addEventListener("click", function () {
      if (!senhaEl.value) { dizer("Escreva a senha do cofre no campo acima e toque de novo."); return; }
      var caixa = lerCaixa();
      var promessa = caixa && caixa.modo === "senha" && !aberto
        ? abrirComSenha(senhaEl.value)
        : trocarParaSenha(senhaEl.value);
      promessa.then(function (r) {
        dizer("Modo senha do cofre ligado, sem apagar nada. " + textoContagem(r));
        atualizarTela();
      }).catch(erro);
    });
    card.querySelector("#korvilCofreGuardar").addEventListener("click", function () {
      var nome = card.querySelector("#korvilCofreNome").value;
      var valorEl = card.querySelector("#korvilCofreValor");
      guardarChaveNova(nome, valorEl.value, senhaEl.value || undefined).then(function (r) {
        valorEl.value = "";
        dizer("Chave guardada no cofre e ativa. " + textoContagem(r));
        atualizarTela();
      }).catch(erro);
    });
    atualizarCard();
  }
  function atualizarCard() {
    var estado = document.getElementById("korvilCofreCardEstado");
    if (!estado) return;
    var caixa = lerCaixa();
    var modo = !caixa ? "Nenhum modo escolhido ainda."
      : caixa.modo === "senha" ? "Modo 1 (senha do cofre) ligado" + (aberto ? " e aberto." : ", esperando a senha.")
      : "Modo 2 (automático) ligado" + (caixa.reserva ? " (reserva local: este aparelho não guardou a chave não extraível)." : ".");
    estado.textContent = modo + " " + textoContagem(contar());
  }

  /* Chavinha + contagem na barra das APIs, como já era. */
  function atualizarTela() {
    atualizarCard();
    var cfg = lerApis();
    var r = contar();
    var barra = document.getElementById("kaiApiBar");
    var estado = document.getElementById("kaiApiState");
    var chave = document.getElementById("kaiApiSwitch");
    if (estado) estado.textContent = r.vazio ? "cofre vazio neste aparelho"
      : r.apis + (r.apis === 1 ? " API" : " APIs") + " · " + r.tokens +
        (r.tokens === 1 ? " token" : " tokens") + (cfg && cfg.active ? " ativos" : " no cofre (chavinha desligada)");
    if (chave && cfg) chave.setAttribute("aria-checked", cfg.active ? "true" : "false");
    if (barra && cfg) barra.classList.toggle("on", !!cfg.active && !r.vazio);
  }

  function vigiar() {
    var painel = document.getElementById("v139Cfg");
    if (painel) montarCard(painel);
    atualizarTela();
  }

  function iniciar() {
    chavinhaNasceLigada();
    var caixa = lerCaixa();
    if (caixa && caixa.modo === "automatico") {
      abrirAutomatico().then(atualizarTela).catch(function () { atualizarTela(); });
    } else {
      /* Sem senha definida ou modo senha: campo logo no começo.
         Sem senha já ativo funcionando: as chaves que já estão no
         aparelho seguem ativas atrás desta tela. */
      ativar(coletar());
      telaInicial();
    }
    vigiar();
    setInterval(vigiar, 2000);
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", iniciar);
  else iniciar();
})(typeof window !== "undefined" ? window : globalThis);
