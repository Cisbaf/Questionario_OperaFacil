import type { FonteInformacao, Publico } from "@/lib/rotulos";

/** Capa do levantamento (GET /levantamentos/ativo). Prazo em AAAA-MM-DD; nulo = "a definir". */
export type Levantamento = {
  titulo: string;
  chamada: string | null;
  prazoDevolucao: string | null;
  enviarPara: string | null;
  /** Municípios que podem responder (a lista do Bloco 1). */
  municipios: string[];
};

export type StatusQuestionario = "RASCUNHO" | "ENVIADO";

/** Situação de um bloco no servidor. {@code version === null}: ainda não foi salvo. */
export type BlocoSituacao = {
  numero: number;
  version: number | null;
  atualizadoEm: string | null;
};

/** Questionário aberto pelo link público (publicId). O id numérico interno nunca chega ao front. */
export type Questionario = {
  publicId: string;
  status: StatusQuestionario;
  criadoEm: string;
  enviadoEm: string | null;
  blocos: BlocoSituacao[];
};

/** Resposta do servidor para qualquer bloco: os campos do bloco mais o controle de versão. */
export type RespostaDoBloco = {
  version: number | null;
  atualizadoEm: string | null;
};

// ---------- Os 5 blocos como o servidor devolve (campo vazio = null; números são números JSON) ----------

export type Bloco1Servidor = RespostaDoBloco & {
  municipio: string | null;
  dataReferencia: string | null;
  fonte: FonteInformacao | null;
  fonteOutra: string | null;
  responsavel: string | null;
  cargoSetor: string | null;
  email: string | null;
  telefone: string | null;
};

/** Uma linha das tabelas dos editais: o SIGTAP e a quantidade (null = em branco, conta como zero). */
export type ItemFila = { sigtap: string; quantidade: number | null };

/** Blocos 2 (adultos) e 3 (crianças): uma linha por procedimento do edital, sempre todas. */
export type FilaServidor = RespostaDoBloco & { itens: ItemFila[] };

export type OutroProcedimento = {
  sigtap: string | null;
  procedimento: string | null;
  publico: Publico | null;
  quantidade: number | null;
};

export type Bloco4Servidor = RespostaDoBloco & { outros: OutroProcedimento[] };

export type Bloco5Servidor = RespostaDoBloco & { observacoes: string | null };

/** Totais calculados pelo servidor (valores só dos editais; "outros" entram só na quantidade). */
export type Totais = {
  adultos: number;
  valorAdultos: number;
  criancas: number;
  valorCriancas: number;
  outros: number;
  total: number;
  valorTotal: number;
};

/** Algo que impede o envio (GET /pendencias). {@code campo} é o caminho do campo dentro do bloco. */
export type Pendencia = { bloco: number; campo: string; mensagem: string; tipo: "OBRIGATORIO" | "COERENCIA" | "DUPLICIDADE" };

/** GET /respostas: todos os blocos de uma vez (revisão e visualização), com os totais. */
export type Respostas = {
  publicId: string;
  status: StatusQuestionario;
  criadoEm: string;
  enviadoEm: string | null;
  bloco1: Bloco1Servidor;
  bloco2: FilaServidor;
  bloco3: FilaServidor;
  bloco4: Bloco4Servidor;
  bloco5: Bloco5Servidor;
  totais: Totais;
};
