'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { Orchestrator } = require('../src/orchestrator.js');

test('registra as 16 IAs, cada uma com estrutura própria', () => {
  const hub = new Orchestrator();
  assert.equal(hub.agents.size, 16);
  const ktp = hub.getAgent('k-tp');
  ktp.learnPrivate('nota só do K-TP');
  assert.equal(hub.getAgent('k-alma').memory.private.length, 0);
  assert.ok(ktp.brain.rules.length >= 2);
  assert.ok(ktp.execution.queue);
});

test('aprendizado vai só para quem assina o assunto', () => {
  const hub = new Orchestrator();
  const result = hub.publishLearning({
    from: 'k-onversa', title: 'Mensagem curta converte mais',
    summary: 'Resposta direta no primeiro contato aumentou o retorno.',
    tags: ['vendas', 'atendimento']
  });
  const recipients = result.deliveries.map(d => d.to);
  assert.ok(recipients.includes('k-l'));
  assert.ok(recipients.includes('k-afortunado'));
  assert.ok(!recipients.includes('k-or'));
  assert.ok(!recipients.includes('k-onversa'));
});

test('aceitar grava só na memória de quem aceitou', () => {
  const hub = new Orchestrator();
  const { learning } = hub.publishLearning({
    from: 'k-editor', title: 'Vídeo curto de resultado',
    summary: 'Vídeo de 15 segundos gerou mais cliques.', tags: ['anuncios']
  });
  hub.decideLearning('k-onversa', learning.id, 'accepted');
  assert.equal(hub.getAgent('k-onversa').memory.acceptedLearnings.length, 1);
  assert.equal(hub.getAgent('k-afortunado').memory.acceptedLearnings.length, 0);
});

test('duplicado não entra duas vezes e segredo é bloqueado', () => {
  const hub = new Orchestrator();
  const input = { from: 'k-ai', title: 'Oferta clara', summary: 'Uma promessa por oferta.', tags: ['oferta'] };
  assert.equal(hub.publishLearning(input).duplicate, false);
  assert.equal(hub.publishLearning(input).duplicate, true);
  assert.equal(hub.ledger.length, 1);
  assert.throws(() => hub.publishLearning({
    from: 'k-ai', title: 'x', summary: 'token=abc123456789', tags: ['oferta']
  }), /Segredo não circula/);
  assert.throws(() => hub.publishLearning({
    from: 'k-ai', title: 'x', summary: 'y', visibility: 'private', tags: ['oferta']
  }), /privado/);
});

test('agente offline recebe na fila e entrega ao voltar', () => {
  const hub = new Orchestrator();
  hub.heartbeat('k-l', 'offline');
  const { deliveries } = hub.publishLearning({
    from: 'k-afortunado', title: 'Preço com âncora', summary: 'Âncora antes do preço final.', tags: ['preco']
  });
  assert.equal(deliveries.find(d => d.to === 'k-l').status, 'queued');
  const back = hub.heartbeat('k-l', 'online');
  assert.equal(back.flushed, 1);
  assert.equal(hub.inbox('k-l')[0].status, 'delivered');
});

test('tarefa vai só para a IA dona da capacidade e executa nela', async () => {
  const hub = new Orchestrator();
  hub.registerHandler('k-afortunado', 'precificacao', async payload => ({ preco: payload.custo * 2 }));
  const task = await hub.routeTask({
    from: 'k-l', capability: 'precificacao', title: 'Precificar produto', payload: { custo: 50 }
  });
  assert.equal(task.to, 'k-afortunado');
  assert.equal(task.status, 'completed');
  assert.equal(task.result.preco, 100);
  assert.equal(hub.getAgent('k-l').execution.queue.length, 0);
  assert.throws(() => hub.registerHandler('k-l', 'precificacao', async () => {}), /não é dona/);
});

test('snapshot restaura agentes, aprendizados e caixas', () => {
  const hub = new Orchestrator();
  hub.publishLearning({ from: 'alfa', title: 'Fonte única', summary: 'Versão nova sem apagar a antiga.', tags: ['repositorio'] });
  const restored = Orchestrator.restore(hub.snapshot());
  assert.equal(restored.agents.size, 16);
  assert.equal(restored.ledger.length, 1);
  assert.equal(restored.inbox('forja').length, 1);
});
