// Calendário/histórico em cascata do FLUXO — desenho aprovado pelo dono.
//
// Fundação no centro, cada IA com suas prioridades de evolução. Roda local,
// offline, sem gastar; online já publica. A cada 3 minutos todas executam/
// evoluem ao mesmo tempo e já tentam postar nos repositórios (não espera a
// hora). Se não postar (offline), fica na fila comprimida com connect/
// K-ONECTOR (linguagem K, binário leve), na ordem e prioridade do que foi
// executado; ao voltar qualquer internet, manda direto, o mais rápido
// possível. A cada 1 hora compacta a hora e manda texto de confirmação ao
// dono — só de hora em hora, sem falar toda hora.
//
// Cascata sem perder nada e sem pesar: minutos → horas → dias → semanas →
// meses → fases → anos. Hora entra no dia, dia na semana, semana no mês,
// mês na fase, fase no ano, sempre compactando com a linguagem K e sempre
// expansível de volta ao conteúdo exato (lossless, checksum conferido).
//
// Ano em 4 fases + dezembro de refino. Histórico dentro do calendário, na
// linha do tempo. Cópias descentralizadas: sem original única; a cópia
// compactada de todos os repositórios vive dentro de cada repositório e nos
// dispositivos. Atualizar por qualquer cópia (cópia mestre universal)
// propaga de cópia em cópia conferindo erro/divergência em cada connect.
//
// Ponte de envio: a própria chave do aplicativo GitHub do KORVIL já
// configurada no aplicativo. Este módulo NÃO abre nem extrai o cofre e não
// guarda segredo nenhum; quem envia é o aplicativo com a chave dele.

import { codificarK, decodificarK, type EntradaK } from "./linguagem-k";

export const CICLO_MINUTOS_MS = 180_000; // 3 em 3 minutos, todas ao mesmo tempo
export const CONFIRMACAO_HORA_MS = 3_600_000; // texto ao dono só de hora em hora

export const PONTE_CHAVE = {
  // Desenho do dono: a chave é o código-chave de acesso (acesso direto).
  // APOCALIPSE (pernas) acelera e leva rapidão; OMEGA (pés) é quem entra
  // nos lugares — sem a chave do código ele não entra, com ela entra
  // direto, tipo entrar numa casa. Permissão uma vez só; depois funciona
  // automaticamente, sem ficar ativando/pedindo de novo.
  tipo: "codigo-chave de acesso direto",
  fonte: "chave do aplicativo GitHub do KORVIL já configurada no aplicativo",
  movel: true, // própria de cada pessoa, não fixa nem permanente
  permissaoUmaVez: true, // concedida uma vez, depois entra direto sozinho
  extrairDoCofre: false,
  guardaSegredo: false,
} as const;

/** OMEGA só entra com o código-chave: sem chave não entra (fica na fila
 *  comprimida, sem perder nada); com a chave já concedida uma vez, entra
 *  direto e automático, sem pedir/ativar de novo. */
export function omegaPodeEntrar(temCodigoChave: boolean): boolean {
  return temCodigoChave;
}

// ---------------------------------------------------------------- fases
export type FaseAno = {
  numero: 1 | 2 | 3 | 4 | 0;
  nome: string;
  meses: number[]; // 1-12
  sentido: string;
};

export const FASES_ANO: FaseAno[] = [
  { numero: 1, nome: "Adaptação", meses: [1, 2], sentido: "pensando, testando, estudando — sem pressa e sem atraso" },
  { numero: 2, nome: "Produção", meses: [3, 4, 5], sentido: "fazendo acontecer" },
  { numero: 3, nome: "Sustentação", meses: [6, 7, 8], sentido: "mantendo o que ficou bom, sem deixar bugar, preparando a fase final" },
  { numero: 4, nome: "Aplicação", meses: [9, 10, 11], sentido: "uso final, revisado, confirmado sem erro" },
  { numero: 0, nome: "Refino", meses: [12], sentido: "reflete, fecha o ano e leva a evolução confirmada ao ano seguinte, com metas novas" },
];

export function faseDoMes(mes: number): FaseAno {
  return FASES_ANO.find((f) => f.meses.includes(mes)) ?? FASES_ANO[0];
}

// ------------------------------------------------------------- registros
export type RegistroCiclo = {
  id: string;
  at: string; // ISO
  ia: string;
  prioridade: number; // menor = antes na fila
  resumo: string;
  dados?: unknown;
};

const pad = (n: number) => String(n).padStart(2, "0");

/** Pastas separadas da cascata para um instante (linha do tempo). */
export function caminhoCascata(at: Date | string) {
  const d = typeof at === "string" ? new Date(at) : at;
  const ano = d.getFullYear(), mes = d.getMonth() + 1, dia = d.getDate();
  const hora = d.getHours(), minuto = d.getMinutes();
  // Semana domingo–sábado: domingo que abre a semana do dia.
  const domingo = new Date(ano, mes - 1, dia - d.getDay());
  const semana = `${domingo.getFullYear()}-${pad(domingo.getMonth() + 1)}-${pad(domingo.getDate())}`;
  const fase = faseDoMes(mes);
  const base = `calendario/anos/${ano}`;
  return {
    ano: base,
    fase: `${base}/fases/fase-${fase.numero}-${fase.nome.toLowerCase()}`,
    mes: `${base}/meses/${ano}-${pad(mes)}`,
    semana: `${base}/semanas/semana-${semana}`,
    dia: `${base}/dias/${ano}-${pad(mes)}-${pad(dia)}`,
    hora: `${base}/horas/${ano}-${pad(mes)}-${pad(dia)}T${pad(hora)}`,
    minuto: `${base}/minutos/${ano}-${pad(mes)}-${pad(dia)}T${pad(hora)}:${pad(minuto)}`,
    faseNome: fase.nome,
  };
}

// ------------------------------------------------- compactação lossless
function checksum(bytes: Uint8Array): string {
  let h1 = 0x811c9dc5, h2 = 0x01000193;
  for (const b of bytes) { h1 = Math.imul(h1 ^ b, 0x01000193) >>> 0; h2 = Math.imul(h2 + b, 0x85ebca6b) >>> 0; }
  return h1.toString(16).padStart(8, "0") + h2.toString(16).padStart(8, "0");
}

export type PacoteNivel = {
  nivel: string;
  pasta: string;
  registros: number;
  bytesOriginais: number;
  bytesCompactados: number;
  checksum: string;
  bytes: Uint8Array; // connect/linguagem K: leve, binário, sem perda
};

async function entropia(bytes: Uint8Array, desfazer = false): Promise<Uint8Array> {
  try {
    const Ctor = (globalThis as Record<string, unknown>)[
      desfazer ? "DecompressionStream" : "CompressionStream"] as typeof CompressionStream | undefined;
    if (!Ctor) return bytes;
    const stream = new Blob([bytes as BlobPart]).stream().pipeThrough(new Ctor("gzip"));
    return new Uint8Array(await new Response(stream).arrayBuffer());
  } catch { return bytes; }
}

/** Compacta registros de um nível: linguagem K + entropia, como o connect v2. */
export async function compactarNivel(nivel: string, pasta: string, registros: RegistroCiclo[]): Promise<PacoteNivel> {
  const entradas: EntradaK[] = registros.map((r) => ({
    nome: `${pasta}/${r.id}.json`,
    tipo: "registro-ciclo",
    dados: new TextEncoder().encode(JSON.stringify(r)),
  }));
  const { bytes: pacoteK } = codificarK(entradas);
  const bytes = await entropia(pacoteK);
  return {
    nivel, pasta, registros: registros.length,
    bytesOriginais: entradas.reduce((s, e) => s + e.dados.length, 0),
    bytesCompactados: bytes.length,
    checksum: checksum(bytes),
    bytes,
  };
}

/** Expande de volta ao conteúdo exato; checksum errado = erro, nada se perde calado. */
export async function expandirNivel(pacote: PacoteNivel): Promise<RegistroCiclo[]> {
  if (checksum(pacote.bytes) !== pacote.checksum) throw new Error(`checksum divergente em ${pacote.pasta}`);
  return decodificarK(await entropia(pacote.bytes, true)).map((e) => JSON.parse(new TextDecoder().decode(e.dados)) as RegistroCiclo);
}

const NIVEIS = ["minuto", "hora", "dia", "semana", "mes", "fase", "ano"] as const;

/**
 * Cascata inteira: agrupa os registros em cada nível (minutos→…→anos) e
 * compacta cada pasta. O histórico fica dentro do calendário, na linha do
 * tempo; qualquer nível expande de volta sem perder nada.
 */
export async function compactarCascata(registros: RegistroCiclo[]): PacoteNivel[] {
  const pacotes: PacoteNivel[] = [];
  for (const nivel of NIVEIS) {
    const grupos = new Map<string, RegistroCiclo[]>();
    for (const r of registros) {
      const pasta = caminhoCascata(r.at)[nivel];
      grupos.set(pasta, [...(grupos.get(pasta) ?? []), r]);
    }
    for (const [pasta, regs] of [...grupos.entries()].sort()) {
      pacotes.push(await compactarNivel(nivel, pasta, regs));
    }
  }
  return pacotes;
}

// ------------------------------------------------------------ fila offline
export type Enviador = (registro: RegistroCiclo) => Promise<boolean>;

/**
 * Fila comprimida offline: ordem de execução, prioridade primeiro. A cada
 * ciclo de 3 minutos já tenta postar; o que não postar fica na fila e, ao
 * voltar internet, manda direto na ordem. Nada se perde: item só sai da
 * fila depois do envio confirmado.
 */
export class FilaOffline {
  private itens: RegistroCiclo[] = [];
  private seq = new Map<string, number>();
  private contador = 0;

  enfileirar(registro: RegistroCiclo): void {
    if (this.itens.some((i) => i.id === registro.id)) return; // sem duplicar
    this.seq.set(registro.id, this.contador++);
    this.itens.push(registro);
    this.itens.sort((a, b) =>
      a.prioridade - b.prioridade || (this.seq.get(a.id)! - this.seq.get(b.id)!));
  }

  get tamanho(): number { return this.itens.length; }
  pendentes(): RegistroCiclo[] { return [...this.itens]; }

  /** Tenta enviar tudo agora (online). Para no primeiro erro, mantendo a ordem. */
  async tentarEnviar(enviar: Enviador): Promise<{ enviados: string[]; restantes: number }> {
    const enviados: string[] = [];
    while (this.itens.length) {
      const item = this.itens[0];
      let ok = false;
      try { ok = await enviar(item); } catch { ok = false; }
      if (!ok) break;
      this.itens.shift();
      enviados.push(item.id);
    }
    return { enviados, restantes: this.itens.length };
  }

  /** Fila guardada compactada (connect) para sobreviver offline no aparelho. */
  compactar(): Promise<PacoteNivel> {
    return compactarNivel("fila", "calendario/fila-offline", this.itens);
  }

  static async restaurar(pacote: PacoteNivel): Promise<FilaOffline> {
    const fila = new FilaOffline();
    for (const r of await expandirNivel(pacote)) fila.enfileirar(r);
    return fila;
  }
}

// ------------------------------------------------- confirmação de hora em hora
/** Texto ao dono só de hora em hora; nos ciclos de 3 minutos, silêncio. */
export function deveConfirmar(ultimaConfirmacaoMs: number | null, agoraMs: number): boolean {
  return ultimaConfirmacaoMs == null || agoraMs - ultimaConfirmacaoMs >= CONFIRMACAO_HORA_MS;
}

export function mensagemConfirmacaoHora(args: {
  ciclos: number; enviados: number; naFila: number; fase: FaseAno;
}): string {
  return `FLUXO · 1 hora: ${args.ciclos} ciclos de 3 minutos executados, ` +
    `${args.enviados} postados nos repositórios, ${args.naFila} na fila comprimida. ` +
    `Fase ${args.fase.numero || "Refino"} — ${args.fase.nome}. Nada perdido.`;
}

// ------------------------------------------- cópias descentralizadas/connect
export type CopiaConnect = {
  onde: string; // repositório ou dispositivo (celular/computador)
  checksum: string;
  registros: RegistroCiclo[];
};

/**
 * Cópia mestre universal: atualizar por qualquer cópia propaga de cópia em
 * cópia. Cada connect é conferido (checksum dos registros); divergência não
 * apaga nada — junta tudo por id, sem perder, e marca o que divergiu para
 * revisão. Sem original única: todas terminam iguais.
 */
export function propagarCopias(copias: CopiaConnect[]): {
  copias: CopiaConnect[]; divergencias: string[]; totalRegistros: number;
} {
  const porId = new Map<string, RegistroCiclo>();
  const divergencias: string[] = [];
  for (const copia of copias) {
    const esperado = checksum(new TextEncoder().encode(
      copia.registros.map((r) => r.id).sort().join("|")));
    if (copia.checksum && copia.checksum !== esperado) {
      divergencias.push(`${copia.onde}: checksum do connect não bate — conferido e juntado sem apagar`);
    }
    for (const r of copia.registros) {
      const atual = porId.get(r.id);
      if (!atual) porId.set(r.id, r);
      else if (JSON.stringify(atual) !== JSON.stringify(r)) {
        divergencias.push(`${copia.onde}: registro ${r.id} divergente — mantidas as duas versões`);
        porId.set(`${r.id}@${copia.onde}`, r);
      }
    }
  }
  const todos = [...porId.values()].sort((a, b) => a.at.localeCompare(b.at));
  const checksumFinal = checksum(new TextEncoder().encode(
    todos.map((r) => r.id).sort().join("|")));
  return {
    copias: copias.map((c) => ({ onde: c.onde, checksum: checksumFinal, registros: todos })),
    divergencias,
    totalRegistros: todos.length,
  };
}

export function checksumCopia(registros: RegistroCiclo[]): string {
  return checksum(new TextEncoder().encode(registros.map((r) => r.id).sort().join("|")));
}

// ------------------------------------- prioridade do dono + velocidade flash
// Regra do dono: quando ele falar/pedir alguma coisa, principalmente na
// hora, as IAs terminam a tarefa atual e em seguida executam exatamente os
// pedidos dele na frente de tudo, independente de ser pouco ou muito.
// Acabando os pedidos dele e ele não pedindo mais nada, voltam a continuar
// as tarefas delas. Sempre acelerar o que estão fazendo — o mais rápido
// possível, instantâneo, rapidíssimo, flash: execução, postagem,
// propagação entre cópias e atendimento dos pedidos dele.

export type Tarefa = { id: string; origem: "dono" | "ias"; executar: () => Promise<void> | void };

export class AgendaPrioridadeDono {
  private atual: Tarefa | null = null;
  private filaDono: Tarefa[] = [];
  private filaIas: Tarefa[] = [];
  private rodando = false;

  /** Pedido do dono: entra na frente de tudo das IAs, logo após a atual. */
  pedir(tarefa: Omit<Tarefa, "origem">): void {
    this.filaDono.push({ ...tarefa, origem: "dono" });
    void this.girar();
  }

  /** Tarefa própria das IAs: continua quando não houver pedido do dono. */
  agendar(tarefa: Omit<Tarefa, "origem">): void {
    this.filaIas.push({ ...tarefa, origem: "ias" });
    void this.girar();
  }

  get pendentesDono(): number { return this.filaDono.length; }
  get pendentesIas(): number { return this.filaIas.length; }

  private async girar(): Promise<void> {
    if (this.rodando) return; // a atual termina; a próxima já é do dono
    this.rodando = true;
    try {
      for (;;) {
        // Flash: sem espera entre tarefas; dono sempre primeiro.
        this.atual = this.filaDono.shift() ?? this.filaIas.shift() ?? null;
        if (!this.atual) break;
        await this.atual.executar();
      }
    } finally {
      this.atual = null;
      this.rodando = false;
      if (this.filaDono.length || this.filaIas.length) void this.girar();
    }
  }

  /** Espera a agenda esvaziar (para prova/teste), sem travar quem chama. */
  async aguardarVazia(): Promise<void> {
    while (this.rodando || this.filaDono.length || this.filaIas.length) {
      await new Promise((r) => setTimeout(r, 1));
    }
  }
}

/**
 * Postagem flash: envia a fila em paralelo (tudo de uma vez), mas só tira
 * da fila o que confirmou, na ordem — rápido sem perder nada nem bagunçar.
 */
export async function enviarFlash(fila: FilaOffline, enviar: Enviador): Promise<{ enviados: string[]; restantes: number }> {
  const itens = fila.pendentes();
  const resultados = await Promise.all(itens.map(async (item) => {
    try { return await enviar(item); } catch { return false; }
  }));
  // Confirma em ordem: para no primeiro que não confirmou.
  const enviados: string[] = [];
  for (let i = 0; i < itens.length && resultados[i]; i++) enviados.push(itens[i].id);
  if (enviados.length) await fila.tentarEnviar(async (item) => enviados.includes(item.id));
  return { enviados, restantes: fila.tamanho };
}

// --------------------------------- prioridades primárias de cada IA
// Fundação no centro, cada IA com sua prioridade de evolução. Reforço do
// dono: APOCALIPSE é as pernas — quem corre, acelera o funcionamento, faz
// o fluxo ir de um lado pro outro rapidão; OMEGA é os pés — o ir e o
// concluir. Na fila da cascata eles vêm logo depois do dono: APOCALIPSE
// acelera a postagem/propagação e OMEGA fecha/conclui cada ciclo.
export const PRIORIDADES_IA: Record<string, { prioridade: number; papel: string }> = {
  apocalipse: { prioridade: 1, papel: "pernas: corre, acelera o funcionamento e leva o fluxo de um lado pro outro rapidão até a porta" },
  omega: { prioridade: 1, papel: "pés: o ir e o concluir — entra nos lugares com o código-chave de acesso direto (sem a chave não entra; com ela, entra direto, permissão uma vez só)" },
};

/** Prioridade na fila: dono 0, pernas/pés 1, demais IAs 2. */
export function prioridadeCascata(origem: string, iaId?: string): number {
  if (origem === "manual" || origem === "pedido") return 0; // pedido do dono, na frente
  if (origem === "botao") return 1;
  return (iaId && PRIORIDADES_IA[iaId]?.prioridade) || 2;
}

/** Não é só um lugar nem só uma conta: o código-chave de acesso direto
 *  vale para todos os lugares possíveis que o dono permitiu — todas as
 *  contas no mesmo site também, todas as conexões funcionando com a
 *  chave passando o código. Cada conexão permitida uma vez entra direto
 *  e automática dali em diante; a que não foi permitida, o OMEGA não
 *  entra nela (fica na fila, sem perder nada). */
export type ConexaoChave = { id: string; escopo: string; estado: string };

export function conexoesComChave<T extends ConexaoChave>(entradas: T[]): T[] {
  return entradas.filter((e) => e.estado === "para-sempre");
}

export function omegaEntraEm(entradas: ConexaoChave[], id: string): boolean {
  return conexoesComChave(entradas).some((e) => e.id === id);
}

/** Criações de tudo em cascata: criar árvore, imagem, pé, função de
 *  funcionar, tudo de tudo — cada criação vira registro do calendário e
 *  compacta com código K junto dos ciclos, sem perder nada. Quem ouve é
 *  o K-LONE (reconhecimento da voz/palavras do dono), quem vê é o K-O.R
 *  (visão); todos funcionando ao mesmo tempo, cada um com suas
 *  prioridades: dono 0, sentidos/pernas/pés 1, demais IAs 2. */
export const PRIORIDADES_SENTIDOS: Record<string, { ia: string; prioridade: number; papel: string }> = {
  ouvido: { ia: "K-LONE", prioridade: 1, papel: "ouve e reconhece a voz/palavras do dono" },
  visao: { ia: "K-O.R", prioridade: 1, papel: "vê pela câmera e reconhece imagem/ambiente" },
};

export function registroCriacao(args: {
  id: string; at: string; ia: string; titulo: string; tipo: string;
  pedido?: string; sentidos?: string[];
}): RegistroCiclo {
  return {
    id: args.id,
    at: args.at,
    ia: args.ia,
    prioridade: 0, // criação pedida pelo dono: na frente
    resumo: `criação em cascata: ${args.titulo}`,
    dados: {
      raw: (args.pedido ?? args.titulo).slice(0, 2000),
      tipo: args.tipo, criacao: args.titulo,
      sentidos: args.sentidos ?? [],
      pasta: caminhoCascata(args.at).minuto,
      fase: caminhoCascata(args.at).faseNome,
    },
  };
}

export function registroSentido(args: {
  id: string; at: string; sentido: "ouvido" | "visao"; descricao: string;
}): RegistroCiclo {
  const dono = PRIORIDADES_SENTIDOS[args.sentido];
  return {
    id: args.id,
    at: args.at,
    ia: dono.ia,
    prioridade: dono.prioridade,
    resumo: `${dono.ia} ${dono.papel}: ${args.descricao}`.slice(0, 200),
    dados: {
      raw: args.descricao.slice(0, 2000), sentido: args.sentido,
      pasta: caminhoCascata(args.at).minuto,
      fase: caminhoCascata(args.at).faseNome,
    },
  };
}
