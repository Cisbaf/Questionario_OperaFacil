"use client";

import { getJson } from "@/lib/api";
import { mensagemDeErro } from "@/lib/erros";
import { useEffect, useState } from "react";

/** Tabela de procedimentos e valores dos editais (GET /catalogo). Vem do servidor, que é a única fonte dos valores. */
export type ProcedimentoCatalogo = { grupo: string; sigtap: string; sigtapFormatado: string; nome: string; valor: number };
export type EditalCatalogo = {
  edital: "ADULTO" | "PEDIATRICO";
  nome: string;
  publico: string;
  referencia: string;
  procedimentos: ProcedimentoCatalogo[];
};
export type Catalogo = { adulto: EditalCatalogo; pediatrico: EditalCatalogo };

let cache: Promise<Catalogo> | null = null;

/** Busca uma vez por página; se falhar, a próxima chamada tenta de novo. */
export function carregarCatalogo(): Promise<Catalogo> {
  if (!cache) {
    cache = getJson<Catalogo>("/catalogo").catch((e) => {
      cache = null;
      throw e;
    });
  }
  return cache;
}

export function useCatalogo(): { catalogo: Catalogo | null; erro: string; tentarDeNovo: () => void } {
  const [catalogo, setCatalogo] = useState<Catalogo | null>(null);
  const [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0);
  useEffect(() => {
    let ativo = true;
    carregarCatalogo()
      .then((c) => { if (ativo) { setCatalogo(c); setErro(""); } })
      .catch((e) => { if (ativo) setErro(mensagemDeErro(e)); });
    return () => { ativo = false; };
  }, [tentativa]);
  return { catalogo, erro, tentarDeNovo: () => setTentativa((t) => t + 1) };
}

/** Procedimentos agrupados na ordem da tabela (Cirurgia geral, Urologia...). */
export function agruparPorGrupo(procedimentos: ProcedimentoCatalogo[]): { grupo: string; itens: ProcedimentoCatalogo[] }[] {
  const grupos: { grupo: string; itens: ProcedimentoCatalogo[] }[] = [];
  for (const p of procedimentos) {
    const ultimo = grupos[grupos.length - 1];
    if (ultimo && ultimo.grupo === p.grupo) ultimo.itens.push(p);
    else grupos.push({ grupo: p.grupo, itens: [p] });
  }
  return grupos;
}

/** "0407030026" -> "04.07.03.002-6". */
export function formatarSigtap(sigtap: string | null | undefined): string {
  if (!sigtap || !/^\d{10}$/.test(sigtap)) return sigtap ?? "";
  return `${sigtap.slice(0, 2)}.${sigtap.slice(2, 4)}.${sigtap.slice(4, 6)}.${sigtap.slice(6, 9)}-${sigtap.slice(9)}`;
}
