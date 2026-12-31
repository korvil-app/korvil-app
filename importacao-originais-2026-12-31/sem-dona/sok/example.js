'use strict';
/* Exemplo executável: node example.js */
const { Orchestrator } = require('./src/orchestrator.js');

async function main() {
  const hub = new Orchestrator();
  console.log('Agentes registrados:', hub.agents.size);

  const published = hub.publishLearning({
    from: 'k-onversa',
    title: 'Resposta curta converte mais',
    summary: 'Primeira resposta direta, com uma pergunta só, aumentou o retorno dos interessados.',
    tags: ['vendas', 'atendimento']
  });
  console.log('Aprendizado entregue para:', published.deliveries.map(d => hub.getAgent(d.to).name).join(', '));

  hub.decideLearning('k-l', published.learning.id, 'accepted');
  console.log('Memória própria da K.L agora tem:', hub.getAgent('k-l').memory.acceptedLearnings.length, 'aprendizado(s)');
  console.log('Memória do K-O.R continua com:', hub.getAgent('k-or').memory.acceptedLearnings.length, '(não recebeu, assunto não é dele)');

  hub.registerHandler('k-afortunado', 'precificacao', async ({ custo }) => ({ precoSugerido: custo * 2 }));
  const task = await hub.routeTask({
    from: 'k-l', capability: 'precificacao',
    title: 'Precificar produto novo', payload: { custo: 50 }
  });
  console.log('Tarefa roteada para a dona:', hub.getAgent(task.to).name, '| status:', task.status, '| resultado:', task.result);
}

main().catch(error => { console.error(error); process.exit(1); });
