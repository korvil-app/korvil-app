package br.com.korvil.kl.telinha;

/**
 * Kai offline: pagina local quando o index nao carrega sem internet.
 * Guarda o que ele escrever no aparelho (localStorage) para a fila
 * sincronizar quando a internet voltar; nada e fingido como online.
 */
final class OfflineKai {
    private OfflineKai() { }

    static String html() {
        return "<!doctype html><html lang='pt-BR'><head>"
                + "<meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,"
                + "initial-scale=1'>"
                + "<title>KORVIL offline</title><style>"
                + "body{margin:0;background:#050607;color:#f2f4f5;"
                + "font:14px system-ui,sans-serif;padding:16px}"
                + "h1{color:#7fe7ff;font-size:20px;letter-spacing:.1em}"
                + "textarea{width:100%;height:90px;background:#0b0d0f;"
                + "color:#fff;border:1px solid #23272b;border-radius:10px;"
                + "padding:10px;box-sizing:border-box}"
                + "button{background:#15181b;color:#fff;border:1px solid"
                + " #23272b;border-radius:10px;padding:10px 14px;"
                + "margin-top:8px}.msg{background:#101214;border:1px solid"
                + " #1b1e21;border-radius:10px;padding:8px;margin:6px 0}"
                + "</style></head><body>"
                + "<h1>KORVIL</h1><p>Offline agora, Criador. Escreve "
                + "aqui que fica guardado no aparelho e sincroniza "
                + "quando a internet voltar. O index completo volta "
                + "sozinho ao conectar.</p>"
                + "<div id='lista'></div>"
                + "<textarea id='texto' placeholder='Fala ou escreve "
                + "para todas as IAs'></textarea>"
                + "<button id='enviar' type='button'>Guardar offline"
                + "</button><script>"
                + "var CH='korvil:offline-fila';"
                + "function fila(){try{return JSON.parse("
                + "localStorage.getItem(CH))||[]}catch(e){return[]}}"
                + "function mostrar(){document.getElementById('lista')"
                + ".innerHTML=fila().map(function(m){return "
                + "\"<div class='msg'>\"+m.replace(/</g,'&lt;')"
                + "+'</div>'}).join('')}"
                + "document.getElementById('enviar').onclick=function(){"
                + "var t=document.getElementById('texto').value.trim();"
                + "if(!t)return;var f=fila();f.push(t);"
                + "localStorage.setItem(CH,JSON.stringify(f));"
                + "document.getElementById('texto').value='';mostrar();"
                + "try{if(window.KorvilApp&&KorvilApp.enfileirarSync)"
                + "KorvilApp.enfileirarSync('offline','chat',t);}catch(e){}};"
                + "mostrar();</script></body></html>";
    }
}
