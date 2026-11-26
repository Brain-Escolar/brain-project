/**
 * Cor do sistema escolhida pela escola (tela Escola, /escola).
 *
 * A escola escolhe qualquer cor (#RRGGBB). O backend guarda a cor escolhida, e
 * os outros tons saem dela aqui, ao exibir:
 *   - as 9 sugestões têm os tons feitos à mão (a primeira é o azul de theme.ts,
 *     intocado, para a escola que não mexe não ver diferença);
 *   - qualquer outra cor é derivada em OKLCH com as mesmas relações entre os
 *     tons do azul Brain.
 *
 * Contraste: a cor primária leva texto branco (botões) e vira texto sobre o
 * fundo (links) e sobre o fundo tênue (chips), então precisa de 4,5:1 nos dois.
 * Cor clara demais é escurecida até o tom legível mais próximo, mantendo o
 * matiz, e a tela Escola avisa qual tom será usado. No escuro, a cor mira a
 * mesma luminância do azul de hoje (≥ 4,5:1 sobre os fundos escuros); o fim do
 * gradiente do login tem ≥ 4,5:1 com o texto branco.
 */

export const COR_PADRAO = "#1E4BC8";

/** Onde o navegador guarda a última cor aplicada e o CSS dela, para a próxima carga já abrir nela. */
export const CHAVE_COR_ESCOLA = "brain_cor_escola";
export const CHAVE_CSS_COR_ESCOLA = "brain_cor_escola_css";
/** O <style> com os tokens da cor; o script do <head> e o CorEscolaContext usam o mesmo. */
export const ID_ESTILO_COR_ESCOLA = "cor-escola";

interface TonsClaro {
  primary: string;
  primaryHover: string;
  primaryActive: string;
  primarySubtle: string;
  primarySubtleHover: string;
  secondary: string;
  secondaryStrong: string;
}

export interface PaletaEscola {
  claro: TonsClaro;
  /** No escuro, um tom mais claro da mesma cor; os fundos tênues saem dele. */
  escuro: { primary: string; primaryHover: string };
  /** Painel da marca no login: início, meio (a cor) e fim. */
  gradiente: readonly [string, string, string];
  /** Documentos impressos (boletim e histórico): a linha do cabeçalho é a primária. */
  folhaCabecalho: string;
}

export interface SugestaoDeCor {
  nome: string;
  paleta: PaletaEscola;
}

/** Atalhos da tela Escola, com os tons ajustados à mão. A cor de cada um é `paleta.claro.primary`. */
export const SUGESTOES: readonly SugestaoDeCor[] = [
  {
    nome: "Azul Brain",
    paleta: {
      claro: {
        primary: "#1E4BC8",
        primaryHover: "#1A40AB",
        primaryActive: "#1B3784",
        primarySubtle: "#EEF3FE",
        primarySubtleHover: "#DCE6FD",
        secondary: "#6A8CEB",
        secondaryStrong: "#3A5DD1",
      },
      escuro: { primary: "#6A8CEB", primaryHover: "#93AEF2" },
      gradiente: ["#1A3FA6", "#1E4BC8", "#4067DC"],
      folhaCabecalho: "#EEF2FB",
    },
  },
  {
    nome: "Azul-marinho",
    paleta: {
      claro: {
        primary: "#1E3A8A",
        primaryHover: "#172E72",
        primaryActive: "#122455",
        primarySubtle: "#EFF3FB",
        primarySubtleHover: "#DFE6F6",
        secondary: "#738FCF",
        secondaryStrong: "#2E4B95",
      },
      escuro: { primary: "#6A8DE1", primaryHover: "#94AFEB" },
      gradiente: ["#162D6F", "#1E3A8A", "#36549F"],
      folhaCabecalho: "#EFF2F8",
    },
  },
  {
    nome: "Índigo",
    paleta: {
      claro: {
        primary: "#4F46E5",
        primaryHover: "#443EC5",
        primaryActive: "#393A9B",
        primarySubtle: "#F0F2FF",
        primarySubtleHover: "#DFE4FF",
        secondary: "#7B86F8",
        secondaryStrong: "#5D5DED",
      },
      escuro: { primary: "#7A83FF", primaryHover: "#9EAAFE" },
      gradiente: ["#433EC0", "#4F46E5", "#6264F5"],
      folhaCabecalho: "#EFF1FC",
    },
  },
  {
    nome: "Roxo",
    paleta: {
      claro: {
        primary: "#7E22CE",
        primaryHover: "#6C20B1",
        primaryActive: "#57268B",
        primarySubtle: "#F5F0FE",
        primarySubtleHover: "#EAE0FC",
        secondary: "#AA77ED",
        secondaryStrong: "#8B42D7",
      },
      escuro: { primary: "#B06FFF", primaryHover: "#C59CFF" },
      gradiente: ["#6A21AC", "#7E22CE", "#944CE2"],
      folhaCabecalho: "#F4F0FB",
    },
  },
  {
    nome: "Vinho",
    paleta: {
      claro: {
        primary: "#9F1239",
        primaryHover: "#871030",
        primaryActive: "#6A1829",
        primarySubtle: "#FCF0F0",
        primarySubtleHover: "#F8DFE0",
        secondary: "#D6717D",
        secondaryStrong: "#AC334A",
      },
      escuro: { primary: "#E86478", primaryHover: "#F3959E" },
      gradiente: ["#84122F", "#9F1239", "#B73C52"],
      folhaCabecalho: "#F9EFF0",
    },
  },
  {
    nome: "Laranja",
    paleta: {
      claro: {
        primary: "#C2410C",
        primaryHover: "#A93B11",
        primaryActive: "#8A3A1F",
        primarySubtle: "#FCF0EC",
        primarySubtleHover: "#FFEBE5",
        secondary: "#D57657",
        secondaryStrong: "#CF5931",
      },
      escuro: { primary: "#E76A41", primaryHover: "#F3987C" },
      gradiente: ["#A53B14", "#C2410C", "#C75129"],
      folhaCabecalho: "#F9F0ED",
    },
  },
  {
    nome: "Verde",
    paleta: {
      claro: {
        primary: "#15803D",
        primaryHover: "#176F36",
        primaryActive: "#225C32",
        primarySubtle: "#EEF5EF",
        primarySubtleHover: "#E8F7EA",
        secondary: "#5D9D6B",
        secondaryStrong: "#388F51",
      },
      escuro: { primary: "#47A160", primaryHover: "#81BD8D" },
      gradiente: ["#196D36", "#15803D", "#2E8649"],
      folhaCabecalho: "#EEF4EF",
    },
  },
  {
    nome: "Verde-água",
    paleta: {
      claro: {
        primary: "#0F766E",
        primaryHover: "#12665F",
        primaryActive: "#1E544F",
        primarySubtle: "#EEF4F4",
        primarySubtleHover: "#DFECEA",
        secondary: "#5F9B94",
        secondaryStrong: "#34857D",
      },
      escuro: { primary: "#4A9E95", primaryHover: "#83B9B3" },
      gradiente: ["#14645D", "#0F766E", "#31827B"],
      folhaCabecalho: "#EEF3F2",
    },
  },
  {
    nome: "Grafite",
    paleta: {
      claro: {
        primary: "#3F3F46",
        primaryHover: "#323238",
        primaryActive: "#25262A",
        primarySubtle: "#F3F3F3",
        primarySubtleHover: "#E6E6E7",
        secondary: "#8F8F95",
        secondaryStrong: "#4D4D54",
      },
      escuro: { primary: "#8F8F97", primaryHover: "#AEAFB4" },
      gradiente: ["#313137", "#3F3F46", "#56565C"],
      folhaCabecalho: "#F2F2F2",
    },
  },
];

const HEX = /^#[0-9A-F]{6}$/i;

export function hexValido(valor: string | null | undefined): valor is string {
  return !!valor && HEX.test(valor);
}

/** #RRGGBB em maiúsculas; o que não for cor vira o azul Brain. */
export function normalizarHex(valor: string | null | undefined): string {
  return hexValido(valor) ? valor.toUpperCase() : COR_PADRAO;
}

// ── Cor: sRGB ↔ OKLCH e contraste WCAG ──────────────────────────────────────

type Oklch = [number, number, number];

const canais = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
const linear = (c: number) => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4);
const gama = (c: number) => (c <= 0.0031308 ? 12.92 * c : 1.055 * c ** (1 / 2.4) - 0.055);

function luminancia(hex: string): number {
  const [r, g, b] = canais(hex).map(linear);
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function contraste(a: string, b: string): number {
  const [x, y] = [luminancia(a), luminancia(b)].sort((p, q) => q - p);
  return (x + 0.05) / (y + 0.05);
}

function paraOklch(hex: string): Oklch {
  const [r, g, b] = canais(hex).map(linear);
  const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
  const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
  const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
  const L = 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s;
  const A = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
  const B = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
  const H = (Math.atan2(B, A) * 180) / Math.PI;
  return [L, Math.hypot(A, B), H < 0 ? H + 360 : H];
}

function linearDeOklch([L, C, H]: Oklch): [number, number, number] {
  const a = C * Math.cos((H * Math.PI) / 180);
  const b = C * Math.sin((H * Math.PI) / 180);
  const l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3;
  const m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3;
  const s = (L - 0.0894841775 * a - 1.291485548 * b) ** 3;
  return [
    4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
  ];
}

const cabe = (rgb: number[]) => rgb.every((v) => v >= -1e-4 && v <= 1 + 1e-4);

/** OKLCH → hex. Fora do sRGB, reduz o croma (mantém claridade e matiz) até caber. */
function deOklch([L0, C, H]: Oklch): string {
  const L = Math.min(1, Math.max(0, L0));
  let rgb = linearDeOklch([L, C, H]);
  if (!cabe(rgb)) {
    let [baixo, alto] = [0, C];
    for (let i = 0; i < 24; i++) {
      const meio = (baixo + alto) / 2;
      if (cabe(linearDeOklch([L, meio, H]))) baixo = meio;
      else alto = meio;
    }
    rgb = linearDeOklch([L, baixo, H]);
  }
  return (
    "#" +
    rgb
      .map((v) => Math.round(Math.min(1, Math.max(0, gama(Math.min(1, Math.max(0, v))))) * 255))
      .map((v) => v.toString(16).padStart(2, "0"))
      .join("")
      .toUpperCase()
  );
}

/** O tom do matiz e croma pedidos que tem a luminância alvo. */
function porLuminancia(alvo: number, C: number, H: number): string {
  let [baixo, alto] = [0, 1];
  for (let i = 0; i < 30; i++) {
    const meio = (baixo + alto) / 2;
    if (luminancia(deOklch([meio, C, H])) < alvo) baixo = meio;
    else alto = meio;
  }
  return deOklch([(baixo + alto) / 2, C, H]);
}

// ── Derivação ───────────────────────────────────────────────────────────────

const GELO = "#F8FAFC";
const BRANCO = "#FFFFFF";
/** Croma do azul Brain: os outros tons escalam por ele. */
const CROMA_REFERENCIA = 0.2003;
/** No escuro o croma sobe um pouco: na mesma luminância, o tom derivado ficava apagado. */
const REALCE_ESCURO = 1.3;

/** Texto na cor primária sobre o fundo e sobre o fundo tênue: 4,5:1 nos dois. */
function legivel(primaria: string, tenue: string): boolean {
  return contraste(primaria, GELO) >= 4.5 && contraste(primaria, tenue) >= 4.5;
}

function derivar(escolhida: string): { paleta: PaletaEscola; ajustada: boolean } {
  const [L0, C0, H] = paraOklch(escolhida);
  const k = C0 / CROMA_REFERENCIA;
  const tenue = deOklch([0.9636, 0.0157 * k, H]);

  // Escurece só o necessário, mantendo o matiz, até o texto ficar legível.
  let primaria = escolhida;
  for (let L = L0; !legivel(primaria, tenue) && L > 0; L -= 0.005) {
    primaria = deOklch([L, C0, H]);
  }
  const [L, C] = paraOklch(primaria);

  let tenueHover = deOklch([0.9244, 0.0331 * k, H]);
  for (let l = 0.9244; contraste(primaria, tenueHover) < 4.5 && l < 0.99; l += 0.002) {
    tenueHover = deOklch([l, 0.0331 * k, H]);
  }

  let fimGradiente = deOklch([L + 0.0835, C * 0.92, H]);
  for (let l = L + 0.0835; contraste(fimGradiente, BRANCO) < 4.5 && l > L; l -= 0.002) {
    fimGradiente = deOklch([l, C * 0.92, H]);
  }

  return {
    ajustada: primaria !== escolhida,
    paleta: {
      claro: {
        primary: primaria,
        primaryHover: deOklch([L - 0.049, C * 0.88, H]),
        primaryActive: deOklch([L - 0.102, C * 0.67, H]),
        primarySubtle: tenue,
        primarySubtleHover: tenueHover,
        secondary: porLuminancia(0.278, 0.1468 * k, H),
        secondaryStrong: deOklch([L + 0.053, C * 0.916, H]),
      },
      escuro: {
        primary: porLuminancia(0.278, 0.1468 * k * REALCE_ESCURO, H),
        primaryHover: porLuminancia(0.429, 0.1029 * k * REALCE_ESCURO, H),
      },
      gradiente: [deOklch([L - 0.055, C * 0.854, H]), primaria, fimGradiente],
      folhaCabecalho: deOklch([0.9607, 0.0128 * k, H]),
    },
  };
}

export interface CorResolvida {
  /** A cor que a escola escolheu, normalizada. */
  escolhida: string;
  /** Os tons em uso. `paleta.claro.primary` é a escolhida ou, se ela não lia bem, a ajustada. */
  paleta: PaletaEscola;
  /** A escolhida era clara demais e foi escurecida. */
  ajustada: boolean;
  /** Quando a cor é uma das sugestões. */
  sugestao?: SugestaoDeCor;
}

const resolvidas = new Map<string, CorResolvida>();

/** Os tons da cor da escola: os feitos à mão, se for uma sugestão, ou os derivados. */
export function resolverCor(valor: string | null | undefined): CorResolvida {
  const escolhida = normalizarHex(valor);
  const guardada = resolvidas.get(escolhida);
  if (guardada) return guardada;

  const sugestao = SUGESTOES.find((s) => s.paleta.claro.primary === escolhida);
  const resolvida: CorResolvida = sugestao
    ? { escolhida, paleta: sugestao.paleta, ajustada: false, sugestao }
    : { escolhida, ...derivar(escolhida) };
  // Arrastar o seletor passa por centenas de cores; o cache não precisa guardar todas.
  if (resolvidas.size > 200) resolvidas.clear();
  resolvidas.set(escolhida, resolvida);
  return resolvida;
}

// ── Tokens e CSS ────────────────────────────────────────────────────────────

function rgba(hex: string, alfa: number): string {
  const [r, g, b] = canais(hex).map((v) => Math.round(v * 255));
  return `rgba(${r}, ${g}, ${b}, ${alfa})`;
}

/**
 * Os tokens de cor do theme.ts que a escola troca, com os mesmos nomes. Os
 * dois modos trocam as mesmas chaves: a regra do escuro tem que sobrepor tudo
 * o que a do claro mudou (inclusive o headerMenu, que no escuro não muda).
 * Os estados (erro, sucesso, aviso, informação) não são da marca e ficam.
 */
export function tokensDaEscola(paleta: PaletaEscola, modo: "claro" | "escuro") {
  const { claro, escuro } = paleta;
  if (modo === "claro") {
    return {
      ...claro,
      accent: claro.secondary,
      headerMenu: claro.primary,
    };
  }
  return {
    primary: escuro.primary,
    primaryHover: escuro.primaryHover,
    primaryActive: escuro.primaryHover,
    primarySubtle: rgba(escuro.primary, 0.18),
    primarySubtleHover: rgba(escuro.primary, 0.28),
    secondary: escuro.primaryHover,
    secondaryStrong: escuro.primaryHover,
    accent: escuro.primary,
    headerMenu: "#0F172A",
  };
}

export function gradienteDaEscola(paleta: PaletaEscola): string {
  const [inicio, meio, fim] = paleta.gradiente;
  return `linear-gradient(150deg, ${inicio}, ${meio} 55%, ${fim})`;
}

const declaracoes = (tokens: Record<string, string>) =>
  Object.entries(tokens)
    .map(([nome, valor]) => `--colors-${nome}: ${valor};`)
    .join(" ");

/** Começo do CSS da cor; o script do <head> só aceita o que guardou começando assim. */
const SELETOR_COR = "html[data-cor-escola]";

/**
 * CSS dos tokens da cor, para o <style id="cor-escola">. Vale com o atributo
 * `data-cor-escola` no <html>. A especificidade é maior que a do `:root` e do
 * `[data-theme="dark"]` do tema, então a ordem das folhas não importa.
 */
export function cssDaCor(paleta: PaletaEscola): string {
  return [
    `${SELETOR_COR} { ${declaracoes(tokensDaEscola(paleta, "claro"))} --escola-gradiente: ${gradienteDaEscola(paleta)}; }`,
    `${SELETOR_COR}[data-theme="dark"] { ${declaracoes(tokensDaEscola(paleta, "escuro"))} }`,
  ].join("\n");
}

/**
 * Roda no <head>, antes da primeira pintura: aplica a última cor que este
 * navegador viu, como o next-themes faz com o modo escuro. Sem isto, o F5
 * mostraria o azul até o React subir. O CSS já vem calculado, para o script não
 * precisar da conta.
 */
export const SCRIPT_COR_ESCOLA = `(function(){try{var c=localStorage.getItem(${JSON.stringify(
  CHAVE_CSS_COR_ESCOLA,
)});if(!c||c.indexOf(${JSON.stringify(SELETOR_COR)})!==0)return;var s=document.createElement("style");s.id=${JSON.stringify(
  ID_ESTILO_COR_ESCOLA,
)};s.textContent=c;document.head.appendChild(s);document.documentElement.setAttribute("data-cor-escola",localStorage.getItem(${JSON.stringify(
  CHAVE_COR_ESCOLA,
)})||"")}catch(e){}})();`;
