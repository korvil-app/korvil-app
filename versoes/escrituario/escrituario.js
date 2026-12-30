/* KORVIL — Escrituário (Escrituário físico), primeira parte real.
   Desenho do dono: celular e computador enviam o pacote para o
   Escrituário; se foi enviado a ela, já está permitido (permissão
   total dele, sem aceite repetido aqui dentro). Ela valida/refina:
   confere sintaxe, versão igual nas três (celular, Escrituário físico,
   computador) e destinos nos repositórios originais. Estando certo
   e com o token guardado só neste aparelho, posta direto no GitHub
   e os três aparelhos pegam atualizado por cima ao abrir. Estando
   errado, segura na fila mostrando o erro. Sem token ou sem
   internet, valida, compacta e espera na fila — nunca finge postar.
   Token: colado uma vez só neste aparelho, fica só local
   (localStorage deste aparelho), nunca vai para chat, repositório
   ou código publicado. Botão apaga quando ele quiser.
   Compactação binária em camadas com acompanhamento: pacote ->
   gzip (CompressionStream, quando o aparelho tem) -> base64, com
   tamanho antes/depois e SHA-256 de cada camada. Sem
   CompressionStream, guarda sem comprimir e diz isso na tela.
   Limite honesto: isto não criptografa a conta do GitHub nem
   implanta os arquivos inteiros no Escrituário físico; os originais ficam nos
   repositórios donos, aqui fica a fila e a cópia compactada. */
(function (raiz) {
  "use strict";
  var CH_FILA = "korvil:escrituario:fila:v1";
  var CH_TOKEN = "korvil:escrituario:token";
  var DONOS = { "korvil-app": true, "sistemak": true };
  /* 197: botao KORVIL por aparelho. Chave NOVA, so soma: desligar
     aqui pausa so este aparelho e nao apaga cofre/chaves/token. */
  var CH_LIGADO = "korvil:aparelho:korvil-ligado:v1";
  function ligado() {
    try { return localStorage.getItem(CH_LIGADO) !== "0"; } catch (e) { return true; }
  }
  function definirLigado(v) {
    try { localStorage.setItem(CH_LIGADO, v ? "1" : "0"); } catch (e) {}
    return ligado();
  }
  function online() {
    try { return typeof navigator === "undefined" || navigator.onLine !== false; }
    catch (e) { return true; }
  }

  function lerFila() {
    try { var f = JSON.parse(localStorage.getItem(CH_FILA) || "[]"); return Array.isArray(f) ? f : []; }
    catch (e) { return []; }
  }
  function gravarFila(f) { try { localStorage.setItem(CH_FILA, JSON.stringify(f)); } catch (e) {} }
  function lerToken() { try { return localStorage.getItem(CH_TOKEN) || ""; } catch (e) { return ""; } }
  function gravarToken(t) {
    /* 198: token guardado fica para sempre. Valor vazio nao apaga
       nada; atualizacao nenhuma desliga, exclui ou pede de novo. */
    try { if (t) localStorage.setItem(CH_TOKEN, t); } catch (e) {}
  }

  /* Validação offline real, sem rede: estrutura, caminhos seguros,
     sintaxe JS/JSON de cada arquivo e versão igual nas três. */
  function validarOffline(pacote) {
    var erros = [], avisos = [];
    if (!pacote || typeof pacote !== "object") return { ok: false, erros: ["Pacote vazio ou não é objeto JSON."], avisos: [] };
    if (!pacote.nome) erros.push("Pacote sem nome.");
    var v = pacote.versoes || {};
    var tres = [v.celular, v.tvbox, v.computador];
    if (tres.some(function (x) { return typeof x !== "number"; }))
      erros.push("Falta a versão das três (celular, Escrituário físico, computador).");
    else if (!(tres[0] === tres[1] && tres[1] === tres[2]))
      erros.push("Versão diferente nas três: celular " + tres[0] + ", Escrituário físico " + tres[1] + ", computador " + tres[2] + ". Tem que ser o mesmo número.");
    if (typeof pacote.conteudo_versionCode === "number" && tres[0] !== pacote.conteudo_versionCode)
      erros.push("conteudo_versionCode (" + pacote.conteudo_versionCode + ") diferente da versão das três (" + tres[0] + ").");
    var destinos = pacote.destinos;
    if (!Array.isArray(destinos) || !destinos.length) erros.push("Pacote sem arquivos/destinos.");
    (destinos || []).forEach(function (d, i) {
      var onde = "Arquivo " + (i + 1) + " (" + (d && d.caminho || "?") + "): ";
      if (!d || typeof d !== "object") { erros.push(onde + "destino inválido."); return; }
      var partes = String(d.repo || "").split("/");
      if (partes.length !== 2 || !DONOS[partes[0]] || !partes[1])
        erros.push(onde + "repositório fora dos do dono (korvil-app/… ou sistemak/…): " + d.repo);
      var caminho = String(d.caminho || "");
      if (!caminho || caminho.charAt(0) === "/" || caminho.indexOf("..") >= 0 || caminho.indexOf("\\") >= 0)
        erros.push(onde + "caminho inseguro ou vazio.");
      if (d.acao !== "novo" && d.acao !== "atualizar")
        erros.push(onde + "ação tem que ser \"novo\" ou \"atualizar\".");
      if (typeof d.conteudo !== "string") { erros.push(onde + "conteúdo tem que ser texto."); return; }
      if (/\.m?js$/i.test(caminho)) {
        try { new Function(d.conteudo); }
        catch (e) { erros.push(onde + "sintaxe JS quebrada: " + e.message); }
      }
      if (/\.json$/i.test(caminho)) {
        try { JSON.parse(d.conteudo); }
        catch (e) { erros.push(onde + "JSON quebrado: " + e.message); }
      }
    });
    return { ok: !erros.length, erros: erros, avisos: avisos };
  }

  function paraBase64(bytes) {
    var s = "", i;
    for (i = 0; i < bytes.length; i += 0x8000)
      s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    return btoa(s);
  }
  function deBase64(b64) {
    var s = atob(b64), bytes = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) bytes[i] = s.charCodeAt(i);
    return bytes;
  }
  function sha256Hex(bytes) {
    if (!(raiz.crypto && crypto.subtle)) return Promise.resolve("");
    return crypto.subtle.digest("SHA-256", bytes).then(function (h) {
      return Array.prototype.map.call(new Uint8Array(h), function (b) {
        return ("0" + b.toString(16)).slice(-2);
      }).join("");
    }).catch(function () { return ""; });
  }
  function comprimir(bytes) {
    if (typeof CompressionStream === "undefined")
      return Promise.resolve({ bytes: bytes, metodo: "sem-compressao (aparelho sem CompressionStream)" });
    var fluxo = new Blob([bytes]).stream().pipeThrough(new CompressionStream("gzip"));
    return new Response(fluxo).arrayBuffer().then(function (buf) {
      return { bytes: new Uint8Array(buf), metodo: "gzip" };
    }).catch(function () { return { bytes: bytes, metodo: "sem-compressao (gzip falhou)" }; });
  }
  function descomprimir(bytes, metodo) {
    if (metodo !== "gzip" || typeof DecompressionStream === "undefined")
      return Promise.resolve(bytes);
    var fluxo = new Blob([bytes]).stream().pipeThrough(new DecompressionStream("gzip"));
    return new Response(fluxo).arrayBuffer().then(function (buf) { return new Uint8Array(buf); });
  }

  /* Camadas: JSON do pacote -> bytes -> gzip -> base64 guardado,
     com tamanho e SHA-256 de cada camada para acompanhar. */
  function compactarPacote(pacote) {
    var texto = JSON.stringify(pacote);
    var original = new TextEncoder().encode(texto);
    return Promise.all([sha256Hex(original), comprimir(original)]).then(function (r) {
      return sha256Hex(r[1].bytes).then(function (hashCompactado) {
        return {
          formato: "korvil-escrituario-pacote-v1",
          metodo: r[1].metodo,
          tamanho_original: original.length,
          tamanho_compactado: r[1].bytes.length,
          sha256_original: r[0],
          sha256_compactado: hashCompactado,
          dados_base64: paraBase64(r[1].bytes)
        };
      });
    });
  }
  function descompactarPacote(guardado) {
    var bytes = deBase64(guardado.dados_base64);
    return sha256Hex(bytes).then(function (hash) {
      if (guardado.sha256_compactado && hash && hash !== guardado.sha256_compactado)
        throw new Error("SHA-256 do compactado não confere: cópia alterada ou quebrada.");
      return descomprimir(bytes, guardado.metodo);
    }).then(function (original) {
      return sha256Hex(original).then(function (hash) {
        if (guardado.sha256_original && hash && hash !== guardado.sha256_original)
          throw new Error("SHA-256 do original não confere depois de descompactar.");
        return JSON.parse(new TextDecoder().decode(original));
      });
    });
  }

  function cabecalhos(token) {
    var h = { "Accept": "application/vnd.github+json" };
    if (token) h["Authorization"] = "Bearer " + token;
    return h;
  }
  function urlConteudo(d) {
    return "https://api.github.com/repos/" + d.repo + "/contents/" +
      d.caminho.split("/").map(encodeURIComponent).join("/") +
      "?ref=" + encodeURIComponent(d.branch || "main");
  }
  /* Conferência online dos destinos: existe ou é novo, arquivo por
     arquivo, antes de postar qualquer coisa. */
  function conferirDestinos(pacote, token) {
    return Promise.all(pacote.destinos.map(function (d) {
      return fetch(urlConteudo(d), { headers: cabecalhos(token), cache: "no-store" })
        .then(function (r) {
          if (r.status === 200) return r.json().then(function (j) { return { destino: d, existe: true, sha: j.sha }; });
          if (r.status === 404) return { destino: d, existe: false, sha: null };
          return { destino: d, existe: null, erro: "GitHub respondeu " + r.status + " ao conferir " + d.caminho };
        })
        .catch(function () { return { destino: d, existe: null, erro: "Sem internet para conferir " + d.caminho }; });
    })).then(function (conferidos) {
      var erros = [];
      conferidos.forEach(function (c) {
        if (c.erro) erros.push(c.erro);
        else if (c.destino.acao === "novo" && c.existe)
          erros.push(c.destino.caminho + " já existe em " + c.destino.repo + " e o pacote diz \"novo\": segurado para não sobrescrever.");
        else if (c.destino.acao === "atualizar" && !c.existe)
          erros.push(c.destino.caminho + " não existe em " + c.destino.repo + " e o pacote diz \"atualizar\".");
      });
      return { ok: !erros.length, erros: erros, conferidos: conferidos };
    });
  }

  /* Postar direto, sem aceite repetido: pacote enviado a ela já
     está permitido. Só posta validado, conferido e com token. */
  function postar(pacote, token) {
    if (!ligado()) return Promise.resolve({ postado: false, motivo: "desligado-neste-aparelho", erros: ["KORVIL desligado neste aparelho (só aqui): fila pausada, cofre e chaves intactos."] });
    if (!online()) return Promise.resolve({ postado: false, motivo: "offline", erros: ["Funcionando offline: validado e guardado na fila, aguardando internet para enviar tudo junto."] });
    if (!token) return Promise.resolve({ postado: false, motivo: "sem-token", erros: ["Sem token neste aparelho: validado e guardado na fila, não postado."] });
    var v = validarOffline(pacote);
    if (!v.ok) return Promise.resolve({ postado: false, motivo: "invalido", erros: v.erros });
    return conferirDestinos(pacote, token).then(function (conf) {
      if (!conf.ok) return { postado: false, motivo: "destino", erros: conf.erros };
      var feitos = [];
      var fila = Promise.resolve();
      /* Conflito de escrita (celular e computador ao mesmo tempo):
         rele o sha atual do arquivo e reaplica esta edicao por
         cima, sem perder a do outro aparelho. */
      function postarArquivo(c, sha, restam) {
        var corpo = {
          message: pacote.mensagem || ("Escrituário: " + pacote.nome),
          content: paraBase64(new TextEncoder().encode(c.destino.conteudo)),
          branch: c.destino.branch || "main"
        };
        if (sha) corpo.sha = sha;
        return fetch("https://api.github.com/repos/" + c.destino.repo + "/contents/" +
            c.destino.caminho.split("/").map(encodeURIComponent).join("/"),
          { method: "PUT", headers: cabecalhos(token), body: JSON.stringify(corpo) })
          .then(function (r) {
            if (r.ok) { feitos.push(c.destino.repo + "/" + c.destino.caminho); return; }
            if ((r.status === 409 || r.status === 422) && restam > 0)
              return fetch(urlConteudo(c.destino), { headers: cabecalhos(token), cache: "no-store" })
                .then(function (r2) {
                  if (r2.status === 200) return r2.json().then(function (j) {
                    return postarArquivo(c, j.sha, restam - 1); });
                  if (r2.status === 404) return postarArquivo(c, null, restam - 1);
                  throw new Error("GitHub respondeu " + r2.status + " ao reler " + c.destino.caminho);
                });
            return r.text().then(function (t) {
              throw new Error("GitHub recusou " + c.destino.caminho + " (" + r.status + "): " + t.slice(0, 200));
            });
          });
      }
      conf.conferidos.forEach(function (c) {
        fila = fila.then(function () { return postarArquivo(c, c.existe ? c.sha : null, 2); });
      });
      return fila.then(function () { return { postado: true, arquivos: feitos, erros: [] }; })
        .catch(function (e) { return { postado: false, motivo: "github", erros: [e.message], arquivos: feitos }; });
    });
  }

  /* Fila: entra, valida, compacta, guarda a cópia neste aparelho e,
     havendo token e internet, posta direto. Erro segura na fila. */
  function receber(pacote, opcoes) {
    var v = validarOffline(pacote);
    return compactarPacote(pacote).then(function (guardado) {
      var item = {
        id: "esc-" + Date.now().toString(36) + "-" + Math.floor(Math.random() * 1e9).toString(36),
        nome: pacote.nome || "(sem nome)",
        recebido_em: new Date().toISOString(),
        estado: v.ok ? "na-fila" : "segurado-erro",
        prioridade: (opcoes && opcoes.prioridade) || pacote.prioridade || "normal",
        relatorio: v.erros.slice(),
        compactado: guardado,
        pacote: pacote
      };
      var fila = lerFila(); fila.push(item); gravarFila(fila);
      if (!v.ok) return item;
      return processarItem(item.id).then(function () {
        return lerFila().filter(function (x) { return x.id === item.id; })[0] || item;
      });
    });
  }
  function processarItem(id) {
    var fila = lerFila();
    var item = fila.filter(function (x) { return x.id === id; })[0];
    if (!item || item.estado === "postado" || item.estado === "segurado-erro") return Promise.resolve(item);
    return postar(item.pacote, lerToken()).then(function (r) {
      var f2 = lerFila();
      f2.forEach(function (x) {
        if (x.id !== id) return;
        if (r.postado) { x.estado = "postado"; x.relatorio = ["Postado: " + r.arquivos.join(", ")]; x.postado_em = new Date().toISOString(); }
        else if (r.motivo === "sem-token" || r.motivo === "offline" ||
                 r.motivo === "desligado-neste-aparelho") { x.estado = "na-fila"; x.relatorio = r.erros; }
        else { x.estado = "segurado-erro"; x.relatorio = r.erros; }
      });
      gravarFila(f2);
      return f2.filter(function (x) { return x.id === id; })[0];
    });
  }
  /* Lote: voltou a internet (ou religou), processa tudo que
     acumulou de uma vez; "faz agora" do dono vai primeiro. */
  function processarFila() {
    if (!ligado() || !online()) return Promise.resolve(lerFila());
    var ids = lerFila().filter(function (x) { return x.estado === "na-fila"; })
      .sort(function (a, b) {
        return (b.prioridade === "faz-agora") - (a.prioridade === "faz-agora");
      }).map(function (x) { return x.id; });
    var p = Promise.resolve();
    ids.forEach(function (id) { p = p.then(function () { return processarItem(id); }); });
    return p.then(lerFila);
  }

  var api = {
    validarOffline: validarOffline, compactarPacote: compactarPacote,
    descompactarPacote: descompactarPacote, conferirDestinos: conferirDestinos,
    postar: postar, receber: receber, processarFila: processarFila,
    lerFila: lerFila, gravarFila: gravarFila,
    ligado: ligado, definirLigado: definirLigado, online: online,
    temToken: function () { return !!lerToken(); },
    gravarToken: gravarToken
  };
  raiz.KorvilEscrituario = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
