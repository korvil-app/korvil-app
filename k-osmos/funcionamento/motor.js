// K-OSMOS motor: busca, renderiza e baixa arquivo de qualquer link.
// Uso: KOSMOS.buscar(url), KOSMOS.baixar(url), KOSMOS.renderizar(url, iframe, caixaCodigo)
(function(){
  var puterCarregando = null;
  function normalizar(url){
    url = String(url || '').trim();
    if(!url) return '';
    if(!/^https?:\/\//i.test(url)) url = 'https://' + url;
    return url;
  }
  function nome(url){
    try{
      var partes = new URL(url).pathname.split('/').filter(Boolean);
      var n = decodeURIComponent(partes[partes.length-1] || 'index.html');
      if(!/\.[a-z0-9]{1,10}$/i.test(n)) n += '.html';
      return n;
    }catch(e){ return 'arquivo.html'; }
  }
  function htmlComBase(texto, url){
    if(!url || /<base\s/i.test(texto)) return texto;
    var base = '<base href="' + url.replace(/"/g,'&quot;') + '">';
    if(/<head[^>]*>/i.test(texto)) return texto.replace(/<head[^>]*>/i, function(m){ return m + base; });
    if(/<html[^>]*>/i.test(texto)) return texto.replace(/<html[^>]*>/i, function(m){ return m + '<head>' + base + '</head>'; });
    return base + texto;
  }
  function scriptCliqueBaixar(){
    return '<script>document.addEventListener("click",function(e){var a=e.target.closest&&e.target.closest("a[href]");if(!a)return;e.preventDefault();parent.postMessage({origem:"k-osmos",tipo:"link-clicado",url:a.href},"*")},true);<\/script>';
  }
  function htmlRenderizavel(texto, url){
    var html = htmlComBase(texto, url);
    if(/<\/body>/i.test(html)) return html.replace(/<\/body>/i, scriptCliqueBaixar() + '</body>');
    return html + scriptCliqueBaixar();
  }
  function carregarPuter(){
    if(window.puter && window.puter.net && window.puter.net.fetch) return Promise.resolve(window.puter);
    if(puterCarregando) return puterCarregando;
    puterCarregando = new Promise(function(resolve, reject){
      var s = document.createElement('script');
      s.src = 'https://js.puter.com/v2/';
      s.onload = function(){
        if(window.puter && window.puter.net && window.puter.net.fetch) resolve(window.puter);
        else reject(new Error('Puter carregou sem puter.net.fetch'));
      };
      s.onerror = function(){ reject(new Error('Não consegui carregar o Puter')); };
      document.head.appendChild(s);
    });
    return puterCarregando;
  }
  async function respostaParaArquivo(url, r, via){
    if(!r.ok) throw new Error('HTTP ' + r.status);
    var blob = await r.blob();
    var tipo = (blob.type || (r.headers && r.headers.get && r.headers.get('content-type')) || '').toLowerCase();
    var texto = '';
    if(/text|html|json|javascript|xml|css|svg/.test(tipo) || /\.(html?|txt|css|js|json|md|svg|xml)$/i.test(nome(url))){
      texto = await blob.text();
    }
    return { url:url, blob:blob, texto:texto, tipo:tipo, nome:nome(url), via:via };
  }
  async function buscar(url){
    url = normalizar(url);
    if(!url) throw new Error('Cole um link primeiro.');
    try{
      return await respostaParaArquivo(url, await fetch(url), 'direto');
    }catch(e1){
      var puter = await carregarPuter();
      return await respostaParaArquivo(url, await puter.net.fetch(url), 'puter');
    }
  }
  function baixarBlob(nomeArquivo, blob){
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = nomeArquivo;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function(){ URL.revokeObjectURL(a.href); }, 1000);
  }
  async function baixar(url){
    url = normalizar(url);
    try{
      var arq = await buscar(url);
      baixarBlob(arq.nome, arq.blob);
      return arq;
    }catch(e){
      var a = document.createElement('a');
      a.href = url;
      a.download = nome(url);
      a.target = '_blank';
      a.rel = 'noopener';
      document.body.appendChild(a);
      a.click();
      a.remove();
      throw e;
    }
  }
  async function renderizar(url, iframe, caixaCodigo){
    url = normalizar(url);
    if(iframe){ iframe.removeAttribute('srcdoc'); iframe.src = url; }
    var arq = await buscar(url);
    if(caixaCodigo && arq.texto) caixaCodigo.value = arq.texto;
    if(iframe && arq.texto){
      iframe.removeAttribute('src');
      iframe.srcdoc = htmlRenderizavel(arq.texto, url);
    }
    return arq;
  }
  window.KOSMOS = {
    normalizar: normalizar,
    nome: nome,
    htmlComBase: htmlComBase,
    htmlRenderizavel: htmlRenderizavel,
    buscar: buscar,
    baixar: baixar,
    baixarBlob: baixarBlob,
    renderizar: renderizar,
    navegar: renderizar
  };
})();
