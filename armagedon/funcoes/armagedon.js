// ARMAGEDON — coração do KORVIL: pulso, vigia e correção.
// Não é todo dia: é toda hora que precisar — no pulso, no evento, na ordem.
// Reaproveita chave-de-acesso (K- conteúdo -K) e K-ONECTOR; offline principal.
export const ARMAGEDON = Object.freeze({
  nome: 'Armagedon', parte: 'coração do corpo KORVIL',
  regra: 'conferir de olho, analisar e corrigir sozinho para não dar erro; nunca apagar nem duplicar',
  quando: 'toda hora que precisar: pulso, mudança de arquivo, erro, volta da internet ou ordem do Criador',
  ligacoes: ['chave-de-acesso/korvil-no-codigo-chave.js','K-ONECTOR','sumário = escrituário','biblioteca','pesos do Alfa'],
});
const norm = s => String(s||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'');
// Vigia: confere lista de arquivos contra o índice esperado.
export function vigiar(esperados=[], presentes=[]) {
  const p = new Set(presentes.map(norm));
  const faltando = esperados.filter(e => !p.has(norm(e)));
  const vistos = {}, duplicados = [];
  for (const f of presentes) { const k = norm(f); if (vistos[k]) duplicados.push(f); vistos[k] = 1; }
  return { ok: !faltando.length && !duplicados.length, faltando, duplicados, total: presentes.length };
}
// Correção: plano seguro, só adicionar/atualizar por cima, nunca apagar.
export function planoCorrecao(relatorio) {
  const acoes = [];
  for (const f of relatorio.faltando||[]) acoes.push({ tipo:'adicionar', arquivo:f, apagar:false });
  for (const f of relatorio.duplicados||[]) acoes.push({ tipo:'organizar-sem-apagar', arquivo:f, apagar:false });
  return { acoes, regra:'versão nova por cima; nada apagado; um commit por repositório' };
}
// Alerta: só chama o Criador se houver erro ou correção.
export function alerta(relatorio) {
  if (relatorio.ok) return { chamar:false, texto:'Armagedon: tudo certo, pulso normal.' };
  return { chamar:true, texto:`Armagedon: faltando ${(relatorio.faltando||[]).length}, duplicados ${(relatorio.duplicados||[]).length}. Corrigindo sem apagar.` };
}
// Fila offline: guarda e sincroniza sozinha quando a internet voltar.
export function criarFila() {
  const itens = [];
  return {
    guardar(item){ itens.push({item, quando:Date.now(), estado:'esperando-internet'}); return itens.length; },
    pendentes(){ return itens.filter(i=>i.estado==='esperando-internet'); },
    sincronizar(enviar){ let n=0; for(const i of itens){ if(i.estado==='esperando-internet' && enviar(i.item)){ i.estado='sincronizado'; n++; } } return n; },
  };
}
// Pulso: uma batida confere, planeja correção e decide alerta.
export function pulso(esperados, presentes) {
  const relatorio = vigiar(esperados, presentes);
  return { relatorio, correcao: planoCorrecao(relatorio), alerta: alerta(relatorio) };
}
export function testeOffline() {
  const bom = pulso(['a.js','b.js'], ['a.js','b.js']);
  const ruim = pulso(['a.js','b.js'], ['a.js','a.js']);
  const fila = criarFila(); fila.guardar({acao:'postar'});
  const sinc = fila.sincronizar(()=>true);
  const ok = bom.relatorio.ok && !bom.alerta.chamar && !ruim.relatorio.ok && ruim.alerta.chamar
    && ruim.correcao.acoes.every(a=>a.apagar===false) && sinc===1 && fila.pendentes().length===0;
  return { ok, detalhe:{ bom:bom.alerta.texto, ruim:ruim.alerta.texto } };
}
