/**
 * Textos das opções fixas. O backend só conhece os códigos (enums FonteInformacao e Publico); o texto que a pessoa lê
 * mora aqui. Se mudar um texto, mude também o rótulo do enum no backend (usado no Excel e no PDF).
 */

export const FONTES_INFORMACAO = [
  { valor: "SER", rotulo: "SER – Sistema Estadual de Regulação" },
  { valor: "SISREG", rotulo: "SISREG" },
  { valor: "SISTEMA_PROPRIO", rotulo: "Sistema próprio do município" },
  { valor: "PLANILHA_LOCAL", rotulo: "Planilha ou controle local" },
  { valor: "OUTRA", rotulo: "Outra" },
] as const;
export type FonteInformacao = (typeof FONTES_INFORMACAO)[number]["valor"];

export const PUBLICOS = [
  { valor: "ADULTO", rotulo: "Adulto (maior de 14 anos)" },
  { valor: "CRIANCA", rotulo: "Criança (de 4 meses a 14 anos)" },
] as const;
export type Publico = (typeof PUBLICOS)[number]["valor"];

/** Texto de uma opção; sem opção volta vazio. */
export function rotuloDe(opcoes: readonly { valor: string; rotulo: string }[], valor: string | null | undefined): string {
  if (!valor) return "";
  return opcoes.find((o) => o.valor === valor)?.rotulo ?? valor;
}
