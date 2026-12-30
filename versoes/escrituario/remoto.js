/* KORVIL — Escrituário remoto (conteúdo 202).
   198, regras do dono: sem Wi-Fi/online ou sem batimento recente
   mostra a chavinha "funcionando offline" (funciona normal, so
   nao posta direto; a fila acumula e, voltando a internet, envia
   tudo junto de uma vez). Botao KORVIL desliga so o aparelho onde
   foi desligado. Escrituário físico ligada/online tem prioridade de postar:
   celular/PC so enfileiram para ela; sem batimento recente dela,
   celular/PC posta direto juntando as edicoes sem conflito
   (rele e reaplica). Pedido "faz agora" do dono entra primeiro,
   sem parar o resto. Refinamento real de hoje: validacao offline
   existente + conferencia online; nao existe IA offline evoluida
   alem disso e nada aqui simula que exista.
   Celular/PC enviam o pedido para a fila remota; o Escrituário físico puxa
   sozinha ao abrir e de tempos em tempos, valida/refina com o
   motor que já existe (escrituario.js) e posta com a permissão
   total do dono, sem aceite repetido e sem ele abrir a tela dela.
   Canal real: versoes/escrituario/fila-remota.json neste mesmo
   repositório. Ler a fila é público e não exige credencial.
   Escrever na fila (enviar pedido, depositar envelope, publicar
   batimento/resultado) exige o token do GitHub guardado só no
   aparelho de quem escreve — nunca em repositório, código ou chat.
   Ativação da chave pelo celular: o Escrituário físico gera o par de chaves
   nela mesma (a privada nunca sai dela); a pública registrada na
   fila recebe, do celular, um envelope cifrado (ECDH P-256 +
   HKDF + AES-GCM, WebCrypto) com o token. Só o Escrituário físico abre.
   Bloqueio honesto do primeiro pareamento: registrar a chave
   pública do Escrituário físico na fila é uma escrita, e escrita no GitHub
   exige credencial. Se o Escrituário físico já tem token guardado nela, ela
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
  /* 197/198: chaves NOVAS, so somam. Nenhuma chave existente muda de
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
        motivo: "Escrituário físico ligada e online (batimento de " + estado.ultimo + "): ela tem prioridade e posta; este aparelho só enfileira para ela." };
    return { rota: "direto", batimento_em: estado ? estado.ultimo : null,
      motivo: "Sem batimento recente do Escrituário físico" + (estado && estado.ultimo ? " (último: " + estado.ultimo + ")" : "") +
        ": ela não está como prioridade agora, então este aparelho pode postar direto." };
  }

  function ls() { try { return raiz.localStorage || null; } catch (e) { return null; } }
  function lerLocal(ch) { var s = ls(); try { return s ? s.getItem(ch) || "" : ""; } catch (e) { return ""; } }
  function gravarLocal(ch, v) {
    /* 198: nunca apaga chave de armazenamento. Valor vazio/null nao
       remove nada: cofre, chaves e tokens ficam para sempre, em
       nenhuma versao a atualizacao desliga ou exclui. */
    var s = ls(); if (!s || v === null || v === undefined || v === "") return;
    try { s.setItem(ch, String(v)); } catch (e) {}
  }
  function lerToken() { return lerLocal(CH_TOKEN); }
  function papel() { return lerLocal(CH_PAPEL); }
  function definirPapel(p) { gravarLocal(CH_PAPEL, p); }
  function pareceTvBox() {
    if (papel() === "tvbox") return true;
    if (papel() === "emissor") return false;
    var ua = (raiz.navigator && navigator.userAgent) || "";
    if (/android tv|smarttv|smart-tv|tv box|aft[a-z]|bravia|shield/i.test(ua)) return true;
    /* WebView do Escrituário físico: Android sem "Mobile"; celular tem Mobile. */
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
      batimento_tvbox: null, execucoes: [],
      /* 198: chave uma vez so para os tres aparelhos. Campos NOVOS,
         somam sem renomear nem apagar os de cima. */
      aparelhos_chaves_publicas: {}, envelopes: [],
      aparelhos_confirmados: {} };
  }
  function normalizarFila(f) {
    var base = filaVazia();
    if (!f || typeof f !== "object") return base;
    /* Preserva qualquer campo que esta versao nao conhece: escrever
       a fila nunca apaga registro de outra versao/aparelho. */
    Object.keys(f).forEach(function (k) { base[k] = f[k]; });
    base.pedidos = Array.isArray(f.pedidos) ? f.pedidos : [];
    base.execucoes = Array.isArray(f.execucoes) ? f.execucoes : [];
    base.tvbox_chave_publica = f.tvbox_chave_publica || null;
    base.envelope_chave = f.envelope_chave || null;
    base.batimento_tvbox = f.batimento_tvbox || null;
    base.aparelhos_chaves_publicas =
      (f.aparelhos_chaves_publicas && typeof f.aparelhos_chaves_publicas === "object")
        ? f.aparelhos_chaves_publicas : {};
    base.envelopes = Array.isArray(f.envelopes) ? f.envelopes : [];
    base.aparelhos_confirmados =
      (f.aparelhos_confirmados && typeof f.aparelhos_confirmados === "object")
        ? f.aparelhos_confirmados : {};
    /* Legado: chave publica antiga do Escrituario fisico conta como
       registro dele, sem precisar registrar de novo. */
    if (!base.aparelhos_chaves_publicas.escrituario && base.tvbox_chave_publica)
      base.aparelhos_chaves_publicas.escrituario = base.tvbox_chave_publica;
    return base;
  }
  function cabecalhos(token) {
    var h = { "Accept": "application/vnd.github+json" };
    if (token) h["Authorization"] = "Bearer " + token;
    return h;
  }
  function buscar() {
    var promessa = raiz.fetch.apply(null, arguments);
    /* Registro real de uso de API pelo Escrituario fisico: toda
       chamada que ele faz a API do GitHub fica registrada nele
       (provedor, hora, ok). O batimento mostra isso; sem registro,
       mostra que nao ha uso registrado, sem inventar. */
    try {
      if (aparelhoAtual() === "escrituario" && promessa && promessa.then)
        promessa.then(function (r) { registrarUsoApi("github", !!(r && r.ok)); },
                      function () { registrarUsoApi("github", false); });
    } catch (e) {}
    return promessa;
  }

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

  /* ---- Envelope cifrado da chave (celular -> Escrituário físico) ---- */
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

  /* Compatibilidade 196/197: os nomes antigos seguem valendo e
     delegam para a chave-uma-vez dos tres aparelhos (198). */
  function registrarChavePublica() { return registrarChavePublicaAparelho("escrituario"); }
  function depositarEnvelope(tokenParaEscrituario, tokenEscrita) {
    return enviarChaveUmaVez({ tipo: "token-github", valor: tokenParaEscrituario },
      { tokenEscrita: tokenEscrita, somentePara: ["escrituario"] });
  }
  function puxarEnvelope() { return puxarEnvelopes(); }

  /* ---- Pedidos do Kai (celular/PC) para o Escrituário físico puxar ---- */
  /* Enviar pedido do celular/PC (197): com o Escrituário físico ligada/online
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
          "Escrituário: pedido do Kai para o Escrituário físico (" + (pacote.nome || item.id) + ")", function (fila) {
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
     vez. Roto Escrituário físico = uma escrita so com todos os pedidos (lote);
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
          "Escrituário: lote de " + itens.length + " pedido(s) para o Escrituário físico", function (fila) {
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
  /* Escrituário físico: puxa pedidos aguardando, processa pelo motor do 195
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
          aviso: "Processado e segurado local no Escrituário físico: sem token nela, nada foi postado nem devolvido à fila." };
        return atualizarFilaRemota(token, "Escrituário: Escrituário físico executou pedidos da fila", function (fila) {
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

  /* ---- Batimento de status do Escrituário físico ---- */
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
      aparelho: "escrituario",
      tem_token: !!lerToken(),
      apis_guardadas: idsApisGuardadas(),
      usando_api: estadoUsoApi(),
      conteudo_versionCode: 202 };
  }
  function publicarBatimento(forcar, extras) {
    var token = lerToken();
    if (!token) return Promise.resolve({ publicado: false, motivo: "sem-token-na-tvbox",
      aviso: "Batimento fica só local: publicar exige token guardado no Escrituário físico." });
    var ultimo = Number(lerLocal(CH_ULTIMO_BATIMENTO) || 0);
    if (!forcar && Date.now() - ultimo < 15 * 60 * 1000)
      return Promise.resolve({ publicado: false, motivo: "recente" });
    var batimento = montarBatimento(extras);
    return atualizarFilaRemota(token, "Escrituário: batimento do Escrituário físico", function (fila) {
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
      var partes = ["Escrituário físico ligada", "online"];
      if (estado.conexao) partes.push(estado.conexao === "wifi" ? "Wi-Fi" : estado.conexao);
      estado.texto = partes.join(" • ") + " • rota: Escrituário físico posta" + filaTxt;
    } else if (estado.ligada)
      estado.texto = "🔑 Escrituário físico funcionando offline (batimento de " + estado.ultimo +
        ") • rota: este aparelho pode postar direto" + filaTxt;
    else
      estado.texto = "🔑 funcionando offline — Escrituário físico sem batimento recente" +
        (estado.ultimo ? " (último: " + estado.ultimo + ")" : "") +
        " • rota: este aparelho pode postar direto" + filaTxt;
    var ua = b && b.usando_api;
    estado.usando_api = ua || null;
    if (estado.ligada && ua && ua.ultima_em)
      estado.texto += ua.agora
        ? " • usando API agora (" + (ua.provedor || "api") + ")"
        : " • última API registrada por ele: " + (ua.provedor || "api") + " em " + ua.ultima_em;
    else if (estado.ligada)
      estado.texto += " • sem uso de API registrado por ele ainda";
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
      estado.envelope_aguardando = !!atual.fila.envelope_chave ||
        (atual.fila.envelopes || []).length > 0;
      estado.aparelhos = estadoChavesAparelhos(atual.fila);
      estado.envelopes_aguardando = (atual.fila.envelopes || []).length;
      return estado;
    });
  }


  /* ---- 198: chave/token e chaves de API, uma vez so, tres aparelhos ----
     Enviada uma vez de qualquer um dos tres (celular, Escrituario
     fisico, computador), chega cifrada aos outros dois e fica salva
     para sempre no cofre de cada um. Cada aparelho gera o par dele
     localmente (a privada nunca sai dele) e registra a publica na
     fila; escrita na fila exige a credencial guardada so no aparelho
     que escreve. Sem credencial para registrar, a tela mostra o
     pareamento pendente daquele aparelho, sem simular. Quem ja tem a
     chave salva nunca e sobrescrito nem pede de novo; reenvio so
     preenche quem ainda nao confirmou. Token/chave em claro nunca em
     repositorio, chat ou codigo: na fila so envelope cifrado
     (ECDH P-256 + HKDF + AES-GCM, o mesmo do 196). */
  var APARELHOS = [
    { id: "celular", nome: "celular" },
    { id: "escrituario", nome: "Escrituário físico" },
    { id: "computador", nome: "computador" }
  ];
  var CH_APARELHO = "korvil:escrituario:aparelho:v1";
  var CH_APIS = "korvil-kai-api"; /* cofre de APIs ja existente no index, intacto */
  var CH_CONFIRMADO_LOCAL = "korvil:escrituario:chave-confirmada:v1";
  var CH_API_USO = "korvil:escrituario:api-ultimo-uso:v1";
  function nomeAparelho(id) {
    var a = APARELHOS.filter(function (x) { return x.id === id; })[0];
    return a ? a.nome : id;
  }
  function aparelhoAtual() {
    var salvo = lerLocal(CH_APARELHO);
    if (APARELHOS.some(function (a) { return a.id === salvo; })) return salvo;
    if (pareceTvBox()) return "escrituario";
    var ua = (raiz.navigator && navigator.userAgent) || "";
    if (/windows|macintosh|linux x11|cros/i.test(ua) && !/android|mobile/i.test(ua))
      return "computador";
    return "celular";
  }
  function definirAparelho(id) {
    if (!APARELHOS.some(function (a) { return a.id === id; })) return aparelhoAtual();
    gravarLocal(CH_APARELHO, id);
    definirPapel(id === "escrituario" ? "tvbox" : "emissor"); /* papel antigo, intacto */
    return id;
  }
  function chavesPar(id) {
    if (id === "escrituario") return { privada: CH_PRIVADA, publica: CH_PUBLICA };
    return { privada: "korvil:escrituario:" + id + ":chave-privada:v1",
             publica: "korvil:escrituario:" + id + ":chave-publica:v1" };
  }
  function garantirParAparelho(id) {
    id = id || aparelhoAtual();
    var ch = chavesPar(id), pub = lerLocal(ch.publica), priv = lerLocal(ch.privada);
    if (pub && priv) {
      try { return Promise.resolve({ aparelho: id, publica: JSON.parse(pub),
        privada: JSON.parse(priv), novo: false }); }
      catch (e) { /* par quebrado: gera outro abaixo, sem apagar o resto do cofre */ }
    }
    return gerarPar().then(function (par) {
      gravarLocal(ch.publica, JSON.stringify(par.publica));
      gravarLocal(ch.privada, JSON.stringify(par.privada));
      return { aparelho: id, publica: par.publica, privada: par.privada, novo: true };
    });
  }
  function garantirParTvBox() { return garantirParAparelho("escrituario"); }
  function lerCofreApis() {
    try { var c = JSON.parse(lerLocal(CH_APIS) || "null");
      return (c && typeof c === "object") ? c : { active: false, apis: {} }; }
    catch (e) { return { active: false, apis: {} }; }
  }
  function idsApisGuardadas() {
    var c = lerCofreApis(), ids = [];
    Object.keys(c.apis || {}).forEach(function (id) {
      if (c.apis[id] && c.apis[id].key) ids.push(id);
    });
    return ids;
  }
  function confirmadoLocal() {
    try { return JSON.parse(lerLocal(CH_CONFIRMADO_LOCAL) || "{}") || {}; }
    catch (e) { return {}; }
  }
  /* O que este aparelho ja tem salvo no cofre dele (para sempre). */
  function temNoCofre(tipo, apiId) {
    if (tipo === "token-github") return !!lerToken();
    if (tipo === "chave-api") return idsApisGuardadas().indexOf(apiId) >= 0;
    if (tipo === "chaves-api") return idsApisGuardadas().length > 0;
    return false;
  }
  /* Guarda no cofre deste aparelho sem sobrescrever o que ja existe:
     chave ja salva fica, nunca e trocada sem o dono mandar. */
  function guardarNoCofre(segredo) {
    var guardado = [], jaTinha = [];
    if (segredo.tipo === "token-github") {
      if (lerToken()) jaTinha.push("token-github");
      else { gravarLocal(CH_TOKEN, segredo.valor); guardado.push("token-github"); }
    }
    var apis = {};
    if (segredo.tipo === "chave-api" && segredo.id) apis[segredo.id] = segredo.valor;
    if (segredo.tipo === "chaves-api" && segredo.apis) apis = segredo.apis;
    var ids = Object.keys(apis);
    if (ids.length) {
      var cofre = lerCofreApis(); cofre.apis = cofre.apis || {};
      ids.forEach(function (id) {
        if (!apis[id]) return;
        if (cofre.apis[id] && cofre.apis[id].key) { jaTinha.push(id); return; }
        cofre.apis[id] = Object.assign({}, cofre.apis[id] || {},
          { key: apis[id], on: true });
        guardado.push(id);
      });
      if (guardado.length) { cofre.active = true; gravarLocal(CH_APIS, JSON.stringify(cofre)); }
    }
    var conf = confirmadoLocal();
    if (segredo.tipo === "token-github") conf.token = true;
    conf.apis = Array.from(new Set((conf.apis || []).concat(idsApisGuardadas())));
    conf.em = new Date().toISOString();
    gravarLocal(CH_CONFIRMADO_LOCAL, JSON.stringify(conf));
    return { guardado: guardado, jaTinha: jaTinha };
  }
  function registrarUsoApi(provedor, ok) {
    gravarLocal(CH_API_USO, JSON.stringify(
      { provedor: provedor || "api", ok: !!ok, em: new Date().toISOString() }));
  }
  function estadoUsoApi(agoraMs) {
    var u = null;
    try { u = JSON.parse(lerLocal(CH_API_USO) || "null"); } catch (e) {}
    if (!u || !u.em) return { agora: false, provedor: null, ultima_em: null, ok: null };
    var idade = (agoraMs || Date.now()) - Date.parse(u.em);
    return { agora: idade >= 0 && idade <= 2 * 60 * 1000,
      provedor: u.provedor || "api", ultima_em: u.em, ok: !!u.ok };
  }
  /* Estado honesto por aparelho, a partir da fila real. */
  function estadoChavesAparelhos(fila) {
    fila = normalizarFila(fila);
    return APARELHOS.map(function (a) {
      var reg = fila.aparelhos_chaves_publicas[a.id];
      var conf = fila.aparelhos_confirmados[a.id] || {};
      var envelopes = fila.envelopes.filter(function (e) { return e.para === a.id; }).length;
      return { aparelho: a.id, nome: a.nome, registrado: !!reg,
        registrado_em: reg ? reg.registrada_em || null : null,
        token_confirmado: !!conf.token,
        apis_confirmadas: conf.apis || [],
        confirmado_em: conf.em || null,
        envelopes_aguardando: envelopes,
        pendente: !reg
          ? "Pareamento pendente do " + a.nome + ": abrir o KORVIL nele uma vez com a chave/token ja guardada nele para ele registrar a chave publica dele. Sem isso nao ha para quem cifrar, e nada e simulado."
          : (!conf.token && !envelopes
              ? "Registrado; ainda sem confirmacao de chave salva no cofre dele."
              : null) };
    });
  }
  function registrarChavePublicaAparelho(id) {
    id = id || aparelhoAtual();
    return garantirParAparelho(id).then(function (par) {
      var token = lerToken();
      if (!token) return { registrado: false, aparelho: id, motivo: "sem-credencial-neste-aparelho",
        erro: "O " + nomeAparelho(id) + " gerou o par de chaves nele, mas registrar a chave pública na fila é uma escrita e exige a credencial guardada só nele. Passo único: guardar a chave/token nele uma vez (ou receber o envelope depois que ele registrar); sem isso o pareamento dele fica pendente, sem simular." };
      return atualizarFilaRemota(token,
        "Escrituário: " + nomeAparelho(id) + " registra a chave pública dele", function (fila) {
          var atual = fila.aparelhos_chaves_publicas[id] &&
            fila.aparelhos_chaves_publicas[id].jwk;
          if (atual && atual.x === par.publica.x && atual.y === par.publica.y)
            return { registrado: true, aparelho: id, jaEstava: true, semEscrita: true };
          fila.aparelhos_chaves_publicas[id] =
            { jwk: par.publica, registrada_em: new Date().toISOString() };
          if (id === "escrituario")
            fila.tvbox_chave_publica = fila.aparelhos_chaves_publicas[id];
          return { registrado: true, aparelho: id };
        });
    });
  }
  /* Enviar uma vez so: cifra um envelope para cada outro aparelho
     registrado que ainda nao confirmou ter a chave. Quem ja tem nao
     recebe de novo; quem nao registrou fica pendente nomeado. */
  function enviarChaveUmaVez(segredo, opcoes) {
    opcoes = opcoes || {};
    if (!segredo || !(segredo.valor || segredo.apis))
      return Promise.reject(new Error("Sem chave para enviar: guarde a chave/token neste aparelho primeiro (uma vez só)."));
    var eu = aparelhoAtual();
    guardarNoCofre(segredo); /* quem envia tambem guarda no cofre dele, sem sobrescrever */
    var tokenEscrita = opcoes.tokenEscrita || lerToken() ||
      (segredo.tipo === "token-github" ? segredo.valor : "");
    if (!tokenEscrita)
      return Promise.reject(new Error("Sem credencial neste aparelho para escrever na fila: a chave ficou guardada no cofre daqui, mas o envelope para os outros exige a credencial guardada só aqui."));
    return lerFilaRemota().then(function (atual) {
      var fila = atual.fila, destinos = [], pendentes = [], jaTem = [];
      APARELHOS.forEach(function (a) {
        if (a.id === eu) return;
        if (opcoes.somentePara && opcoes.somentePara.indexOf(a.id) < 0) return;
        var conf = fila.aparelhos_confirmados[a.id] || {};
        var confirmado = segredo.tipo === "token-github" ? !!conf.token
          : segredo.tipo === "chave-api"
            ? (conf.apis || []).indexOf(segredo.id) >= 0
            : Object.keys(segredo.apis || {}).every(function (id) {
                return (conf.apis || []).indexOf(id) >= 0; });
        if (confirmado) { jaTem.push(a.id); return; }
        var reg = fila.aparelhos_chaves_publicas[a.id];
        if (!reg || !reg.jwk) {
          pendentes.push({ aparelho: a.id, nome: a.nome,
            passo: "Abrir o KORVIL no " + a.nome + " uma vez com a chave/token já guardada nele para ele registrar a chave pública dele; depois enviar de novo preenche só ele." });
          return;
        }
        destinos.push({ aparelho: a.id, nome: a.nome, jwk: reg.jwk });
      });
      if (!destinos.length)
        return { enviado: false, de: eu, envelopes: 0, jaTem: jaTem, pendentes: pendentes,
          motivo: jaTem.length && !pendentes.length
            ? "Os outros aparelhos já confirmaram a chave salva no cofre deles: nada reenviado, ninguém pede de novo."
            : "Nenhum outro aparelho registrado ainda: envelope não depositado para quem não tem chave pública registrada." };
      var texto = JSON.stringify(segredo);
      return Promise.all(destinos.map(function (d) {
        return cifrarToken(texto, d.jwk).then(function (envelope) {
          return { id: "env-" + Date.now().toString(36) + "-" +
              Math.floor(Math.random() * 1e9).toString(36),
            para: d.aparelho, de: eu, tipo: segredo.tipo,
            api_id: segredo.id || null, criado_em: new Date().toISOString(),
            envelope: envelope };
        });
      })).then(function (novos) {
        return atualizarFilaRemota(tokenEscrita,
          "Escrituário: envelope cifrado da chave para " +
            novos.map(function (e) { return nomeAparelho(e.para); }).join(" e "),
          function (fila2) {
            novos.forEach(function (e) { fila2.envelopes.push(e); });
            /* Legado 196: Escrituario fisico em versao anterior puxa
               o token pelo campo antigo, sem perder a entrega. */
            var paraEscrituario = novos.filter(function (e) {
              return e.para === "escrituario" && e.tipo === "token-github"; })[0];
            if (paraEscrituario)
              fila2.envelope_chave = { para: "tvbox", criado_em: paraEscrituario.criado_em,
                envelope: paraEscrituario.envelope, legado_de: paraEscrituario.id };
            return { enviado: true, de: eu, envelopes: novos.length,
              para: novos.map(function (e) { return e.para; }),
              jaTem: jaTem, pendentes: pendentes };
          });
      });
    });
  }
  /* Puxar envelopes deste aparelho: abre so com a privada dele,
     guarda no cofre dele para sempre (sem sobrescrever quem ja tem),
     confirma na fila e limpa o envelope. Falha de escrita nao perde
     a chave ja guardada: confirma na proxima abertura. */
  function puxarEnvelopes() {
    var eu = aparelhoAtual();
    return garantirParAparelho(eu).then(function (par) {
      return lerFilaRemota().then(function (atual) {
        var meus = (atual.fila.envelopes || []).filter(function (e) { return e.para === eu; });
        var legado = (eu === "escrituario" && atual.fila.envelope_chave &&
          atual.fila.envelope_chave.envelope &&
          !meus.some(function (e) { return e.id === atual.fila.envelope_chave.legado_de; }))
          ? atual.fila.envelope_chave : null;
        if (!meus.length && !legado) {
          /* Ja tem chave salva e nenhuma confirmacao na fila: confirma
             uma vez, para ninguem reenviar nem pedir de novo. */
          var confFila = atual.fila.aparelhos_confirmados[eu] || {};
          if (lerToken() && !confFila.token)
            return confirmarNaFila(eu, []).then(function () {
              return { puxado: false, aparelho: eu, motivo: "ja-tinha-confirmado-agora" };
            }).catch(function () {
              return { puxado: false, aparelho: eu, motivo: "ja-tinha-sem-confirmar" };
            });
          return { puxado: false, aparelho: eu, motivo: "sem-envelope" };
        }
        var resultados = [], cadeia = Promise.resolve();
        meus.forEach(function (caixa) {
          cadeia = cadeia.then(function () {
            return decifrarToken(caixa.envelope, par.privada).then(function (texto) {
              var segredo;
              try { segredo = JSON.parse(texto); }
              catch (e) { segredo = { tipo: "token-github", valor: texto }; }
              var r = guardarNoCofre(segredo);
              resultados.push({ id: caixa.id, tipo: segredo.tipo,
                guardado: r.guardado, jaTinha: r.jaTinha });
            }).catch(function () {
              resultados.push({ id: caixa.id, erro: "envelope-nao-abre-neste-aparelho" });
            });
          });
        });
        if (legado) cadeia = cadeia.then(function () {
          return decifrarToken(legado.envelope, par.privada).then(function (texto) {
            var segredo;
            try { segredo = JSON.parse(texto); }
            catch (e) { segredo = { tipo: "token-github", valor: texto }; }
            var r = guardarNoCofre(segredo);
            resultados.push({ id: "legado", tipo: segredo.tipo,
              guardado: r.guardado, jaTinha: r.jaTinha });
          }).catch(function () {
            resultados.push({ id: "legado", erro: "envelope-nao-abre-neste-aparelho" });
          });
        });
        return cadeia.then(function () {
          var abertos = resultados.filter(function (r) { return !r.erro; })
            .map(function (r) { return r.id; });
          if (!abertos.length)
            return { puxado: false, aparelho: eu, resultados: resultados,
              motivo: "envelope-nao-abre-neste-aparelho" };
          return confirmarNaFila(eu, abertos).then(function () {
            return { puxado: true, aparelho: eu, resultados: resultados };
          }).catch(function () {
            return { puxado: true, aparelho: eu, resultados: resultados,
              aviso: "Chave guardada no cofre deste aparelho para sempre; confirmar/limpar o envelope na fila falhou e tenta de novo ao abrir." };
          });
        });
      });
    });
  }
  function confirmarNaFila(eu, idsAbertos) {
    var token = lerToken();
    if (!token) return Promise.reject(new Error("sem-credencial-para-confirmar"));
    return atualizarFilaRemota(token,
      "Escrituário: " + nomeAparelho(eu) + " guardou a chave no cofre e limpou o envelope",
      function (fila) {
        fila.envelopes = (fila.envelopes || []).filter(function (e) {
          return !(e.para === eu && idsAbertos.indexOf(e.id) >= 0);
        });
        if (eu === "escrituario" && fila.envelope_chave &&
            (idsAbertos.indexOf("legado") >= 0 ||
             idsAbertos.indexOf(fila.envelope_chave.legado_de) >= 0))
          fila.envelope_chave = null;
        var conf = fila.aparelhos_confirmados[eu] || {};
        if (lerToken()) conf.token = true;
        conf.apis = Array.from(new Set((conf.apis || []).concat(idsApisGuardadas())));
        conf.em = new Date().toISOString();
        fila.aparelhos_confirmados[eu] = conf;
        return { confirmado: true, aparelho: eu };
      });
  }

  /* Agente de cada aparelho (198): ao abrir e ao voltar online,
     gera o par dele se ainda nao tem, puxa envelopes para ele,
     guarda no cofre dele para sempre e registra a chave publica
     dele se ja tem credencial. No Escrituario fisico tambem puxa
     pedidos e publica batimento: o funcionamento real e dentro
     dele; celular/computador sao visualizacao + cofre deles.
     Ja tendo chave salva, nunca pede de novo nem sobrescreve. */
  function agenteAparelho() {
    var eu = aparelhoAtual();
    if (!ligado()) return Promise.resolve({ agente: false, aparelho: eu, rota: "pausado",
      motivo: "KORVIL desligado neste aparelho (só aqui): agente pausado, cofre e chaves intactos; religar retoma o acumulado." });
    if (!online()) return Promise.resolve({ agente: false, aparelho: eu, rota: "aguardando-internet",
      motivo: "🔑 funcionando offline neste aparelho: cofre e fila guardados; voltando a internet, reconecta sozinho com a chave salva, sem pedir de novo." });
    return garantirParAparelho(eu)
      .then(function () { return puxarEnvelopes().catch(function (e) { return { erro: e.message }; }); })
      .then(function (envelopes) {
        return registrarChavePublicaAparelho(eu)
          .catch(function (e) { return { registrado: false, erro: e.message }; })
          .then(function (registro) {
            if (eu !== "escrituario")
              return { agente: true, aparelho: eu, envelopes: envelopes, registro: registro };
            return puxarPedidos().catch(function (e) { return { erro: e.message }; })
              .then(function (pedidos) {
                return publicarBatimento(false).catch(function (e) { return { erro: e.message }; })
                  .then(function (batimento) {
                    return { agente: true, aparelho: eu, envelopes: envelopes,
                      registro: registro, pedidos: pedidos, batimento: batimento };
                  });
              });
          });
      });
  }
  function agenteTvBox() { return agenteAparelho(); }
  /* Voltou online: reconecta sozinho offline + online + APIs com
     a chave ja salva no cofre, sem pedir nada de novo. */
  function reconectar() {
    return agenteAparelho().then(function (agente) {
      return processarTudo().then(function (tudo) {
        return { agente: agente, saida: tudo.saida };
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
    APARELHOS: APARELHOS, aparelhoAtual: aparelhoAtual, definirAparelho: definirAparelho,
    nomeAparelho: nomeAparelho, garantirParAparelho: garantirParAparelho,
    registrarChavePublicaAparelho: registrarChavePublicaAparelho,
    enviarChaveUmaVez: enviarChaveUmaVez, puxarEnvelopes: puxarEnvelopes,
    estadoChavesAparelhos: estadoChavesAparelhos, guardarNoCofre: guardarNoCofre,
    temNoCofre: temNoCofre, idsApisGuardadas: idsApisGuardadas,
    registrarUsoApi: registrarUsoApi, estadoUsoApi: estadoUsoApi,
    agenteAparelho: agenteAparelho, reconectar: reconectar,
    filaVazia: filaVazia, normalizarFila: normalizarFila
  };
  raiz.KorvilEscrituarioRemoto = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
