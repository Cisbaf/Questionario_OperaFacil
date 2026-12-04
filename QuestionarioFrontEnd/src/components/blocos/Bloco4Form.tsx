"use client";

import BlocoLayout from "@/components/BlocoLayout";
import { TabelaDinamica } from "@/components/campos/CamposBase";
import { useQuestionario } from "@/components/QuestionarioContext";
import { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import { PUBLICOS } from "@/lib/rotulos";
import {
  dinamicasDeServidor, dinamicasParaServidor, linhasPreenchidas, validarLinhas, type CampoSpec, type Linha,
} from "@/lib/tabelas";
import type { Bloco4Servidor } from "@/types";

export const OUTROS_SPEC: CampoSpec[] = [
  { nome: "procedimento", rotulo: "Procedimento", tipo: "texto", max: 200, largo: true },
  { nome: "sigtap", rotulo: "Código SIGTAP (se souber)", tipo: "sigtap" },
  { nome: "publico", rotulo: "Público", tipo: "opcao", opcoes: PUBLICOS },
  { nome: "quantidade", rotulo: "Pacientes em fila", tipo: "inteiro" },
];

export type Bloco4Valores = { outros: Linha[] };

export const deServidorBloco4 = (r: Bloco4Servidor): Bloco4Valores => ({
  outros: dinamicasDeServidor(OUTROS_SPEC, r.outros as unknown as Record<string, unknown>[]),
});

export const paraServidorBloco4 = (v: Bloco4Valores, version: number | null) => ({
  outros: dinamicasParaServidor(OUTROS_SPEC, v.outros),
  version,
});

// O servidor numera só as linhas preenchidas; validar sobre elas faz o erro cair no mesmo índice.
export function validarBloco4(v: Bloco4Valores): Record<string, string> {
  return validarLinhas(OUTROS_SPEC, linhasPreenchidas(v.outros), "outros");
}

export default function Bloco4Form() {
  const { uuid, recarregarQuestionario } = useQuestionario();
  const motor = useBlocoQuestionario<Bloco4Valores, Bloco4Servidor>({
    uuid, numero: 4, deServidor: deServidorBloco4, paraServidor: paraServidorBloco4, validar: validarBloco4,
    aoSalvar: () => void recarregarQuestionario(),
  });
  const { valores: v, alterar, errosCampos: e } = motor;

  return (
    <BlocoLayout numero={4} motor={motor}>
      {v && (
        <TabelaDinamica
          nome="outros"
          titulo="Procedimento"
          specs={OUTROS_SPEC}
          linhas={v.outros}
          onChange={(outros) => alterar((a) => ({ ...a, outros }))}
          limite={50}
          erros={e}
        />
      )}
    </BlocoLayout>
  );
}
