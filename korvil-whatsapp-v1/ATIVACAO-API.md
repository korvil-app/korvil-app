# API do WhatsApp — o que é e como ativar

API é a "tomada oficial" da Meta: é por ela que o KORVIL recebe a mensagem
do WhatsApp e manda a resposta de volta, com botões, listas e telinhas.

## Sem API, dá?
- Conversar aqui com o Sistema K nesta conta: já dá, sem API nova.
- Criar a conversa própria KORVIL para clientes, com menu/botões/telinhas
  funcionando sozinha: **não dá sem a API oficial**. GitHub sozinho só guarda
  arquivos; ele não recebe nem envia mensagem de WhatsApp.
- Jeitos não oficiais (automatizar WhatsApp Web) quebram fácil e podem banir
  o número. Não usar.

## Como ativar (quando o dono mandar)
1. Criar app no Meta for Developers e adicionar o produto WhatsApp.
2. Ligar um número de telefone só do KORVIL (não pode estar em uso no app comum).
3. Publicar esta ponte (`worker.js`, Node ou Python) num servidor/nuvem.
4. Colar o endereço da ponte como webhook na Meta e validar com o VERIFY_TOKEN.
5. Guardar token e IDs só nos segredos do servidor — nunca no GitHub/HTML.
6. Testar: mandar "menu", tocar K-TP, abrir Projeto Transformação.
