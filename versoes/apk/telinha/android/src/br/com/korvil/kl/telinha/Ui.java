package br.com.korvil.kl.telinha;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.ImageView;

/** Identidade visual do Kai/KORVIL: preto, roxo e ciano neon. */
final class Ui {
    static final int ROXO = Color.parseColor("#762ED0");
    static final int PRETO = Color.parseColor("#050b14");
    static final int DOURADO = Color.parseColor("#F5C542");
    static final int CIANO = Color.parseColor("#00E5FF");
    static final int PRATA = Color.parseColor("#C0C8D4");

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Bolinha do Kai: o ícone do Kai boiando sobre a tela. */
    static ImageView bolha(Context c) { return bolha(c, "K-A.I"); }
    /** Bolinha mostra a IA chamada no lugar do Kai (V138). */
    static ImageView bolha(Context c, String ia) {
        ImageView t = new ImageView(c);
        String recurso = "ia_" + KonversaVoz.chaveIcone(ia)
                .replace("alma","kalma").replace("afort","kafortunado")
                .replace("sistema","sistema_k").replace("delivery","komfome")
                .replace("loja","kl");
        int id = c.getResources().getIdentifier(recurso, "drawable",
                c.getPackageName());
        t.setImageResource(id != 0 ? id : R.drawable.kai);
        t.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(PRETO);
        g.setStroke(dp(c, 2), CIANO);
        t.setBackground(g);
        t.setClipToOutline(true);
        t.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        t.setElevation(dp(c, 8));
        t.setContentDescription(KonversaVoz.nomeSimples(ia) + " flutuante");
        return t;
    }

    static GradientDrawable painel(Context c) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#B3022A44"),Color.parseColor("#9900121F"),Color.parseColor("#B30A1E4A")});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 2), CIANO);
        return g;
    }

    static Button botao(Context c, String texto) {
        Button b = new Button(c);
        b.setText(texto);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#99062A44"));
        g.setCornerRadius(dp(c, 10));
        g.setStroke(dp(c, 1.5f), CIANO);
        b.setBackground(g);
        return b;
    }

    // v46: confirmacao GRANDE na tela ao salvar chaves (so nomes, nunca valores)
    static final String JS_CONFIRMACAO = "(function(){window.__korvilConfirmarChaves=function(titulo,corpo,ok){\n var antigo=document.getElementById('korvilConfirmacaoChaves'); if(antigo)antigo.remove();\n var f=document.createElement('div'); f.id='korvilConfirmacaoChaves';\n f.style.cssText='position:fixed;inset:0;z-index:999999;background:rgba(0,0,0,.78);display:flex;align-items:center;justify-content:center;padding:18px;box-sizing:border-box';\n var c=document.createElement('div');\n c.style.cssText='width:100%;max-width:520px;background:#050b14;border:3px solid '+(ok?'#00E5FF':'#ff5252')+';border-radius:20px;padding:24px;box-sizing:border-box;color:#fff;font-family:sans-serif;text-align:center;box-shadow:0 0 34px '+(ok?'#00E5FF':'#ff5252');\n var h=document.createElement('div'); h.textContent=titulo;\n h.style.cssText='font-size:27px;font-weight:bold;color:'+(ok?'#00E5FF':'#ff8a80')+';margin-bottom:14px';\n var d=document.createElement('div'); d.textContent=corpo;\n d.style.cssText='font-size:19px;line-height:1.45;margin-bottom:20px';\n var b=document.createElement('button'); b.type='button'; b.textContent='\\u2705 Entendi';\n b.style.cssText='width:100%;padding:16px;border-radius:999px;border:2px solid #00E5FF;background:#2a0a5e;color:#fff;font-size:19px;font-weight:bold';\n b.onclick=function(){f.remove();};\n c.appendChild(h); c.appendChild(d); c.appendChild(b); f.appendChild(c);\n f.addEventListener('click',function(e){if(e.target===f)f.remove();});\n document.body.appendChild(f); setTimeout(function(){b.focus();},60);\n};})();\n";

    static final String JS_CHAT = JS_CONFIRMACAO + "\n(function(){\n var form=document.getElementById('kaiForm'); if(!form||document.getElementById('kaiMais'))return;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var mais=document.createElement('button'); mais.id='kaiMais'; mais.type='button';\n mais.className='kai-ico'; mais.textContent='+'; mais.title='Anexar arquivo';\n mais.setAttribute('aria-label','Anexar qualquer arquivo');\n form.insertBefore(mais,form.firstChild);\n var menu=document.createElement('div'); menu.id='korvilAnexoMenu';\n menu.style.cssText='display:none;gap:6px;flex-wrap:wrap;padding:8px';\n [['galeria','\\uD83D\\uDDBC Galeria'],['arquivos','\\uD83D\\uDCC1 Arquivos e pastas'],\n  ['video','\\uD83C\\uDFA5 V\\u00EDdeo'],['audio','\\uD83C\\uDFA7 \\u00C1udio'],\n  ['camera','\\uD83D\\uDCF7 C\\u00E2mera']].forEach(function(op){\n   var b=document.createElement('button'); b.type='button'; b.textContent=op[1];\n   b.style.cssText='border:1px solid #22c8f2;background:#0a1626;color:#fff;'\n     +'border-radius:999px;padding:7px 12px;font-size:13px';\n   b.addEventListener('click',function(){\n     menu.style.display='none';\n     if(ponte&&ponte.anexar)ponte.anexar(op[0]);\n   });\n   menu.appendChild(b);\n });\n form.parentNode.insertBefore(menu,form);\n mais.addEventListener('click',function(){\n   menu.style.display=menu.style.display==='none'?'flex':'none';\n });\n window.__korvilAnexo=function(nome,tipo,conteudo){\n   window.__anexo={nome:nome,tipo:tipo,conteudo:conteudo};\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var d=document.createElement('div'); d.className='kai-msg me';\n   d.textContent='\\uD83D\\uDCCE '+nome;\n   if(tipo.indexOf('image/')===0){\n     var img=document.createElement('img'); img.src=conteudo;\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img);\n   }\n   msgs.appendChild(d); msgs.scrollTop=1e9;\n   var input=document.getElementById('kaiInput');\n   if(input&&!input.value)input.value='Olha esse arquivo que eu anexei.';\n };\n form.addEventListener('submit',function(e){\n   if(!window.__anexo)return;\n   var anexo=window.__anexo; window.__anexo=null;\n   if(anexo.tipo.indexOf('image/')===0){\n     window.__telaAtual=anexo.conteudo;\n     setTimeout(function(){ window.__telaAtual=null; },4000);\n     return;\n   }\n   if(anexo.tipo.indexOf('text/')===0||/\\.(txt|md|html|js|css|json|csv)$/i.test(anexo.nome)){\n     var input=document.getElementById('kaiInput');\n     input.value=input.value+'\\n\\nArquivo '+anexo.nome+':\\n'\n       +String(anexo.conteudo).slice(0,12000);\n   }\n },true);\n})();\n"+ "\n(function(){\n if(window.__korvilChat)return; window.__korvilChat=1;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var form=document.getElementById('kaiForm'); if(!form)return;\n function botao(id,rotulo,titulo){\n   var b=document.createElement('button'); b.id=id; b.type='button';\n   b.className='kai-ico'; b.textContent=rotulo; b.title=titulo;\n   b.setAttribute('aria-label',titulo); return b;\n }\n var olho=botao('kaiOlho','\\uD83D\\uDC41','Kai ver minha tela ao vivo');\n var live=botao('kaiLive','\\u224B','Conversar com o Kai por voz, tipo live');\n form.insertBefore(live,form.firstChild);\n form.insertBefore(olho,form.firstChild);\n olho.addEventListener('click',function(){ if(ponte&&ponte.verTela)ponte.verTela(); });\n live.addEventListener('click',function(){ if(ponte&&ponte.conversaLive)ponte.conversaLive(); });\n var mic=document.getElementById('kaiMic');\n if(mic)mic.addEventListener('click',function(e){\n   if(ponte&&ponte.falar){ e.stopImmediatePropagation(); ponte.falar(); }\n },true);\n window.__korvilFrame=function(src){\n   window.__telaAtual=src;\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var img=document.getElementById('korvilTelaImg');\n   if(!img){\n     var d=document.createElement('div'); d.className='kai-msg kai';\n     d.innerHTML='Estou vendo tua tela ao vivo. Pergunta que eu respondo olhando ela.<br>';\n     img=document.createElement('img'); img.id='korvilTelaImg';\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img); msgs.appendChild(d);\n   }\n   img.src=src; msgs.scrollTop=1e9;\n };\n window.__korvilTelaParou=function(){\n   window.__telaAtual=null;\n   var img=document.getElementById('korvilTelaImg');\n   if(img&&img.parentNode)img.parentNode.remove();\n };\n function msg(texto,quem){\n   var msgs=document.getElementById('kaiMsgs');\n   var d=document.createElement('div'); d.className='kai-msg '+quem;\n   d.textContent=texto; msgs.appendChild(d); msgs.scrollTop=1e9; return d;\n }\n form.addEventListener('submit',function(e){\n   if(!window.__telaAtual)return;\n   var input=document.getElementById('kaiInput');\n   var texto=input.value.trim(); if(!texto)return;\n   e.preventDefault(); e.stopImmediatePropagation();\n   input.value=''; msg(texto,'me');\n   var espera=msg('\\u2026 olhando tua tela','kai');\n   var cfg=null;\n   try{ cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null'); }catch(err){}\n   var apis=cfg&&cfg.apis?cfg.apis:{};\n   var ordem=['gemini','openai'];\n   var escolhida=null;\n   for(var i=0;i<ordem.length;i++){ var a=apis[ordem[i]];\n     if(a&&a.on&&a.key&&a.endpoint){ escolhida=a; break; } }\n   if(!escolhida){\n     espera.textContent='Estou vendo tua tela, mas pra responder olhando ela liga a API do Gemini ou da OpenAI na engrenagem e cola a chave.';\n     return;\n   }\n   fetch(escolhida.endpoint,{method:'POST',\n     headers:{'Content-Type':'application/json','Authorization':'Bearer '+escolhida.key},\n     body:JSON.stringify({model:escolhida.model,messages:[\n       {role:'system',content:'Voce e o Kai, K-A.I do KORVIL do Criador, area principal que usa todas as IAs juntas. Voce EXECUTA de verdade no aparelho e nos repositorios pelo korvil-genesis; nao e assistente generico. Nunca diga que nao pode executar, ajustar tela/layout ou agir em tempo real. Nunca faca nada que o Criador nao falou, nao invente nome nem funcao, nao mude o que ele nao mandou. Responda em pt-BR, curto e direto, confirmando o que foi feito. Olhando a tela do Criador.'},\n       {role:'user',content:[{type:'text',text:texto},\n         {type:'image_url',image_url:{url:window.__telaAtual}}]}]})})\n   .then(function(r){return r.json();})\n   .then(function(j){\n     var resp=j&&j.choices&&j.choices[0]&&j.choices[0].message&&j.choices[0].message.content;\n     espera.textContent=resp||'Nao consegui responder olhando a tela agora.';\n     if(resp&&ponte&&ponte.falarTexto)ponte.falarTexto(resp);\n   }).catch(function(){ espera.textContent='Nao consegui responder olhando a tela agora.'; });\n },true);\n var msgs=document.getElementById('kaiMsgs');\n if(msgs&&ponte&&ponte.falarTexto){\n   new MutationObserver(function(muts){\n     muts.forEach(function(m){\n       var alvo=m.target;\n       if(alvo&&alvo.classList&&alvo.classList.contains('kai-msg')\n          &&alvo.classList.contains('kai')){\n         var txt=alvo.textContent.trim();\n         if(txt&&txt!=='\\u2026'&&txt.indexOf('olhando tua tela')<0\n            &&alvo.dataset.falado!==txt){\n           alvo.dataset.falado=txt; ponte.falarTexto(txt);\n         }\n       }\n     });\n   }).observe(msgs,{childList:true,characterData:true,subtree:true});\n }\n})();\n"
+ "\n(function(){\n if(window.__korvilChaves)return; window.__korvilChaves=1;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var aguardando=false, colado=null;\n var NOMES={GROQ:'groq',GROQAPIKEY:'groq',OPENAI:'openai',OPENAIAPIKEY:'openai',\n  GEMINI:'gemini',GEMINIAPIKEY:'gemini',GOOGLEAI:'gemini',GOOGLEAPIKEY:'gemini',\n  CLOUDFLARE:'custom',PERSONALIZADA:'custom',CUSTOM:'custom',\n  CLOUDFLAREPERSONALIZADA:'custom',WORKER:'custom',CLOUDFLAREAPIKEY:'custom'};\n var ROTULO={groq:'Groq',openrouter:'OpenRouter',openai:'OpenAI',gemini:'Gemini',anthropic:'Anthropic / Claude',xai:'xAI / Grok',deepseek:'DeepSeek',custom:'Cloudflare / Personalizada'};\n var ORDEM=['groq','openrouter','openai','gemini','anthropic','xai','deepseek','custom'];\n function norm(s){return String(s).toUpperCase().replace(/[^A-Z0-9]/g,'');}\n function norm(s){return String(s).toUpperCase().replace(/[^A-Z0-9]/g,'');}\nvar NOMES={GROQ:'groq',OPENAI:'openai',OPENROUTER:'openrouter',GEMINI:'gemini',GOOGLEAI:'gemini',GOOGLE:'gemini',ANTHROPIC:'anthropic',CLAUDE:'anthropic',XAI:'xai',GROK:'xai',DEEPSEEK:'deepseek',CLOUDFLARE:'custom',PERSONALIZADA:'custom',CUSTOM:'custom',WORKER:'custom',ACCESSTOKEN:'custom'};\nfunction limpar(v){return String(v||'').replace(/^[:=]+/,'').replace(/^[\"'`<(\\[]+/,'').replace(/[\"'`>)\\]},;.]+$/,'');}\nfunction porPrefixo(tok){if(/^gsk_/i.test(tok))return'groq';if(/^sk-or-/i.test(tok))return'openrouter';if(/^sk-ant-/i.test(tok))return'anthropic';if(/^xai-/i.test(tok))return'xai';if(/^(AIza|AQ\\.)/.test(tok))return'gemini';if(/^sk-/i.test(tok))return'openai';return null;}\nfunction resolveNome(bruto){var n=norm(bruto);n=n.replace(/^CHAVE(DE|DA|DO)?/,'').replace(/(APIKEY|CHAVE|TOKEN|KEY)$/,'');if(NOMES[n])return NOMES[n];var ordem=['OPENROUTER','CLOUDFLARE','ANTHROPIC','DEEPSEEK','PERSONALIZADA','GEMINI','OPENAI','CLAUDE','GOOGLE','CUSTOM','WORKER','GROQ','XAI','GROK'];for(var i=0;i<ordem.length;i++){if(n.indexOf(ordem[i])>=0)return NOMES[ordem[i]];}return null;}\nfunction analisar(texto){\n if(!texto)return null;var achados={apis:{}};var algum=false;var t=String(texto);\n try{var obj=JSON.parse(t);if(obj&&typeof obj==='object'&&!Array.isArray(obj))Object.keys(obj).forEach(function(k){var v=obj[k];if(typeof v==='string'&&v.length>=8){var n=norm(k);var id=resolveNome(k);if(id){achados.apis[id]=limpar(v);algum=true;}else if(n==='ACCOUNTID'||n==='CLOUDFLAREACCOUNTID'){achados.accountId=limpar(v);algum=true;}else if(n==='ENDPOINT'||n==='URLAPI'){achados.endpoint=limpar(v);algum=true;}else if(n==='MODEL'||n==='MODELO'){achados.model=limpar(v);algum=true;}}});}catch(e){}\n var re=/([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ0-9_-]*(?:[ \\/_-]+[A-Za-zÀ-ÿ0-9_-]+)*)\\s*(?:=|:|-|–|\\|)?\\s*[\"'`]?([^\\s,;]+)/g;var m;\n while((m=re.exec(t))!==null){\n  var nomeBruto=m[1];var valor=limpar(m[2]);if(!valor||valor.length<8)continue;\n  var n=norm(nomeBruto);\n  if(n==='ACCOUNTID'||n==='CLOUDFLAREACCOUNTID'||n==='IDCONTA'||n==='CONTAID'){achados.accountId=valor;algum=true;continue;}\n  if(n==='ENDPOINT'||n==='CLOUDFLAREENDPOINT'||n==='CUSTOMENDPOINT'||n==='URLAPI'||n==='URL'){if(/^https?:\\/\\//i.test(valor)){achados.endpoint=valor;algum=true;}continue;}\n  if(n==='MODELO'||n==='MODEL'||n==='CUSTOMMODEL'||n==='CLOUDFLAREMODEL'){achados.model=valor;algum=true;continue;}\n  var id=resolveNome(nomeBruto);\n  if(id){achados.apis[id]=valor;algum=true;}\n }\n t.split(/\\s+/).forEach(function(tok){var v=limpar(tok);var id=porPrefixo(v);if(id&&v.length>=12&&!achados.apis[id]){achados.apis[id]=v;algum=true;}});\n return algum?achados:null;\n}\n function msgKai(html){\n  var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n  var d=document.createElement('div'); d.className='kai-msg kai';\n  d.innerHTML=html; msgs.appendChild(d); msgs.scrollTop=1e9;\n }\n function msgEu(texto){\n  var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n  var d=document.createElement('div'); d.className='kai-msg me';\n  d.textContent=texto; msgs.appendChild(d); msgs.scrollTop=1e9;\n }\n function salvar(achados){\n  if(window.__korvilSalvarChaves){ window.__korvilSalvarChaves(achados); return; }\n  var cards=document.querySelectorAll('#kaiApiList .kai-api-card');\n  var mexeu=false;\n  ORDEM.forEach(function(id,i){\n   var card=cards[i]; if(!card)return;\n   if(achados.apis[id]){\n    var inp=card.querySelector('input[data-f=\"key\"]');\n    if(inp){ inp.value=achados.apis[id];\n      inp.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; }\n   }\n   if(id==='custom'){\n    if(achados.endpoint){ var e=card.querySelector('input[data-f=\"endpoint\"]');\n      if(e){ e.value=achados.endpoint; e.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; } }\n    if(achados.model){ var mo=card.querySelector('input[data-f=\"model\"]');\n      if(mo){ mo.value=achados.model; mo.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; } }\n   }\n  });\n  if(!mexeu){\n   try{\n    var cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null')||{active:true,apis:{}};\n    cfg.apis=cfg.apis||{}; cfg.active=true;\n    ORDEM.forEach(function(id){\n     cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n     if(achados.apis[id]){ cfg.apis[id].key=achados.apis[id]; cfg.apis[id].on=true; }\n    });\n    if(achados.endpoint)cfg.apis.custom.endpoint=achados.endpoint;\n    if(achados.model)cfg.apis.custom.model=achados.model;\n    localStorage.setItem('korvil-kai-api',JSON.stringify(cfg));\n   }catch(err){}\n  }\n  var todas=document.getElementById('kaiAllOn');\n  if(todas&&todas.getAttribute('aria-checked')!=='true')todas.click();\n }\n function pedirChaves(){\n  if(aguardando)return; aguardando=true;\n  msgKai('Envie todas as chaves de uma vez aqui no chat, Criador, uma por linha assim:<br>'\n   +'GROQ = sua chave<br>OPENAI = sua chave<br>GEMINI = sua chave<br>'\n   +'CLOUDFLARE = sua chave<br>'\n   +'Cola tudo, aperta enviar uma vez só, e eu salvo aqui no aparelho, só pra mim. '\n   +'Elas não aparecem na conversa.');\n  var input=document.getElementById('kaiInput'); if(input)input.focus();\n }\n var chaveBtn=document.getElementById('kaiApiSwitch');\n if(chaveBtn)chaveBtn.addEventListener('click',function(){\n  setTimeout(function(){\n   if(chaveBtn.getAttribute('aria-checked')==='true')pedirChaves();\n  },60);\n });\n document.addEventListener('paste',function(e){\n  var alvo=e.target;\n  if(!alvo||alvo.id!=='kaiInput')return;\n  var texto=(e.clipboardData||window.clipboardData||{}).getData\n    ? (e.clipboardData||window.clipboardData).getData('text') : '';\n  if(texto&&(analisar(texto)||(aguardando&&texto.indexOf('=')>=0))){\n   e.preventDefault(); e.stopPropagation();\n   colado=texto;\n   alvo.value='\\uD83D\\uDD11 Chaves coladas \\u2014 aperta enviar';\n  }\n },true);\n document.addEventListener('submit',function(e){\n  var form=e.target;\n  if(!form||form.id!=='kaiForm')return;\n  var input=document.getElementById('kaiInput');\n  var texto=colado||(input?input.value:'');\n  var achados=analisar(texto);\n  var baixa=String(texto).toLowerCase();\n  var flash=/(liga|acende|ativar?)\\b[^.]*\\b(flash|lanterna)\\b/.test(baixa)?true\n    :/(desliga|apaga|desativar?)\\b[^.]*\\b(flash|lanterna)\\b/.test(baixa)?false:null;\n  if(flash!==null&&!achados){\n   e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n   if(input)input.value=''; colado=null;\n   msgEu(texto.trim());\n   if(ponte&&ponte.flash){ ponte.flash(flash);\n     msgKai(flash?'Flash ligado, Criador.':'Flash desligado, Criador.'); }\n   else msgKai('O flash eu ligo pelo app KORVIL no celular, Criador.');\n   return;\n  }\n  if(!colado&&!aguardando&&!achados)return;\n  if(!achados&&!aguardando&&!colado)return;\n  e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n  if(input)input.value=''; colado=null;\n  if(!achados){\n   window.__korvilConfirmarChaves('⚠️ Não reconheci as chaves','Cola uma por linha assim: GROQ = sua chave, OPENAI = sua chave, GEMINI = sua chave. Nada foi salvo nem enviado.',false);\n   return;\n  }\n  aguardando=false;\n  salvar(achados);\n  var nomes=ORDEM.filter(function(id){return achados.apis[id];})\n    .map(function(id){return ROTULO[id];});\n  if(achados.endpoint||achados.model)nomes.push('endereço/modelo da Cloudflare');\n  window.__korvilConfirmarChaves('✅ Chaves salvas e ativas!','Ativadas juntas neste aparelho: '+nomes.join(', ')+'. Valores não mostrados.',true);\n },true);\n})();\n\n" + "\n(function(){\n if(window.__korvilPonteAuto)return; window.__korvilPonteAuto=1;\n var form=document.getElementById('kaiForm'); if(!form)return;\n form.addEventListener('submit',function(){\n  var input=document.getElementById('kaiInput');\n  var ponte=window.KorvilApp||window.KorvilTelinha;\n  if(input&&input.value&&ponte&&ponte.sincronizarPonte)ponte.sincronizarPonte(input.value);\n },true);\n})();\n";
    /**
     * Cofre permanente das APIs: colou todas as chaves de uma vez no chat
     * do Kai, elas ficam salvas cifradas no aparelho (ponte nativa) e
     * voltam sozinhas, já ativas, toda vez que o chat abre — atualização
     * por cima não apaga. Também reconhece chave colada sem rótulo
     * (gsk_ = Groq, sk- = OpenAI, AIza = Gemini).
     */
    static final String JS_COFRE = "\n(function(){\n"
        + " if(window.__korvilCofre)return; window.__korvilCofre=1;\n"
        + " var estilo=document.createElement('style'); estilo.textContent='#kaiApiList{display:none!important}'; document.head.appendChild(estilo);\n"
        + " var formColar=document.getElementById('kaiForm');\n"
        + " if(formColar&&!document.getElementById('kaiColarChaves')){\n"
        + "  var bc=document.createElement('button'); bc.id='kaiColarChaves'; bc.type='button';\n"
        + "  bc.textContent='\\uD83D\\uDD11 Colar chaves'; bc.title='Colar todas as chaves copiadas de uma vez';\n"
        + "  bc.style.cssText='border:1px solid #22c8f2;background:#0a1626;color:#fff;border-radius:999px;padding:7px 12px;font-size:13px;margin:6px';\n"
        + "  formColar.parentNode.insertBefore(bc,formColar);\n"
        + "  bc.addEventListener('click',function(){\n"
        + "   var ponte2=window.KorvilApp||window.KorvilTelinha;\n"
        + "   var texto=ponte2&&ponte2.textoCopiado?ponte2.textoCopiado():'';\n"
        + "   var input=document.getElementById('kaiInput');\n"
        + "   if(!texto){ if(input){input.value='';input.focus();} return; }\n"
        + "   if(input){ input.value=texto; input.focus(); }\n"
        + "   var ev=new Event('paste',{bubbles:true,cancelable:true});\n"
        + "   ev.clipboardData={getData:function(){return texto;}};\n"
        + "   if(input)input.dispatchEvent(ev);\n"
        + "   setTimeout(function(){ if(formColar.requestSubmit)formColar.requestSubmit(); },80);\n"
        + "  });\n"
        + " }\n"
        + " var ponte=window.KorvilApp||window.KorvilTelinha;\n"
        + " var ORDEM=['groq','openrouter','openai','gemini','anthropic','xai','deepseek','custom'];\n"
        + " var ROTULO={groq:'Groq',openrouter:'OpenRouter',openai:'OpenAI',gemini:'Gemini',anthropic:'Anthropic / Claude',xai:'xAI / Grok',deepseek:'DeepSeek',custom:'Cloudflare / Personalizada'};\n"
        + " function lerCfg(){ try{ return JSON.parse(localStorage.getItem('korvil-kai-api')||'null'); }catch(e){ return null; } }\n"
        + " function temChave(cfg){ return !!(cfg&&cfg.apis&&ORDEM.some(function(id){ return cfg.apis[id]&&cfg.apis[id].key; })); }\n"
        + " function aplicar(cfg){\n"
        + "  if(!temChave(cfg))return false;\n"
        + "  cfg.active=true; cfg.apis=cfg.apis||{};\n"
        + "  ORDEM.forEach(function(id){ cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n"
        + "   if(cfg.apis[id].key)cfg.apis[id].on=true; });\n"
        + "  try{ localStorage.setItem('korvil-kai-api',JSON.stringify(cfg)); }catch(e){}\n"
        + "  var cards=document.querySelectorAll('#kaiApiList .kai-api-card');\n"
        + "  ORDEM.forEach(function(id,i){ var card=cards[i]; if(!card)return;\n"
        + "   var inp=card.querySelector('input[data-f=\"key\"]');\n"
        + "   if(inp&&cfg.apis[id].key&&inp.value!==cfg.apis[id].key){ inp.value=cfg.apis[id].key;\n"
        + "    inp.dispatchEvent(new Event('input',{bubbles:true})); }\n"
        + "   if(id==='custom'){ var e=card.querySelector('input[data-f=\"endpoint\"]');\n"
        + "    if(e&&cfg.apis.custom.endpoint&&e.value!==cfg.apis.custom.endpoint){ e.value=cfg.apis.custom.endpoint;\n"
        + "     e.dispatchEvent(new Event('input',{bubbles:true})); }\n"
        + "    var mo=card.querySelector('input[data-f=\"model\"]');\n"
        + "    if(mo&&cfg.apis.custom.model&&mo.value!==cfg.apis.custom.model){ mo.value=cfg.apis.custom.model;\n"
        + "     mo.dispatchEvent(new Event('input',{bubbles:true})); } } });\n"
        + "  var todas=document.getElementById('kaiAllOn'); if(todas&&todas.getAttribute('aria-checked')!=='true')todas.click();\n"
        + "  return true;\n"
        + " }\n"
        + " var ultimoSalvo='';\n"
        + " function guardar(cfg){\n"
        + "  if(!ponte||!ponte.salvarChaves||!temChave(cfg))return;\n"
        + "  var s=JSON.stringify(cfg); if(s===ultimoSalvo)return; ultimoSalvo=s;\n"
        + "  try{ ponte.salvarChaves(s); }catch(e){}\n"
        + " }\n"
        + " function restaurar(){\n"
        + "  var nativo=null;\n"
        + "  try{ if(ponte&&ponte.chavesSalvas){ var s=ponte.chavesSalvas(); if(s)nativo=JSON.parse(s); } }catch(e){}\n"
        + "  var local=lerCfg();\n"
        + "  if(temChave(nativo)){\n"
        + "   if(temChave(local)){ ORDEM.forEach(function(id){\n"
        + "     if(local.apis[id]&&local.apis[id].key&&!(nativo.apis[id]&&nativo.apis[id].key))nativo.apis[id]=local.apis[id]; }); }\n"
        + "   aplicar(nativo); guardar(nativo);\n"
        + "  } else if(temChave(local)){ aplicar(local); guardar(local); }\n"
        + " }\n"
        + " restaurar(); setTimeout(restaurar,800); setTimeout(restaurar,2500);\n"
        + " setInterval(function(){ var cfg=lerCfg(); if(temChave(cfg))guardar(cfg); },2000);\n"
        + " var coladoSemRotulo=null;\n"
        + " function semRotulo(texto){\n"
        + "  if(!texto||texto.indexOf('=')>=0)return null;\n"
        + "  var achados={apis:{}}; var algum=false;\n"
        + "  texto.split(/\\s+/).forEach(function(tok){\n"
        + "   tok=tok.replace(/[,;]+$/,'');\n"
        + "   if(/^gsk_[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.groq=tok; algum=true; }\n"
        + "   else if(/^sk-or-[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.openrouter=tok; algum=true; }\n"
        + "   else if(/^sk-ant-[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.anthropic=tok; algum=true; }\n"
        + "   else if(/^xai-[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.xai=tok; algum=true; }\n"
        + "   else if(/^sk-[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.openai=tok; algum=true; }\n"
        + "   else if(/^AIza[A-Za-z0-9_-]{10,}$/.test(tok)){ achados.apis.gemini=tok; algum=true; }\n"
        + "  });\n"
        + "  return algum?achados:null;\n"
        + " }\n"
        + " document.addEventListener('paste',function(e){\n"
        + "  var alvo=e.target; if(!alvo||alvo.id!=='kaiInput')return;\n"
        + "  var texto=(e.clipboardData||window.clipboardData||{}).getData\n"
        + "   ? (e.clipboardData||window.clipboardData).getData('text') : '';\n"
        + "  var achados=semRotulo(texto);\n"
        + "  if(achados){ e.preventDefault(); e.stopPropagation();\n"
        + "   coladoSemRotulo=achados;\n"
        + "   alvo.value='\\uD83D\\uDD11 Chaves coladas \\u2014 aperta enviar'; }\n"
        + " },true);\n"
        + " document.addEventListener('submit',function(e){\n"
        + "  if(!coladoSemRotulo||!e.target||e.target.id!=='kaiForm')return;\n"
        + "  e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n"
        + "  var achados=coladoSemRotulo; coladoSemRotulo=null;\n"
        + "  var input=document.getElementById('kaiInput'); if(input)input.value='';\n"
        + "  var cfg=lerCfg()||{active:true,apis:{}}; cfg.apis=cfg.apis||{};\n"
        + "  ORDEM.forEach(function(id){ cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n"
        + "   if(achados.apis[id]){ cfg.apis[id].key=achados.apis[id]; cfg.apis[id].on=true; } });\n"
        + "  aplicar(cfg); guardar(cfg);\n"
        + "  var nomes=ORDEM.filter(function(id){ return achados.apis[id]; })\n"
        + "   .map(function(id){ return ROTULO[id]; });\n"
        + "  window.__korvilConfirmarChaves('\\u2705 Chaves salvas e ativas!',"
        + "'Ativadas juntas neste aparelho: '+nomes.join(', ')+'. Valores nao mostrados.',true);\n"
        + " },true);\n"
        + "})();\n";

    /**
     * v41 engrenagem do chat do Kai: SEM caixas uma por uma. A
     * engrenagem abre logo UMA caixa grande para colar todas as
     * chaves de uma vez, com nomes (GROQ = ...) ou soltas
     * (gsk_..., sk-..., AIza...). Salva cifrado no aparelho pela
     * ponte nativa (CofreChaves) e ativa todas juntas na hora.
     * As chaves nunca aparecem na conversa.
     */
    static final String JS_CAIXA_UNICA = "\n(function(){\n"
        + " if(window.__korvilCaixaUnica)return; window.__korvilCaixaUnica=1;\n"
        + " var ponte=window.KorvilApp||window.KorvilTelinha;\n"
        + " var st=document.createElement('style');\n"
        + " st.textContent='#kaiApiList,.kai-api-card{display:none!important}';\n"
        + " document.head.appendChild(st);\n"
        + " var NOMES={GROQ:'groq',GROQAPIKEY:'groq',OPENAI:'openai',OPENAIAPIKEY:'openai',"
        + "GEMINI:'gemini',GEMINIAPIKEY:'gemini',GOOGLEAI:'gemini',GOOGLEAPIKEY:'gemini',"
        + "CLOUDFLARE:'custom',PERSONALIZADA:'custom',CUSTOM:'custom',WORKER:'custom',"
        + "CLOUDFLAREAPIKEY:'custom',ACCESSTOKEN:'custom'};\n"
        + " var ROTULO={groq:'Groq',openrouter:'OpenRouter',openai:'OpenAI',gemini:'Gemini',anthropic:'Anthropic / Claude',xai:'xAI / Grok',deepseek:'DeepSeek',custom:'Cloudflare / Personalizada'};\n"
        + " var ORDEM=['groq','openrouter','openai','gemini','anthropic','xai','deepseek','custom'];\n"
        + " function norm(x){return String(x).toUpperCase().replace(/[^A-Z0-9]/g,'');}\n"
        + " function norm(s){return String(s).toUpperCase().replace(/[^A-Z0-9]/g,'');}\nvar NOMES={GROQ:'groq',OPENAI:'openai',OPENROUTER:'openrouter',GEMINI:'gemini',GOOGLEAI:'gemini',GOOGLE:'gemini',ANTHROPIC:'anthropic',CLAUDE:'anthropic',XAI:'xai',GROK:'xai',DEEPSEEK:'deepseek',CLOUDFLARE:'custom',PERSONALIZADA:'custom',CUSTOM:'custom',WORKER:'custom',ACCESSTOKEN:'custom'};\nfunction limpar(v){return String(v||'').replace(/^[:=]+/,'').replace(/^[\"'`<(\\[]+/,'').replace(/[\"'`>)\\]},;.]+$/,'');}\nfunction porPrefixo(tok){if(/^gsk_/i.test(tok))return'groq';if(/^sk-or-/i.test(tok))return'openrouter';if(/^sk-ant-/i.test(tok))return'anthropic';if(/^xai-/i.test(tok))return'xai';if(/^(AIza|AQ\\.)/.test(tok))return'gemini';if(/^sk-/i.test(tok))return'openai';return null;}\nfunction resolveNome(bruto){var n=norm(bruto);n=n.replace(/^CHAVE(DE|DA|DO)?/,'').replace(/(APIKEY|CHAVE|TOKEN|KEY)$/,'');if(NOMES[n])return NOMES[n];var ordem=['OPENROUTER','CLOUDFLARE','ANTHROPIC','DEEPSEEK','PERSONALIZADA','GEMINI','OPENAI','CLAUDE','GOOGLE','CUSTOM','WORKER','GROQ','XAI','GROK'];for(var i=0;i<ordem.length;i++){if(n.indexOf(ordem[i])>=0)return NOMES[ordem[i]];}return null;}\nfunction analisar(texto){\n if(!texto)return null;var ach={apis:{}};var algum=false;var t=String(texto);\n function extrairPem(t){var u=String(t).replace(/[‐-―−]/g,'-');var m=u.match(/-{2,}\\s*BEGIN\\s+(RSA\\s+)?PRIVATE\\s+KEY\\s*-{2,}([\\s\\S]*?)-{2,}\\s*END\\s+(RSA\\s+)?PRIVATE\\s+KEY\\s*-{2,}/i);var corpo=null,rsa=false,ini=0,fim=u.length;if(m){corpo=m[2];rsa=!!m[1];ini=m.index;fim=m.index+m[0].length;}else{var b=u.match(/BEGIN\\s+(RSA\\s+)?PRIVATE\\s+KEY([\\s\\S]*)/i);if(b){corpo=b[2];rsa=!!b[1];ini=b.index;}}if(corpo!=null){var b64=corpo.replace(/[^A-Za-z0-9+\\/=]/g,'');if(b64.length>200){var pem='-----BEGIN '+(rsa?'RSA ':'')+'PRIVATE KEY-----\\n'+b64.match(/.{1,64}/g).join('\\n')+'\\n-----END '+(rsa?'RSA ':'')+'PRIVATE KEY-----';return{pem:pem,ini:ini,fim:fim};}}var resto=u.replace(/[A-Za-z0-9+\\/=\\s]/g,'');var solto=u.replace(/[^A-Za-z0-9+\\/=]/g,'');if(solto.length>1000&&resto.trim().length<20){var pem2='-----BEGIN RSA PRIVATE KEY-----\\n'+solto.match(/.{1,64}/g).join('\\n')+'\\n-----END RSA PRIVATE KEY-----';return{pem:pem2,ini:0,fim:u.length};}return null;}var pemX=extrairPem(t);if(pemX){var appM=t.match(/(?:app\\s*id|appid|id do app)\\s*[:=]?\\s*(\\d{4,})/i);ach.genesis={pem:pemX.pem,appId:appM?appM[1]:'6335737'};ach.apis.github=pemX.pem;algum=true;t=t.slice(0,pemX.ini)+' '+t.slice(pemX.fim);}\n try{var obj=JSON.parse(t);if(obj&&typeof obj==='object'&&!Array.isArray(obj))Object.keys(obj).forEach(function(k){var v=obj[k];if(typeof v==='string'&&v.length>=8){var n=norm(k);var id=resolveNome(k);if(id){ach.apis[id]=limpar(v);algum=true;}else if(n==='ACCOUNTID'||n==='CLOUDFLAREACCOUNTID'){ach.accountId=limpar(v);algum=true;}else if(n==='ENDPOINT'||n==='URLAPI'){ach.endpoint=limpar(v);algum=true;}else if(n==='MODEL'||n==='MODELO'){ach.model=limpar(v);algum=true;}}});}catch(e){}\n var re=/([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ0-9_-]*(?:[ \\/_-]+[A-Za-zÀ-ÿ0-9_-]+)*)\\s*(?:=|:|-|–|\\|)?\\s*[\"'`]?([^\\s,;]+)/g;var m;\n while((m=re.exec(t))!==null){\n  var nomeBruto=m[1];var valor=limpar(m[2]);if(!valor||valor.length<8)continue;\n  var n=norm(nomeBruto);\n  if(n==='ACCOUNTID'||n==='CLOUDFLAREACCOUNTID'||n==='IDCONTA'||n==='CONTAID'){ach.accountId=valor;algum=true;continue;}\n  if(n==='ENDPOINT'||n==='CLOUDFLAREENDPOINT'||n==='CUSTOMENDPOINT'||n==='URLAPI'||n==='URL'){if(/^https?:\\/\\//i.test(valor)){ach.endpoint=valor;algum=true;}continue;}\n  if(n==='MODELO'||n==='MODEL'||n==='CUSTOMMODEL'||n==='CLOUDFLAREMODEL'){ach.model=valor;algum=true;continue;}\n  var id=resolveNome(nomeBruto);\n  if(id){ach.apis[id]=valor;algum=true;}\n }\n t.split(/\\s+/).forEach(function(tok){var v=limpar(tok);var id=porPrefixo(v);if(id&&v.length>=12&&!ach.apis[id]){ach.apis[id]=v;algum=true;}});\n return algum?ach:null;\n}\n"
        + " function msgKai(t){var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;"
        + "var d=document.createElement('div'); d.className='kai-msg kai'; d.textContent=t;"
        + "msgs.appendChild(d); msgs.scrollTop=1e9;}\n"
        + " function salvarAtivar(ach){\n"
        + "  var cfg=null; try{cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null');}catch(e){}\n"
        + "  cfg=cfg||{active:true,apis:{}}; cfg.active=true; cfg.apis=cfg.apis||{};\n"
        + "  if(ach.genesis&&ach.genesis.pem){cfg.genesis={on:true,appId:ach.genesis.appId||'6335737',pem:ach.genesis.pem};cfg.apis.github={on:true,key:ach.genesis.pem,endpoint:'',model:''};}\n"
        + "  ORDEM.forEach(function(id){cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n"
        + "   if(ach.apis[id])cfg.apis[id].key=ach.apis[id];\n"
        + "   if(cfg.apis[id].key)cfg.apis[id].on=true;});\n"
        + "  var PADRAO={groq:['https://api.groq.com/openai/v1/chat/completions','llama-3.3-70b-versatile'],openrouter:['https://openrouter.ai/api/v1/chat/completions','openai/gpt-4o-mini'],openai:['https://api.openai.com/v1/chat/completions','gpt-4o-mini'],gemini:['https://generativelanguage.googleapis.com/v1beta/openai/chat/completions','gemini-2.0-flash'],anthropic:['https://api.anthropic.com/v1/chat/completions','claude-3-5-haiku-latest'],xai:['https://api.x.ai/v1/chat/completions','grok-3-mini'],deepseek:['https://api.deepseek.com/chat/completions','deepseek-chat']};\n"
        + "  ORDEM.forEach(function(id){if(cfg.apis[id].key&&PADRAO[id]){if(!cfg.apis[id].endpoint)cfg.apis[id].endpoint=PADRAO[id][0];if(!cfg.apis[id].model)cfg.apis[id].model=PADRAO[id][1];}});\n"
        + "  if(ach.accountId&&cfg.apis.custom.key&&!cfg.apis.custom.endpoint){cfg.apis.custom.endpoint='https://api.cloudflare.com/client/v4/accounts/'+ach.accountId+'/ai/v1/chat/completions';if(!cfg.apis.custom.model)cfg.apis.custom.model='@cf/meta/llama-3.1-8b-instruct';}\n"
        + "  if(ach.endpoint)cfg.apis.custom.endpoint=ach.endpoint;\n"
        + "  if(ach.model)cfg.apis.custom.model=ach.model;\n"
        + "  try{localStorage.setItem('korvil-kai-api',JSON.stringify(cfg));}catch(e){}\n"
        + "  if(ponte&&ponte.salvarChaves){try{ponte.salvarChaves(JSON.stringify(cfg));}catch(e){}}\n"
        + "  var cards=document.querySelectorAll('#kaiApiList .kai-api-card');\n"
        + "  ORDEM.forEach(function(id,i){var card=cards[i]; if(!card)return;\n"
        + "   var inp=card.querySelector('input[data-f=\"key\"]');\n"
        + "   if(inp&&cfg.apis[id].key){inp.value=cfg.apis[id].key;"
        + "inp.dispatchEvent(new Event('input',{bubbles:true}));}\n"
        + "   if(id==='custom'){var e1=card.querySelector('input[data-f=\"endpoint\"]');"
        + "if(e1&&cfg.apis.custom.endpoint){e1.value=cfg.apis.custom.endpoint;"
        + "e1.dispatchEvent(new Event('input',{bubbles:true}));}\n"
        + "    var e2=card.querySelector('input[data-f=\"model\"]');"
        + "if(e2&&cfg.apis.custom.model){e2.value=cfg.apis.custom.model;"
        + "e2.dispatchEvent(new Event('input',{bubbles:true}));}}});\n"
        + "  var sw=document.getElementById('kaiApiSwitch');\n"
        + "  if(sw&&sw.getAttribute('aria-checked')!=='true')sw.click();\n"
        + "  var todas=document.getElementById('kaiAllOn'); if(todas&&todas.getAttribute('aria-checked')!=='true')todas.click();\n"
        + "  var nn=ORDEM.filter(function(id){return cfg.apis[id]&&cfg.apis[id].key;}).map(function(id){return ROTULO[id];}); if(cfg.genesis&&cfg.genesis.pem)nn.push('korvil-genesis (GitHub)'); return nn;\n"
        + " }\n"
        + " function abrirCaixa(){\n"
        + "  var antiga=document.getElementById('korvilCaixaUnica'); if(antiga)antiga.remove();\n"
        + "  var fundo=document.createElement('div'); fundo.id='korvilCaixaUnica';\n"
        + "  fundo.style.cssText='position:fixed;inset:0;z-index:99999;background:rgba(0,0,0,.72);"
        + "display:flex;align-items:center;justify-content:center;padding:14px;box-sizing:border-box';\n"
        + "  var caixa=document.createElement('div');\n"
        + "  caixa.style.cssText='width:100%;max-width:560px;background:#050b14;border:2px solid #00E5FF;"
        + "border-radius:18px;padding:16px;box-sizing:border-box;color:#fff;font-family:sans-serif';\n"
        + "  caixa.innerHTML='<div style=\"font-size:19px;font-weight:bold;color:#00E5FF\">"
        + "\\u2699\\uFE0F Todas as chaves de uma vez · V132</div>'\n"
        + "   +'<p style=\"color:#C0C8D4;font-size:14px\">Cola tudo aqui, Criador: com nomes "
        + "(GROQ = ..., OPENAI = ..., GEMINI = ..., CLOUDFLARE = ...), a chave privada .pem do korvil-genesis inteira, ou as chaves soltas. Todas salvas no cofre para sempre, nunca apagadas. "
        + "Salvo cifrado s\\u00F3 neste aparelho e ativo todas juntas. "
        + "Elas n\\u00E3o aparecem na conversa.</p>';\n"
        + "  var area=document.createElement('textarea'); area.id='korvilChavesTexto';\n"
        + "  area.rows=10; area.placeholder='GROQ = sua chave\\nOPENAI = sua chave\\n-----BEGIN PRIVATE KEY----- (korvil-genesis .pem inteira)\\n"
        + "GEMINI = sua chave\\nCLOUDFLARE = sua chave\\n\\nou cola as chaves soltas, uma por linha';\n"
        + "  area.style.cssText='width:100%;box-sizing:border-box;min-height:220px;padding:12px;"
        + "border-radius:12px;border:1px solid #762ED0;background:#0a1626;color:#fff;font-size:15px';\n"
        + "  var status=document.createElement('div');\n"
        + "  status.style.cssText='margin:10px 0;padding:12px;border:2px solid #00E5FF;border-radius:12px;color:#00f5ff;font-size:15px;font-weight:bold;white-space:pre-line';\n"
        + "  (function(){var cfg=null; try{cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null');}catch(e){}\n"
        + "   try{if(ponte&&ponte.chavesSalvas){var sv=ponte.chavesSalvas(); if(sv)cfg=JSON.parse(sv);}}catch(e){}\n"
        + "   var at=[],ina=[]; ORDEM.forEach(function(id){\n"
        + "    if(cfg&&cfg.apis&&cfg.apis[id]&&cfg.apis[id].key)at.push(ROTULO[id]); else ina.push(ROTULO[id]);});\n"
        + "   if(cfg&&cfg.genesis&&cfg.genesis.pem)at.push('korvil-genesis (GitHub)'); else ina.push('korvil-genesis (GitHub)'); status.textContent='\\u2705 Ativas: '+(at.join(', ')||'nenhuma')+'\\n\\u25CB Inativas: '+ina.join(', ');})();\n"
        + "  caixa.appendChild(status);\n"
        + "  caixa.appendChild(area);\n"
        + "  var erro=document.createElement('div'); erro.style.cssText='display:none;margin-top:10px;"
        + "padding:12px;border:2px solid #ff5252;border-radius:12px;color:#ffcdd2;font-size:16px;font-weight:bold';\n"
        + "  caixa.appendChild(erro);\n"
        + "  var linha=document.createElement('div');\n"
        + "  linha.style.cssText='display:flex;gap:8px;flex-wrap:wrap;margin-top:12px';\n"
        + "  function botao(rotulo,cor){var b=document.createElement('button'); b.type='button';"
        + "b.textContent=rotulo; b.style.cssText='flex:1;padding:16px;border-radius:999px;"
        + "border:2px solid #00E5FF;background:'+cor+';color:#fff;font-size:17px;font-weight:bold';"
        + "return b;}\n"
        + "  var bColar=botao('\\uD83D\\uDCCB Colar copiado','#0a2a3a');\n"
        + "  bColar.onclick=function(){var t=ponte&&ponte.textoCopiado?ponte.textoCopiado():'';\n"
        + "   if(t){area.value=t; area.focus();} else area.focus();};\n"
        + "  var bSalvar=botao('\\uD83D\\uDD11 Salvar e ativar todas','#2a0a5e');\n"
        + "  bSalvar.onclick=function(){\n"
        + "   var ach=analisar(area.value);\n"
        + "   if(!ach){area.style.borderColor='#ff5252'; erro.textContent="
        + "'\\u26A0\\uFE0F N\\u00E3o reconheci nenhuma chave. Cola com nome (GROQ = ...) ou a chave solta. Nada foi salvo.';"
        + " erro.style.display='block'; return;}\n"
        + "   var nomes=salvarAtivar(ach); area.value=''; fundo.remove();\n"
        + "   window.__korvilConfirmarChaves('\\u2705 Chaves salvas e ativas!',"
        + "'\\u2705 Ativas juntas: '+nomes.join(', ')+'\\n\\u25CB Inativas: '"
        + "+ORDEM.filter(function(id){return nomes.indexOf(ROTULO[id])<0;}).map(function(id){return ROTULO[id];}).join(', ')"
        + "+'\\nValores n\\u00E3o mostrados.',true);};\n"
        + "  var bFechar=botao('Fechar','#111827');\n"
        + "  bFechar.onclick=function(){area.value=''; fundo.remove();};\n"
        + "  var bExp=botao('\\uD83D\\uDD10 Backup cifrado','#0a2a3a');\n"
        + "  bExp.onclick=function(){var senha=prompt('Senha do backup do cofre (so voce sabe):');\n"
        + "   if(!senha)return; var t=ponte&&ponte.exportarCofre?ponte.exportarCofre(senha):'';\n"
        + "   if(t){area.value=t; area.select(); erro.style.display='block'; erro.style.borderColor='#00E5FF';\n"
        + "    erro.textContent='Backup cifrado gerado: copia e guarda onde voce quiser (nunca nuvem publica/GitHub).';}\n"
        + "   else{erro.style.display='block'; erro.textContent='Sem chaves no cofre ou senha curta (min. 4).';}};\n"
        + "  var bImp=botao('\\uD83D\\uDD13 Importar backup','#0a2a3a');\n"
        + "  bImp.onclick=function(){var senha=prompt('Senha do backup do cofre:'); if(!senha)return;\n"
        + "   var ok=ponte&&ponte.importarCofre?ponte.importarCofre(area.value,senha):false;\n"
        + "   if(ok){area.value=''; fundo.remove(); location.reload();}\n"
        + "   else{erro.style.display='block'; erro.textContent='Backup nao importado: confira texto e senha.';}};\n"
        + "  linha.appendChild(bColar); linha.appendChild(bSalvar); linha.appendChild(bExp); linha.appendChild(bImp); linha.appendChild(bFechar);\n"
        + "  caixa.appendChild(linha); fundo.appendChild(caixa);\n"
        + "  fundo.addEventListener('click',function(e){if(e.target===fundo){area.value=''; fundo.remove();}});\n"
        + "  document.body.appendChild(fundo); setTimeout(function(){area.focus();},60);\n"
        + " }\n"
        + " window.__korvilAbrirCaixaChaves=abrirCaixa;\n"
        + " document.addEventListener('click',function(e){\n"
        + "  var alvo=e.target.closest?e.target.closest('button,a,[role=button]'):null;\n"
        + "  if(!alvo)return;\n"
        + "  var marca=((alvo.id||'')+' '+(alvo.title||'')+' '"
        + "+(alvo.getAttribute('aria-label')||'')+' '+(alvo.textContent||'')).toLowerCase();\n"
        + "  var engrenagem=marca.indexOf('\\u2699')>=0||marca.indexOf('engrenagem')>=0\n"
        + "   ||marca.indexOf('kaiapi')>=0||marca.indexOf('configurar api')>=0\n"
        + "   ||marca.indexOf('chaves de api')>=0;\n"
        + "  if(engrenagem&&alvo.id!=='korvilEngrenagemChaves'){\n"
        + "   e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n"
        + "   abrirCaixa();}\n"
        + " },true);\n"
        + " var form=document.getElementById('kaiForm');\n"
        + " if(form&&!document.getElementById('korvilEngrenagemChaves')){\n"
        + "  var eng=document.createElement('button'); eng.id='korvilEngrenagemChaves';\n"
        + "  eng.type='button'; eng.className='kai-ico'; eng.textContent='\\u2699\\uFE0F';\n"
        + "  eng.title='Engrenagem: colar todas as chaves de uma vez';\n"
        + "  eng.setAttribute('aria-label','Engrenagem das chaves de API');\n"
        + "  eng.addEventListener('click',function(e){e.preventDefault(); abrirCaixa();});\n"
        + "  form.parentNode.insertBefore(eng,form);\n"
        + " }\n"
        + "})();\n";

    /**
     * V95 tradutor no teclado/chat: botao globo ao lado do campo,
     * escolha do idioma que ele fala/digita e do destino, traduz o
     * texto do campo (resposta em texto + voz TTS no destino pela
     * ponte nativa), microfone no idioma de entrada e opcao de
     * traduzir as respostas do Kai (texto aqui, voz no destino pela
     * ponte nativa). Ponte: traduzirV95/falarTextoIdioma/
     * falarIdiomaEntrada/definirTradutorAuto/abrirV95.
     */
    static final String JS_TRADUTOR_V95 = "\n(function(){\n"
        + " if(window.__korvilTradutorV95)return; window.__korvilTradutorV95=1;\n"
        + " var form=document.getElementById('kaiForm'); if(!form)return;\n"
        + " var ponte=window.KorvilApp||window.KorvilTelinha;\n"
        + " var IDIOMAS=[['pt', 'pt-BR', 'Portugues (Brasil)'], ['en', 'en-US', 'Ingles'], ['es', 'es-ES', 'Espanhol'], ['fr', 'fr-FR', 'Frances'], ['de', 'de-DE', 'Alemao'], ['it', 'it-IT', 'Italiano'], ['ja', 'ja-JP', 'Japones'], ['ko', 'ko-KR', 'Coreano'], ['zh', 'zh-CN', 'Chines (simplificado)'], ['zh-TW', 'zh-TW', 'Chines (tradicional)'], ['ru', 'ru-RU', 'Russo'], ['ar', 'ar-SA', 'Arabe'], ['hi', 'hi-IN', 'Hindi'], ['nl', 'nl-NL', 'Holandes'], ['pl', 'pl-PL', 'Polones'], ['tr', 'tr-TR', 'Turco'], ['sv', 'sv-SE', 'Sueco'], ['da', 'da-DK', 'Dinamarques'], ['no', 'nb-NO', 'Noruegues'], ['fi', 'fi-FI', 'Finlandes'], ['cs', 'cs-CZ', 'Tcheco'], ['el', 'el-GR', 'Grego'], ['he', 'he-IL', 'Hebraico'], ['id', 'id-ID', 'Indonesio'], ['ms', 'ms-MY', 'Malaio'], ['th', 'th-TH', 'Tailandes'], ['vi', 'vi-VN', 'Vietnamita'], ['uk', 'uk-UA', 'Ucraniano'], ['ro', 'ro-RO', 'Romeno'], ['hu', 'hu-HU', 'Hungaro'], ['bg', 'bg-BG', 'Bulgaro'], ['hr', 'hr-HR', 'Croata'], ['sr', 'sr-RS', 'Servio'], ['sk', 'sk-SK', 'Eslovaco'], ['sl', 'sl-SI', 'Esloveno'], ['lt', 'lt-LT', 'Lituano'], ['lv', 'lv-LV', 'Letao'], ['et', 'et-EE', 'Estoniano'], ['fa', 'fa-IR', 'Persa'], ['ur', 'ur-PK', 'Urdu'], ['bn', 'bn-BD', 'Bengali'], ['ta', 'ta-IN', 'Tamil'], ['te', 'te-IN', 'Telugu'], ['sw', 'sw-KE', 'Sua\u00edli'], ['fil', 'fil-PH', 'Filipino'], ['ca', 'ca-ES', 'Catalao'], ['eu', 'eu-ES', 'Basco'], ['gl', 'gl-ES', 'Galego'], ['ga', 'ga-IE', 'Irlandes'], ['is', 'is-IS', 'Islandes'], ['mt', 'mt-MT', 'Maltes'], ['sq', 'sq-AL', 'Albanes'], ['mk', 'mk-MK', 'Macedonio'], ['az', 'az-AZ', 'Azerbaijano'], ['ka', 'ka-GE', 'Georgiano'], ['hy', 'hy-AM', 'Armenio'], ['kk', 'kk-KZ', 'Cazaque'], ['uz', 'uz-UZ', 'Uzbeque'], ['ne', 'ne-NP', 'Nepales'], ['si', 'si-LK', 'Cingales'], ['km', 'km-KH', 'Khmer'], ['lo', 'lo-LA', 'Laosiano'], ['my', 'my-MM', 'Birmanes'], ['am', 'am-ET', 'Amarico'], ['ha', 'ha-NG', 'Hauca'], ['yo', 'yo-NG', 'Ioruba'], ['ig', 'ig-NG', 'Igbo'], ['zu', 'zu-ZA', 'Zulu'], ['af', 'af-ZA', 'Africander'], ['lb', 'lb-LU', 'Luxemburgues'], ['cy', 'cy-GB', 'Gales'], ['la', 'la', 'Latim'], ['eo', 'eo', 'Esperanto']];\n"
        + " var cfg={de:'pt',para:'en',auto:false};\n"
        + " try{var salvo=JSON.parse(localStorage.getItem('korvil-tradutor')||'null');"
        + "if(salvo)cfg=salvo;}catch(e){}\n"
        + " function localeDe(c){for(var i=0;i<IDIOMAS.length;i++)"
        + "if(IDIOMAS[i][0]===c)return IDIOMAS[i][1]; return c;}\n"
        + " function salvar(){try{localStorage.setItem('korvil-tradutor',"
        + "JSON.stringify(cfg));}catch(e){}\n"
        + "  if(ponte&&ponte.definirTradutorAuto)"
        + "ponte.definirTradutorAuto(cfg.de,cfg.para,!!cfg.auto);}\n"
        + " var btn=document.createElement('button'); btn.id='kaiTradutor';"
        + " btn.type='button'; btn.className='kai-ico';"
        + " btn.textContent='\\uD83C\\uDF10';"
        + " btn.title='Tradutor: idioma que eu falo e idioma destino';"
        + " btn.setAttribute('aria-label','Tradutor todos os idiomas');\n"
        + " form.insertBefore(btn,form.firstChild);\n"
        + " var painel=document.createElement('div'); painel.id='korvilTradutorPainel';\n"
        + " painel.style.cssText='display:none;flex-direction:column;gap:6px;"
        + "padding:8px;border:1px solid #22c8f2;border-radius:12px;"
        + "background:#0a1626;color:#fff;font-size:13px;margin:6px';\n"
        + " function rotulo(t){var d=document.createElement('div');"
        + "d.textContent=t; d.style.color='#00E5FF'; return d;}\n"
        + " function seletor(valor){var s=document.createElement('select');"
        + "s.style.cssText='width:100%;padding:8px;border-radius:8px;"
        + "background:#050b14;color:#fff;border:1px solid #762ED0';"
        + "IDIOMAS.forEach(function(i){var o=document.createElement('option');"
        + "o.value=i[0]; o.textContent=i[2]+' ('+i[0]+')';"
        + "if(i[0]===valor)o.selected=true; s.appendChild(o);}); return s;}\n"
        + " var selDe=seletor(cfg.de), selPara=seletor(cfg.para);\n"
        + " painel.appendChild(rotulo('Idioma que eu falo/digito'));"
        + " painel.appendChild(selDe);\n"
        + " painel.appendChild(rotulo('Idioma destino (texto + voz)'));"
        + " painel.appendChild(selPara);\n"
        + " var linhaAuto=document.createElement('label');\n"
        + " var chkAuto=document.createElement('input'); chkAuto.type='checkbox';"
        + " chkAuto.checked=!!cfg.auto;\n"
        + " linhaAuto.appendChild(chkAuto);"
        + " linhaAuto.appendChild(document.createTextNode("
        + "' Traduzir respostas do Kai (texto + voz no destino)'));\n"
        + " painel.appendChild(linhaAuto);\n"
        + " function botaoPainel(t){var b=document.createElement('button');"
        + "b.type='button'; b.textContent=t;"
        + "b.style.cssText='border:1px solid #22c8f2;background:#2a0a5e;"
        + "color:#fff;border-radius:999px;padding:8px 12px;font-size:13px';"
        + "return b;}\n"
        + " var bTraduzir=botaoPainel('Traduzir texto do campo');\n"
        + " var bFalar=botaoPainel('\\uD83C\\uDFA4 Falar no meu idioma');\n"
        + " var bTela=botaoPainel('Abrir tela V95 (ponte, K-ONVERTOR, lixeira)');\n"
        + " painel.appendChild(bTraduzir); painel.appendChild(bFalar);"
        + " painel.appendChild(bTela);\n"
        + " form.parentNode.insertBefore(painel,form);\n"
        + " btn.addEventListener('click',function(){"
        + "painel.style.display=painel.style.display==='none'?'flex':'none';});\n"
        + " function atualizarCfg(){cfg.de=selDe.value; cfg.para=selPara.value;"
        + "cfg.auto=chkAuto.checked; salvar();}\n"
        + " selDe.addEventListener('change',atualizarCfg);\n"
        + " selPara.addEventListener('change',atualizarCfg);\n"
        + " chkAuto.addEventListener('change',atualizarCfg);\n"
        + " var pendentes={}, seq=0;\n"
        + " window.__korvilTraducao=function(id,texto,erro){"
        + "var cb=pendentes[id]; delete pendentes[id]; if(cb)cb(texto,erro);};\n"
        + " function traduzir(texto,de,para,cb){"
        + "if(!ponte||!ponte.traduzirV95){cb(null,'Tradutor nativo so no app KORVIL.');return;}"
        + "var id='t'+(++seq); pendentes[id]=cb;"
        + "ponte.traduzirV95(texto,de,para,id);}\n"
        + " function msg(texto,quem){var msgs=document.getElementById('kaiMsgs');"
        + "if(!msgs)return null; var d=document.createElement('div');"
        + "d.className='kai-msg '+quem; d.textContent=texto;"
        + "msgs.appendChild(d); msgs.scrollTop=1e9; return d;}\n"
        + " function traduzirECantar(texto){atualizarCfg();"
        + "if(!texto||!texto.trim()){msg('Digita ou fala algo pra traduzir, Criador.','kai');return;}"
        + "msg(texto,'me'); var espera=msg('\\u2026 traduzindo','kai');"
        + "traduzir(texto,cfg.de,cfg.para,function(t,erro){"
        + "if(erro||!t){espera.textContent='\\u26A0\\uFE0F '+(erro||'Nao consegui traduzir agora.');return;}"
        + "espera.textContent=t; espera.dataset.traduzido='1';"
        + "if(ponte&&ponte.falarTextoIdioma)"
        + "ponte.falarTextoIdioma(t,localeDe(cfg.para));});}\n"
        + " bTraduzir.addEventListener('click',function(){"
        + "var input=document.getElementById('kaiInput');"
        + "traduzirECantar(input?input.value:''); if(input)input.value='';});\n"
        + " bFalar.addEventListener('click',function(){atualizarCfg();"
        + "if(ponte&&ponte.falarIdiomaEntrada)"
        + "ponte.falarIdiomaEntrada(localeDe(cfg.de));"
        + "else msg('Microfone do tradutor so no app KORVIL.','kai');});\n"
        + " bTela.addEventListener('click',function(){"
        + "if(ponte&&ponte.abrirV95)ponte.abrirV95();});\n"
        + " window.__korvilFalaTradutor=function(texto){"
        + "var input=document.getElementById('kaiInput');"
        + "if(input)input.value=texto; traduzirECantar(texto);"
        + "if(input)input.value='';};\n"
        + " var msgs=document.getElementById('kaiMsgs');\n"
        + " if(msgs){new MutationObserver(function(muts){"
        + "if(!cfg.auto||cfg.para==='pt')return;"
        + "muts.forEach(function(m){var alvo=m.target;"
        + "if(alvo&&alvo.classList&&alvo.classList.contains('kai-msg')"
        + "&&alvo.classList.contains('kai')&&!alvo.dataset.traduzido){"
        + "var txt=alvo.textContent.trim();"
        + "if(txt&&txt!=='\\u2026'&&txt.indexOf('traduzindo')<0"
        + "&&alvo.dataset.traduzindo!==txt){alvo.dataset.traduzindo=txt;"
        + "traduzir(txt,'pt',cfg.para,function(t,erro){"
        + "if(t&&!erro){var d=msg(t,'kai'); if(d)d.dataset.traduzido='1';}});"
        + "}}});}).observe(msgs,{childList:true,characterData:true,subtree:true});}\n"
        + " salvar();\n"
        + "})();\n";
}
