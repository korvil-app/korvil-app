import { testeOffline, pulso } from './armagedon.js';
const t = testeOffline();
console.log('testeOffline:', t.ok ? 'OK' : 'FALHOU', JSON.stringify(t.detalhe));
console.log('pulso:', JSON.stringify(pulso(['index.json'],['index.json']).alerta));
if (!t.ok) process.exit(1);
