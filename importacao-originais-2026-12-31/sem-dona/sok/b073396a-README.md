# ⚡ KORVIL — Sistema Híbrido v1

Cada agente mantém a **estrutura própria** e todos se conectam a um **orquestrador central** para trocar aprendizados.

## Como fica na prática

```text
K-ALMA ─┐
K-TP ───┤   cada uma com cérebro, memória,
K.L ────┼─► aprendizado e execução PRÓPRIOS
...     │              │
16 IAs ─┘              ▼
              ORQUESTRADOR CENTRAL (S.O.K.)
              registra · roteia por assunto ·
              guarda fila de quem está offline
                       │
              ALFA guarda a fonte/histórico
```

Regras que o código já impõe:

1. **Autonomia** — cada IA tem cérebro (regras do nicho), memória privada, caixa de aprendizado e fila de execução isolados. Uma não escreve na memória da outra.
2. **Troca de aprendizados** — quem aprende publica no orquestrador com assuntos (tags). Só recebe quem assina aquele assunto, quem foi marcado, ou todas se for broadcast.
3. **Aceitar é decisão de quem recebe** — o aprendizado chega na caixa; só entra na memória própria se aquela IA aceitar. Recusar também fica registrado.
4. **Sem duplicar** — aprendizado repetido é detectado e não entra duas vezes. Tarefa vai só para a IA dona da capacidade; outra IA não consegue registrar executor na função que não é dela.
5. **Offline não perde** — agente offline recebe na fila e a entrega acontece quando ele volta (heartbeat).
6. **Segredo não circula** — publicação com cara de senha/chave/token é bloqueada. Aprendizado privado nunca sai do agente.
7. **Trilha completa** — tudo vira evento registrado e o estado inteiro pode ser exportado/restaurado (snapshot).

## Arquivos

| Arquivo | O que é |
|---|---|
| `src/agents.js` | Registro das 16 IAs: domínio, capacidades únicas e assuntos que cada uma assina |
| `src/orchestrator.js` | O sistema: `AgentNode` (estrutura própria) + `Orchestrator` (centro) |
| `src/connector.js` | Conector leve para cada IA/repositório falar com o centro (com fila offline) |
| `server.js` | Servidor central sem dependências, com persistência em `data/state.json` |
| `example.js` | Exemplo executável da troca de aprendizado e do passar o bastão |
| `test/orchestrator.test.js` | Testes das regras acima |

## Rodar

```bash
node example.js     # demonstração no terminal
node --test         # testes
node server.js      # orquestrador em http://localhost:8787
```

Antes de expor o servidor fora do seu PC, ligue a proteção (a senha fica só no ambiente do servidor, nunca no código nem no chat):

```bash
ORCHESTRATOR_TOKEN=sua-senha-inventada node server.js
```

## Ligar uma IA de verdade

Em cada repositório/app, o conector é o mesmo arquivo leve — só muda o `agentId`:

```js
const { KorvilConnector } = require('./connector.js');
const eu = new KorvilConnector({ baseUrl: 'http://localhost:8787', agentId: 'k-tp', token: process.env.ORCHESTRATOR_TOKEN });

await eu.heartbeat();                                   // "estou online"
await eu.publishLearning({                              // "aprendi isto"
  title: 'Aluno que falta 2x volta com aviso no mesmo dia',
  summary: 'Aviso no dia da falta recuperou mais alunos que aviso na semana seguinte.',
  tags: ['retencao', 'alunos']
});
const caixa = await eu.inbox();                         // aprendizados que chegaram para mim
await eu.decideLearning(caixa.inbox[0].learningId, 'accepted');
await eu.routeTask('precificacao', 'Precificar plano novo', { custo: 80 }); // bastão para a dona
```

## Rotas do servidor

- `GET /health` · `GET /agents` · `GET /learnings` · `GET /events` · `GET /snapshot`
- `POST /learnings` — publicar aprendizado
- `GET /agents/:id/inbox` — caixa de um agente
- `POST /agents/:id/inbox/:learningId` — `{ "decision": "accepted" | "rejected" }`
- `POST /agents/:id/heartbeat` — `{ "status": "online" | "offline" }`
- `POST /tasks` — rotear tarefa para a dona da capacidade
- `POST /agents/:id/tasks/:taskId/complete` — concluir tarefa da fila

## Estado desta v1

- ✅ Funciona local: núcleo, servidor, conector, exemplo e testes.
- ⏳ Ainda **não** está postado nos repositórios nem implantado na nuvem — isso é o próximo passo, só com a sua autorização: subir o orquestrador (PC/Forja ou Cloudflare, como já definido para o backend do S.O.K.) e colocar o conector em cada IA, em pasta nova, sem mexer nos index.
- O painel visual deste sistema fica no espaço **Sistema Híbrido KORVIL** aqui no app.
