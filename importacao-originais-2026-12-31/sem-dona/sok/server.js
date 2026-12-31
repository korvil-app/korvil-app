'use strict';
/* Servidor local do Orquestrador Central KORVIL v1 — sem dependências.
   Rodar: node server.js
   Proteção opcional recomendada fora do PC: ORCHESTRATOR_TOKEN=sua-senha node server.js
   A senha fica só no ambiente do servidor, nunca no código nem no chat. */
const http = require('http');
const fs = require('fs');
const path = require('path');
const { Orchestrator } = require('./src/orchestrator.js');

const PORT = Number(process.env.PORT || 8787);
const TOKEN = process.env.ORCHESTRATOR_TOKEN || null;
const DATA_DIR = path.join(__dirname, 'data');
const STATE_FILE = path.join(DATA_DIR, 'state.json');

let orchestrator;
try {
  orchestrator = fs.existsSync(STATE_FILE)
    ? Orchestrator.restore(JSON.parse(fs.readFileSync(STATE_FILE, 'utf8')))
    : new Orchestrator();
} catch (error) {
  console.error('Estado salvo inválido, começando limpo:', error.message);
  orchestrator = new Orchestrator();
}

function save() {
  fs.mkdirSync(DATA_DIR, { recursive: true });
  const tmp = STATE_FILE + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(orchestrator.snapshot(), null, 2));
  fs.renameSync(tmp, STATE_FILE);
}

function send(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS'
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', chunk => {
      size += chunk.length;
      if (size > 1024 * 1024) { reject(new Error('Corpo maior que 1 MB.')); req.destroy(); return; }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (!chunks.length) return resolve({});
      try { resolve(JSON.parse(Buffer.concat(chunks).toString('utf8'))); }
      catch { reject(new Error('JSON inválido.')); }
    });
    req.on('error', reject);
  });
}

const STATIC = {
  '/src/agents.js': ['src/agents.js', 'text/javascript; charset=utf-8'],
  '/src/orchestrator.js': ['src/orchestrator.js', 'text/javascript; charset=utf-8'],
  '/src/connector.js': ['src/connector.js', 'text/javascript; charset=utf-8'],
  '/agents.json': ['agents.json', 'application/json; charset=utf-8']
};

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://localhost');
  const route = url.pathname;

  if (req.method === 'OPTIONS') return send(res, 204, {});
  if (STATIC[route] && req.method === 'GET') {
    const [file, type] = STATIC[route];
    const full = path.join(__dirname, file);
    if (!fs.existsSync(full)) return send(res, 404, { error: 'Arquivo não encontrado: ' + file });
    res.writeHead(200, { 'Content-Type': type });
    return res.end(fs.readFileSync(full));
  }

  if (TOKEN && req.headers.authorization !== 'Bearer ' + TOKEN) {
    return send(res, 401, { error: 'Não autorizado. Envie Authorization: Bearer <ORCHESTRATOR_TOKEN>.' });
  }

  try {
    if (req.method === 'GET' && route === '/') {
      return send(res, 200, { system: 'KORVIL Híbrido v1', routes: ['/health', '/agents', '/learnings', '/events', '/snapshot', 'POST /learnings', 'POST /tasks'] });
    }
    if (req.method === 'GET' && route === '/health') {
      return send(res, 200, { ok: true, system: 'KORVIL Híbrido v1', agents: orchestrator.agents.size, learnings: orchestrator.ledger.length });
    }
    if (req.method === 'GET' && route === '/agents') return send(res, 200, { agents: orchestrator.listAgents() });
    if (req.method === 'GET' && route === '/learnings') return send(res, 200, { learnings: orchestrator.ledger });
    if (req.method === 'GET' && route === '/events') return send(res, 200, { events: orchestrator.events.slice(-200) });
    if (req.method === 'GET' && route === '/snapshot') return send(res, 200, orchestrator.snapshot());

    const inboxMatch = route.match(/^\/agents\/([^/]+)\/inbox$/);
    if (req.method === 'GET' && inboxMatch) return send(res, 200, { inbox: orchestrator.inbox(decodeURIComponent(inboxMatch[1])) });

    const heartbeatMatch = route.match(/^\/agents\/([^/]+)\/heartbeat$/);
    if (req.method === 'POST' && heartbeatMatch) {
      const body = await readBody(req);
      const result = orchestrator.heartbeat(decodeURIComponent(heartbeatMatch[1]), body.status || 'online');
      save();
      return send(res, 200, result);
    }

    const decideMatch = route.match(/^\/agents\/([^/]+)\/inbox\/([^/]+)$/);
    if (req.method === 'POST' && decideMatch) {
      const body = await readBody(req);
      const result = orchestrator.decideLearning(decodeURIComponent(decideMatch[1]), decodeURIComponent(decideMatch[2]), body.decision);
      save();
      return send(res, 200, result);
    }

    if (req.method === 'POST' && route === '/learnings') {
      const result = orchestrator.publishLearning(await readBody(req));
      save();
      return send(res, result.duplicate ? 200 : 201, result);
    }

    if (req.method === 'POST' && route === '/tasks') {
      const task = await orchestrator.routeTask(await readBody(req));
      save();
      return send(res, 201, { task });
    }

    const completeMatch = route.match(/^\/agents\/([^/]+)\/tasks\/([^/]+)\/complete$/);
    if (req.method === 'POST' && completeMatch) {
      const body = await readBody(req);
      const task = orchestrator.completeTask(decodeURIComponent(completeMatch[1]), decodeURIComponent(completeMatch[2]), body.result || {});
      save();
      return send(res, 200, { task });
    }

    return send(res, 404, { error: 'Rota não encontrada: ' + req.method + ' ' + route });
  } catch (error) {
    return send(res, 400, { error: error.message });
  }
});

server.listen(PORT, () => {
  console.log('KORVIL Híbrido v1 em http://localhost:' + PORT);
  console.log(TOKEN ? 'Proteção por token: ATIVA' : 'Proteção por token: desligada (uso local). Defina ORCHESTRATOR_TOKEN antes de expor na rede.');
});
