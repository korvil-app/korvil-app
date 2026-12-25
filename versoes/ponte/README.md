# Ponte Kai -> K-A.I (V70)

Chat por arquivo de texto no repositorio, sem API inventada.

1. Dono fala: "Kai, manda pro K-A.I criar tal coisa".
2. Kai guarda na fila e envia a linha para `comandos.txt` usando o token GitHub do dono guardado SO no cofre do aparelho (caixa de chaves). Sem token, nao envia e orienta.
3. K-A.I (no chat dele) le `comandos.txt`, executa de verdade e escreve o resultado em `respostas.txt`.
4. Dono fala "Kai, respostas da ponte" e o Kai le as ultimas respostas.

Segredos nunca entram aqui: o app esconde padroes de chave no texto antes de enviar.
