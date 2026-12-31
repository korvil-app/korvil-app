import { testeOffline, ativar, lerComandoChave } from './korvil-no-codigo-chave.js';
const t = testeOffline();
console.log('testeOffline:', t.ok ? 'OK' : 'FALHOU', JSON.stringify(t.detalhe.donas));
console.log('comando:', JSON.stringify(lerComandoChave('K- ponha um quadrado no meio da tela -K')));
console.log('ativar:', JSON.stringify(ativar('K- programa o código de uma lista de alunos -K').donas));
if (!t.ok) process.exit(1);
