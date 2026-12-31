/* KORVIL — Sistema Híbrido v1
   Regra central: cada agente mantém cérebro, memória, aprendizado e execução
   próprios. O orquestrador (função do S.O.K.) só registra, roteia e entrega.
   Ele nunca escreve direto na memória de outro agente: quem recebe aceita ou
   recusa, e só então aquilo entra na memória própria dela. */
(function (root, factory) {
  const agentsApi = (typeof module === 'object' && module.exports)
    ? require('./agents.js')
    : root.KorvilAgents;
  const api = factory(agentsApi);
  if (typeof module === 'object' && module.exports) module.exports = api;
  root.KorvilHybrid = api;
})(typeof self !== 'undefined' ? self : this, function (agentsApi) {
  'use strict';

  const SECRET_PATTERN = /(senha|password|token|api[_ -]?key|secret|chave)\s*[:=]\s*\S+/i;
  const LONG_SECRET = /\b(ghp|github_pat|sk|AIza)[A-Za-z0-9_\-]{16,}\b/;

  function clone(value) { return JSON.parse(JSON.stringify(value)); }
  function normTag(tag) {
    return String(tag || '').trim().toLowerCase()
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  }
  function hash(text) {
    let h = 2166136261;
    for (let i = 0; i < text.length; i++) { h ^= text.charCodeAt(i); h = Math.imul(h, 16777619); }
    return (h >>> 0).toString(16).padStart(8, '0');
  }
  function assertNoSecret(text, field) {
    const value = String(text || '');
    if (SECRET_PATTERN.test(value) || LONG_SECRET.test(value)) {
      throw new Error('Bloqueado: ' + field + ' parece conter senha/chave/token. Segredo não circula entre agentes.');
    }
  }

  class AgentNode {
    constructor(definition) {
      this.id = definition.id;
      this.name = definition.name;
      this.group = definition.group;
      this.domain = definition.domain;
      this.color = definition.color || '#7c4dff';
      this.capabilities = [...(definition.capabilities || [])];
      this.subscriptions = [...(definition.subscriptions || [])].map(normTag);
      this.version = definition.version || '1.0.0';
      this.status = 'online';
      this.lastHeartbeat = null;
      /* Estrutura própria e isolada de cada agente. */
      this.brain = { rules: ['Executar só o próprio domínio: ' + this.domain, 'Chamar a IA dona quando a tarefa for de outra.'] };
      this.memory = { private: [], acceptedLearnings: [] };
      this.learning = { inbox: [], outbox: [] };
      this.execution = { queue: [], log: [] };
    }

    learnPrivate(note) {
      assertNoSecret(note, 'memória privada');
      const item = { id: 'priv-' + hash(this.id + note + this.memory.private.length), note: String(note), at: new Date().toISOString() };
      this.memory.private.push(item);
      return item;
    }

    summary() {
      return {
        id: this.id, name: this.name, group: this.group, domain: this.domain, color: this.color,
        capabilities: [...this.capabilities], subscriptions: [...this.subscriptions],
        version: this.version, status: this.status, lastHeartbeat: this.lastHeartbeat,
        counts: {
          privateMemory: this.memory.private.length,
          acceptedLearnings: this.memory.acceptedLearnings.length,
          inbox: this.learning.inbox.filter(d => d.status === 'delivered' || d.status === 'queued').length,
          outbox: this.learning.outbox.length,
          queuedTasks: this.execution.queue.filter(t => t.status === 'queued' || t.status === 'running').length,
          executedTasks: this.execution.log.length
        }
      };
    }

    snapshot() { return clone({ ...this }); }
    restore(data) {
      Object.assign(this, clone(data));
      return this;
    }
  }

  class Orchestrator {
    constructor(options = {}) {
      this.name = 'Orquestrador Central KORVIL';
      this.ownerAgentId = 'sok';       // S.O.K. distribui e controla o ritmo.
      this.sourceAgentId = 'alfa';     // Alfa guarda a fonte/histórico.
      this.agents = new Map();
      this.ledger = [];                // aprendizados compartilhados registrados
      this.events = [];                // trilha de auditoria
      this.handlers = new Map();       // executores reais registrados em memória
      this.sequence = 0;
      (options.agents || agentsApi.AGENTS).forEach(def => this.registerAgent(def));
    }

    _id(prefix) { this.sequence += 1; return prefix + '-' + Date.now().toString(36) + '-' + this.sequence; }
    _event(type, detail) {
      const event = { id: this._id('evt'), type, at: new Date().toISOString(), ...detail };
      this.events.push(event);
      return event;
    }

    registerAgent(definition) {
      if (!definition || !definition.id || !definition.name) throw new Error('Agente precisa de id e name.');
      if (this.agents.has(definition.id)) return this.agents.get(definition.id);
      const agent = new AgentNode(definition);
      this.agents.set(agent.id, agent);
      this._event('agent.registered', { agentId: agent.id });
      return agent;
    }

    getAgent(agentId) {
      const agent = this.agents.get(agentId);
      if (!agent) throw new Error('Agente desconhecido: ' + agentId);
      return agent;
    }

    listAgents() { return [...this.agents.values()].map(a => a.summary()); }

    heartbeat(agentId, status = 'online') {
      const agent = this.getAgent(agentId);
      agent.status = status;
      agent.lastHeartbeat = new Date().toISOString();
      let flushed = 0;
      if (status === 'online') {
        agent.learning.inbox.forEach(delivery => {
          if (delivery.status === 'queued') { delivery.status = 'delivered'; delivery.deliveredAt = agent.lastHeartbeat; flushed += 1; }
        });
      }
      this._event('agent.heartbeat', { agentId, status, flushed });
      return { agent: agent.summary(), flushed };
    }

    _recipientsFor(learning) {
      if (learning.broadcast) return [...this.agents.values()].filter(a => a.id !== learning.from);
      if (learning.targets.length) return learning.targets.map(id => this.getAgent(id)).filter(a => a.id !== learning.from);
      const tags = new Set(learning.tags);
      return [...this.agents.values()].filter(agent => {
        if (agent.id === learning.from) return false;
        const interests = new Set([...agent.subscriptions, ...agent.capabilities.map(normTag)]);
        return [...tags].some(tag => interests.has(tag));
      });
    }

    publishLearning(input = {}) {
      const from = this.getAgent(input.from);
      const title = String(input.title || '').trim();
      const summary = String(input.summary || '').trim();
      const visibility = input.visibility || 'shared';
      if (!title || !summary) throw new Error('Aprendizado precisa de título e resumo.');
      if (visibility === 'private') throw new Error('Aprendizado privado fica na memória do próprio agente e não é publicado.');
      if (!['shared', 'public'].includes(visibility)) throw new Error('visibility deve ser shared ou public.');
      assertNoSecret(title, 'título');
      assertNoSecret(summary, 'resumo');

      const tags = [...new Set((input.tags || []).map(normTag).filter(Boolean))];
      const targets = [...new Set(input.targets || [])];
      if (!input.broadcast && !targets.length && !tags.length) {
        throw new Error('Informe tags, targets ou broadcast=true para o orquestrador saber quem deve receber.');
      }

      const fingerprint = hash([from.id, title.toLowerCase(), summary.toLowerCase()].join('|'));
      const existing = this.ledger.find(item => item.fingerprint === fingerprint);
      if (existing) return { learning: clone(existing), duplicate: true, deliveries: [] };

      const learning = {
        id: this._id('learn'), fingerprint, from: from.id, fromName: from.name,
        title, summary, tags, targets, broadcast: Boolean(input.broadcast), visibility,
        evidence: input.evidence ? String(input.evidence) : null,
        confidence: typeof input.confidence === 'number' ? Math.max(0, Math.min(1, input.confidence)) : null,
        version: 1, createdAt: new Date().toISOString()
      };
      assertNoSecret(learning.evidence || '', 'evidência');
      this.ledger.push(learning);
      from.learning.outbox.push(learning.id);

      const deliveries = this._recipientsFor(learning).map(agent => {
        const delivery = {
          id: this._id('delivery'), learningId: learning.id, from: from.id, to: agent.id,
          status: agent.status === 'online' ? 'delivered' : 'queued',
          createdAt: learning.createdAt,
          deliveredAt: agent.status === 'online' ? learning.createdAt : null,
          decidedAt: null
        };
        agent.learning.inbox.push(delivery);
        return clone(delivery);
      });

      this._event('learning.published', { learningId: learning.id, from: from.id, recipients: deliveries.map(d => d.to) });
      return { learning: clone(learning), duplicate: false, deliveries };
    }

    inbox(agentId) {
      const agent = this.getAgent(agentId);
      return agent.learning.inbox.map(delivery => ({
        ...clone(delivery),
        learning: clone(this.ledger.find(item => item.id === delivery.learningId) || null)
      }));
    }

    decideLearning(agentId, learningId, decision) {
      const agent = this.getAgent(agentId);
      if (!['accepted', 'rejected'].includes(decision)) throw new Error('decision deve ser accepted ou rejected.');
      const delivery = agent.learning.inbox.find(d => d.learningId === learningId);
      if (!delivery) throw new Error('Este aprendizado não foi entregue para ' + agent.name + '.');
      if (delivery.status === 'accepted' || delivery.status === 'rejected') return { delivery: clone(delivery), alreadyDecided: true };
      const learning = this.ledger.find(item => item.id === learningId);
      delivery.status = decision;
      delivery.decidedAt = new Date().toISOString();
      if (decision === 'accepted') {
        agent.memory.acceptedLearnings.push({
          learningId, from: learning.from, title: learning.title, summary: learning.summary,
          tags: [...learning.tags], acceptedAt: delivery.decidedAt
        });
      }
      this._event('learning.' + decision, { agentId, learningId });
      return { delivery: clone(delivery), alreadyDecided: false };
    }

    ownerOfCapability(capability) {
      const wanted = normTag(capability);
      return [...this.agents.values()].find(agent => agent.capabilities.map(normTag).includes(wanted)) || null;
    }

    registerHandler(agentId, capability, handler) {
      const agent = this.getAgent(agentId);
      if (!agent.capabilities.map(normTag).includes(normTag(capability))) {
        throw new Error(agent.name + ' não é dona da capacidade ' + capability + '; função não é duplicada.');
      }
      if (typeof handler !== 'function') throw new Error('handler precisa ser função.');
      this.handlers.set(agentId + ':' + normTag(capability), handler);
      return { agentId, capability: normTag(capability), registered: true };
    }

    async routeTask(input = {}) {
      const from = this.getAgent(input.from);
      const capability = normTag(input.capability);
      const owner = this.ownerOfCapability(capability);
      if (!owner) throw new Error('Nenhuma IA dona encontrada para a capacidade: ' + capability);
      assertNoSecret(JSON.stringify(input.payload || {}), 'payload da tarefa');
      const task = {
        id: this._id('task'), from: from.id, to: owner.id, capability,
        title: String(input.title || capability), payload: clone(input.payload || {}),
        status: 'queued', createdAt: new Date().toISOString(), result: null, error: null
      };
      owner.execution.queue.push(task);
      this._event('task.routed', { taskId: task.id, from: from.id, to: owner.id, capability });

      const handler = this.handlers.get(owner.id + ':' + capability);
      if (handler && input.execute !== false) {
        task.status = 'running';
        try {
          task.result = await handler(clone(task.payload), { task: clone(task), agent: owner.summary() });
          task.status = 'completed';
        } catch (error) {
          task.status = 'failed';
          task.error = String(error && error.message ? error.message : error);
        }
        task.finishedAt = new Date().toISOString();
        owner.execution.log.push(clone(task));
        this._event('task.' + task.status, { taskId: task.id, to: owner.id, capability });
      }
      return clone(task);
    }

    completeTask(agentId, taskId, result) {
      const agent = this.getAgent(agentId);
      const task = agent.execution.queue.find(item => item.id === taskId);
      if (!task) throw new Error('Tarefa não encontrada na fila de ' + agent.name + '.');
      if (task.status === 'completed') return clone(task);
      task.status = 'completed';
      task.result = clone(result || {});
      task.finishedAt = new Date().toISOString();
      agent.execution.log.push(clone(task));
      this._event('task.completed', { taskId, to: agentId, capability: task.capability });
      return clone(task);
    }

    snapshot() {
      return clone({
        version: 1, exportedAt: new Date().toISOString(), sequence: this.sequence,
        agents: [...this.agents.values()].map(a => a.snapshot()),
        ledger: this.ledger, events: this.events
      });
    }

    static restore(snapshot) {
      if (!snapshot || !Array.isArray(snapshot.agents)) throw new Error('Snapshot inválido.');
      const orchestrator = new Orchestrator({ agents: [] });
      snapshot.agents.forEach(data => {
        const agent = orchestrator.registerAgent(data);
        agent.restore(data);
      });
      orchestrator.ledger = clone(snapshot.ledger || []);
      orchestrator.events = clone(snapshot.events || []);
      orchestrator.sequence = snapshot.sequence || orchestrator.events.length;
      return orchestrator;
    }
  }

  return { AgentNode, Orchestrator, normTag };
});
