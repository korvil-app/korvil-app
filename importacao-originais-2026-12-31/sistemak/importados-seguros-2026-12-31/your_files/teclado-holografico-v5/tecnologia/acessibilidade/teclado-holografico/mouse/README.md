# Mouse do Teclado Holográfico — Sistema K (separado)

Parte separada dentro do Sistema K para não bugar o teclado, comunicando só pelo comando de contato. Sem duplicar código: a implementação viva fica no `index.html` da versão atual do teclado (`../v5/`); esta pasta guarda a regra/ponte.

Regra (2026-12-31): no teclado, clicar e segurar mostra só o **formato de cada mão** sobre o teclado. Os ponteirinhos esquerda (E) e direita (D) aparecem **só dentro do outro dispositivo conectado**, dois ao mesmo tempo, cada um com clique esquerdo/direito.
