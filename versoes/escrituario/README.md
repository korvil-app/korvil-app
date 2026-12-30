# Escrituário (TV Box) — primeira parte real

Entrada: Configurações especiais > Escrituário, dentro do KORVIL APP
(celular, TV Box e computador abrem o mesmo index; o conteúdo chega
por cima ao abrir, sem baixar/instalar/desinstalar).

## O que funciona de verdade

- Fila local neste aparelho (`localStorage`), com relatório na tela.
- Validação offline: estrutura do pacote, caminhos seguros,
  sintaxe JS e JSON de cada arquivo, versão igual nas três
  (celular, TV Box, computador).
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
- Não implanta os arquivos inteiros na TV Box nem duplica o
  funcionamento em todos os repositórios: os originais ficam nos
  repositórios donos; aqui fica a fila e a cópia compactada.
- Postar exige o token colado neste aparelho e internet no
  momento. A autonomia de receber pacotes sozinha dos outros
  aparelhos (sem colar/importar) é a próxima parte, ainda não
  construída.
