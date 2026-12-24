# KORVIL / Kai — computador (Windows) v18 · 2.7-korvil

Mesma coisa da versão do celular, só muda a plataforma. As duas vivem na mesma
base do repositório: celular em `versoes/apk/telinha/`, computador em
`versoes/computador/`. O que atualiza numa, atualiza na outra. Atualização é
interna, por cima, a partir do repositório — sem instalar tudo de novo e sem
perder configurações, chaves nem conversa deste PC. Versão nova é arquivo
novo; a antiga fica guardada ao lado, nada é apagado.

## Como abrir (Windows)

1. Baixe e descompacte `korvil-kai-computador-v18.zip`.
2. Clique duas vezes em **`iniciar-korvil-kai.bat`**.
   - Se o Python já estiver no PC, a bolinha do Kai aparece na hora.
   - Se não estiver, o iniciador abre a página oficial do Python
     (python.org) e avisa: instale uma única vez marcando
     **"Add python.exe to PATH"** e clique no `.bat` de novo.
   - Não é um `.exe` empacotado: é o programa em Python (só biblioteca
     padrão, tkinter), porque aqui não foi possível gerar um `.exe` de
     Windows de verdade. Não fingimos que é.
3. **Bolinha flutuante** sempre por cima, arrastável. Clique abre/fecha o
   mini chat; botão direito abre o menu (baixar completo, copiar código,
   atualizar, sair).

## Voz

- Chame **"Kai"**: bip + *"Estou te ouvindo, Criador. Pode falar, Criador."*,
  bolinha com o chat aberto, e ele escuta o comando em seguida.
- Usa só o que o Windows já tem: reconhecimento `System.Speech`
  (pt-BR se existir) e voz SAPI, via PowerShell. Sem microfone ou sem
  reconhecedor instalado, avisa na tela e o chat por texto continua.
- Círculo neon turquesa/ciano: **pulsando** = aguardando, **fixo** = ele
  falando, **girando** = executando.

## Comandos reais do PC

Abrir app/site pelo nome ou URL ("abrir youtube", "abrir calculadora"),
pesquisar no Google, volume/mudo e play/pause (teclas de mídia), bloquear a
tela, captura de tela (precisa do Pillow uma vez: `py -m pip install pillow`;
sem ele, ele avisa e sugere Win+Shift+S), horas/data, minimizar o chat,
baixar o arquivo completo, copiar o código completo, verificar atualização.
Comando destrutivo, pagamento ou envio **sempre pede confirmação na tela** —
e apagar arquivo/pagamento/envio ele não faz sozinho.

## Chaves de IA (só neste computador)

Cole no chat, uma vez: `OPENAI_API_KEY = sua-chave` ou
`GEMINI_API_KEY = sua-chave`. Fica salva só em
`%APPDATA%\KORVIL\config.json` neste PC — nunca no código, no zip ou no
repositório. Conversa e posição da bolinha têm auto-save na mesma pasta.
Sem chave, ele responde localmente e executa os comandos do PC.

## Atualização interna

Ao abrir, confere `versao-computador.json` no repositório. Se houver versão
maior que a v18, oferece atualizar por cima: baixa o programa novo, guarda
cópia da versão atual ao lado (sem apagar), troca só o programa e reinicia,
preservando configurações/chaves/conversa locais.

## Limites honestos

- Voz, bolinha sempre por cima e comandos só se provam no seu Windows, com
  seu microfone — aqui foi testada a sintaxe e o pacote, não o seu PC.
- A escuta contínua depende do reconhecedor de fala do Windows (pt-BR) e da
  permissão do microfone; se o Windows não tiver, o texto continua.
- Captura de tela precisa do Pillow instalado uma vez.
- Sem chave de IA, não há conversa de IA completa — só comandos e respostas
  locais. A chave é sua e fica só no seu aparelho.
