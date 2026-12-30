# K-OSMOS — versão anterior guardada (referência)

Antes da correção 2026-12-30.3, a versão publicada era a do commit
`1ff05168ddbe207af799c9551d2bd54ea40ee523` (2026-12-30 12:50 -03),
`k-osmos/index.html` e `k-osmos/pc/index.html` com blob SHA
`cd4536ad5cd7ad26730ab1d1db296794a8aa3545`, preservada no histórico do
repositório. Nada foi apagado.

Motivo da correção: a página antiga ainda gerava busca externa e o
service worker antigo servia o cache velho primeiro, então o aparelho
continuava vendo a versão anterior ao abrir.
