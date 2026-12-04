import { BLOCOS } from "@/lib/blocos";
import type { Catalogo, EditalCatalogo } from "@/lib/catalogo";
import { formatarData, formatarInteiro, formatarReais } from "@/lib/formatters";
import { FONTES_INFORMACAO, PUBLICOS, rotuloDe } from "@/lib/rotulos";
import type { FilaServidor, Respostas } from "@/types";

export type ResumoBloco = { numero: number; titulo: string; linhas: string[] };

const pacientes = (n: number) => (n === 1 ? "1 paciente" : `${formatarInteiro(n)} pacientes`);

/** "Colecistectomia: 3" para cada procedimento com fila, na ordem da tabela. */
function comFila(edital: EditalCatalogo | undefined, fila: FilaServidor): string[] {
  const qtd = new Map((fila.itens ?? []).map((i) => [i.sigtap, i.quantidade ?? 0]));
  const nomes = edital?.procedimentos ?? [];
  return nomes.filter((p) => (qtd.get(p.sigtap) ?? 0) > 0).map((p) => `${p.nome}: ${formatarInteiro(qtd.get(p.sigtap))}`);
}

/** Resumo curto de cada parte para a tela de revisão. */
export function resumirRespostas(r: Respostas, catalogo: Catalogo | null): ResumoBloco[] {
  const b1 = r.bloco1, t = r.totais;
  const fonte = b1.fonte === "OUTRA" ? `Outra${b1.fonteOutra ? `: ${b1.fonteOutra}` : ""}` : rotuloDe(FONTES_INFORMACAO, b1.fonte);
  const adultos = comFila(catalogo?.adulto, r.bloco2);
  const criancas = comFila(catalogo?.pediatrico, r.bloco3);
  const outros = (r.bloco4.outros ?? []).map((o) =>
    `${o.procedimento ?? "(sem nome)"}${o.publico ? ` (${rotuloDe(PUBLICOS, o.publico).split(" (")[0].toLowerCase()})` : ""}: ${formatarInteiro(o.quantidade)}`);
  const obs = r.bloco5.observacoes;
  const dados: string[][] = [
    [
      `Município: ${b1.municipio ?? "não informado"}`,
      `Data de referência da fila: ${formatarData(b1.dataReferencia) ?? "não informada"}`,
      `Fonte da informação: ${fonte || "não informada"}`,
      `Responsável: ${b1.responsavel ?? "não informado"}${b1.cargoSetor ? ` (${b1.cargoSetor})` : ""}`,
    ],
    [`${pacientes(t.adultos)} · ${formatarReais(t.valorAdultos)}`, ...adultos],
    [`${pacientes(t.criancas)} · ${formatarReais(t.valorCriancas)}`, ...criancas],
    outros.length === 0 ? ["Nenhum procedimento informado"] : [pacientes(t.outros), ...outros],
    [obs ? (obs.length > 240 ? `${obs.slice(0, 240)}…` : obs) : "Nenhuma observação"],
  ];
  return BLOCOS.map((b, i) => ({ numero: b.numero, titulo: b.titulo, linhas: dados[i] }));
}
