/* Conector leve para cada IA falar com o orquestrador central.
   Uso no navegador ou Node 18+: new KorvilConnector({ baseUrl, agentId, token }) */
(function (root, factory) {
  const api = factory();
  if (typeof module === 'object' && module.exports) module.exports = api;
  root.KorvilConnector = api.KorvilConnector;
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  class KorvilConnector {
    constructor({ baseUrl, agentId, token = null, fetchImpl = null } = {}) {
      if (!baseUrl || !agentId) throw new Error('Informe baseUrl e agentId.');
      this.baseUrl = String(baseUrl).replace(/\/$/, '');
      this.agentId = agentId;
      this.token = token;
      this.fetchImpl = fetchImpl || (typeof fetch !== 'undefined' ? fetch.bind(globalThis) : null);
      if (!this.fetchImpl) throw new Error('fetch não disponível neste ambiente.');
      this.offlineQueue = [];
    }

    async _request(path, options = {}) {
      const response = await this.fetchImpl(this.baseUrl + path, {
        ...options,
        headers: {
          'Content-Type': 'application/json',
          ...(this.token ? { Authorization: 'Bearer ' + this.token } : {}),
          ...(options.headers || {})
        }
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.error || ('HTTP ' + response.status));
      return data;
    }

    heartbeat(status = 'online') {
      return this._request('/agents/' + encodeURIComponent(this.agentId) + '/heartbeat', {
        method: 'POST', body: JSON.stringify({ status })
      });
    }

    async publishLearning(learning) {
      const payload = { ...learning, from: this.agentId };
      try {
        return await this._request('/learnings', { method: 'POST', body: JSON.stringify(payload) });
      } catch (error) {
        /* Offline-first: guarda para enviar quando a conexão voltar. */
        this.offlineQueue.push(payload);
        return { queuedOffline: true, pending: this.offlineQueue.length, error: error.message };
      }
    }

    async flushOfflineQueue() {
      const sent = [];
      while (this.offlineQueue.length) {
        const payload = this.offlineQueue[0];
        sent.push(await this._request('/learnings', { method: 'POST', body: JSON.stringify(payload) }));
        this.offlineQueue.shift();
      }
      return sent;
    }

    inbox() {
      return this._request('/agents/' + encodeURIComponent(this.agentId) + '/inbox');
    }

    decideLearning(learningId, decision) {
      return this._request('/agents/' + encodeURIComponent(this.agentId) + '/inbox/' + encodeURIComponent(learningId), {
        method: 'POST', body: JSON.stringify({ decision })
      });
    }

    routeTask(capability, title, payload = {}) {
      return this._request('/tasks', {
        method: 'POST',
        body: JSON.stringify({ from: this.agentId, capability, title, payload })
      });
    }
  }

  return { KorvilConnector };
});
