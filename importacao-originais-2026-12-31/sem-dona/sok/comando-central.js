// Combinado: só conecta por comandos. Cada código continua no repo da IA dona.
// No GitHub Pages, troque os caminhos relativos pelas URLs públicas de cada repo.
import { pesquisar } from '../repos/kbd/pesquisa-rapida/pesquisar.js';
import { lerFonte } from '../repos/kbd/pesquisa-rapida/ler-fontes.js';
import { guardarCache, lerCache } from '../repos/kbd/pesquisa-rapida/cache-fontes.js';
import { extrairConteudo } from '../repos/klone/extrair-conteudo/extrair.js';
import { resumir } from '../repos/kai/resumir-especialista/resumir.js';
import { falar } from '../repos/konversa/entregar-voz/entregar.js';

export async function executarPesquisaCombinada({ assunto, iaPedido = 'kai', nicho = 'geral', falarResposta = false, config = {} } = {}) {
  const chave = iaPedido + ':' + String(assunto || '').toLowerCase().trim();
  const cache = lerCache(chave);
  if (cache) return { ...cache, doCache: true };
  const busca = await pesquisar(assunto, config);              // K-B.D
  if (!busca.ok) return { ok: false, motivo: busca.motivo, fontes: [] };
  const fontes = [];
  for (const fonte of busca.fontes.slice(0, 3)) {
    const leitura = await lerFonte(fonte);                       // K-B.D lê
    if (leitura.ok) {
      const extraido = extrairConteudo(leitura.html, fonte.url); // K-LONE extrai
      fontes.push({ ...fonte, titulo: extraido.titulo || fonte.titulo, texto: extraido.texto.slice(0, 1200) });
    } else {
      fontes.push(fonte); // usa o resumo da busca, sem inventar o resto
    }
  }
  const resposta = await resumir(assunto, fontes, { ...config, nicho }); // Kai resume
  const resultado = { ok: true, assunto, iaPedido, nicho, resposta, fontes: fontes.map(f => ({ titulo: f.titulo, url: f.url, origem: f.origem || '' })) };
  guardarCache(chave, resultado);
  if (falarResposta) falar(resposta);                            // K-ONVERSA fala
  return resultado;
}
