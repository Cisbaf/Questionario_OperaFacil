"use client";

import BlocoLayout from "@/components/BlocoLayout";
import { Texto } from "@/components/campos/CamposBase";
import { useQuestionario } from "@/components/QuestionarioContext";
import { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import type { Bloco5Servidor } from "@/types";

export type Bloco5Valores = { observacoes: string };

const MAX = 4000;

export const deServidorBloco5 = (r: Bloco5Servidor): Bloco5Valores => ({ observacoes: r.observacoes ?? "" });

export const paraServidorBloco5 = (v: Bloco5Valores, version: number | null) => ({
  observacoes: v.observacoes.trim() === "" ? null : v.observacoes.trim(),
  version,
});

export const validarBloco5 = (v: Bloco5Valores): Record<string, string> =>
  v.observacoes.trim().length > MAX ? { observacoes: `Máximo de ${MAX} caracteres` } : {};

export default function Bloco5Form() {
  const { uuid, recarregarQuestionario } = useQuestionario();
  const motor = useBlocoQuestionario<Bloco5Valores, Bloco5Servidor>({
    uuid, numero: 5, deServidor: deServidorBloco5, paraServidor: paraServidorBloco5, validar: validarBloco5,
    aoSalvar: () => void recarregarQuestionario(),
  });
  const { valores: v, alterar, errosCampos: e } = motor;

  return (
    <BlocoLayout numero={5} motor={motor}>
      {v && (
        <Texto
          rotulo="Observações (opcional)"
          valor={v.observacoes}
          onChange={(observacoes) => alterar((a) => ({ ...a, observacoes }))}
          erro={e.observacoes}
          max={MAX}
          multiline
          minimo={6}
          ajuda={`${v.observacoes.length} de ${MAX} caracteres`}
        />
      )}
    </BlocoLayout>
  );
}
