/** Os 5 blocos do formulário, na ordem, mais o passo de revisão e envio. */
export type InfoBloco = { numero: number; titulo: string; descricao: string; introducao?: string[] };

export const BLOCOS: InfoBloco[] = [
  {
    numero: 1, titulo: "Identificação do município",
    descricao: "Identifique o município, a data de referência da fila e quem está preenchendo.",
  },
  {
    numero: 2, titulo: "Adultos (maiores de 14 anos)",
    descricao: "Procedimentos do Edital de Chamamento Público nº 005/2025 (Opera Fácil Adulto).",
    introducao: [
      "Preencha a coluna Quantidade em todas as linhas. Quando não houver fila para o procedimento, digite 0: linha em branco não permite enviar. O valor unitário é o da tabela do edital, e o valor total é calculado automaticamente (quantidade × valor unitário).",
    ],
  },
  {
    numero: 3, titulo: "Crianças (de 4 meses a 14 anos)",
    descricao: "Procedimentos do edital de cirurgias pediátricas eletivas (Opera Fácil Pediátrico).",
    introducao: [
      "Preencha a coluna Quantidade em todas as linhas. Quando não houver fila para o procedimento, digite 0: linha em branco não permite enviar. O valor unitário é o da tabela do edital, e o valor total é calculado automaticamente (quantidade × valor unitário). Conte aqui só crianças de 4 meses a 14 anos; quem tem mais de 14 anos entra na parte 2.",
    ],
  },
  {
    numero: 4, titulo: "Outros procedimentos em fila",
    descricao: "Cirurgias eletivas de média complexidade que não estão nas listas dos editais.",
    introducao: [
      "Se o município tiver fila de cirurgias eletivas de média complexidade que não estão nas listas anteriores, informe aqui. Esses dados ajudam o CISBAF a avaliar a inclusão de novos procedimentos nos editais. Se não houver, deixe em branco.",
    ],
  },
  {
    numero: 5, titulo: "Observações",
    descricao: "Informações que ajudem a entender a fila (ex.: pacientes já em preparo, procedimentos com fila desatualizada).",
  },
];

export const TOTAL_BLOCOS = BLOCOS.length;
export const PASSO_REVISAO = "revisao";

/** "1".."5" ou "revisao"; qualquer outra coisa não é um passo. */
export function interpretarPasso(passo: string): number | typeof PASSO_REVISAO | null {
  if (passo === PASSO_REVISAO) return PASSO_REVISAO;
  return /^[1-5]$/.test(passo) ? Number(passo) : null;
}
