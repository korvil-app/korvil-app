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
    static ImageView bolha(Context c) {
        ImageView t = new ImageView(c);
        t.setImageResource(R.drawable.kai);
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
        t.setContentDescription("K-A.I flutuante");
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

    static final String JS_CHAT = JS_CONFIRMACAO + "\n(function(){\n var form=document.getElementById('kaiForm'); if(!form||document.getElementById('kaiMais'))return;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var mais=document.createElement('button'); mais.id='kaiMais'; mais.type='button';\n mais.className='kai-ico'; mais.textContent='+'; mais.title='Anexar arquivo';\n mais.setAttribute('aria-label','Anexar qualquer arquivo');\n form.insertBefore(mais,form.firstChild);\n var menu=document.createElement('div'); menu.id='korvilAnexoMenu';\n menu.style.cssText='display:none;gap:6px;flex-wrap:wrap;padding:8px';\n [['galeria','\\uD83D\\uDDBC Galeria'],['arquivos','\\uD83D\\uDCC1 Arquivos e pastas'],\n  ['video','\\uD83C\\uDFA5 V\\u00EDdeo'],['audio','\\uD83C\\uDFA7 \\u00C1udio'],\n  ['camera','\\uD83D\\uDCF7 C\\u00E2mera']].forEach(function(op){\n   var b=document.createElement('button'); b.type='button'; b.textContent=op[1];\n   b.style.cssText='border:1px solid #22c8f2;background:#0a1626;color:#fff;'\n     +'border-radius:999px;padding:7px 12px;font-size:13px';\n   b.addEventListener('click',function(){\n     menu.style.display='none';\n     if(ponte&&ponte.anexar)ponte.anexar(op[0]);\n   });\n   menu.appendChild(b);\n });\n form.parentNode.insertBefore(menu,form);\n mais.addEventListener('click',function(){\n   menu.style.display=menu.style.display==='none'?'flex':'none';\n });\n window.__korvilAnexo=function(nome,tipo,conteudo){\n   window.__anexo={nome:nome,tipo:tipo,conteudo:conteudo};\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var d=document.createElement('div'); d.className='kai-msg me';\n   d.textContent='\\uD83D\\uDCCE '+nome;\n   if(tipo.indexOf('image/')===0){\n     var img=document.createElement('img'); img.src=conteudo;\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img);\n   }\n   msgs.appendChild(d); msgs.scrollTop=1e9;\n   var input=document.getElementById('kaiInput');\n   if(input&&!input.value)input.value='Olha esse arquivo que eu anexei.';\n };\n form.addEventListener('submit',function(e){\n   if(!window.__anexo)return;\n   var anexo=window.__anexo; window.__anexo=null;\n   if(anexo.tipo.indexOf('image/')===0){\n     window.__telaAtual=anexo.conteudo;\n     setTimeout(function(){ window.__telaAtual=null; },4000);\n     return;\n   }\n   if(anexo.tipo.indexOf('text/')===0||/\\.(txt|md|html|js|css|json|csv)$/i.test(anexo.nome)){\n     var input=document.getElementById('kaiInput');\n     input.value=input.value+'\\n\\nArquivo '+anexo.nome+':\\n'\n       +String(anexo.conteudo).slice(0,12000);\n   }\n },true);\n})();\n"+ "\n(function(){\n if(window.__korvilChat)return; window.__korvilChat=1;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var form=document.getElementById('kaiForm'); if(!form)return;\n function botao(id,rotulo,titulo){\n   var b=document.createElement('button'); b.id=id; b.type='button';\n   b.className='kai-ico'; b.textContent=rotulo; b.title=titulo;\n   b.setAttribute('aria-label',titulo); return b;\n }\n var olho=botao('kaiOlho','\\uD83D\\uDC41','Kai ver minha tela ao vivo');\n var live=botao('kaiLive','\\u224B','Conversar com o Kai por voz, tipo live');\n form.insertBefore(live,form.firstChild);\n form.insertBefore(olho,form.firstChild);\n olho.addEventListener('click',function(){ if(ponte&&ponte.verTela)ponte.verTela(); });\n live.addEventListener('click',function(){ if(ponte&&ponte.conversaLive)ponte.conversaLive(); });\n var mic=document.getElementById('kaiMic');\n if(mic)mic.addEventListener('click',function(e){\n   if(ponte&&ponte.falar){ e.stopImmediatePropagation(); ponte.falar(); }\n },true);\n window.__korvilFrame=function(src){\n   window.__telaAtual=src;\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var img=document.getElementById('korvilTelaImg');\n   if(!img){\n     var d=document.createElement('div'); d.className='kai-msg kai';\n     d.innerHTML='Estou vendo tua tela ao vivo. Pergunta que eu respondo olhando ela.<br>';\n     img=document.createElement('img'); img.id='korvilTelaImg';\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img); msgs.appendChild(d);\n   }\n   img.src=src; msgs.scrollTop=1e9;\n };\n window.__korvilTelaParou=function(){\n   window.__telaAtual=null;\n   var img=document.getElementById('korvilTelaImg');\n   if(img&&img.parentNode)img.parentNode.remove();\n };\n function msg(texto,quem){\n   var msgs=document.getElementById('kaiMsgs');\n   var d=document.createElement('div'); d.className='kai-msg '+quem;\n   d.textContent=texto; msgs.appendChild(d); msgs.scrollTop=1e9; return d;\n }\n form.addEventListener('submit',function(e){\n   if(!window.__telaAtual)return;\n   var input=document.getElementById('kaiInput');\n   var texto=input.value.trim(); if(!texto)return;\n   e.preventDefault(); e.stopImmediatePropagation();\n   input.value=''; msg(texto,'me');\n   var espera=msg('\\u2026 olhando tua tela','kai');\n   var cfg=null;\n   try{ cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null'); }catch(err){}\n   var apis=cfg&&cfg.apis?cfg.apis:{};\n   var ordem=['gemini','openai'];\n   var escolhida=null;\n   for(var i=0;i<ordem.length;i++){ var a=apis[ordem[i]];\n     if(a&&a.on&&a.key&&a.endpoint){ escolhida=a; break; } }\n   if(!escolhida){\n     espera.textContent='Estou vendo tua tela, mas pra responder olhando ela liga a API do Gemini ou da OpenAI na engrenagem e cola a chave.';\n     return;\n   }\n   fetch(escolhida.endpoint,{method:'POST',\n     headers:{'Content-Type':'application/json','Authorization':'Bearer '+escolhida.key},\n     body:JSON.stringify({model:escolhida.model,messages:[\n       {role:'system',content:'Voce e o Kai, K-A.I do KORVIL. Responda em portugues brasileiro, direto e curto, olhando a tela do Sistema.'},\n       {role:'user',content:[{type:'text',text:texto},\n         {type:'image_url',image_url:{url:window.__telaAtual}}]}]})})\n   .then(function(r){return r.json();})\n   .then(function(j){\n     var resp=j&&j.choices&&j.choices[0]&&j.choices[0].message&&j.choices[0].message.content;\n     espera.textContent=resp||'Nao consegui responder olhando a tela agora.';\n     if(resp&&ponte&&ponte.falarTexto)ponte.falarTexto(resp);\n   }).catch(function(){ espera.textContent='Nao consegui responder olhando a tela agora.'; });\n },true);\n var msgs=document.getElementById('kaiMsgs');\n if(msgs&&ponte&&ponte.falarTexto){\n   new MutationObserver(function(muts){\n     muts.forEach(function(m){\n       var alvo=m.target;\n       if(alvo&&alvo.classList&&alvo.classList.contains('kai-msg')\n          &&alvo.classList.contains('kai')){\n         var txt=alvo.textContent.trim();\n         if(txt&&txt!=='\\u2026'&&txt.indexOf('olhando tua tela')<0\n            &&alvo.dataset.falado!==txt){\n           alvo.dataset.falado=txt; ponte.falarTexto(txt);\n         }\n       }\n     });\n   }).observe(msgs,{childList:true,characterData:true,subtree:true});\n }\n})();\n"
+ "\n(function(){\n if(window.__korvilChaves)return; window.__korvilChaves=1;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var aguardando=false, colado=null;\n var NOMES={GROQ:'groq',GROQAPIKEY:'groq',OPENAI:'openai',OPENAIAPIKEY:'openai',\n  GEMINI:'gemini',GEMINIAPIKEY:'gemini',GOOGLEAI:'gemini',GOOGLEAPIKEY:'gemini',\n  CLOUDFLARE:'custom',PERSONALIZADA:'custom',CUSTOM:'custom',\n  CLOUDFLAREPERSONALIZADA:'custom',WORKER:'custom',CLOUDFLAREAPIKEY:'custom'};\n var ROTULO={groq:'Groq',openai:'OpenAI',gemini:'Gemini',custom:'Cloudflare / Personalizada'};\n var ORDEM=['groq','openai','gemini','custom'];\n function norm(s){return String(s).toUpperCase().replace(/[^A-Z0-9]/g,'');}\n function analisar(texto){\n  if(!texto||String(texto).indexOf('=')<0)return null;\n  var achados={apis:{}};\n  var re=/([A-Za-z][A-Za-z0-9_-]*(?:[ \\/_-]+[A-Za-z0-9_-]+)*)\\s*=\\s*(\\S+)/g;\n  var m, algum=false;\n  while((m=re.exec(String(texto)))!==null){\n   var nome=norm(m[1]);\n   var valor=m[2].replace(/[,;]+$/,'');\n   if(!valor)continue;\n   if(NOMES[nome]){ achados.apis[NOMES[nome]]=valor; algum=true; }\n   else if(nome==='ACCESSTOKEN'){ if(!achados.apis.custom){achados.apis.custom=valor; algum=true;} }\n   else if(nome==='CLOUDFLAREENDPOINT'||nome==='CUSTOMENDPOINT'||nome==='ENDPOINT'||nome==='URLAPI'){\n     achados.endpoint=valor; algum=true; }\n   else if(nome==='MODELO'||nome==='MODEL'||nome==='CUSTOMMODEL'||nome==='CLOUDFLAREMODEL'){\n     achados.model=valor; algum=true; }\n  }\n  return algum?achados:null;\n }\n function msgKai(html){\n  var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n  var d=document.createElement('div'); d.className='kai-msg kai';\n  d.innerHTML=html; msgs.appendChild(d); msgs.scrollTop=1e9;\n }\n function msgEu(texto){\n  var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n  var d=document.createElement('div'); d.className='kai-msg me';\n  d.textContent=texto; msgs.appendChild(d); msgs.scrollTop=1e9;\n }\n function salvar(achados){\n  if(window.__korvilSalvarChaves){ window.__korvilSalvarChaves(achados); return; }\n  var cards=document.querySelectorAll('#kaiApiList .kai-api-card');\n  var mexeu=false;\n  ORDEM.forEach(function(id,i){\n   var card=cards[i]; if(!card)return;\n   if(achados.apis[id]){\n    var inp=card.querySelector('input[data-f=\"key\"]');\n    if(inp){ inp.value=achados.apis[id];\n      inp.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; }\n   }\n   if(id==='custom'){\n    if(achados.endpoint){ var e=card.querySelector('input[data-f=\"endpoint\"]');\n      if(e){ e.value=achados.endpoint; e.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; } }\n    if(achados.model){ var mo=card.querySelector('input[data-f=\"model\"]');\n      if(mo){ mo.value=achados.model; mo.dispatchEvent(new Event('input',{bubbles:true})); mexeu=true; } }\n   }\n  });\n  if(!mexeu){\n   try{\n    var cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null')||{active:true,apis:{}};\n    cfg.apis=cfg.apis||{}; cfg.active=true;\n    ORDEM.forEach(function(id){\n     cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n     if(achados.apis[id]){ cfg.apis[id].key=achados.apis[id]; cfg.apis[id].on=true; }\n    });\n    if(achados.endpoint)cfg.apis.custom.endpoint=achados.endpoint;\n    if(achados.model)cfg.apis.custom.model=achados.model;\n    localStorage.setItem('korvil-kai-api',JSON.stringify(cfg));\n   }catch(err){}\n  }\n  var todas=document.getElementById('kaiAllOn');\n  if(todas&&todas.getAttribute('aria-checked')!=='true')todas.click();\n }\n function pedirChaves(){\n  if(aguardando)return; aguardando=true;\n  msgKai('Envie todas as chaves de uma vez aqui no chat, Criador, uma por linha assim:<br>'\n   +'GROQ = sua chave<br>OPENAI = sua chave<br>GEMINI = sua chave<br>'\n   +'CLOUDFLARE = sua chave<br>'\n   +'Cola tudo, aperta enviar uma vez só, e eu salvo aqui no aparelho, só pra mim. '\n   +'Elas não aparecem na conversa.');\n  var input=document.getElementById('kaiInput'); if(input)input.focus();\n }\n var chaveBtn=document.getElementById('kaiApiSwitch');\n if(chaveBtn)chaveBtn.addEventListener('click',function(){\n  setTimeout(function(){\n   if(chaveBtn.getAttribute('aria-checked')==='true')pedirChaves();\n  },60);\n });\n document.addEventListener('paste',function(e){\n  var alvo=e.target;\n  if(!alvo||alvo.id!=='kaiInput')return;\n  var texto=(e.clipboardData||window.clipboardData||{}).getData\n    ? (e.clipboardData||window.clipboardData).getData('text') : '';\n  if(texto&&(analisar(texto)||(aguardando&&texto.indexOf('=')>=0))){\n   e.preventDefault(); e.stopPropagation();\n   colado=texto;\n   alvo.value='\\uD83D\\uDD11 Chaves coladas \\u2014 aperta enviar';\n  }\n },true);\n document.addEventListener('submit',function(e){\n  var form=e.target;\n  if(!form||form.id!=='kaiForm')return;\n  var input=document.getElementById('kaiInput');\n  var texto=colado||(input?input.value:'');\n  var achados=analisar(texto);\n  var baixa=String(texto).toLowerCase();\n  var flash=/(liga|acende|ativar?)\\b[^.]*\\b(flash|lanterna)\\b/.test(baixa)?true\n    :/(desliga|apaga|desativar?)\\b[^.]*\\b(flash|lanterna)\\b/.test(baixa)?false:null;\n  if(flash!==null&&!achados){\n   e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n   if(input)input.value=''; colado=null;\n   msgEu(texto.trim());\n   if(ponte&&ponte.flash){ ponte.flash(flash);\n     msgKai(flash?'Flash ligado, Criador.':'Flash desligado, Criador.'); }\n   else msgKai('O flash eu ligo pelo app KORVIL no celular, Criador.');\n   return;\n  }\n  if(!colado&&!aguardando&&!achados)return;\n  if(!achados&&!aguardando&&!colado)return;\n  e.preventDefault(); e.stopPropagation(); e.stopImmediatePropagation();\n  if(input)input.value=''; colado=null;\n  if(!achados){\n   window.__korvilConfirmarChaves('⚠️ Não reconheci as chaves','Cola uma por linha assim: GROQ = sua chave, OPENAI = sua chave, GEMINI = sua chave. Nada foi salvo nem enviado.',false);\n   return;\n  }\n  aguardando=false;\n  salvar(achados);\n  var nomes=ORDEM.filter(function(id){return achados.apis[id];})\n    .map(function(id){return ROTULO[id];});\n  if(achados.endpoint||achados.model)nomes.push('endereço/modelo da Cloudflare');\n  window.__korvilConfirmarChaves('✅ Chaves salvas e ativas!','Ativadas juntas neste aparelho: '+nomes.join(', ')+'. Valores não mostrados.',true);\n },true);\n})();\n\n" + "\n(function(){\n if(window.__korvilPonteAuto)return; window.__korvilPonteAuto=1;\n var form=document.getElementById('kaiForm'); if(!form)return;\n form.addEventListener('submit',function(){\n  var input=document.getElementById('kaiInput');\n  var ponte=window.KorvilApp||window.KorvilTelinha;\n  if(input&&input.value&&ponte&&ponte.sincronizarPonte)ponte.sincronizarPonte(input.value);\n },true);\n})();\n";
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
        + " var ORDEM=['groq','openai','gemini','custom'];\n"
        + " var ROTULO={groq:'Groq',openai:'OpenAI',gemini:'Gemini',custom:'Cloudflare / Personalizada'};\n"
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
        + " var ROTULO={groq:'Groq',openai:'OpenAI',gemini:'Gemini',custom:'Cloudflare / Personalizada'};\n"
        + " var ORDEM=['groq','openai','gemini','custom'];\n"
        + " function norm(x){return String(x).toUpperCase().replace(/[^A-Z0-9]/g,'');}\n"
        + " function analisar(texto){\n"
        + "  var ach={apis:{}}; var algum=false; if(!texto)return null;\n"
        + "  var re=/([A-Za-z][A-Za-z0-9_-]*(?:[ \\/_-]+[A-Za-z0-9_-]+)*)\\s*(?:=|:|-|\\|)\\s*([^\\s,;]+)/g; var m;\n"
        + "  try{var obj=JSON.parse(texto); if(obj)Object.keys(obj).forEach(function(k){\n"
        + "   if(typeof obj[k]==='string'&&obj[k].length>=8){var n=norm(k);\n"
        + "    if(NOMES[n]){ach.apis[NOMES[n]]=obj[k]; algum=true;}}});}catch(e){}\n"
        + "  while((m=re.exec(String(texto)))!==null){\n"
        + "   var nome=norm(m[1]); var valor=m[2].replace(/[,;]+$/,''); if(!valor)continue;\n"
        + "   if(NOMES[nome]){ach.apis[NOMES[nome]]=valor; algum=true;}\n"
        + "   else if(nome==='CLOUDFLAREENDPOINT'||nome==='CUSTOMENDPOINT'||nome==='ENDPOINT'||nome==='URLAPI'){ach.endpoint=valor; algum=true;}\n"
        + "   else if(nome==='MODELO'||nome==='MODEL'||nome==='CUSTOMMODEL'||nome==='CLOUDFLAREMODEL'){ach.model=valor; algum=true;}\n"
        + "  }\n"
        + "  String(texto).split(/\\s+/).forEach(function(tok){\n"
        + "   tok=tok.replace(/[,;]+$/,'');\n"
        + "   if(/^gsk_[A-Za-z0-9_-]{10,}$/.test(tok)){ach.apis.groq=tok; algum=true;}\n"
        + "   else if(/^sk-[A-Za-z0-9_-]{10,}$/.test(tok)){ach.apis.openai=tok; algum=true;}\n"
        + "   else if(/^AIza[A-Za-z0-9_-]{10,}$/.test(tok)){ach.apis.gemini=tok; algum=true;}   else if(/^xai-[A-Za-z0-9_-]{10,}$/.test(tok)){ach.apis.xai=tok; algum=true;}   else if(/^sk-ant-[A-Za-z0-9_-]{10,}$/.test(tok)){ach.apis.anthropic=tok; algum=true;}\n"
        + "  });\n"
        + "  return algum?ach:null;\n"
        + " }\n"
        + " function msgKai(t){var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;"
        + "var d=document.createElement('div'); d.className='kai-msg kai'; d.textContent=t;"
        + "msgs.appendChild(d); msgs.scrollTop=1e9;}\n"
        + " function salvarAtivar(ach){\n"
        + "  var cfg=null; try{cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null');}catch(e){}\n"
        + "  cfg=cfg||{active:true,apis:{}}; cfg.active=true; cfg.apis=cfg.apis||{};\n"
        + "  ORDEM.forEach(function(id){cfg.apis[id]=cfg.apis[id]||{on:false,key:'',endpoint:'',model:''};\n"
        + "   if(ach.apis[id])cfg.apis[id].key=ach.apis[id];\n"
        + "   if(cfg.apis[id].key)cfg.apis[id].on=true;});\n"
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
        + "  return ORDEM.filter(function(id){return cfg.apis[id]&&cfg.apis[id].key;})"
        + ".map(function(id){return ROTULO[id];});\n"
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
        + "\\u2699\\uFE0F Todas as chaves de uma vez</div>'\n"
        + "   +'<p style=\"color:#C0C8D4;font-size:14px\">Cola tudo aqui, Criador: com nomes "
        + "(GROQ = ..., OPENAI = ..., GEMINI = ..., CLOUDFLARE = ...) ou as chaves soltas. "
        + "Salvo cifrado s\\u00F3 neste aparelho e ativo todas juntas. "
        + "Elas n\\u00E3o aparecem na conversa.</p>';\n"
        + "  var area=document.createElement('textarea'); area.id='korvilChavesTexto';\n"
        + "  area.rows=10; area.placeholder='GROQ = sua chave\\nOPENAI = sua chave\\n"
        + "GEMINI = sua chave\\nCLOUDFLARE = sua chave\\n\\nou cola as chaves soltas, uma por linha';\n"
        + "  area.style.cssText='width:100%;box-sizing:border-box;min-height:220px;padding:12px;"
        + "border-radius:12px;border:1px solid #762ED0;background:#0a1626;color:#fff;font-size:15px';\n"
        + "  var status=document.createElement('div');\n"
        + "  status.style.cssText='margin:10px 0;padding:12px;border:2px solid #00E5FF;border-radius:12px;color:#00f5ff;font-size:15px;font-weight:bold;white-space:pre-line';\n"
        + "  (function(){var cfg=null; try{cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null');}catch(e){}\n"
        + "   try{if(ponte&&ponte.chavesSalvas){var sv=ponte.chavesSalvas(); if(sv)cfg=JSON.parse(sv);}}catch(e){}\n"
        + "   var at=[],ina=[]; ORDEM.forEach(function(id){\n"
        + "    if(cfg&&cfg.apis&&cfg.apis[id]&&cfg.apis[id].key)at.push(ROTULO[id]); else ina.push(ROTULO[id]);});\n"
        + "   status.textContent='\\u2705 Ativas: '+(at.join(', ')||'nenhuma')+'\\n\\u25CB Inativas: '+ina.join(', ');})();\n"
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
}
