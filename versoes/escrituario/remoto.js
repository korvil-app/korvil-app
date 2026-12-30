/* KORVIL — Escrituário remoto (conteúdo 197).
   197, regras do dono: sem Wi-Fi/online ou sem batimento recente
   mostra a chavinha "funcionando offline" (funciona normal, so
   nao posta direto; a fila acumula e, voltando a internet, envia
   tudo junto de uma vez). Botao KORVIL desliga so o aparelho onde
   foi desligado. TV Box ligada/online tem prioridade de postar:
   celular/PC so enfileiram para ela; sem batimento recente dela,
   celular/PC posta direto juntando as edicoes sem conflito
   (rele e reaplica). Pedido "faz agora" do dono entra primeiro,
   sem parar o resto. Refinamento real de hoje: validacao offline
   existente + conferencia online; nao existe IA offline evoluida
   alem disso e nada aqui simula que exista.
   Celular/PC enviam o pedido para a fila remota; a TV Box puxa
   sozinha ao abrir e de tempos em tempos, valida/refina com o
   motor que já existe (escrituario.js) e posta com a permissão
   total do dono, sem aceite repetido e sem ele abrir a tela dela.
   Canal real: versoes/escrituario/fila-remota.json neste mesmo
   repositório. Ler a fila é público e não exige credencial.
   Escrever na fila (enviar pedido, depositar envelope, publicar
   batimento/resultado) exige o token do GitHub guardado só no
   aparelho de quem escreve — nunca em repositório, código ou chat.
   Ativação da chave pelo celular: a TV Box gera o par de chaves
   nela mesma (a privada nunca sai dela); a pública registrada na
   fila recebe, do celular, um envelope cifrado (ECDH P-256 +
   HKDF + AES-GCM, WebCrypto) com o token. Só a TV Box abre.
   Bloqueio honesto do primeiro pareamento: registrar a chave
   pública da TV Box na fila é uma escrita, e escrita no GitHub
   exige credencial. Se a TV Box já tem token guardado nela, ela
   registra sozinha e tudo anda automático. Se não tem, falta um
   passo único inicial (token uma vez nela, ou registrar a pública
   dela uma vez) — sem isso, nenhum canal seguro entrega a chave
   pública dela ao celular sem abrir a tela dela, e este código
   não finge que puxou. Token em claro nunca entra na fila. */
(function (raiz) {
  "use strict";
  var REPO = "korvil-app/korvil-app";
  var CAMINHO_FILA = "versoes/escrituario/fila-remota.json";
  var URL_FILA = "https://api.github.com/repos/" + REPO + "/contents/" + CAMINHO_FILA;
  var CH_TOKEN = "korvil:escrituario:token"; /* mesma chave do 195, intacta */
  var CH_PRIVADA = "korvil:escrituario:tvbox:chave-privada:v1";
  var CH_PUBLICA = "korvil:escrituario:tvbox:chave-publica:v1";
  var CH_PAPEL = "korvil:escrituario:papel:v1";
  var CH_VISTOS = "korvil:escrituario:remoto:vistos:v1";
  var CH_ULTIMO_BATIMENTO = "korvil:escrituario:remoto:ultimo-batimento:v1";
  var JANELA_LIGADA_MS = 20 * 60 * 1000; /* batimento a cada ~15 min */
  /* 197: chaves NOVAS, so somam. Nenhuma chave existente muda de
     nome nem e apagada; cofre/chaves/tokens ficam intactos. */
  var CH_LIGADO = "korvil:aparelho:korvil-ligado:v1";
  var CH_SAIDA = "korvil:escrituario:saida:v1"; /* fila deste aparelho aguardando internet/rota */
  function ligado() { return lerLocal(CH_LIGADO) !== "0"; }
  function definirLigado(v) { gravarLocal(CH_LIGADO, v ? "1" : "0"); return ligado(); }
  function online() {
    try { return !raiz.navigator || navigator.onLine !== false; } catch (e) { return true; }
  }
  function lerSaida() {
    try { var s = JSON.parse(lerLocal(CH_SAIDA) || "[]"); return Array.isArray(s) ? s : []; }
    catch (e) { return []; }
  }
  function gravarSaida(s) { gravarLocal(CH_SAIDA, JSON.stringify(s)); }
  function ordenarPrioridade(lista) {
    return lista.slice().sort(function (a, b) {
      var pa = a.prioridade === "faz-agora" ? 0 : 1, pb = b.prioridade === "faz-agora" ? 0 : 1;
      if (pa !== pb) return pa - pb;
      return String(a.criado_em || a.enviado_em || "") < String(b.criado_em || b.enviado_em || "") ? -1 : 1;
    });
  }
  /* Rota de postagem valendo agora, com o porque (batimento real). */
  function decidirRota(estado, opcoes) {
    opcoes = opcoes || {};
    var ligadoAqui = opcoes.ligado !== undefined ? opcoes.ligado : ligado();
    var onlineAqui = opcoes.online !== undefined ? opcoes.online : online();
    if (!ligadoAqui) return { rota: "pausado", motivo: "KORVIL desligado neste aparelho (só aqui); os outros aparelhos seguem normais." };
    if (!onlineAqui) return { rota: "aguardando-internet", motivo: "Funcionando offline neste aparelho: a fila acumula e envia tudo junto quando a internet voltar." };
    if (estado && estado.ligada && estado.online)
      return { rota: "tvbox", batimento_em: estado.ultimo,
        motivo: "TV Box ligada e online (batimento de " + estado.ultimo + "): ela tem prioridade e posta; este aparelho só enfileira para ela." };
    return { rota: "direto", batimento_em: estado ? estado.ultimo : null,
      motivo: "Sem batimento recente da TV Box" + (estado && estado.ultimo ? " (último: " + estado.ultimo + ")" : "") +
        ": ela não está como prioridade agora, então este aparelho pode postar direto." };
  }

  function ls() { try { return raiz.localStorage || null; } catch (e) { return null; } }
  function lerLocal(ch) { var s = ls(); try { return s ? s.getItem(ch) || "" : ""; } catch (e) { return ""; } }
  function gravarLocal(ch, v) {
    var s = ls(); if (!s) return;
    try { v ? s.setItem(ch, v) : s.removeItem(ch); } catch (e) {}
  }
  function lerToken() { return lerLocal(CH_TOKEN); }
  function papel() { return lerLocal(CH_PAPEL); }
  function definirPapel(p) { gravarLocal(CH_PAPEL, p); }
  function pareceTvBox() {
    if (papel() === "tvbox") return true;
    if (papel() === "emissor") return false;
    var ua = (raiz.navigator && navigator.userAgent) || "";
    if (/android tv|smarttv|smart-tv|tv box|aft[a-z]|bravia|shield/i.test(ua)) return true;
    /* WebView da TV Box: Android sem "Mobile"; celular tem Mobile. */
    return /android/i.test(ua) && !/mobile/i.test(ua);
  }

  function paraB64(bytes) {
    var s = "", i;
    for (i = 0; i < bytes.length; i += 0x8000)
      s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    return btoa(s);
  }
  function deB64(b64) {
    var s = atob(String(b64).replace(/\s/g, "")), bytes = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) bytes[i] = s.charCodeAt(i);
    return bytes;
  }
  function filaVazia() {
    return { formato: "korvil-escrituario-fila-remota-v1", pedidos: [],
      tvbox_chave_publica: null, envelope_chave: null,
      batimento_tvbox: null, execucoes: [] };
  }
  function normalizarFila(f) {
    var base = filaVazia();
    if (!f || typeof f !== "object") return base;
    base.pedidos = Array.isArray(f.pedidos) ? f.pedidos : [];
    base.execucoes = Array.isArray(f.execucoes) ? f.execucoes : [];
    base.tvbox_chave_publica = f.tvbox_chave_publica || null;
    base.envelope_chave = f.envelope_chave || null;
    base.batimento_tvbox = f.batimento_tvbox || null;
    return base;
  }
  function cabecalhos(token) {
    var h = { "Accept": "application/vnd.github+json" };
    if (token) h["Authorization"] = "Bearer " + token;
    return h;
  }
  function buscar() { return raiz.fetch.apply(null, arguments); }

  /* Ler a fila: público, sem credencial. */
  function lerFilaRemota() {
    return buscar(URL_FILA + "?ref=main", { headers: cabecalhos(""), cache: "no-store" })
      .then(function (r) {
        if (r.status === 404) return { fila: filaVazia(), sha: null, existe: false };
        if (!r.ok) throw new Error("GitHub respondeu " + r.status + " ao ler a fila remota.");
        return r.json().then(function (j) {
          var texto = new TextDecoder().decode(deB64(j.content || ""));
          return { fila: normalizarFila(JSON.parse(texto)), sha: j.sha, existe: true };
        });
      });
  }
  /* Escrever a fila: exige token só neste aparelho. Conflito de
     escrita simultânea (409/422): relê e reaplica uma vez. */
  function atualizarFilaRemota(token, mensagem, mutar) {
    if (!token) return Promise.reject(new Error(
      "Sem token neste aparelho: dá para ler a fila, mas escrever nela exige o token guardado só aqui."));
    function tentativa(restam) {
      return lerFilaRemota().then(function (atual) {
        var resultado = mutar(atual.fila);
        if (resultado && resultado.semEscrita) return resultado;
        var corpo = { message: mensagem, branch: "main",
          content: paraB64(new TextEncoder().encode(JSON.stringify(atual.fila, null, 1) + "\n")) };
        if (atual.sha) corpo.sha = atual.sha;
        return buscar(URL_FILA, { method: "PUT", headers: cabecalhos(token),
          body: JSON.stringify(corpo) }).then(function (r) {
          if (r.ok) return resultado;
          if ((r.status === 409 || r.status === 422) && restam > 0) return tentativa(restam - 1);
          return r.text().then(function (t) {
            throw new Error("GitHub recusou escrever na fila (" + r.status + "): " + t.slice(0, 180));
          });
        });
      });
    }
    return tentativa(1);
  }

  /* ---- Envelope cifrado da chave (celular -> TV Box) ---- */
  function sutil() {
    if (!(raiz.crypto && crypto.subtle)) throw new Error("Este aparelho não tem WebCrypto: envelope indisponível aqui.");
    return crypto.subtle;
  }
  function gerarPar() {
    return sutil().generateKey({ name: "ECDH", namedCurve: "P-256" }, true, ["deriveBits"])
      .then(function (par) {
        return Promise.all([
          sutil().exportKey("jwk", par.publicKey),
          sutil().exportKey("jwk", par.privateKey)
        ]).then(function (jwks) { return { publica: jwks[0], privada: jwks[1] }; });
      });
  }
  function garantirParTvBox() {
    var pub = lerLocal(CH_PUBLICA), priv = lerLocal(CH_PRIVADA);
    if (pub && priv) {
      try { return Promise.resolve({ publica: JSON.parse(pub), privada: JSON.parse(priv), novo: false }); }
      catch (e) { /* par quebrado: gera outro abaixo */ }
    }
    return gerarPar().then(function (par) {
      gravarLocal(CH_PUBLICA, JSON.stringify(par.publica));
      gravarLocal(CH_PRIVADA, JSON.stringify(par.privada));
      return { publica: par.publica, privada: par.privada, novo: true };
    });
  }
  function chaveAes(bits, salt) {
    return sutil().importKey("raw", bits, "HKDF", false, ["deriveKey"]).then(function (base) {
      return sutil().deriveKey(
        { name: "HKDF", hash: "SHA-256", salt: salt,
          info: new TextEncoder().encode("korvil-escrituario-envelope-v1") },
        base, { name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
    });
  }
  function cifrarToken(token, publicaJwk) {
    var salt = crypto.getRandomValues(new Uint8Array(16));
    var iv = crypto.getRandomValues(new Uint8Array(12));
    return sutil().generateKey({ name: "ECDH", namedCurve: "P-256" }, true, ["deriveBits"])
      .then(function (efemero) {
        return sutil().importKey("jwk", publicaJwk, { name: "ECDH", namedCurve: "P-256" }, false, [])
          .then(function (publicaTv) {
            return sutil().deriveBits({ name: "ECDH", public: publicaTv }, efemero.privateKey, 256);
          }).then(function (bits) { return chaveAes(bits, salt); })
          .then(function (aes) {
            return sutil().encrypt({ name: "AES-GCM", iv: iv }, aes,
              new TextEncoder().encode(token));
          }).then(function (cifrado) {
            return sutil().exportKey("jwk", efemero.publicKey).then(function (pubEfemera) {
              return { formato: "korvil-escrituario-envelope-v1",
                chave_publica_efemera: pubEfemera,
                salt: paraB64(salt), iv: paraB64(iv),
                dados: paraB64(new Uint8Array(cifrado)) };
            });
          });
      });
  }
  function decifrarToken(envelope, privadaJwk) {
    return sutil().importKey("jwk", privadaJwk, { name: "ECDH", namedCurve: "P-256" }, false, ["deriveBits"])
      .then(function (privada) {
        return sutil().importKey("jwk", envelope.chave_publica_efemera,
          { name: "ECDH", namedCurve: "P-256" }, false, [])
          .then(function (pubEfemera) {
            return sutil().deriveBits({ name: "ECDH", public: pubEfemera }, privada, 256);
          });
      }).then(function (bits) { return chaveAes(bits, deB64(envelope.salt)); })
      .then(function (aes) {
        return sutil().decrypt({ name: "AES-GCM", iv: deB64(envelope.iv) }, aes, deB64(envelope.dados));
      }).then(function (claro) { return new TextDecoder().decode(claro); });
  }

  /* TV Box registra a própria chave pública (escrita: exige token
     nela; sem token, reporta o bloqueio em vez de fingir). */
  function registrarChavePublica() {
    return garantirParTvBox().then(function (par) {
      var token = lerToken();
      if (!token) return { registrado: false, motivo: "sem-token-na-tvbox",
        erro: "A TV Box gerou o par de chaves nela, mas registrar a chave pública na fila é uma escrita e exige credencial. Sem token nela, falta o passo único inicial de pareamento." };
      return atualizarFilaRemota(token, "Escrituário: TV Box registra a chave pública dela", function (fila) {
        var atual = fila.tvbox_chave_publica && fila.tvbox_chave_publica.jwk;
        if (atual && atual.x === par.publica.x && atual.y === par.publica.y)
          return { registrado: true, jaEstava: true, semEscrita: true };
        fila.tvbox_chave_publica = { jwk: par.publica, registrada_em: new Date().toISOString() };
        return { registrado: true };
      });
    });
  }
  /* Celular/PC: cifra o token para a TV Box e deposita só o
     envelope. O token em claro nunca entra na fila. */
  function depositarEnvelope(tokenParaTvBox, tokenEscrita) {
    if (!tokenParaTvBox) return Promise.reject(new Error("Sem chave para ativar: guarde o token neste aparelho primeiro."));
    return lerFilaRemota().then(function (atual) {
      var pub = atual.fila.tvbox_chave_publica && atual.fila.tvbox_chave_publica.jwk;
      if (!pub) throw new Error("A chave pública da TV Box ainda não está registrada na fila: falta o pareamento inicial dela (uma vez). Sem ela, não há para quem cifrar com segurança.");
      return cifrarToken(tokenParaTvBox, pub).then(function (envelope) {
        return atualizarFilaRemota(tokenEscrita || tokenParaTvBox,
          "Escrituário: envelope cifrado da chave para a TV Box", function (fila) {
            fila.envelope_chave = { para: "tvbox", criado_em: new Date().toISOString(), envelope: envelope };
            return { depositado: true };
          });
      });
    });
  }
  /* TV Box puxa o envelope sozinha, abre com a privada dela e
     guarda o token só nela. Depois limpa o envelope da fila. */
  function puxarEnvelope() {
    return lerFilaRemota().then(function (atual) {
      var caixa = atual.fila.envelope_chave;
      if (!caixa || !caixa.envelope) return { puxado: false, motivo: "sem-envelope" };
      var priv = lerLocal(CH_PRIVADA);
      if (!priv) return { puxado: false, motivo: "sem-chave-privada-neste-aparelho" };
      return decifrarToken(caixa.envelope, JSON.parse(priv)).then(function (token) {
        gravarLocal(CH_TOKEN, token);
        return atualizarFilaRemota(token, "Escrituário: TV Box ativou a chave e limpou o envelope",
          function (fila) { fila.envelope_chave = null; return { puxado: true }; })
          .catch(function () { return { puxado: true, aviso: "Chave ativada nela; limpar o envelope da fila falhou e tenta de novo depois." }; });
      }).catch(function () {
        return { puxado: false, motivo: "envelope-nao-abre-neste-aparelho" };
      });
    });
  }

  /* ---- Pedidos do Kai (celular/PC) para a TV Box puxar ---- */
  /* Enviar pedido do celular/PC (197): com a TV Box ligada/online
     so enfileira para ela postar (prioridade dela); sem batimento
     recente dela, posta direto daqui pelo motor existente; offline
     ou desligado aqui, acumula na saida deste aparelho e sai tudo
     junto quando voltar. "faz agora" marca prioridade maxima. */
  function enviarPedido(pacote, tokenOuOpcoes) {
    var opcoes = (tokenOuOpcoes && typeof tokenOuOpcoes === "object") ? tokenOuOpcoes : {};
    var token = opcoes.token || (typeof tokenOuOpcoes === "string" ? tokenOuOpcoes : "") || lerToken();
    var E = raiz.KorvilEscrituario;
    if (E && E.validarOffline) {
      var v = E.validarOffline(pacote);
      if (!v.ok) return Promise.reject(new Error("Pacote segurado antes de enviar: " + v.erros.join(" ")));
    }
    var item = { id: "ped-" + Date.now().toString(36) + "-" + Math.floor(Math.random() * 1e6).toString(36),
      criado_em: new Date().toISOString(),
      prioridade: opcoes.prioridade || pacote.prioridade || "normal", pacote: pacote };
    if (!ligado() || !online() || !token) {
      var saida = lerSaida(); saida.push(item); gravarSaida(saida);
      var rota = decidirRota(null, {});
      return Promise.resolve({ enviado: false, enfileiradoLocal: true, id: item.id,
        prioridade: item.prioridade, rota: token ? rota.rota : "aguardando-token",
        motivo: !token && ligado() && online()
          ? "Sem token neste aparelho: pedido guardado na fila daqui, sai quando o token estiver guardado."
          : rota.motivo, aguardando: saida.length });
    }
    return lerEstadoTvBox().then(function (estado) {
      var rota = decidirRota(estado, {});
      if (rota.rota === "tvbox") {
        return atualizarFilaRemota(token,
          "Escrituário: pedido do Kai para a TV Box (" + (pacote.nome || item.id) + ")", function (fila) {
            fila.pedidos.push({ id: item.id, enviado_em: item.criado_em,
              prioridade: item.prioridade, estado: "aguardando-tvbox", pacote: pacote });
            return { enviado: true, id: item.id, prioridade: item.prioridade,
              rota: "tvbox", motivo: rota.motivo };
          });
      }
      if (!E || !E.postar) throw new Error("Motor do Escrituário (escrituario.js) não carregado neste aparelho.");
      return E.postar(pacote, token).then(function (r) {
        if (r.postado) return { enviado: true, postadoDireto: true, id: item.id,
          prioridade: item.prioridade, rota: "direto", motivo: rota.motivo, arquivos: r.arquivos };
        var s2 = lerSaida(); s2.push(item); gravarSaida(s2);
        return { enviado: false, enfileiradoLocal: true, id: item.id, prioridade: item.prioridade,
          rota: "direto", motivo: rota.motivo + " Postagem direta não saiu (" +
            (r.erros || []).join(" ") + "); ficou na fila deste aparelho.", aguardando: s2.length };
      });
    });
  }
  /* Voltou a internet / religou: envia tudo que acumulou de uma
     vez. Rota TV Box = uma escrita so com todos os pedidos (lote);
     rota direta = posta um a um na ordem, "faz agora" primeiro,
     reaplicando em conflito. Falha fica na saida, sem sumir. */
  function processarSaida(token) {
    token = token || lerToken();
    var itens = ordenarPrioridade(lerSaida());
    if (!itens.length) return Promise.resolve({ processados: 0, aguardando: 0 });
    if (!ligado()) return Promise.resolve({ processados: 0, aguardando: itens.length, rota: "pausado",
      motivo: "KORVIL desligado neste aparelho (só aqui): fila pausada, nada apagado." });
    if (!online()) return Promise.resolve({ processados: 0, aguardando: itens.length,
      rota: "aguardando-internet", motivo: "Funcionando offline: fila aguardando internet." });
    if (!token) return Promise.resolve({ processados: 0, aguardando: itens.length,
      rota: "aguardando-token", motivo: "Sem token neste aparelho: fila guardada, nada postado." });
    return lerEstadoTvBox().then(function (estado) {
      var rota = decidirRota(estado, {});
      if (rota.rota === "tvbox") {
        return atualizarFilaRemota(token,
          "Escrituário: lote de " + itens.length + " pedido(s) para a TV Box", function (fila) {
            itens.forEach(function (item) {
              if (!fila.pedidos.some(function (p) { return p.id === item.id; }))
                fila.pedidos.push({ id: item.id, enviado_em: item.criado_em,
                  prioridade: item.prioridade, estado: "aguardando-tvbox", pacote: item.pacote });
            });
            return { processados: itens.length, rota: "tvbox", motivo: rota.motivo };
          }).then(function (r) {
            gravarSaida([]); r.aguardando = 0; return r;
          });
      }
      var E = raiz.KorvilEscrituario;
      if (!E || !E.postar) throw new Error("Motor do Escrituário (escrituario.js) não carregado neste aparelho.");
      var restantes = [], feitos = 0, cadeia = Promise.resolve();
      itens.forEach(function (item) {
        cadeia = cadeia.then(function () {
          return E.postar(item.pacote, token).then(function (r) {
            if (r.postado) feitos++;
            else { item.ultimo_erro = (r.erros || []).join(" "); restantes.push(item); }
          }).catch(function (e) { item.ultimo_erro = e.message; restantes.push(item); });
        });
      });
      return cadeia.then(function () {
        gravarSaida(restantes);
        return { processados: feitos, aguardando: restantes.length, rota: "direto", motivo: rota.motivo };
      });
    });
  }
  function processarTudo() {
    var E = raiz.KorvilEscrituario;
    return processarSaida().then(function (saida) {
      var filaLocal = (E && E.processarFila) ? E.processarFila() : Promise.resolve([]);
      return filaLocal.then(function () { return { saida: saida }; });
    });
  }
  function lerVistos() {
    try { var v = JSON.parse(lerLocal(CH_VISTOS) || "[]"); return Array.isArray(v) ? v : []; }
    catch (e) { return []; }
  }
  /* TV Box: puxa pedidos aguardando, processa pelo motor do 195
     (valida, compacta, posta com permissão total) e devolve o
     resultado real para a fila. Sem token nela, valida e segura
     local, sem fingir postagem nem resultado remoto. */
  function puxarPedidos() {
    var E = raiz.KorvilEscrituario;
    if (!E) return Promise.reject(new Error("Motor do Escrituário (escrituario.js) não carregado neste aparelho."));
    return lerFilaRemota().then(function (atual) {
      var vistos = lerVistos();
      var pendentes = ordenarPrioridade(atual.fila.pedidos.filter(function (p) {
        return p.estado === "aguardando-tvbox" && vistos.indexOf(p.id) < 0;
      }));
      if (!pendentes.length) return { processados: 0 };
      var resultados = [];
      /* "Faz agora" do dono comeca primeiro e o resto continua ao
         mesmo tempo, sem parar nem travar: duas cadeias juntas,
         a de prioridade na frente. O batimento mostra o pedido
         atual real enquanto executa. */
      var atualExecutando = pendentes[0];
      var avisoExecucao = publicarBatimento(true, { executando: {
        id: atualExecutando.id, nome: atualExecutando.pacote.nome || atualExecutando.id,
        prioridade: atualExecutando.prioridade || "normal",
        aguardando: pendentes.length - 1, desde: new Date().toISOString() } })
        .catch(function () { return {}; });
      function executar(p) {
        return E.receber(p.pacote, { prioridade: p.prioridade || "normal" }).then(function (item) {
          resultados.push({ id: p.id, nome: p.pacote.nome || p.id,
            prioridade: p.prioridade || "normal",
            estado: item.estado, relatorio: item.relatorio || [],
            em: new Date().toISOString() });
          vistos.push(p.id); gravarLocal(CH_VISTOS, JSON.stringify(vistos.slice(-200)));
        });
      }
      function cadeiaDe(lista) {
        var c = Promise.resolve();
        lista.forEach(function (p) { c = c.then(function () { return executar(p); }); });
        return c;
      }
      var prioritarios = pendentes.filter(function (p) { return p.prioridade === "faz-agora"; });
      var normais = pendentes.filter(function (p) { return p.prioridade !== "faz-agora"; });
      return avisoExecucao.then(function () {
        return Promise.all([cadeiaDe(prioritarios), cadeiaDe(normais)]);
      }).then(function () {
        resultados.sort(function (a, b) {
          return (b.prioridade === "faz-agora") - (a.prioridade === "faz-agora");
        });
        var token = lerToken();
        if (!token) return { processados: resultados.length, resultados: resultados,
          aviso: "Processado e segurado local na TV Box: sem token nela, nada foi postado nem devolvido à fila." };
        return atualizarFilaRemota(token, "Escrituário: TV Box executou pedidos da fila", function (fila) {
          resultados.forEach(function (r) {
            fila.pedidos.forEach(function (p) {
              if (p.id === r.id) { p.estado = r.estado; p.relatorio = r.relatorio; p.executado_em = r.em; }
            });
            fila.execucoes.push(r);
          });
          fila.execucoes = fila.execucoes.slice(-50);
          fila.pedidos = fila.pedidos.slice(-50);
          return { processados: resultados.length, resultados: resultados };
        });
      });
    });
  }

  /* ---- Batimento de status da TV Box ---- */
  function tipoConexao() {
    var nav = raiz.navigator || {}, c = nav.connection || {};
    if (c.type) return c.type; /* wifi, ethernet, cellular... quando o aparelho diz */
    if (c.effectiveType) return c.effectiveType;
    return null; /* navegador não soube: não inventa Wi-Fi */
  }
  function montarBatimento(extras) {
    extras = extras || {};
    var filaLocal = [];
    try { filaLocal = (raiz.KorvilEscrituario && KorvilEscrituario.lerFila()) || []; } catch (e) {}
    return { em: new Date().toISOString(),
      online: !!(raiz.navigator && navigator.onLine),
      conexao: tipoConexao(),
      fila_local: filaLocal.length,
      na_fila: filaLocal.filter(function (x) { return x.estado === "na-fila"; }).length,
      segurados: filaLocal.filter(function (x) { return x.estado === "segurado-erro"; }).length,
      ligado: ligado(),
      executando: extras.executando || null,
      conteudo_versionCode: 197 };
  }
  function publicarBatimento(forcar, extras) {
    var token = lerToken();
    if (!token) return Promise.resolve({ publicado: false, motivo: "sem-token-na-tvbox",
      aviso: "Batimento fica só local: publicar exige token guardado na TV Box." });
    var ultimo = Number(lerLocal(CH_ULTIMO_BATIMENTO) || 0);
    if (!forcar && Date.now() - ultimo < 15 * 60 * 1000)
      return Promise.resolve({ publicado: false, motivo: "recente" });
    var batimento = montarBatimento(extras);
    return atualizarFilaRemota(token, "Escrituário: batimento da TV Box", function (fila) {
      fila.batimento_tvbox = batimento;
      return { publicado: true, batimento: batimento };
    }).then(function (r) {
      gravarLocal(CH_ULTIMO_BATIMENTO, String(Date.now()));
      return r;
    });
  }
  /* Estado para o widget: so diz ligada com batimento recente.
     Sem Wi-Fi/online ou sem batimento recente mostra a chavinha
     "funcionando offline" — funciona normal, so nao posta direto;
     nao e erro e nunca inventa ligada. */
  function estadoTvBox(fila, agoraMs, opcoes) {
    opcoes = opcoes || {};
    var onlineAqui = opcoes.online !== undefined ? opcoes.online : online();
    var ligadoAqui = opcoes.ligado !== undefined ? opcoes.ligado : ligado();
    var saidaAqui = opcoes.saida !== undefined ? opcoes.saida : lerSaida().length;
    var b = fila && fila.batimento_tvbox;
    var estado;
    if (!b || !b.em) estado = { ligada: false, conhecida: false, ultimo: null, online: false };
    else {
      var idade = (agoraMs || Date.now()) - Date.parse(b.em);
      if (!(idade >= 0) || idade > JANELA_LIGADA_MS)
        estado = { ligada: false, conhecida: true, ultimo: b.em, online: false };
      else estado = { ligada: true, conhecida: true, ultimo: b.em, online: !!b.online,
        conexao: b.conexao || null, executando: b.executando || null,
        fila_tvbox: b.fila_local || 0 };
    }
    var rota = decidirRota(estado, { ligado: ligadoAqui, online: onlineAqui });
    estado.rota = rota.rota; estado.motivo_rota = rota.motivo;
    estado.batimento_em = estado.ultimo;
    estado.ligado_neste_aparelho = ligadoAqui;
    estado.online_neste_aparelho = onlineAqui;
    estado.fila_saida_neste_aparelho = saidaAqui;
    var filaTxt = saidaAqui ? " • " + saidaAqui + " na fila aguardando" : "";
    if (!ligadoAqui)
      estado.texto = "KORVIL desligado neste aparelho (só aqui)" + filaTxt;
    else if (!onlineAqui)
      estado.texto = "🔑 funcionando offline neste aparelho" + filaTxt +
        " • envia tudo junto quando a internet voltar";
    else if (estado.ligada && estado.online) {
      var partes = ["TV Box ligada", "online"];
      if (estado.conexao) partes.push(estado.conexao === "wifi" ? "Wi-Fi" : estado.conexao);
      estado.texto = partes.join(" • ") + " • rota: TV Box posta" + filaTxt;
    } else if (estado.ligada)
      estado.texto = "🔑 TV Box funcionando offline (batimento de " + estado.ultimo +
        ") • rota: este aparelho pode postar direto" + filaTxt;
    else
      estado.texto = "🔑 funcionando offline — TV Box sem batimento recente" +
        (estado.ultimo ? " (último: " + estado.ultimo + ")" : "") +
        " • rota: este aparelho pode postar direto" + filaTxt;
    if (estado.executando)
      estado.texto += " • executando agora: " + (estado.executando.nome || estado.executando.id) +
        (estado.executando.prioridade === "faz-agora" ? " (faz agora)" : "") +
        (estado.executando.aguardando ? " • +" + estado.executando.aguardando + " na fila dela" : "");
    return estado;
  }
  function lerEstadoTvBox() {
    return lerFilaRemota().then(function (atual) {
      var estado = estadoTvBox(atual.fila);
      estado.execucoes = (atual.fila.execucoes || []).slice(-5).reverse();
      estado.pedidos_aguardando = atual.fila.pedidos.filter(function (p) {
        return p.estado === "aguardando-tvbox";
      }).length;
      estado.pedidos_prioridade = atual.fila.pedidos.filter(function (p) {
        return p.estado === "aguardando-tvbox" && p.prioridade === "faz-agora";
      }).length;
      estado.chave_publica_registrada = !!atual.fila.tvbox_chave_publica;
      estado.envelope_aguardando = !!atual.fila.envelope_chave;
      return estado;
    });
  }

  /* Agente automático da TV Box: roda com o app aberto nela (o
     conteúdo chega por cima sozinho). Gera o par, puxa envelope,
     registra a pública se já tem token, puxa pedidos e bate o
     status. Nada disso pede aceite nem abre tela nova. */
  function agenteTvBox() {
    if (!pareceTvBox()) return Promise.resolve({ agente: false, motivo: "este aparelho não é a TV Box" });
    if (!ligado()) return Promise.resolve({ agente: false, rota: "pausado",
      motivo: "KORVIL desligado na TV Box (só nela): agente pausado, cofre e chaves intactos; religar retoma o acumulado." });
    if (!online()) return Promise.resolve({ agente: false, rota: "aguardando-internet",
      motivo: "🔑 TV Box funcionando offline: valida e guarda na fila; voltando a internet, junta offline + online + APIs e envia tudo de uma vez." });
    return garantirParTvBox()
      .then(function () { return puxarEnvelope().catch(function () { return {}; }); })
      .then(function () { return registrarChavePublica().catch(function (e) { return { erro: e.message }; }); })
      .then(function (registro) {
        return puxarPedidos().catch(function (e) { return { erro: e.message }; })
          .then(function (pedidos) {
            return publicarBatimento(false).catch(function (e) { return { erro: e.message }; })
              .then(function (batimento) {
                return { agente: true, registro: registro, pedidos: pedidos, batimento: batimento };
              });
          });
      });
  }

  var api = {
    lerFilaRemota: lerFilaRemota, atualizarFilaRemota: atualizarFilaRemota,
    enviarPedido: enviarPedido, puxarPedidos: puxarPedidos,
    gerarPar: gerarPar, garantirParTvBox: garantirParTvBox,
    cifrarToken: cifrarToken, decifrarToken: decifrarToken,
    registrarChavePublica: registrarChavePublica,
    depositarEnvelope: depositarEnvelope, puxarEnvelope: puxarEnvelope,
    publicarBatimento: publicarBatimento, montarBatimento: montarBatimento,
    estadoTvBox: estadoTvBox, lerEstadoTvBox: lerEstadoTvBox,
    agenteTvBox: agenteTvBox, pareceTvBox: pareceTvBox,
    ligado: ligado, definirLigado: definirLigado, online: online,
    lerSaida: lerSaida, processarSaida: processarSaida, processarTudo: processarTudo,
    decidirRota: decidirRota, ordenarPrioridade: ordenarPrioridade,
    papel: papel, definirPapel: definirPapel, lerToken: lerToken,
    filaVazia: filaVazia, normalizarFila: normalizarFila
  };
  raiz.KorvilEscrituarioRemoto = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
