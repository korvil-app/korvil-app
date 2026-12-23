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
        t.setContentDescription("Kai flutuante");
        return t;
    }

    static GradientDrawable painel(Context c) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#12002e"), PRETO});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1.5f), CIANO);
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
        g.setColor(Color.parseColor("#2a0a5e"));
        g.setCornerRadius(dp(c, 10));
        g.setStroke(dp(c, 1), ROXO);
        b.setBackground(g);
        return b;
    }

    static final String JS_CHAT = "\n(function(){\n var form=document.getElementById('kaiForm'); if(!form||document.getElementById('kaiMais'))return;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var mais=document.createElement('button'); mais.id='kaiMais'; mais.type='button';\n mais.className='kai-ico'; mais.textContent='+'; mais.title='Anexar arquivo';\n mais.setAttribute('aria-label','Anexar qualquer arquivo');\n form.insertBefore(mais,form.firstChild);\n var menu=document.createElement('div'); menu.id='korvilAnexoMenu';\n menu.style.cssText='display:none;gap:6px;flex-wrap:wrap;padding:8px';\n [['galeria','\\uD83D\\uDDBC Galeria'],['arquivos','\\uD83D\\uDCC1 Arquivos e pastas'],\n  ['video','\\uD83C\\uDFA5 V\\u00EDdeo'],['audio','\\uD83C\\uDFA7 \\u00C1udio'],\n  ['camera','\\uD83D\\uDCF7 C\\u00E2mera']].forEach(function(op){\n   var b=document.createElement('button'); b.type='button'; b.textContent=op[1];\n   b.style.cssText='border:1px solid #22c8f2;background:#0a1626;color:#fff;'\n     +'border-radius:999px;padding:7px 12px;font-size:13px';\n   b.addEventListener('click',function(){\n     menu.style.display='none';\n     if(ponte&&ponte.anexar)ponte.anexar(op[0]);\n   });\n   menu.appendChild(b);\n });\n form.parentNode.insertBefore(menu,form);\n mais.addEventListener('click',function(){\n   menu.style.display=menu.style.display==='none'?'flex':'none';\n });\n window.__korvilAnexo=function(nome,tipo,conteudo){\n   window.__anexo={nome:nome,tipo:tipo,conteudo:conteudo};\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var d=document.createElement('div'); d.className='kai-msg me';\n   d.textContent='\\uD83D\\uDCCE '+nome;\n   if(tipo.indexOf('image/')===0){\n     var img=document.createElement('img'); img.src=conteudo;\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img);\n   }\n   msgs.appendChild(d); msgs.scrollTop=1e9;\n   var input=document.getElementById('kaiInput');\n   if(input&&!input.value)input.value='Olha esse arquivo que eu anexei.';\n };\n form.addEventListener('submit',function(e){\n   if(!window.__anexo)return;\n   var anexo=window.__anexo; window.__anexo=null;\n   if(anexo.tipo.indexOf('image/')===0){\n     window.__telaAtual=anexo.conteudo;\n     setTimeout(function(){ window.__telaAtual=null; },4000);\n     return;\n   }\n   if(anexo.tipo.indexOf('text/')===0||/\\.(txt|md|html|js|css|json|csv)$/i.test(anexo.nome)){\n     var input=document.getElementById('kaiInput');\n     input.value=input.value+'\\n\\nArquivo '+anexo.nome+':\\n'\n       +String(anexo.conteudo).slice(0,12000);\n   }\n },true);\n})();\n"+ "\n(function(){\n if(window.__korvilChat)return; window.__korvilChat=1;\n var ponte=window.KorvilApp||window.KorvilTelinha;\n var form=document.getElementById('kaiForm'); if(!form)return;\n function botao(id,rotulo,titulo){\n   var b=document.createElement('button'); b.id=id; b.type='button';\n   b.className='kai-ico'; b.textContent=rotulo; b.title=titulo;\n   b.setAttribute('aria-label',titulo); return b;\n }\n var olho=botao('kaiOlho','\\uD83D\\uDC41','Kai ver minha tela ao vivo');\n var live=botao('kaiLive','\\u224B','Conversar com o Kai por voz, tipo live');\n form.insertBefore(live,form.firstChild);\n form.insertBefore(olho,form.firstChild);\n olho.addEventListener('click',function(){ if(ponte&&ponte.verTela)ponte.verTela(); });\n live.addEventListener('click',function(){ if(ponte&&ponte.conversaLive)ponte.conversaLive(); });\n var mic=document.getElementById('kaiMic');\n if(mic)mic.addEventListener('click',function(e){\n   if(ponte&&ponte.falar){ e.stopImmediatePropagation(); ponte.falar(); }\n },true);\n window.__korvilFrame=function(src){\n   window.__telaAtual=src;\n   var msgs=document.getElementById('kaiMsgs'); if(!msgs)return;\n   var img=document.getElementById('korvilTelaImg');\n   if(!img){\n     var d=document.createElement('div'); d.className='kai-msg kai';\n     d.innerHTML='Estou vendo tua tela ao vivo. Pergunta que eu respondo olhando ela.<br>';\n     img=document.createElement('img'); img.id='korvilTelaImg';\n     img.style.cssText='width:100%;border-radius:10px;margin-top:6px';\n     d.appendChild(img); msgs.appendChild(d);\n   }\n   img.src=src; msgs.scrollTop=1e9;\n };\n window.__korvilTelaParou=function(){\n   window.__telaAtual=null;\n   var img=document.getElementById('korvilTelaImg');\n   if(img&&img.parentNode)img.parentNode.remove();\n };\n function msg(texto,quem){\n   var msgs=document.getElementById('kaiMsgs');\n   var d=document.createElement('div'); d.className='kai-msg '+quem;\n   d.textContent=texto; msgs.appendChild(d); msgs.scrollTop=1e9; return d;\n }\n form.addEventListener('submit',function(e){\n   if(!window.__telaAtual)return;\n   var input=document.getElementById('kaiInput');\n   var texto=input.value.trim(); if(!texto)return;\n   e.preventDefault(); e.stopImmediatePropagation();\n   input.value=''; msg(texto,'me');\n   var espera=msg('\\u2026 olhando tua tela','kai');\n   var cfg=null;\n   try{ cfg=JSON.parse(localStorage.getItem('korvil-kai-api')||'null'); }catch(err){}\n   var apis=cfg&&cfg.apis?cfg.apis:{};\n   var ordem=['gemini','openai'];\n   var escolhida=null;\n   for(var i=0;i<ordem.length;i++){ var a=apis[ordem[i]];\n     if(a&&a.on&&a.key&&a.endpoint){ escolhida=a; break; } }\n   if(!escolhida){\n     espera.textContent='Estou vendo tua tela, mas pra responder olhando ela liga a API do Gemini ou da OpenAI na engrenagem e cola a chave.';\n     return;\n   }\n   fetch(escolhida.endpoint,{method:'POST',\n     headers:{'Content-Type':'application/json','Authorization':'Bearer '+escolhida.key},\n     body:JSON.stringify({model:escolhida.model,messages:[\n       {role:'system',content:'Voce e o Kai, K-A.I do KORVIL. Responda em portugues brasileiro, direto e curto, olhando a tela do Sistema.'},\n       {role:'user',content:[{type:'text',text:texto},\n         {type:'image_url',image_url:{url:window.__telaAtual}}]}]})})\n   .then(function(r){return r.json();})\n   .then(function(j){\n     var resp=j&&j.choices&&j.choices[0]&&j.choices[0].message&&j.choices[0].message.content;\n     espera.textContent=resp||'Nao consegui responder olhando a tela agora.';\n     if(resp&&ponte&&ponte.falarTexto)ponte.falarTexto(resp);\n   }).catch(function(){ espera.textContent='Nao consegui responder olhando a tela agora.'; });\n },true);\n var msgs=document.getElementById('kaiMsgs');\n if(msgs&&ponte&&ponte.falarTexto){\n   new MutationObserver(function(muts){\n     muts.forEach(function(m){\n       var alvo=m.target;\n       if(alvo&&alvo.classList&&alvo.classList.contains('kai-msg')\n          &&alvo.classList.contains('kai')){\n         var txt=alvo.textContent.trim();\n         if(txt&&txt!=='\\u2026'&&txt.indexOf('olhando tua tela')<0\n            &&alvo.dataset.falado!==txt){\n           alvo.dataset.falado=txt; ponte.falarTexto(txt);\n         }\n       }\n     });\n   }).observe(msgs,{childList:true,characterData:true,subtree:true});\n }\n})();\n";
}
