# Vozes das IAs KORVIL — central na K-ONVERSA

Quem cuida das vozes é a K-ONVERSA. A central de vozes fica nela; cada IA só chama a voz dela, sem duplicar.

Escolhas feitas com o Sistema em 2026-12-17:

1. K-ALMA — feminina, mais ou menos 40 anos, um pouco mais grossa/grave, tipo doutora, madura e firme. Frase dela: "Eu sou a K-ALMA, cuido da sua saúde e beleza."
2. K-AFORTUNADO — feminina, mais grave, quente e relaxada, finanças/negócios. Frase dela: "Eu sou o K-AFORTUNADO, cuido das suas finanças e do seu salário."
3. K-TP — homem personal trainer, voz muito grave, forte, séria e profissional. Frase dele: "Eu sou o K-TP, cuido do seu treinamento e do Projeto Transformação."
4. SISTEMA K — rapaz bem jovem, bem nerd de tecnologia, bem menos grave, descontraído e espirituoso (opção Skate espirituoso escolhida aqui). Frase dele: "Eu sou o SISTEMA K, cuido dos serviços e da tecnologia."

Escolha adiantada pelo Sistema:
- Ômega — voz Neighborly Syrup (escolhida por ele em 2026-12-17). Frase dele: "Eu sou o Ômega, cuido da entrega e do relatório final."

Regra do Sistema (2026-12-17): pares de gênero — das 16 IAs, 8 vozes masculinas e 8 femininas.
Contagem: femininas 2 (K-ALMA, K-AFORTUNADO), faltam 6; masculinas 3 (K-TP, SISTEMA K, Ômega), faltam 5. Meta 8 de cada.

5. K.L — feminina 3, vendedora simpática, prestativa, focada em vendas da loja. Frase dela: "Eu sou a K.L, cuido da loja e das vendas."
Contagem: femininas 3, faltam 5; masculinas 3, faltam 5.

6. K-OMFOME — feminina 4, atendente de delivery jovem adulta, simpática, sem voz aguda, direta. Frase dela: "Eu sou a K-OMFOME, cuido da sua comida e do delivery."
Contagem: femininas 4, faltam 4; masculinas 3, faltam 5.

7. Kai — masculino 4, voz do próprio Sistema, cibernética/robótica. Ele leu as frases na chamada em 2026-12-17; falta o arquivo de áudio para clonar/ligar de verdade.
Contagem: femininas 4, faltam 4; masculinas 4, faltam 4.
Kai: áudio registrado em 2026-12-17 — Voz_do_Kai_levemente_rob_tica.mp3, guardado como kai-voz-sistema.mp3 na central.
S.O.K. — feminina reservada (estilo a escolher). Contagem com reserva: femininas 5, faltam 3; masculinas 4, faltam 4.
Gêneros definidos 2026-12-17: K-B.D masculina, K-O.R masculina, Alfa masculina com a voz Neighborly Syrup que era do Ômega, Ômega feminina a escolher, Forja feminina, S.O.K. feminina. Sem gênero: K-ONVERSA, K-EDITOR, K-LONE — entre elas 1 feminina e 2 masculinas. Contagem: femininas 7, faltam 1; masculinas 6, faltam 2.
K-ONVERSA feminina, K-EDITOR masculino, K-LONE masculino para fechar. Gêneros fechados: 8 femininas e 8 masculinas. Faltam estilos.
K-B.D — masculino, homem mais velho tipo cientista, firme, opção 3.
K-O.R — masculino médio grave tenor, Cascata divertida. Regra: nenhuma voz igual ou parecida com outra.
Ômega — feminina idosa 70 anos professora, Coppery Crown.
Forja — feminina adulta animada, opção 1.
S.O.K. — feminina, Elated Garland.
K-ONVERSA — feminina, Content Woodland.
K-EDITOR — masculino claro, opção 2.
K-LONE — masculino, Ambling Boardwalk. TODAS AS 16 VOZES ESCOLHIDAS: 8 femininas e 8 masculinas.
Central colocada no repositório original korvil-app/konversa, pasta vozes/ na raiz — NÃO na versão rede social/clientes. Commit 376c7029f08e72e4f4313af77187116d32b03778 em 2026-12-17.

## Ligação das páginas na central (2026-12-17, autorizado pelo Sistema)
Central vozes.js atualizada no repo original korvil-app/konversa (commit 675a761a3bd4c7542a8c97ae2a79109cfb978914): lê data-ia da página, expõe KORVIL_FALAR(texto) e aplica gênero/tom/velocidade do perfil na fala que a página já tinha. Cada página ganhou só 1 linha de script antes de </body>, sem mexer em visual/botões/menu.
Ligadas (12): kai c7049caf6c55fab5da68d289dd318cd35bc1325d (index injeta a central também no iframe k-ai-os-final.html), konversa 675a761a3bd4c7542a8c97ae2a79109cfb978914, kbd 346038561be1d254d30249d312130441da8a1a79, alfa 573f4c6aea4477f9a3c4836c8c1b9d50fafb635b, forja a5c5ed57c0dcc54111d60d47a16d49563dc7304f, sok b6ecdc4a36a3d24a7daa2fbf5a44adf1308a4944, klone beb10a0f8075556c1769a7a2cf456bc7b8e97e09, kor 909482b5e93c14a82cd110f93acc686ed7a7687d, omega b0b358d87a6101d20bf2e2f3a49fc8d3eb44e69c, kalma 8ffc0118f6030931db0cdbf83b47654993c75167, kafortunado a468b647252cced8ec3f92c789f88240b1d06b0a, sistemak 5499be4df623a7fc85db398c5e3e6ef6225c20b0.
Pendentes (4): kloja (K.L) e komfome (K-OMFOME) — index não mexidos, decisão do Sistema pendente; ktp — index da raiz vazio (1 byte) e app em projeto-transformacao/index.html com 1.021.788 bytes, acima do limite de leitura da ferramenta; keditor — index com 1.970.033 bytes, idem. Não editar esses dois às cegas.
Não mexido: index da raiz de korvil-app, versão rede social/clientes da K-ONVERSA, visual/botões/menu/animações de todas.
Obs.: kai-voz-sistema.mp3 NÃO está no repo remoto (vozes/ tem só MODELOS.md, README.md, vozes.js, vozes.json); áudio do Kai segue só local. Voz da central é perfil speechSynthesis (gênero/tom/velocidade), não idêntica à voz ouvida na chamada.
Correção 2026-12-18: perfis distintos, ícone da própria IA clicável falando a frase dela, ligação de kloja/komfome/keditor pela central de anúncios da K-ONVERSA e ktp direto no app; sem aba K-LONE no topo; K-ONVERSA APP original com ícone e aba Rede social (clientes). Commits konversa 9d65d840 e 2b7f0ef3, ktp af331593.
