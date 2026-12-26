# Calendário/histórico em cascata — FLUXO

Desenho aprovado pelo dono. Fundação no centro, cada IA com suas
prioridades de evolução. Roda local, offline, sem gastar; online já publica.
Código: `calendario-cascata.ts` (nesta pasta), usando a linguagem K /
connect / K-ONECTOR que já existem. Telas não mudam.

```
3 em 3 MINUTOS: todas as IAs executam/evoluem ao mesmo tempo
  e já tentam postar nos repositórios (não espera a hora)
        │
   postou? ── sim → volta mais evoluído pros arquivos delas
        │
       não (offline)
        ▼
  FILA comprimida (connect), na ordem e prioridade do executado
  apareceu internet → manda direto, o mais rápido possível
        │
1 em 1 HORA: compacta a hora + texto de confirmação ao dono
  (só de hora em hora; nos 3 minutos, silêncio)

CASCATA sem perder nada e sem pesar (pastas separadas):
  minutos → horas → dias → semanas (domingo a sábado)
          → meses → fases → anos
  hora entra no dia, dia na semana, semana no mês,
  mês na fase, fase no ano — sempre compactando (linguagem K
  + entropia, como o connect v2) e sempre expansível ao exato.
  Histórico dentro do calendário, na linha do tempo.

ANO em 4 FASES:
  Fase 1 · jan–fev · Adaptação   (pensando, testando, estudando)
  Fase 2 · mar–mai · Produção    (fazendo acontecer)
  Fase 3 · jun–ago · Sustentação (mantendo o bom, sem bugar)
  Fase 4 · set–nov · Aplicação   (uso final, revisado, sem erro)
  Dezembro · Refino → evolução confirmada ao ano seguinte,
             com metas e objetivos novos.

CÓPIAS descentralizadas, sem original única:
  `connect` (só conexões, compactado) na raiz de cada repositório e
  cópia também nos dispositivos (celular/computador, via aplicativo/
  FLUXO local). Atualizar por qualquer cópia — cópia mestre universal —
  propaga de cópia em cópia, conferindo checksum/divergência em cada
  connect; divergência junta sem apagar nada, até todas ficarem iguais.

Ponte de envio: a própria chave do aplicativo GitHub do KORVIL já
configurada no aplicativo (móvel, própria de cada pessoa). Nada de
extrair o cofre, nenhum segredo guardado neste módulo.
```

Limites honestos: página fechada não executa (roda com o aplicativo/FLUXO
aberto + recuperação ao reabrir, como o ritmo atual); o envio usa a chave já
configurada no aplicativo — sem ela configurada num aparelho, a fila fica
guardada comprimida até haver conexão/chave, sem perder nada.

Prioridade do dono + velocidade flash (`AgendaPrioridadeDono`/`enviarFlash`):
ele falou/pediu → as IAs terminam a tarefa atual e executam os pedidos dele
na frente de tudo, pouco ou muito; acabando e ele não pedindo mais nada,
voltam às tarefas delas. Tudo o mais rápido possível, instantâneo,
rapidíssimo, flash — execução, postagem (paralela, confirmando na ordem),
propagação entre cópias e atendimento dos pedidos dele.
