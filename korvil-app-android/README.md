# KORVIL — aplicativo Android (APK nativo único, v1)

Pasta **nova**, adicionada por fora. **Nada da CENTRAL KORVIL nem de nenhum arquivo
existente foi mudado** — nenhum index, tela ou botão foi alterado. Esta pasta só
adiciona o aplicativo.

## O que é

- **Um aplicativo só do KORVIL, com todas as IAs dentro** (nada de APK individual
  por IA). Abre a **CENTRAL KORVIL original** do jeito que já é, com tela de
  carregamento KORVIL enquanto a página carrega (nada de tela preta sem sinal)
  e mensagem clara com botão "Tentar de novo" se faltar internet.
- Dentro dele, a **bolinha do Kai** no canto inferior direito: tocar nela ativa o
  Kai como **bolinha flutuante do sistema** (overlay `TYPE_APPLICATION_OVERLAY`,
  serviço em primeiro plano), que boia por cima do KORVIL e dos outros apps,
  arrastável para qualquer lugar e grudando na borda mais perto. Toque na bolinha
  abre o **painelzinho do Kai**: **Kai** (abre a página original do Kai dentro do
  app), **KORVIL** (volta à Central dentro do app), **—** minimiza de volta para a
  bolinha e **✕** fecha a bolinha. O painelzinho também arrasta e gruda no canto
  mais perto ao soltar.
- Permissões: internet, **exibir sobre outros apps**, serviço em primeiro plano e
  **notificações** (pedida ao abrir).

> Limite real: o "instalar" do navegador (atalho de página) **não flutua por cima
> de outros apps**. Quem faz isso é este APK nativo.
>
> **Teste que vale:** abrir o KORVIL → tocar na bolinha do Kai → permitir "exibir
> sobre outros apps" → **sair para a tela inicial e abrir outro app** → a bolinha
> continua lá, fora da interface, arrastável; tocar nela abre o painelzinho.

## Instalar no celular (passo a passo)

1. Abra a página desta pasta e toque em **Baixar o APK KORVIL**.
2. Abra o arquivo `korvil.apk` baixado e toque em **Instalar**. Se o celular
   pedir, permita **instalar apps** desta origem (só desta vez).
3. Abra o app **KORVIL**: a Central abre (com a tela "carregando…") e a bolinha
   do Kai aparece no canto inferior direito. Permita as **notificações** quando
   ele pedir.
4. Toque na **bolinha do Kai** e permita **"exibir sobre outros apps"** para o
   KORVIL — é essa permissão que faz o Kai boiar por cima de tudo.
5. **Se o Android bloquear dizendo "permissão restrita"** (acontece com aplicativo
   instalado por arquivo): abra **Configurações > Aplicativos > KORVIL**, toque nos
   **três pontinhos** no canto superior direito da tela de Informações do app e
   escolha **Permitir configurações restritas**. Confirme com senha ou digital,
   volte ao KORVIL e toque na bolinha de novo para liberar o
   "exibir sobre outros apps".
6. Arraste a bolinha para onde quiser. Toque nela para abrir o painelzinho do Kai.

## Arquivos desta pasta

- `index.html` + `icon.svg` — página de instalar (dark neon KORVIL).
- `korvil.apk.b64` — o APK em texto base64. O envio para o repositório aceita só
  arquivos de texto, então o botão da página remonta o `.apk` de verdade no
  celular e baixa. SHA-256 do APK:
  `61bcb514f49e6a0987025f24731d4c6637616a56392d490b31e3811017ecd736`
  (25.339 bytes, pacote `br.com.korvil.app`, versão 1.0, Android 8+).
- `android/` — código-fonte completo do APK (Java, sem bibliotecas) e
  `compilar.sh` para recompilar com JDK + Android build-tools/platform.
  A chave de assinatura é de **teste**, gerada localmente fora do repositório —
  nunca publique a chave privada.
