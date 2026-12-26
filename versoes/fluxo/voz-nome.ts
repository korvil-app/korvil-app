// Voz por nome, igual Alexa — desenho do dono (2026-12-26):
// falar o nome de qualquer uma das 26 IAs, direto, sem sinal, faz bipar e
// sinalizar que ativou; ela pode responder "estou te ouvindo". Nome comum
// (K-ONVERSA x conversa, APOCALIPSE, OMEGA, cone...) se reconhece pelo
// assunto/contexto: falando só o nome, é chamando ela — ela aguarda ~2
// segundos e só executa quando ele continua o comando ("Ômega, faz tal
// coisa"). Executa ao mesmo tempo em que responde/fala e notifica, todas
// em conjunto, sem fazer ele errar: orientações boas, sem provocar, sem
// trucar, sem ideia ruim — focadas em realizar as ideias/pedidos dele da
// melhor forma, entendendo cada vez melhor o que ele realmente quer,
// perguntando o que ele quer fazer exatamente e já colocando no cérebro/
// FLUXO. Realizou uma forma, vai pra outra mais completa se ele quiser.
//
// Limite honesto: o reconhecimento de fala do navegador transcreve; ele
// não identifica quem fala. O perfil de voz local abaixo aprende tom/
// volume da voz dele nas ativações e sinaliza semelhança, mas não é
// biometria nem trava ninguém — quem manda é ele, no aparelho dele.

export interface IaVozNome { id: string; name: string; falas: string[]; comum?: boolean }

/** Como cada nome soa quando ele fala direto, sem sinal nenhum. */
export const IAS_VOZ_NOME: IaVozNome[] = [
  { id: "genesis", name: "GENESIS", falas: ["genesis", "geneses"] },
  { id: "kor", name: "K-O.R", falas: ["k o r", "kor", "core", "kaor"] },
  { id: "klone", name: "K-LONE", falas: ["k lone", "klone", "clone"] },
  { id: "konversa", name: "K-ONVERSA", falas: ["k onversa", "konversa", "conversa"], comum: true },
  { id: "kod", name: "K-O.D", falas: ["k o d", "kod", "code"] },
  { id: "konector", name: "K-ONECTOR", falas: ["k onector", "konector", "conector", "cone"], comum: true },
  { id: "estrutuario", name: "ESTRUTUARIO", falas: ["estrutuario"] },
  { id: "keditor", name: "K-EDITOR", falas: ["k editor", "keditor", "editor"], comum: true },
  { id: "escrituario", name: "ESCRITUARIO", falas: ["escrituario"] },
  { id: "kbd", name: "K-B.D", falas: ["k b d", "kbd"] },
  { id: "forja", name: "FORJA", falas: ["forja"], comum: true },
  { id: "kuantus", name: "K-UANTUS", falas: ["k uantus", "kuantus", "quantos"] },
  { id: "kafortunado", name: "K-AFORTUNADO", falas: ["k afortunado", "kafortunado", "afortunado"] },
  { id: "kl", name: "K.L", falas: ["k l", "kl", "kaele"] },
  { id: "komfome", name: "K-OMFOME", falas: ["k omfome", "komfome", "com fome"] },
  { id: "kalma", name: "K-ALMA", falas: ["k alma", "kalma", "calma"], comum: true },
  { id: "armagedom", name: "ARMAGEDOM", falas: ["armagedom", "armageddon"] },
  { id: "apocalipse", name: "APOCALIPSE", falas: ["apocalipse"], comum: true },
  { id: "omega", name: "OMEGA", falas: ["omega"], comum: true },
  { id: "sistemak", name: "SISTEMA K", falas: ["sistema k", "sistemak"] },
  { id: "sok", name: "S.O.K", falas: ["s o k", "sok"] },
  { id: "kara", name: "K-ARA", falas: ["k ara", "kara", "cara"], comum: true },
  { id: "korvil", name: "KORVIL", falas: ["korvil", "corvil"] },
  { id: "kai", name: "K-A.I", falas: ["k a i", "kai", "cai"], comum: true },
  { id: "ktp", name: "K-TP", falas: ["k tp", "ktp", "ka te pe"] },
  { id: "alfa", name: "ALFA", falas: ["alfa", "alpha"], comum: true },
];

export const ESPERA_COMANDO_MS = 2000;

export const normVoz = (s: string) =>
  s.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, " ").replace(/\s+/g, " ").trim();

// Palavras que mostram que o nome comum é assunto da frase, não chamado:
// "a conversa de ontem", "o cone de transito", "apocalipse da biblia".
const ASSUNTO_ANTES = new Set(["a", "o", "essa", "esse", "esta", "este", "uma", "um", "minha", "meu", "sobre", "da", "do", "de", "na", "no"]);
const ASSUNTO_DEPOIS = new Set(["de", "da", "do", "das", "dos", "que", "era", "foi", "esta", "tava", "sobre"]);
// Verbos de comando: nome + verbo = chamando e já mandando.
const COMANDO = new Set(["faz", "fazer", "cria", "criar", "mostra", "mostrar", "abre", "abrir", "liga", "ligar", "desliga", "ativa", "ativar", "executa", "executar", "manda", "envia", "salva", "grava", "anota", "lembra", "treina", "cuida", "ve", "olha", "ouve", "escuta", "fala", "responde", "ajuda", "quero", "preciso", "vai", "vem", "entra", "corre", "acelera", "conecta", "atualiza", "organiza", "desenha", "escreve", "le", "busca", "procura", "marca", "agenda", "toca", "para", "continua", "aprofundar", "aprofunda"]);

export interface ChamadaNome {
  iaId: string; iaName: string;
  /** Só o nome: bipou, aguardando ele continuar o comando (~2s). */
  soNome: boolean;
  /** O comando que veio depois do nome, nas palavras dele. */
  comando: string;
  /** Frase inteira ouvida, para o cérebro/FLUXO. */
  frase: string;
}

/**
 * Reconhece a chamada pelo nome no começo da fala (vocativo), com o
 * assunto desambiguando nome comum. Nome no meio de uma frase de assunto
 * ("ontem a conversa foi boa") não chama ninguém.
 */
export function reconhecerChamadaNome(frase: string): ChamadaNome | null {
  const original = frase.trim();
  const norm = normVoz(original);
  if (!norm) return null;
  const palavras = norm.split(" ");
  // Saudações curtas antes do nome não atrapalham: "oi omega", "ei kai".
  const inicio = ["oi", "ei", "ola", "opa", "eai"].includes(palavras[0]) ? 1 : 0;
  const resto = palavras.slice(inicio).join(" ");

  // Nome mais longo primeiro ("sistema k" antes de "kai" solto etc.).
  const candidatos = IAS_VOZ_NOME.flatMap((ia) =>
    ia.falas.map((fala) => ({ ia, fala }))).sort((a, b) => b.fala.length - a.fala.length);

  for (const { ia, fala } of candidatos) {
    if (resto !== fala && !resto.startsWith(fala + " ")) continue;
    const depois = resto.slice(fala.length).trim();
    if (!depois) return { iaId: ia.id, iaName: ia.name, soNome: true, comando: "", frase: original };
    const primeira = depois.split(" ")[0];
    // Nome comum seguido de assunto ("conversa de ontem", "cone de
    // transito", "omega tres" como letra) é assunto, não chamado —
    // a não ser que venha comando junto.
    if (ia.comum && ASSUNTO_DEPOIS.has(primeira) && !COMANDO.has(primeira)) return null;
    // Comando nas palavras dele: tira o nome do começo da frase original.
    const comando = comandoOriginal(original, fala);
    return { iaId: ia.id, iaName: ia.name, soNome: false, comando, frase: original };
  }
  return null;
}

function comandoOriginal(original: string, falaNorm: string): string {
  // Corta as primeiras N palavras (as do nome) preservando o resto dele.
  const n = falaNorm.split(" ").length;
  const partes = original.replace(/^[\s,;:!?.]+/, "").split(/\s+/);
  const semSaudacao = ["oi", "ei", "olá", "opa", "eai"].includes(normVoz(partes[0] ?? ""))
    ? partes.slice(1) : partes;
  return semSaudacao.slice(n).join(" ").replace(/^[\s,;:!?.-]+/, "").trim();
}

/** A frase só menciona a IA como assunto, sem chamar? (para não bipar à toa) */
export function soAssunto(frase: string): boolean {
  const norm = normVoz(frase);
  const palavras = norm.split(" ");
  for (const ia of IAS_VOZ_NOME) {
    if (!ia.comum) continue;
    for (const fala of ia.falas) {
      const i = norm.indexOf(fala);
      if (i <= 0) continue;
      const antes = norm.slice(0, i).trim().split(" ").pop() ?? "";
      if (ASSUNTO_ANTES.has(antes)) return true;
      void palavras;
    }
  }
  return false;
}

// --- Perfil de voz dele (local, aprendendo nas ativações) -----------------
export interface PerfilVozDono { tomMedio: number; volumeMedio: number; amostras: number }
export const perfilVozVazio = (): PerfilVozDono => ({ tomMedio: 0, volumeMedio: 0, amostras: 0 });

export function aprenderVozDono(perfil: PerfilVozDono, tom: number, volume: number): PerfilVozDono {
  if (!(tom > 0) || !(volume > 0)) return perfil;
  const n = perfil.amostras + 1;
  return {
    tomMedio: perfil.tomMedio + (tom - perfil.tomMedio) / n,
    volumeMedio: perfil.volumeMedio + (volume - perfil.volumeMedio) / n,
    amostras: n,
  };
}

/** 0..1 de semelhança com a voz aprendida; sem perfil ainda, neutro. */
export function semelhancaVozDono(perfil: PerfilVozDono, tom: number, volume: number): number {
  if (perfil.amostras < 3 || !(tom > 0)) return 0.5;
  const dTom = Math.abs(Math.log2(tom / perfil.tomMedio));
  const dVol = Math.abs(volume - perfil.volumeMedio);
  return Math.max(0, Math.min(1, 1 - dTom * 1.2 - dVol * 0.8));
}

// --- Orientação boa, sem trucar: realizar a ideia e oferecer a forma
// mais completa, perguntando o que ele quer exatamente. -------------------
export function orientacaoBoa(iaName: string, comando: string): string {
  const ideia = comando.trim();
  if (!ideia) return `Estou te ouvindo. O que você quer que eu faça exatamente?`;
  return `${iaName} fazendo do melhor jeito: ${ideia}. Já coloquei no cérebro e todas estão fazendo juntas. ` +
    `Realizando essa forma, quer que eu vá pra outra mais completa ou ajuste alguma coisa do seu jeito?`;
}

/** Correção de sons/pronúncias do dono, para evitar erro de transcrição:
 *  o que o reconhecedor costuma ouvir errado volta para o nome certo. */
const CORRECOES_VOZ: [RegExp, string][] = [
  [/\bcorvil\b/gi, "KORVIL"], [/\bcone versa\b/gi, "K-ONVERSA"],
  [/\bconversa\b/gi, "K-ONVERSA"], [/\bcone\b/gi, "K-ONECTOR"],
  [/\bclone\b/gi, "K-LONE"], [/\bcore\b/gi, "K-O.R"],
  [/\bcode\b/gi, "K-O.D"], [/\bquantos\b/gi, "K-UANTUS"],
  [/\bcom fome\b/gi, "K-OMFOME"], [/\bcalma\b/gi, "K-ALMA"],
  [/\bcara\b/gi, "K-ARA"], [/\bcai\b/gi, "Kai"],
  [/\barmagedon\b/gi, "ARMAGEDOM"], [/\bgêneses\b/gi, "GENESIS"],
  [/\balpha\b/gi, "ALFA"], [/\bômega\b/gi, "OMEGA"],
];
export function corrigirTranscricao(frase: string): string {
  let s = frase.replace(/\s+/g, " ").trim();
  for (const [re, certo] of CORRECOES_VOZ) s = s.replace(re, certo);
  return s;
}

/** Entre as alternativas do reconhecedor, a melhor: a que chama uma IA
 *  pelo nome; senão a de maior confiança. Sons certos, menos erro. */
export function escolherAlternativa(alts: { transcript: string; confidence?: number }[]): string {
  if (!alts.length) return "";
  const comNome = alts.find((a) => reconhecerChamadaNome(a.transcript));
  if (comNome) return corrigirTranscricao(comNome.transcript);
  const melhor = [...alts].sort((a, b) => (b.confidence ?? 0) - (a.confidence ?? 0))[0];
  return corrigirTranscricao(melhor.transcript);
}
