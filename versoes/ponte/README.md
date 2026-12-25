# Ponte Kai -> K-A.I (V71)

Chat por arquivo de texto no repositorio, sem API inventada.

1. Dono fala/digita qualquer coisa pro Kai (celular ou PC): sincroniza SOZINHO.
   Nao precisa falar "manda pro K-A.I" nem explicar pra passar.
2. Kai guarda na fila, sincroniza celular/PC pela Mesh e envia a linha para
   `comandos.txt` usando o token GitHub do dono guardado SO no cofre do
   aparelho (caixa de chaves). Sem token, fica na fila/Mesh e orienta.
3. As APIs que o dono ja colocou (chaves no cofre) continuam em uso pelo Kai
   no aparelho, junto do offline. Todo mundo sincronizado.
4. K-A.I (no chat dele) le `comandos.txt`, entende, executa de verdade e
   escreve o resultado em `respostas.txt`.
5. Dono fala "Kai, respostas da ponte" e o Kai le as ultimas respostas.

Segredos nunca entram aqui: senha/chave/token/codigo e confirmacao curta
nunca sincronizam; padroes de chave sao escondidos antes de enviar.
