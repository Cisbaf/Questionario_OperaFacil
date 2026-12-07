"use client";

import BlocoLayout from "@/components/BlocoLayout";
import { useQuestionario } from "@/components/QuestionarioContext";
import { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import { getJson } from "@/lib/api";
import { erroDeData, hojeIso } from "@/lib/datas";
import { FONTES_INFORMACAO, type FonteInformacao } from "@/lib/rotulos";
import type { Bloco1Servidor, Levantamento } from "@/types";
import { Box, MenuItem, TextField, Typography } from "@mui/material";
import { useEffect, useState } from "react";
import { z } from "zod";

/** Campos do Bloco 1 como o formulário os edita: tudo texto, vazio = não preenchido. */
export type Bloco1Valores = {
  municipio: string;
  dataReferencia: string;
  fonte: string;
  fonteOutra: string;
  responsavel: string;
  cargoSetor: string;
  email: string;
  telefone: string;
};

const maximo = (n: number) => `Máximo de ${n} caracteres`;

/** A fila é de agora: data de referência mais antiga que isso é erro de digitação (o mesmo limite do servidor). */
const ANOS_DATA_REFERENCIA = 2;
const dataMaisAntiga = () => {
  const hoje = hojeIso();
  return `${Number(hoje.slice(0, 4)) - ANOS_DATA_REFERENCIA}${hoje.slice(4)}`;
};
const texto150 = z.string().max(150, maximo(150));

// Mesmas regras do backend (Bloco1Dados): formato e tamanho. Os obrigatórios (*) só são cobrados no envio.
const esquema = z.object({
  municipio: texto150,
  dataReferencia: z.string().superRefine((v, ctx) => {
    const erro = erroDeData(v) ?? (v !== "" && v < dataMaisAntiga() ? `Use uma data dos últimos ${ANOS_DATA_REFERENCIA} anos` : undefined);
    if (erro) ctx.addIssue({ code: "custom", message: erro });
  }),
  fonte: z.string(),
  fonteOutra: texto150,
  responsavel: texto150,
  cargoSetor: texto150,
  email: z.string().max(150, maximo(150))
    .refine((v) => v.trim() === "" || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v.trim()), "E-mail inválido"),
  telefone: z.string().max(30, maximo(30))
    .regex(/^[0-9 ()+-]*$/, "Use apenas números, espaços, parênteses, + e -")
    .refine((v) => {
      const digitos = v.replace(/\D/g, "").length;
      return v.trim() === "" || (digitos >= 10 && digitos <= 13);
    }, "Informe o telefone com DDD, ex.: (21) 99999-0000"),
});

export function validarBloco1(valores: Bloco1Valores): Record<string, string> {
  const resultado = esquema.safeParse(valores);
  if (resultado.success) return {};
  const erros: Record<string, string> = {};
  for (const problema of resultado.error.issues) {
    const campo = String(problema.path[0]);
    if (!(campo in erros)) erros[campo] = problema.message;
  }
  return erros;
}

export const deServidorBloco1 = (r: Bloco1Servidor): Bloco1Valores => ({
  municipio: r.municipio ?? "",
  dataReferencia: r.dataReferencia ?? "",
  fonte: r.fonte ?? "",
  fonteOutra: r.fonteOutra ?? "",
  responsavel: r.responsavel ?? "",
  cargoSetor: r.cargoSetor ?? "",
  email: r.email ?? "",
  telefone: r.telefone ?? "",
});

const vazioParaNulo = (valor: string) => (valor.trim() === "" ? null : valor.trim());

export const paraServidorBloco1 = (v: Bloco1Valores, version: number | null) => ({
  municipio: vazioParaNulo(v.municipio),
  dataReferencia: v.dataReferencia === "" ? null : v.dataReferencia,
  fonte: v.fonte === "" ? null : (v.fonte as FonteInformacao),
  fonteOutra: v.fonte === "OUTRA" ? vazioParaNulo(v.fonteOutra) : null,
  responsavel: vazioParaNulo(v.responsavel),
  cargoSetor: vazioParaNulo(v.cargoSetor),
  email: vazioParaNulo(v.email),
  telefone: vazioParaNulo(v.telefone),
  version,
});

/** Lista de municípios da capa do levantamento (configurada no servidor). */
function useMunicipios(): string[] {
  const [municipios, setMunicipios] = useState<string[]>([]);
  useEffect(() => {
    let ativo = true;
    getJson<Levantamento>("/levantamentos/ativo")
      .then((l) => { if (ativo) setMunicipios(l.municipios ?? []); })
      .catch(() => undefined); // sem a lista o campo fica só com o valor atual; o servidor confere de novo ao salvar
    return () => { ativo = false; };
  }, []);
  return municipios;
}

export default function Bloco1Form() {
  const { uuid, recarregarQuestionario } = useQuestionario();
  const municipios = useMunicipios();
  const motor = useBlocoQuestionario<Bloco1Valores, Bloco1Servidor>({
    uuid,
    numero: 1,
    deServidor: deServidorBloco1,
    paraServidor: paraServidorBloco1,
    validar: validarBloco1,
    aoSalvar: () => void recarregarQuestionario(),
  });
  const { valores, alterar, errosCampos } = motor;

  const campo = (nome: keyof Bloco1Valores, max = 150) => ({
    value: valores?.[nome] ?? "",
    onChange: (evento: { target: { value: string } }) => alterar((atual) => ({ ...atual, [nome]: evento.target.value })),
    error: Boolean(errosCampos[nome]),
    helperText: errosCampos[nome],
    fullWidth: true,
    slotProps: { htmlInput: { maxLength: max } },
  });

  // O valor salvo continua aparecendo mesmo que tenha saído da lista configurada.
  const opcoesMunicipio = valores?.municipio && !municipios.includes(valores.municipio)
    ? [valores.municipio, ...municipios] : municipios;

  return (
    <BlocoLayout numero={1} motor={motor}>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        Campos com <Box component="span" sx={{ color: "primary.main", fontWeight: 700 }}>*</Box> são obrigatórios para o envio.
      </Typography>
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
        <TextField select label="Município" required {...campo("municipio")}
          helperText={errosCampos.municipio ?? (municipios.length === 0 ? "Carregando a lista…" : undefined)}>
          <MenuItem value=""><em>Selecione</em></MenuItem>
          {opcoesMunicipio.map((m) => <MenuItem key={m} value={m}>{m}</MenuItem>)}
        </TextField>
        <TextField
          label="Data de referência da fila"
          required
          type="date"
          {...campo("dataReferencia")}
          slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: hojeIso(), min: dataMaisAntiga() } }}
          helperText={errosCampos.dataReferencia ?? "Dia em que os números foram levantados."}
        />
        <Box sx={{ gridColumn: { sm: "1 / -1" } }}>
          <TextField select label="Fonte da informação" {...campo("fonte")}>
            <MenuItem value=""><em>Selecione</em></MenuItem>
            {FONTES_INFORMACAO.map((f) => <MenuItem key={f.valor} value={f.valor}>{f.rotulo}</MenuItem>)}
          </TextField>
        </Box>
        {valores?.fonte === "OUTRA" && (
          <Box sx={{ gridColumn: { sm: "1 / -1" } }}>
            <TextField label="Qual é a outra fonte?" {...campo("fonteOutra")} />
          </Box>
        )}
        <TextField label="Responsável pelo preenchimento" required {...campo("responsavel")} />
        <TextField label="Cargo ou setor" placeholder="Ex.: Coordenação de Regulação" {...campo("cargoSetor")} />
        <TextField
          label="E-mail para contato"
          {...campo("email")}
          slotProps={{ htmlInput: { maxLength: 150, inputMode: "email", autoComplete: "email" } }}
        />
        <TextField
          label="Telefone"
          {...campo("telefone", 30)}
          onChange={(e) => alterar((atual) => ({ ...atual, telefone: e.target.value.replace(/[^0-9 ()+-]/g, "") }))}
          slotProps={{ htmlInput: { maxLength: 30, inputMode: "tel", autoComplete: "tel" } }}
          helperText={errosCampos.telefone ?? "Com DDD, ex.: (21) 99999-0000."}
        />
      </Box>
    </BlocoLayout>
  );
}
