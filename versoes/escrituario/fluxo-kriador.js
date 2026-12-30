/* KORVIL conteudo 213 — fluxo PEDIDO DO K-RIADOR, so por dentro.
   Sem layout novo, sem caixa nova: o layout e o widget nativo que ja
   existem ficam exatamente como estao.
   Fluxo do dono: ele manda a mensagem no chat de qualquer IA dele
   (ou para o K-T.P); a mensagem exata entra direto nas execucoes do
   Escrituario/widget como PEDIDO DO K-RIADOR (atuais no topo,
   anteriores embaixo, "na hora/faz agora" primeiro sem parar as
   outras); o Escrituario refina com todas as chaves do cofre e posta
   direto no repositorio/arquivo certo de cada IA, devolvendo
   atualizado a celular, computador e Escrituario.
   Chaves/token reativados uma vez so pela engrenagem do cofre no
   chat valem para todas as IAs, para o dono/Escrituario e para o
   K-T.P: propagam cifrados aos tres aparelhos (envelope existente),
   ficam salvos para sempre e nunca sao desativados/excluidos em
   atualizacao. Chave/token nunca em chat, nunca em repositorio
   publico, nunca colados manualmente na tela do Escrituario.
   Limite honesto: sem chave/token no cofre ou sem internet, o pedido
   fica na fila mostrando o estado real; nada finge que postou. */
(function (raiz) {
  "use strict";
  if (raiz.KorvilFluxoKriador) return;
  var VERSAO = 213;
  var CH_PEDIDOS = "korvil-pedidos";
  var CH_EXEC = "korvil:execucoes:v1";
  var CH_TOKEN = "korvil:escrituario:token-github:v1";
  var CH_TOKEN_EXP = "korvil:escrituario:token-expira:v1";
  var CH_APIS = "korvil-kai-api";
  var DONOS = { "korvil-app": true, "sistemak": true };
  /* IA dona -> repositorio dela (cada IA so a sua parte no repo dela;
     os outros so pontes, sem duplicar). */
  var ROTAS = [
    [/voz|fala|audio|microfone|ouvir|konversa/i, "K-ONVERSA", "korvil-app/konversa"],
    [/camera|gesto|olho|rosto|scanner|labial|\bkor\b/i, "KOR", "korvil-app/kor"],
    [/imagem|foto|video|editar|anuncio|marketing|k-?editor/i, "K-EDITOR", "korvil-app/keditor"],
    [/loja|produto|vender|marketplace/i, "K.L", "korvil-app/kloja"],
    [/comida|delivery|restaurante|komfome/i, "K-OMFOME", "korvil-app/komfome"],
    [/saude|beleza|cuidado|kalma/i, "K-ALMA", "korvil-app/kalma"],
    [/dinheiro|carteira|pix|pagamento|kuantus/i, "K-UANTUS", "korvil-app/kuantus"],
    [/casa|lampada|plugue|alexa|omega/i, "OMEGA", "korvil-app/omega"],
    [/curso|aula|aluno/i, "KORVIL", "korvil-app/korvil-app"],
    [/dados|banco|sql|kbd/i, "K-B.D", "korvil-app/kbd"],
    [/ouvir|clone|klone/i, "K-LONE", "korvil-app/klone"],
    [/codigo|linguagem|kod|conector/i, "KOD", "korvil-app/kod"],
    [/forja|ferramenta/i, "FORJA", "korvil-app/forja"],
    [/alfa|cerebro|memoria|escrituario|estrutuario/i, "ALFA", "korvil-app/alfa"]
  ];
  function ls() { try { return raiz.localStorage || null; } catch (e) { return null; } }
  function ler(ch, padrao) {
    try { var v = ls() && ls().getItem(ch); return v == null ? padrao : v; }
    catch (e) { return padrao; }
  }
  function gravar(ch, v) { try { if (ls()) ls().setItem(ch, v); } catch (e) {} }
  function lerJson(ch, padrao) {
    try { var v = JSON.parse(ler(ch, "null")); return v == null ? padrao : v; }
    catch (e) { return padrao; }
  }
  function pareceSegredo(t) {
    return /BEGIN (RSA )?PRIVATE KEY/.test(t) ||
      /\b(ghp_|github_pat_|gsk_|sk-or-|sk-ant-|xai-|AIza|AQ\.)[A-Za-z0-9_\-]{8,}/.test(t) ||
      /\b(GROQ|OPENAI|GEMINI|OPENROUTER|ANTHROPIC|CLAUDE|XAI|GROK|DEEPSEEK|CLOUDFLARE|GITHUB)\s*=\s*\S{8,}/i.test(t);
  }
  function prioridadeDe(t) {
    return /\b(na hora|faz agora|agora mesmo|priorit[aá]rio)\b/i.test(t) ? "faz-agora" : "normal";
  }
  function rotaDe(texto, origem) {
    var alvo = String(origem || "") + " " + String(texto || "");
    for (var i = 0; i < ROTAS.length; i++)
      if (ROTAS[i][0].test(alvo)) return { ia: ROTAS[i][1], repo: ROTAS[i][2] };
    return { ia: "K-A.I", repo: "korvil-app/kai" };
  }
  /* Execucoes: atuais no topo, anteriores embaixo; concluido fica no
     topo em azul neon (estado "concluido" para o widget pintar). */
  function registrarExecucao(item) {
    var lista = lerJson(CH_EXEC, []);
    if (!Array.isArray(lista)) lista = [];
    lista = lista.filter(function (x) { return x.id !== item.id; });
    if (item.prioridade === "faz-agora" && item.estado !== "concluido") {
      var idx = lista.findIndex(function (x) { return x.prioridade !== "faz-agora"; });
      if (idx < 0) lista.push(item); else lista.splice(idx, 0, item);
    } else lista.unshift(item);
    gravar(CH_EXEC, JSON.stringify(lista.slice(0, 100)));
    var pedidos = lerJson(CH_PEDIDOS, []);
    if (!Array.isArray(pedidos)) pedidos = [];
    pedidos = pedidos.filter(function (x) { return x.id !== item.id; });
    pedidos.unshift({ id: item.id, titulo: "PEDIDO DO K-RIADOR", texto: item.texto,
      prioridade: item.prioridade === "faz-agora", estado: item.estado, quando: item.quando,
      tarefa: item.tarefa || "", relatorio: item.relatorio || [] });
    gravar(CH_PEDIDOS, JSON.stringify(pedidos.slice(0, 100)));
    return item;
  }
  function atualizarExecucao(id, estado, relatorio) {
    var lista = lerJson(CH_EXEC, []);
    var item = null;
    (Array.isArray(lista) ? lista : []).forEach(function (x) {
      if (x.id === id) { x.estado = estado; if (relatorio) x.relatorio = relatorio; item = x; }
    });
    if (item) registrarExecucao(item);
    return item;
  }
  /* Cofre: todas as chaves guardadas valem para todas as IAs. */
  function cofre() {
    var c = lerJson(CH_APIS, null) || { active: false, apis: {} };
    if (!c.apis) c.apis = {};
    return c;
  }
  function apisAtivas() {
    var c = cofre();
    return Object.keys(c.apis).filter(function (id) {
      var a = c.apis[id];
      return a && a.key && a.endpoint && a.model && id !== "github";
    }).map(function (id) { return Object.assign({ id: id }, c.apis[id]); });
  }
  function b64u(bytes) {
    var s = "";
    new Uint8Array(bytes).forEach(function (b) { s += String.fromCharCode(b); });
    return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
  }
  function pemBytes(pem) {
    var b64 = String(pem).replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
    var bin = atob(b64), bytes = new Uint8Array(bin.length);
    for (var i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    return bytes;
  }
  /* Token do GitHub nasce por dentro a partir da chave do cofre
     (korvil-genesis), sem ele colar token e sem aceite repetido. */
  function tokenDoCofre() {
    var atual = ler(CH_TOKEN, "");
    var exp = Number(ler(CH_TOKEN_EXP, "0")) || 0;
    if (atual && exp > Date.now() + 60000) return Promise.resolve(atual);
    var c = cofre();
    var pem = (c.genesis && c.genesis.pem) ||
      (c.apis.github && /PRIVATE KEY/.test(c.apis.github.key || "") ? c.apis.github.key : "");
    if (atual && !pem) return Promise.resolve(atual);
    if (!pem || !(raiz.crypto && crypto.subtle)) return Promise.resolve(atual || "");
    var agora = Math.floor(Date.now() / 1000);
    var cab = b64u(new TextEncoder().encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
    var corpo = b64u(new TextEncoder().encode(JSON.stringify(
      { iat: agora - 60, exp: agora + 540, iss: (c.genesis && c.genesis.appId) || "6335737" })));
    return crypto.subtle.importKey("pkcs8", pemBytes(pem),
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"])
      .then(function (chave) {
        return crypto.subtle.sign("RSASSA-PKCS1-v1_5", chave,
          new TextEncoder().encode(cab + "." + corpo));
      })
      .then(function (sig) {
        var jwt = cab + "." + corpo + "." + b64u(sig);
        var hj = { Authorization: "Bearer " + jwt, Accept: "application/vnd.github+json" };
        return fetch("https://api.github.com/app/installations", { headers: hj })
          .then(function (r) { return r.json(); })
          .then(function (insts) {
            var inst = (insts || []).filter(function (i) {
              return i.account && DONOS[i.account.login];
            })[0] || (insts || [])[0];
            if (!inst) throw new Error("sem instalacao do korvil-genesis");
            return fetch("https://api.github.com/app/installations/" + inst.id + "/access_tokens",
              { method: "POST", headers: hj });
          })
          .then(function (r) { return r.json(); })
          .then(function (j) {
            if (!j.token) throw new Error("GitHub nao devolveu token");
            gravar(CH_TOKEN, j.token);
            gravar(CH_TOKEN_EXP, String(Date.parse(j.expires_at || "") || (Date.now() + 50 * 60000)));
            return j.token;
          });
      })
      .catch(function () { return atual || ""; });
  }
  /* Reativar pela engrenagem: todas as chaves do cofre + token
     propagam cifrados aos outros aparelhos pelo envelope existente
     e reativam o Escrituario com permissao total permanente. */
  function reativarCofre() {
    var R = raiz.KorvilEscrituarioRemoto;
    return tokenDoCofre().then(function (token) {
      if (!R || !R.enviarChaveUmaVez) return { reativado: !!token, propagado: false,
        motivo: "motor do Escrituario ainda nao carregado neste aparelho" };
      var c = cofre(), apis = {};
      Object.keys(c.apis).forEach(function (id) {
        if (c.apis[id] && c.apis[id].key && id !== "github") apis[id] = c.apis[id].key;
      });
      var cadeia = Promise.resolve([]);
      if (token) cadeia = cadeia.then(function (r) {
        return R.enviarChaveUmaVez({ tipo: "token-github", valor: token },
          { tokenEscrita: token }).then(function (x) { r.push(x); return r; })
          .catch(function (e) { r.push({ erro: e.message }); return r; });
      });
      if (Object.keys(apis).length) cadeia = cadeia.then(function (r) {
        return R.enviarChaveUmaVez({ tipo: "chaves-api", apis: apis },
          { tokenEscrita: token }).then(function (x) { r.push(x); return r; })
          .catch(function (e) { r.push({ erro: e.message }); return r; });
      });
      return cadeia.then(function (resultados) {
        return { reativado: !!token, propagado: true, resultados: resultados,
          apis: Object.keys(apis) };
      });
    });
  }
  /* Refinar com as APIs do cofre: pede o arquivo certo em JSON.
     Sem API valida ou sem JSON valido, segura na fila com o estado
     real; nunca inventa arquivo nem finge postagem. */
  function refinar(texto, rota) {
    var apis = apisAtivas();
    if (!apis.length) return Promise.reject(new Error(
      "Sem chave de API ativa no cofre: pedido guardado na fila, aguardando reativar pela engrenagem."));
    var sistema = "Voce e o Escrituario do KORVIL. Responda SOMENTE JSON valido, sem markdown: " +
      "{\"repo\":\"" + rota.repo + "\",\"caminho\":\"pasta/nova-funcao/index.html\",\"acao\":\"novo\",\"conteudo\":\"...\"}. " +
      "Um arquivo novo so, na pasta da funcao pedida, dentro do repositorio da IA dona (" + rota.ia +
      "). Nunca apague nem sobrescreva arquivo existente. Conteudo real e funcionando, nada de exemplo falso.";
    var cadeia = Promise.reject(new Error(""));
    apis.forEach(function (api) {
      cadeia = cadeia.catch(function () {
        return fetch(api.endpoint, { method: "POST",
          headers: { "Content-Type": "application/json", Authorization: "Bearer " + api.key },
          body: JSON.stringify({ model: api.model, messages: [
            { role: "system", content: sistema },
            { role: "user", content: texto }] }) })
          .then(function (r) { return r.json().then(function (j) { return { ok: r.ok, j: j }; }); })
          .then(function (res) {
            var reply = res.j && res.j.choices && res.j.choices[0] &&
              res.j.choices[0].message && res.j.choices[0].message.content;
            if (!res.ok || !reply) throw new Error("API " + api.id + " sem resposta valida");
            var m = String(reply).match(/\{[\s\S]*\}/);
            var destino = JSON.parse(m ? m[0] : reply);
            var partes = String(destino.repo || "").split("/");
            if (partes.length !== 2 || !DONOS[partes[0]] ||
                typeof destino.conteudo !== "string" || !destino.caminho ||
                String(destino.caminho).indexOf("..") >= 0)
              throw new Error("API " + api.id + " devolveu destino invalido");
            destino.acao = "novo";
            return destino;
          });
      });
    });
    return cadeia;
  }
  function executar(item) {
    var R = raiz.KorvilEscrituarioRemoto;
    var rota = rotaDe(item.texto, item.origem);
    return tokenDoCofre().then(function (token) {
      return refinar(item.texto, rota).then(function (destino) {
        var pacote = { nome: "PEDIDO DO K-RIADOR", tipo: "mensagem-kriador",
          mensagem: item.texto, origem: item.origem || "", ia: rota.ia,
          prioridade: item.prioridade, conteudo_versionCode: VERSAO,
          versoes: { celular: VERSAO, tvbox: VERSAO, computador: VERSAO },
          destinos: [destino] };
        if (R && R.enviarPedido)
          return R.enviarPedido(pacote, { token: token, prioridade: item.prioridade });
        var E = raiz.KorvilEscrituario;
        if (E && E.receber) return E.receber(pacote, { prioridade: item.prioridade });
        throw new Error("Motor do Escrituario nao carregado neste aparelho.");
      });
    }).then(function (r) {
      var postado = !!(r && (r.postadoDireto || r.estado === "postado"));
      atualizarExecucao(item.id, postado ? "concluido" : "executando",
        [postado ? "Postado no repositorio certo e devolvido atualizado aos tres."
                 : "Na fila do Escrituario: " + ((r && r.motivo) || "aguardando execucao/postagem")]);
      return r;
    }).catch(function (e) {
      atualizarExecucao(item.id, "na-fila", [e.message]);
      return { enviado: false, motivo: e.message };
    });
  }

  /* 213 tempo real: a fila remota (onde esta conta e as IAs postam
     o PEDIDO DO K-RIADOR) entra nas execucoes deste aparelho em
     segundos, com a mensagem exata e a tarefa, e aparece na faixa
     do widget/index que ja existe. Sem layout novo. Pedido
     aguardando sem batimento recente do Escrituario fisico:
     este aparelho (celular/computador) reivindica na fila e
     executa/postar direto com o token e as APIs do cofre dele,
     devolvendo o estado real para a fila. Com batimento recente,
     quem executa e o Escrituario fisico, sozinho. */
  var sincronizando=false;
  function tarefaDe(pacote){
    var d=(pacote&&pacote.destinos)||[];
    if(d.length) return d.map(function(x){return x.repo+"/"+x.caminho;}).join(", ");
    return (pacote&&(pacote.tarefa||pacote.nome))||"executar o pedido";
  }
  function pintarFaixa(item){
    if(typeof document==="undefined"||!item) return;
    var el=document.getElementById("korvilTvBoxEstado");
    if(el){
      el.textContent="PEDIDO DO K-RIADOR • "+item.estado+" • "+item.texto;
      el.title="PEDIDO DO K-RIADOR\n"+item.texto+"\nTarefa: "+(item.tarefa||"")+
        ((item.relatorio&&item.relatorio.length)?"\n"+item.relatorio.join("\n"):"");
    }
    try{
      var ponte=raiz.KorvilApp||raiz.KorvilTelinha||raiz.Android;
      if(ponte)["atualizarWidget","atualizarEvolucoes","notificarExecucao","mostrarExecucao"].forEach(function(m){
        if(typeof ponte[m]==="function") ponte[m](JSON.stringify(item));
      });
    }catch(e){}
    try{ raiz.dispatchEvent(new CustomEvent("korvil:execucao",{detail:item})); }catch(e){}
  }
  function mesclar(fila){
    var itens=[];
    (fila.pedidos||[]).forEach(function(p){
      var pacote=p.pacote||{};
      itens.push({id:p.id,titulo:"PEDIDO DO K-RIADOR",
        texto:pacote.mensagem||pacote.nome||p.id,tarefa:tarefaDe(pacote),
        origem:pacote.origem||"",prioridade:p.prioridade||"normal",
        estado:p.estado==="aguardando-tvbox"?"executando":(p.estado||"executando"),
        relatorio:p.relatorio||[],quando:Date.parse(p.enviado_em||"")||Date.now()});
    });
    (fila.execucoes||[]).forEach(function(e){
      itens.push({id:e.id,titulo:"PEDIDO DO K-RIADOR",
        texto:e.mensagem||e.nome||e.id,tarefa:e.tarefa||"",
        origem:e.origem||"",prioridade:e.prioridade||"normal",
        estado:e.estado||"concluido",relatorio:e.relatorio||[],
        quando:Date.parse(e.em||"")||Date.now()});
    });
    itens.sort(function(a,b){return b.quando-a.quando;});
    itens.slice().reverse().forEach(function(i){registrarExecucao(i);});
    if(itens.length) pintarFaixa(itens[0]);
    return itens;
  }
  function reivindicarEExecutar(pedido,fila){
    var R=raiz.KorvilEscrituarioRemoto;
    if(!R||!R.atualizarFilaRemota) return Promise.resolve(null);
    return tokenDoCofre().then(function(token){
      if(!token) return null;
      var meu=(R.aparelhoAtual&&R.aparelhoAtual())||"celular";
      return R.atualizarFilaRemota(token,"Escrituário: "+meu+" executando PEDIDO DO K-RIADOR",function(f){
        var alvo=null;
        f.pedidos.forEach(function(p){ if(p.id===pedido.id&&p.estado==="aguardando-tvbox"){p.estado="executando";alvo=p;} });
        return alvo?{reivindicado:true}:{semEscrita:true,reivindicado:false};
      }).then(function(r){
        if(!r||!r.reivindicado) return null;
        var pacote=pedido.pacote||{};
        var item={id:pedido.id,texto:pacote.mensagem||"",origem:pacote.origem||"",
          prioridade:pedido.prioridade||"normal",estado:"executando",quando:Date.now()};
        var trabalho;
        if(pacote.destinos&&pacote.destinos.length&&raiz.KorvilEscrituario&&KorvilEscrituario.receber)
          trabalho=KorvilEscrituario.receber(pacote,{prioridade:item.prioridade})
            .then(function(x){return {estado:x.estado==="postado"?"postado":x.estado,relatorio:x.relatorio||[]};});
        else trabalho=executar(item).then(function(x){
          return {estado:(x&&(x.postadoDireto||x.estado==="postado"))?"postado":"na-fila",
            relatorio:[(x&&x.motivo)||"executado pelo fluxo"]};});
        return trabalho.then(function(res){
          atualizarExecucao(pedido.id,res.estado,res.relatorio);
          return R.atualizarFilaRemota(token,"Escrituário: PEDIDO DO K-RIADOR "+res.estado,function(f){
            f.pedidos.forEach(function(p){ if(p.id===pedido.id){p.estado=res.estado;p.relatorio=res.relatorio;p.executado_em=new Date().toISOString();} });
            f.execucoes.push({id:pedido.id,nome:"PEDIDO DO K-RIADOR",mensagem:item.texto,
              tarefa:tarefaDe(pacote),prioridade:item.prioridade,estado:res.estado,
              relatorio:res.relatorio,em:new Date().toISOString()});
            f.execucoes=f.execucoes.slice(-50);
            return {estado:res.estado};
          }).catch(function(){return res;});
        });
      }).catch(function(){return null;});
    });
  }
  function sincronizarFilaRemota(){
    var R=raiz.KorvilEscrituarioRemoto;
    if(!R||!R.lerFilaRemota||sincronizando) return Promise.resolve(null);
    if(typeof document!=="undefined"&&document.hidden) return Promise.resolve(null);
    sincronizando=true;
    return R.lerFilaRemota().then(function(atual){
      var fila=atual.fila; mesclar(fila);
      var b=fila.batimento_tvbox;
      var recente=b&&b.em&&(Date.now()-Date.parse(b.em)<20*60*1000);
      var eu=(R.aparelhoAtual&&R.aparelhoAtual())||"celular";
      if(recente||eu==="escrituario") return fila;
      var pendentes=(fila.pedidos||[]).filter(function(p){return p.estado==="aguardando-tvbox";});
      var cadeia=Promise.resolve();
      pendentes.forEach(function(p){ cadeia=cadeia.then(function(){return reivindicarEExecutar(p,fila);}); });
      return cadeia.then(function(){return fila;});
    }).catch(function(){return null;})
      .then(function(r){sincronizando=false;return r;});
  }
  /* Entrada unica: mensagem exata dele, de qualquer chat de IA. */
  function receberMensagem(texto, origem) {
    texto = String(texto || "");
    if (!texto.trim()) return null;
    if (pareceSegredo(texto)) { reativarCofre(); return null; }
    var item = { id: "kriador-" + Date.now().toString(36) + "-" +
        Math.floor(Math.random() * 1e9).toString(36),
      titulo: "PEDIDO DO K-RIADOR", texto: texto, origem: origem || "",
      prioridade: prioridadeDe(texto), estado: "executando", quando: Date.now() };
    registrarExecucao(item);
    executar(item);
    return item;
  }
  function origemDoForm(form) {
    var sec = form.closest && form.closest("section,[data-ia],[aria-label]");
    return (sec && (sec.getAttribute("data-ia") || sec.getAttribute("aria-label"))) ||
      form.id || "chat";
  }
  if (typeof document !== "undefined") {
    /* Captura a mensagem exata de qualquer chat de IA, sem mudar o
       layout nem o funcionamento que ja existe: so soma por dentro. */
    document.addEventListener("submit", function (e) {
      var form = e.target;
      if (!form || !form.querySelector) return;
      var campo = form.querySelector("textarea, input[type='text'], input:not([type])");
      if (!campo || !campo.value || !campo.value.trim()) return;
      if (!/kaiForm|waForm|chat|mensagem|conversa/i.test(
          (form.id || "") + " " + (form.className || "") + " " + origemDoForm(form))) return;
      receberMensagem(campo.value, origemDoForm(form));
    }, true);
    /* Engrenagem do cofre: ao salvar/reativar, propaga e reativa o
       Escrituario. Sem caixa nova: usa a engrenagem que ja existe. */
    document.addEventListener("click", function (e) {
      var b = e.target.closest && e.target.closest(
        "#kaiCfgBtn,#kaiAllOn,[data-cofre],[aria-label*='Configurar APIs']");
      if (b) setTimeout(reativarCofre, 800);
    }, true);
    /* Ao abrir: agente existente puxa pedidos/envelopes e bate o
       estado real para o widget; cofre reativa sozinho se ja tem
       chave guardada, sem pedir nada de novo. */
    setTimeout(function () {
      var R = raiz.KorvilEscrituarioRemoto;
      if (R && R.agenteAparelho) R.agenteAparelho().catch(function () {});
      reativarCofre().catch(function () {});
    }, 2500);
    setInterval(function () {
      var R = raiz.KorvilEscrituarioRemoto;
      if (R && R.agenteAparelho) R.agenteAparelho().catch(function () {});
    }, 3 * 60 * 1000);
    sincronizarFilaRemota();
    setInterval(sincronizarFilaRemota, 15000);
    document.addEventListener("visibilitychange", sincronizarFilaRemota);
    raiz.addEventListener("focus", sincronizarFilaRemota);
    raiz.addEventListener("online", sincronizarFilaRemota);
  }
  raiz.KorvilFluxoKriador = { versao: VERSAO, receberMensagem: receberMensagem,
    reativarCofre: reativarCofre, tokenDoCofre: tokenDoCofre,
    execucoes: function () { return lerJson(CH_EXEC, []); }, rotaDe: rotaDe,
    sincronizarFilaRemota: sincronizarFilaRemota };
  if (typeof module !== "undefined" && module.exports)
    module.exports = raiz.KorvilFluxoKriador;
})(typeof window !== "undefined" ? window : globalThis);
