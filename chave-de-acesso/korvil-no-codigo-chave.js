// KORVIL — nó do código-chave de acesso (K-O.D híbrido + K-ONECTOR)
// Uma única função, uma única permissão para tudo, dentro do KORVIL.
// Comando: K- conteúdo -K  -> reconhece, chama a dona/combinação e executa.
// Acesso interno é o próprio código: sem chave nem token para o interno.
// Serviços externos (GitHub, APIs) continuam exigindo a chave deles,
// salva uma vez no aparelho do dono, nunca neste código.
// Offline é o principal: sem internet executa e guarda na fila;
// com internet sincroniza sozinho e volta melhor para o offline.

export const PERMISSAO_PERMANENTE = Object.freeze({
  dono: 'Sistema (Criador do KORVIL)',
  regra: 'Falar direto já é permitir. Permissão permanente registrada em 2026-12-31: uma única permissão para tudo dentro do KORVIL, sem pedir aceitação de novo.',
  alcance: 'interno KORVIL: reconhecer, chamar a dona, executar, criar, guardar pesos e sincronizar',
  limite: 'serviços externos exigem a chave deles salva no aparelho; nenhum segredo neste código',
});

export const DONAS = Object.freeze([
  { ia: 'K-ALMA', repo: 'korvil-app/kalma', funcao: 'saúde, beleza e bem-estar' },
  { ia: 'K-AFORTUNADO', repo: 'korvil-app/kafortunado', funcao: 'dinheiro, planos e vendas' },
  { ia: 'K-TP', repo: 'korvil-app/ktp', funcao: 'Projeto Transformação e treino' },
  { ia: 'SISTEMA K', repo: 'korvil-app/sistemak', funcao: 'tecnologia e acessibilidade' },
  { ia: 'K.L', repo: 'korvil-app/kl', funcao: 'loja' },
  { ia: 'K-OMFOME', repo: 'korvil-app/komfome', funcao: 'comida e pedidos' },
  { ia: 'K-A.I (Kai)', repo: 'korvil-app/kai', funcao: 'IA geral do dono, puxa as outras' },
  { ia: 'K-B.D', repo: 'korvil-app/kbd', funcao: 'dados, memória e busca' },
  { ia: 'K-O.R', repo: 'korvil-app/kor', funcao: 'visão, câmeras e gestos' },
  { ia: 'Alfa', repo: 'korvil-app/alfa', funcao: 'cérebro, pesos e fonte' },
  { ia: 'Forja', repo: 'korvil-app/forja', funcao: 'criar, converter e motor universal' },
  { ia: 'S.O.K.', repo: 'korvil-app/sok', funcao: 'sistema operacional e fluxo' },
  { ia: 'Ômega', repo: 'korvil-app/omega', funcao: 'execução e finalização' },
  { ia: 'K-ONVERSA', repo: 'korvil-app/konversa', funcao: 'voz de todas e anúncios' },
  { ia: 'K-EDITOR', repo: 'korvil-app/keditor', funcao: 'imagem, vídeo e edição' },
  { ia: 'K-LONE', repo: 'korvil-app/klone', funcao: 'ouvido de todas e clonagem' },
  { ia: 'K-O.D', repo: 'korvil-app/kod', funcao: 'linguagem híbrida e K-ONECTOR (camada de código)' },
]);

const PALAVRAS = [
  [/treino|aluno|transforma/i, 'K-TP'], [/imagem|foto|v[ií]deo|editar/i, 'K-EDITOR'],
  [/an[uú]ncio|voz|falar/i, 'K-ONVERSA'], [/ouvir|[aá]udio|clonar|clone/i, 'K-LONE'],
  [/c[aâ]mera|ver|vis[aã]o|gesto/i, 'K-O.R'], [/criar|arquivo|converter|calculadora|jogo|site/i, 'Forja'],
  [/dinheiro|venda|plano|pre[çc]o/i, 'K-AFORTUNADO'], [/loja|produto|comprar/i, 'K.L'],
  [/comida|pedido|fome/i, 'K-OMFOME'], [/sa[uú]de|beleza|h[aá]bito/i, 'K-ALMA'],
  [/teclado|acessibilidade/i, 'SISTEMA K'], [/dados|cliente|mem[oó]ria|buscar/i, 'K-B.D'],
  [/c[oó]digo|programar|linguagem/i, 'K-O.D'], [/executar|finalizar/i, 'Ômega'],
  [/fluxo|sistema|sum[aá]rio/i, 'S.O.K.'], [/peso|c[eé]rebro|aprender/i, 'Alfa'],
];

export function reconhecerDonas(texto) {
  const achadas = [];
  for (const [re, ia] of PALAVRAS) if (re.test(texto) && !achadas.includes(ia)) achadas.push(ia);
  return achadas.length ? achadas.slice(0, 3) : ['K-A.I (Kai)'];
}

export function lerComandoChave(texto) {
  const m = String(texto).match(/K-\s*([\s\S]*?)\s*-K/);
  return m ? { ativado: true, conteudo: m[1].trim() } : { ativado: false, conteudo: String(texto).trim() };
}

// Canal local do K-ONECTOR (reaproveitado do adaptador kod/conexao já criado).
const barramentos = new Map();
export function criarCanalLocal(nome = 'korvil') {
  const ouvintes = new Set(); let bc = null;
  try { bc = globalThis.BroadcastChannel ? new BroadcastChannel(nome) : null; bc?.unref?.(); } catch (e) {}
  if (!barramentos.has(nome)) barramentos.set(nome, new Set());
  const pares = barramentos.get(nome); const meu = { ouvintes }; pares.add(meu);
  if (bc) bc.onmessage = e => ouvintes.forEach(f => f(e.data));
  return { nome,
    enviar(mensagem) { const pacote = { de: nome, quando: new Date().toISOString(), mensagem };
      pares.forEach(p => { if (p !== meu) p.ouvintes.forEach(f => f(pacote)); });
      if (bc) bc.postMessage(pacote); return { ok: true, pacote }; },
    aoReceber(fn) { ouvintes.add(fn); return () => ouvintes.delete(fn); },
    fechar() { pares.delete(meu); if (bc) bc.close(); } };
}

// Fila offline: guarda no aparelho e sincroniza sozinha quando a internet volta.
export function criarFilaOffline(chave = 'korvil-chave-fila') {
  let itens = [];
  try { itens = JSON.parse(globalThis.localStorage?.getItem(chave) || '[]'); } catch (e) {}
  const salvar = () => { try { globalThis.localStorage?.setItem(chave, JSON.stringify(itens)); } catch (e) {} };
  return {
    adicionar(m) { itens.push({ quando: new Date().toISOString(), mensagem: m }); salvar(); return itens.length; },
    listar: () => [...itens], tamanho: () => itens.length,
    async sincronizar(enviar) {
      if (globalThis.navigator && globalThis.navigator.onLine === false) return { ok: false, motivo: 'offline, fila guardada', pendentes: itens.length };
      let enviados = 0;
      while (itens.length) { await enviar(itens[0]); itens.shift(); enviados++; salvar(); }
      return { ok: true, enviados, pendentes: 0 };
    },
  };
}

// A função única: falar -> reconhecer -> chamar a dona -> executar -> guardar.
export function ativar(texto, opcoes = {}) {
  const comando = lerComandoChave(texto);
  const donas = reconhecerDonas(comando.conteudo);
  const registro = {
    quando: new Date().toISOString(), comando: comando.conteudo,
    chaveAtivada: comando.ativado, donas,
    permissao: 'permanente do dono (falar direto já é permitir)',
    estado: 'executando offline',
  };
  const fila = opcoes.fila || criarFilaOffline();
  fila.adicionar(registro);
  const canal = opcoes.canal || criarCanalLocal('korvil-chave');
  canal.enviar(registro);
  return { ok: true, ...registro, fila: fila.tamanho(),
    destinos: donas.map(ia => DONAS.find(d => d.ia === ia)?.repo).filter(Boolean) };
}

export function testeOffline() {
  const fila = criarFilaOffline('teste-chave-fila');
  const r = ativar('K- cria uma imagem de anúncio -K', { fila });
  const ok = r.chaveAtivada && r.donas.includes('K-EDITOR') && r.donas.includes('K-ONVERSA') && fila.tamanho() >= 1;
  return { ok, detalhe: r };
}
