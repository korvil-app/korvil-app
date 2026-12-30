# Escrituário (Escrituário físico) — primeira parte real

Entrada: Configurações especiais > Escrituário, dentro do KORVIL APP
(celular, Escrituário físico e computador abrem o mesmo index; o conteúdo chega
por cima ao abrir, sem baixar/instalar/desinstalar).

## O que funciona de verdade

- Fila local neste aparelho (`localStorage`), com relatório na tela.
- Validação offline: estrutura do pacote, caminhos seguros,
  sintaxe JS e JSON de cada arquivo, versão igual nas três
  (celular, Escrituário físico, computador).
- Conferência online dos destinos, arquivo por arquivo: existe ou
  é novo. Pacote "novo" sobre arquivo existente é segurado, sem
  sobrescrever; "atualizar" sem arquivo existente também segura.
- Compactação binária em camadas com acompanhamento: JSON → gzip
  (`CompressionStream`, quando o aparelho tem; sem ele, guarda sem
  comprimir e diz na tela) → base64, com tamanho antes/depois e
  SHA-256 de cada camada. Cópia compactada guardada no aparelho,
  exportável e importável com conferência do hash.
- Permissão total do dono: pacote enviado ao Escrituário já está
  permitido. Nenhum aceite/confirmação repetida dentro do app.
  Certo → posta direto; errado → segura na fila mostrando o erro.
- Token do GitHub colado uma vez só, guardado só neste aparelho,
  nunca no chat, em repositório ou no código publicado. Botão
  apaga o token. Sem token ou sem internet: valida, compacta e
  espera na fila, sem fingir que postou.

## Limites honestos

- Não criptografa a conta do GitHub inteira (não existe isso) nem
  esconde arquivo em repositório público.
- Não implanta os arquivos inteiros no Escrituário físico nem duplica o
  funcionamento em todos os repositórios: os originais ficam nos
  repositórios donos; aqui fica a fila e a cópia compactada.
- Postar exige o token colado neste aparelho e internet no
  momento. A autonomia de receber pacotes sozinha dos outros
  aparelhos (sem colar/importar) é a próxima parte, ainda não
  construída.

## Conteúdo 196 — fila remota, chave pelo celular e batimento

- Fila remota real: `versoes/escrituario/fila-remota.json`.
  Celular/PC enviam o pedido do Kai para ela (mesmo formato
  validado do 195); o Escrituário físico puxa sozinha ao abrir o app e a cada
  3 minutos com ele aberto, valida/refina e posta com permissão
  total, devolvendo o resultado real para a fila. Ler a fila é
  público e não exige credencial; escrever nela exige o token
  guardado só no aparelho de quem escreve.
- Ativação da chave pelo celular: o Escrituário físico gera o par de chaves
  nela (a privada nunca sai dela). O celular cifra o token para a
  chave pública dela (ECDH P-256 + HKDF + AES-GCM) e deposita só
  o envelope cifrado na fila; o Escrituário físico abre sozinha e guarda o
  token só nela. Token em claro nunca entra no repositório.
- Bloqueio exato do primeiro pareamento: registrar a chave pública
  do Escrituário físico na fila é uma escrita no GitHub e exige credencial. Se
  ela já tem token guardado, registra sozinha e tudo é automático.
  Se não tem, falta um passo único inicial — sem ele não existe
  canal seguro para a chave pública dela chegar ao celular sem
  abrir a tela dela, e nada aqui simula que puxou.
- Batimento de status: o Escrituário físico publica horário, online e tipo de
  conexão quando o aparelho sabe (Wi-Fi/ethernet; se não sabe, não
  inventa), no máximo a cada 15 minutos. O widget Evoluções do
  celular e do computador mostra em cima ligada/online/Wi-Fi só
  com batimento recente; sem batimento, sem sinal + último horário.
  Publicar batimento exige token nela; sem token, fica só local e
  o widget diz sem sinal.
- Limite: o agente roda com o KORVIL aberto no Escrituário físico (o conteúdo
  196 chega por cima sozinho ao abrir). App fechado nela = nada
  puxa nem bate até abrir de novo.


## Conteúdo 197 — offline com chavinha, botão por aparelho, prioridade do Escrituário físico e faz agora

- Sem Wi-Fi/online ou sem batimento recente, o widget Evoluções
  (celular e computador) mostra a chavinha "🔑 funcionando
  offline" com a fila aguardando — funciona normal, só não posta
  direto; não é erro. Voltando qualquer internet, junta offline +
  online + APIs e envia tudo de uma vez (lote), sem esperar o
  ciclo normal de 3 minutos.
- Botão KORVIL por aparelho: desligar no celular desliga só o
  celular, no computador só o computador, no Escrituário físico só o Escrituário físico.
  Estado guardado só no aparelho (chave nova, somando); desligado
  pausa agente/fila daquele aparelho sem apagar cofre, chaves ou
  token; religar retoma e processa o acumulado.
- Prioridade de postagem: Escrituário físico ligada/online (batimento
  recente) é quem posta — celular/PC só enfileiram para ela. Sem
  batimento recente dela, celular/PC posta direto pelo motor
  existente, juntando as edições dos dois sem conflito (relê o
  arquivo e reaplica em conflito de escrita). A tela mostra a
  rota valendo e o porquê, com o horário do batimento.
- Pedido "faz agora" do dono entra primeiro na fila, sem parar
  nem travar o resto (o que estava executando continua junto);
  depois segue a fila normal. Botão "⚡ Faz agora" ao enviar do
  celular/PC marca prioridade máxima. O widget mostra a execução
  atual do Escrituário físico (pedido, prioridade, fila) a partir do registro
  real dela no batimento/fila, sem inventar execução.
- Limite honesto: o refinamento real de hoje é a validação
  offline existente + conferência online. Não existe IA offline
  evoluída além disso, e nada aqui simula que exista.


## Conteúdo 198 — chave uma vez só, três aparelhos

Chave/token e chaves de API enviados uma vez de qualquer um dos três
aparelhos (celular, Escrituário físico, computador) chegam
criptografados aos outros dois (um envelope ECDH P-256 + HKDF +
AES-GCM para cada um, na fila `fila-remota.json`) e ficam salvos para
sempre no cofre de cada um, internamente no Escrituário físico.
Atualização nenhuma desliga essa função, perde a conexão, apaga o
cofre ou pede de novo; quem já tem a chave salva não é sobrescrito e
reenvio só preenche quem ainda não confirmou. Cada aparelho gera o
par de chaves nele (a privada nunca sai dele) e registra a pública na
fila — escrita exige a credencial guardada só nele; sem ela, a tela
mostra o pareamento pendente daquele aparelho e o passo único, sem
simular. Ao voltar online, o Escrituário físico reconecta sozinho
(offline + online + APIs) usando a chave salva. Celular e computador
são só visualização: o widget mostra o estado real dele a partir do
batimento que ele publica (ligado, online, Wi-Fi quando o aparelho
informa, usando API a partir da última chamada registrada por ele,
chavinha offline sem internet e execução em tempo real).

## Conteúdo 199 — cofre em dois modos, chavinha das APIs

Dois modos para o dono testar, valendo nos três aparelhos
(celular, Escrituário físico, computador), atualizando por cima do
instalado sem baixar nada, visualização como já configurada:

- **Modo 1 (senha do cofre):** ao abrir, campo da senha logo no
  começo; ele digita só a senha e todas as chaves já guardadas são
  puxadas e ativadas, sem redigitar chave nenhuma. Criptografia
  real (PBKDF2 + AES-GCM, WebCrypto); senha errada não abre.
  Primeira vez: ele cria a senha uma vez e o cofre existente é
  cifrado sem perder nada.
- **Modo 2 (automático):** sem digitar senha, desbloqueio pelo
  aparelho (chave não extraível no IndexedDB quando der, reserva
  honesta quando não der) e chaves ativas sozinhas ao abrir.

A alternância fica em Configurações especiais > Cofre; trocar de
modo recifra o mesmo conteúdo, nunca apaga cofre nem chave.
Nenhuma chave de armazenamento existente foi renomeada ou apagada;
as novas (`korvil:cofre:v199`) só somam, e atualização nenhuma
desliga token/chaves/cofre. Se o cofre estiver vazio neste
aparelho, a tela diz exatamente isso, sem simular que puxou; o
envelope entre os três continua valendo para preencher quem não
tem. Ao abrir, as APIs já estão lá: a chavinha das APIs nasce
ligada a cada atualização e ele pode clicar para desligar; a
engrenagem abre onde colocar chaves, que vão para o cofre; a
contagem mostra quantas APIs ativas e quantos tokens ativos
existem de verdade no cofre. Senha nunca em chat, repositório,
código ou tela em claro.
