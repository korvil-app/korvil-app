# Diagnóstico v192 — por que o bip continua no celular (2026-12-27)

Regra do dono: NÃO desativar. Standby ativo, voz em tempo real, bip só quando chamar o nome, sem bip toda hora. Botões só o dono ativa. Nada sobre antena/bateria. Sem flash.

## Causa provada
- Correções v189/v190/v191 estão no repo (conteúdo web v192 agora), mas a parte Java nativa (OverlayService: silenciar partida do SpeechRecognizer, bip só chamando nome, overlay fora da barra de status) só entra no celular com APK novo instalado por cima.
- O APK mais novo publicado em `versoes/apk/telinha/` é `korvil-v154.apk.b64` (versionCode 154). Não existe APK v189/v190/v191/v192.
- `versoes/setup/index.html` baixa fixo `korvil-v154.apk.b64`; `versoes/setup/setup.json` estava com conteudo_versionCode 156; `versao.json`/`atualizacao.json` nativo_versionCode 154, exige_apk_novo=true.
- Abrir `korvil://atualizar` atualiza o conteúdo web, não troca o APK nativo antigo que religa o reconhecedor e bipa a cada partida.
- Não há `.github/workflows` no repo para compilar APK.
- `versoes/apk/telinha/android/compilar.sh` compila sem Gradle com JDK + Android SDK e assina com a chave permanente KORVIL fora do repo (`~/workspace/private/korvil-assinatura/korvil-assinatura.keystore`). Nesta máquina não há JDK/SDK nem a chave; sem a MESMA chave, o Android recusa atualizar por cima e desinstalar perderia dados — proibido.

## Caminho de um toque quando o APK novo existir
1. Compilar com compilar.sh (versionCode novo, mesma chave), publicar `korvil-v192.apk.b64` e atualizar versao.json/setup.json/atualizacao.json (nativo_versionCode, sha256).
2. Dono toca uma vez em https://korvil-app.github.io/korvil-app/versoes/setup/ → Baixar → confirma ATUALIZAR por cima, sem desinstalar, dados/chaves preservados.
3. Confirmar na tela: sem bip toda hora, standby ativo, bip só chamando nome, botões parados, nada sobre antena/bateria.

## Flash (dono, 2026-12-27 08:15)
Flash/luz tocando toda hora, gastando energia, sem necessidade: desativado de todas as formas até o dono mandar; câmera standby continua sem flash. No código novo já está excluído (index V154: chat não liga flash; OverlayService V156: só avisa, não liga). Se o flash acende no celular, é o APK nativo antigo instalado — mesmo bloqueio acima: só para de vez com APK novo assinado com a mesma chave, instalado por cima.
