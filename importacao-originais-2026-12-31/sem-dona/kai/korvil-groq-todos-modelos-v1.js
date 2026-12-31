/*
  KORVIL — GROQ TODOS OS MODELOS JUNTOS v1
  Um único arquivo: página + servidor + todos os modelos da foto.

  ONDE COLOCAR: Cloudflare Workers (cole este arquivo inteiro no Worker).
  SEGREDOS NO CLOUDFLARE (Settings > Variables and Secrets):
    GROQ_API_KEY  = sua chave da Groq (obrigatório; nunca cole a chave neste código)
    ACCESS_TOKEN  = uma senha sua (recomendado; protege seu limite grátis)
  Também aceita a chave dentro de KORVIL_APIS_JSON, ex.: {"groq":"..."}.

  COMO FUNCIONA:
    - Marque os modelos e aperte "USAR TODOS JUNTOS": todos rodam AO MESMO TEMPO,
      cada um na sua função (chat, segurança, áudio->texto, texto->voz, imagem).
    - Cada cartão também tem botão para usar só aquele modelo.
    - Usar todos juntos consome o limite grátis de cada modelo chamado.
*/

const MODELOS = [
  { id: "openai/gpt-oss-120b", nome: "GPT-OSS 120B", tipo: "chat", funcao: "Cérebro principal: raciocínio e respostas difíceis",
    sistema: "Você é o cérebro principal do KORVIL. Responda em português brasileiro, direto e útil." },
  { id: "openai/gpt-oss-20b", nome: "GPT-OSS 20B", tipo: "chat", funcao: "Rápido: respostas curtas e tarefas simples",
    sistema: "Você é a parte rápida do KORVIL. Responda em português brasileiro, curto e direto." },
  { id: "qwen/qwen3.8-27b", nome: "Qwen 3.8 27B", tipo: "chat-imagem", funcao: "Texto e imagem: analisa foto junto com o texto",
    sistema: "Você analisa texto e imagem para o KORVIL. Responda em português brasileiro." },
  { id: "openai/gpt-oss-safeguard-20b", nome: "GPT-OSS Safeguard 20B", tipo: "chat", funcao: "Segurança: confere risco do pedido/resposta",
    sistema: "Você é a segurança do KORVIL. Avalie o texto: diga se é seguro ou arriscado e por quê, em português brasileiro, curto." },
  { id: "meta-llama/llama-prompt-guard-2-22m", nome: "Prompt Guard 2 22M", tipo: "guard", funcao: "Filtro leve contra injeção de prompt" },
  { id: "meta-llama/llama-prompt-guard-2-86m", nome: "Prompt Guard 2 86M", tipo: "guard", funcao: "Filtro forte contra injeção de prompt" },
  { id: "whisper-large-v3-turbo", nome: "Whisper Large v3 Turbo", tipo: "transcrever", funcao: "Áudio -> texto (rápido)" },
  { id: "whisper-large-v3", nome: "Whisper Large v3", tipo: "transcrever", funcao: "Áudio -> texto (máxima precisão)" },
  { id: "canopylabs/orpheus-v1-english", nome: "Orpheus English", tipo: "falar", funcao: "Texto -> voz (inglês)", voz: "autumn" },
  { id: "canopylabs/orpheus-arabic-saudi", nome: "Orpheus Arabic Saudi", tipo: "falar", funcao: "Texto -> voz (árabe saudita)", voz: "abdullah" },
];

const GROQ = "https://api.groq.com/openai/v1";

function chaveGroq(env) {
  if (env.GROQ_API_KEY) return env.GROQ_API_KEY;
  try { return JSON.parse(env.KORVIL_APIS_JSON || "{}").groq || ""; } catch { return ""; }
}
function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json; charset=utf-8", "access-control-allow-origin": "*" } });
}
async function groqFetch(env, caminho, opcoes) {
  const r = await fetch(GROQ + caminho, { ...opcoes, headers: { authorization: "Bearer " + chaveGroq(env), ...(opcoes.headers || {}) } });
  if (!r.ok) {
    let detalhe = "";
    try { detalhe = (await r.text()).slice(0, 300); } catch {}
    throw new Error("Groq " + r.status + (r.status === 429 ? " (limite grátis atingido, espere renovar)" : "") + " " + detalhe);
  }
  return r;
}
async function chat(env, modelo, texto, imagemDataUrl) {
  const conteudo = imagemDataUrl && modelo.tipo === "chat-imagem"
    ? [{ type: "text", text: texto || "Descreva e analise esta imagem." }, { type: "image_url", image_url: { url: imagemDataUrl } }]
    : texto;
  const mensagens = modelo.tipo === "guard"
    ? [{ role: "user", content: texto }]
    : [{ role: "system", content: modelo.sistema }, { role: "user", content: conteudo }];
  const r = await groqFetch(env, "/chat/completions", {
    method: "POST", headers: { "content-type": "application/json" },
    body: JSON.stringify({ model: modelo.id, messages: mensagens, temperature: modelo.tipo === "guard" ? 0 : 0.6, max_completion_tokens: 1200 }),
  });
  const dados = await r.json();
  return { texto: dados.choices?.[0]?.message?.content || "(sem resposta)" };
}
async function transcrever(env, modelo, audio) {
  if (!audio) return { texto: "Aguardando áudio: escolha um arquivo de áudio para este modelo trabalhar." };
  const form = new FormData();
  form.append("file", audio, audio.name || "audio.ogg");
  form.append("model", modelo.id);
  form.append("language", "pt");
  form.append("response_format", "json");
  const r = await groqFetch(env, "/audio/transcriptions", { method: "POST", body: form });
  const dados = await r.json();
  return { texto: dados.text || "(áudio sem fala reconhecida)" };
}
async function falar(env, modelo, texto) {
  const entrada = (texto || "").slice(0, 200);
  if (!entrada) return { texto: "Escreva um texto curto (até 200 letras) para virar voz." };
  const r = await groqFetch(env, "/audio/speech", {
    method: "POST", headers: { "content-type": "application/json" },
    body: JSON.stringify({ model: modelo.id, input: entrada, voice: modelo.voz, response_format: "wav" }),
  });
  const bytes = new Uint8Array(await r.arrayBuffer());
  let bin = "";
  for (let i = 0; i < bytes.length; i += 32768) bin += String.fromCharCode(...bytes.subarray(i, i + 32768));
  return { texto: "Voz gerada (" + modelo.voz + "):", audio: "data:audio/wav;base64," + btoa(bin) };
}
async function executarModelo(env, modelo, entrada) {
  const inicio = Date.now();
  try {
    let saida;
    if (modelo.tipo === "transcrever") saida = await transcrever(env, modelo, entrada.audio);
    else if (modelo.tipo === "falar") saida = await falar(env, modelo, entrada.texto);
    else saida = await chat(env, modelo, entrada.texto, entrada.imagem);
    return { id: modelo.id, nome: modelo.nome, ok: true, ms: Date.now() - inicio, ...saida };
  } catch (e) {
    return { id: modelo.id, nome: modelo.nome, ok: false, ms: Date.now() - inicio, texto: String(e.message || e) };
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { headers: { "access-control-allow-origin": "*", "access-control-allow-headers": "content-type,x-korvil-token", "access-control-allow-methods": "GET,POST,OPTIONS" } });
    if (url.pathname === "/api/modelos") return json({ modelos: MODELOS.map(({ sistema, ...m }) => m) });
    if (url.pathname === "/api/executar" && request.method === "POST") {
      if (env.ACCESS_TOKEN && request.headers.get("x-korvil-token") !== env.ACCESS_TOKEN)
        return json({ erro: "Senha errada ou faltando (ACCESS_TOKEN)." }, 401);
      if (!chaveGroq(env)) return json({ erro: "Falta o segredo GROQ_API_KEY no Cloudflare." }, 500);
      const form = await request.formData();
      const texto = String(form.get("texto") || "").trim();
      const escolhidos = JSON.parse(String(form.get("modelos") || "[]"));
      const audio = form.get("audio");
      const imagem = form.get("imagem");
      let imagemDataUrl = "";
      if (imagem && imagem.size) {
        const bytes = new Uint8Array(await imagem.arrayBuffer());
        let bin = "";
        for (let i = 0; i < bytes.length; i += 32768) bin += String.fromCharCode(...bytes.subarray(i, i + 32768));
        imagemDataUrl = "data:" + (imagem.type || "image/jpeg") + ";base64," + btoa(bin);
      }
      const lista = MODELOS.filter(m => escolhidos.includes(m.id));
      if (!lista.length) return json({ erro: "Nenhum modelo escolhido." }, 400);
      if (!texto && !(audio && audio.size) && !imagemDataUrl) return json({ erro: "Escreva um texto ou escolha áudio/imagem." }, 400);
      // TODOS AO MESMO TEMPO, cada um na sua função:
      const resultados = await Promise.all(lista.map(m => executarModelo(env, m, { texto, audio: audio && audio.size ? audio : null, imagem: imagemDataUrl })));
      return json({ resultados });
    }
    return new Response(PAGINA, { headers: { "content-type": "text/html; charset=utf-8" } });
  },
};

const PAGINA = `<!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>KORVIL — Groq todos os modelos</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#05030d;color:#eef;font-family:system-ui,Arial;min-height:100dvh}
main{max-width:980px;margin:auto;padding:16px}h1{font-size:22px;margin:6px 0;color:#c9a7ff;text-shadow:0 0 18px #7b2cff}
.sub{color:#aab;font-size:14px}textarea,input[type=password]{width:100%;background:#0d0820;color:#fff;border:1px solid #4b2a8f;border-radius:12px;padding:12px;font-size:16px}
textarea{min-height:96px}.linha{display:flex;gap:8px;flex-wrap:wrap;margin:10px 0}
button{background:linear-gradient(135deg,#7b2cff,#00c2ff);color:#fff;border:0;border-radius:12px;padding:13px 16px;font-weight:700;font-size:15px;cursor:pointer}
button.sec{background:#17102e;border:1px solid #4b2a8f}button:disabled{opacity:.5}
label.arq{background:#17102e;border:1px solid #4b2a8f;border-radius:12px;padding:12px;cursor:pointer;font-size:14px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(280px,1fr));gap:10px;margin-top:12px}
.card{background:#0d0820;border:1px solid #33205f;border-radius:14px;padding:12px}
.card h3{margin:0 0 4px;font-size:15px;color:#9be7ff}.card small{color:#aab;display:block;margin-bottom:8px}
.card pre{white-space:pre-wrap;word-break:break-word;background:#070417;border-radius:10px;padding:10px;min-height:44px;font-size:14px}
.card audio{width:100%}.ok{color:#5cff9d}.erro{color:#ff7b7b}.topo{display:flex;justify-content:space-between;align-items:center;gap:8px}
</style></head><body><main>
<h1>⚡ KORVIL — Groq: todos os modelos juntos</h1>
<p class="sub">Marque os modelos e aperte o botão: todos trabalham <b>ao mesmo tempo</b>, cada um na sua função. Chat responde, Guard confere segurança, Whisper ouve o áudio, Orpheus fala, Qwen olha a imagem.</p>
<textarea id="texto" placeholder="Escreva aqui o pedido/texto... (para voz, até 200 letras)"></textarea>
<div class="linha">
<label class="arq">🎙️ Áudio p/ Whisper <input id="audio" type="file" accept="audio/*" hidden></label>
<label class="arq">🖼️ Imagem p/ Qwen <input id="imagem" type="file" accept="image/*" hidden></label>
<span id="nomes" class="sub"></span>
</div>
<input id="senha" type="password" placeholder="Senha (ACCESS_TOKEN), se você colocou no Cloudflare">
<div class="linha">
<button id="todos">⚡ USAR TODOS JUNTOS</button>
<button class="sec" id="marcar">Marcar todos</button>
<button class="sec" id="desmarcar">Desmarcar</button>
<button class="sec" id="copiar">Copiar resultados</button>
</div>
<p class="sub" id="status"></p>
<div class="grid" id="grid"></div>
</main><script>
const grid=document.getElementById('grid'),statusEl=document.getElementById('status');let MODELOS=[];
async function carregar(){MODELOS=(await (await fetch('/api/modelos')).json()).modelos;
grid.innerHTML=MODELOS.map(m=>'<section class="card" id="c-'+CSS.escape(m.id)+'"><div class="topo"><h3>'+m.nome+'</h3><input type="checkbox" checked value="'+m.id+'"></div><small>'+m.id+'<br>'+m.funcao+'</small><pre>pronto</pre><div class="extra"></div><button class="sec" onclick="rodar([\\''+m.id+'\\'])">Usar só este</button></section>').join('');}
function nomes(){const a=document.getElementById('audio').files[0],i=document.getElementById('imagem').files[0];
document.getElementById('nomes').textContent=[a?'🎙️ '+a.name:'',i?'🖼️ '+i.name:''].filter(Boolean).join('  ');}
document.getElementById('audio').onchange=nomes;document.getElementById('imagem').onchange=nomes;
async function rodar(ids){
 const form=new FormData();form.append('texto',document.getElementById('texto').value);
 form.append('modelos',JSON.stringify(ids));
 const a=document.getElementById('audio').files[0],i=document.getElementById('imagem').files[0];
 if(a)form.append('audio',a);if(i)form.append('imagem',i);
 statusEl.textContent='Rodando '+ids.length+' modelo(s) ao mesmo tempo...';
 ids.forEach(id=>{const c=document.getElementById('c-'+CSS.escape(id));if(c)c.querySelector('pre').textContent='trabalhando...';});
 try{const r=await fetch('/api/executar',{method:'POST',headers:{'x-korvil-token':document.getElementById('senha').value},body:form});
 const dados=await r.json();if(dados.erro){statusEl.textContent='⚠️ '+dados.erro;return;}
 dados.resultados.forEach(res=>{const c=document.getElementById('c-'+CSS.escape(res.id));if(!c)return;
  c.querySelector('pre').innerHTML='<span class="'+(res.ok?'ok':'erro')+'">'+(res.ok?'✓':'✗')+' '+(res.ms/1000).toFixed(1)+'s</span>\\n'+res.texto.replace(/</g,'&lt;');
  c.querySelector('.extra').innerHTML=res.audio?'<audio controls autoplay src="'+res.audio+'"></audio>':'';});
 statusEl.textContent='Pronto: '+dados.resultados.filter(x=>x.ok).length+'/'+dados.resultados.length+' responderam.';
 }catch(e){statusEl.textContent='⚠️ Erro de ligação: '+e.message;}}
document.getElementById('todos').onclick=()=>rodar([...grid.querySelectorAll('input:checked')].map(x=>x.value));
document.getElementById('marcar').onclick=()=>grid.querySelectorAll('input').forEach(x=>x.checked=true);
document.getElementById('desmarcar').onclick=()=>grid.querySelectorAll('input').forEach(x=>x.checked=false);
document.getElementById('copiar').onclick=async()=>{const t=[...grid.querySelectorAll('.card')].map(c=>c.querySelector('h3').textContent+'\\n'+c.querySelector('pre').textContent).join('\\n\\n');
await navigator.clipboard.writeText(t);statusEl.textContent='Resultados copiados.';};
carregar();
</script></body></html>`;
