"use client";

import BlocoLayout from "@/components/BlocoLayout";
import { useQuestionario } from "@/components/QuestionarioContext";
import { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import { agruparPorGrupo, useCatalogo, type EditalCatalogo } from "@/lib/catalogo";
import { formatarInteiro, formatarReais } from "@/lib/formatters";
import { erroDeNumero, filtrarNumero, numeroOuNulo } from "@/lib/numeros";
import type { FilaServidor } from "@/types";
import {
  Alert, Box, Button, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography,
} from "@mui/material";

/** As linhas na ordem em que o servidor mandou (a do edital): assim o erro "itens[3].quantidade" cai na linha certa. */
export type FilaValores = { itens: { sigtap: string; quantidade: string }[] };

export const deServidorFila = (r: FilaServidor): FilaValores => ({
  itens: (r.itens ?? []).map((i) => ({ sigtap: i.sigtap, quantidade: i.quantidade === null ? "" : String(i.quantidade) })),
});

export const paraServidorFila = (v: FilaValores, version: number | null) => ({
  itens: v.itens.map((i) => ({ sigtap: i.sigtap, quantidade: numeroOuNulo(i.quantidade, "inteiro") })),
  version,
});

export function validarFila(v: FilaValores): Record<string, string> {
  const erros: Record<string, string> = {};
  v.itens.forEach((i, n) => {
    const e = erroDeNumero(i.quantidade, "inteiro");
    if (e) erros[`itens[${n}].quantidade`] = e;
  });
  return erros;
}

/** Pacientes e valor do que está digitado agora (vazio = zero). */
export function somar(edital: EditalCatalogo, v: FilaValores): { pacientes: number; valor: number } {
  const qtd = new Map(v.itens.map((i) => [i.sigtap, numeroOuNulo(i.quantidade, "inteiro") ?? 0]));
  let pacientes = 0;
  let valor = 0;
  for (const p of edital.procedimentos) {
    const q = qtd.get(p.sigtap) ?? 0;
    pacientes += q;
    valor += q * p.valor;
  }
  return { pacientes, valor: Math.round(valor * 100) / 100 };
}

type Props = { numero: 2 | 3; edital: "adulto" | "pediatrico"; rotuloTotal: string };

/** Blocos 2 e 3: tabela do edital por grupo, só a quantidade é digitada; totais ao vivo. */
export default function FilaEditalForm({ numero, edital, rotuloTotal }: Props) {
  const { uuid, recarregarQuestionario } = useQuestionario();
  const { catalogo, erro: erroCatalogo, tentarDeNovo } = useCatalogo();
  const motor = useBlocoQuestionario<FilaValores, FilaServidor>({
    uuid, numero, deServidor: deServidorFila, paraServidor: paraServidorFila, validar: validarFila,
    aoSalvar: () => void recarregarQuestionario(),
  });
  const { valores: v, alterar, errosCampos: e } = motor;
  const tabela = catalogo?.[edital] ?? null;

  const mudar = (sigtap: string, texto: string) =>
    alterar((atual) => ({ itens: atual.itens.map((i) => (i.sigtap === sigtap ? { ...i, quantidade: filtrarNumero(texto, "inteiro") } : i)) }));

  const totais = tabela && v ? somar(tabela, v) : null;

  return (
    <BlocoLayout numero={numero} motor={motor}>
      {erroCatalogo && (
        <Alert severity="error" action={<Button color="inherit" size="small" onClick={tentarDeNovo}>Tentar de novo</Button>}>
          Não foi possível carregar a tabela de procedimentos. {erroCatalogo}
        </Alert>
      )}
      {tabela && v && (
        <Stack spacing={2.5}>
          {agruparPorGrupo(tabela.procedimentos).map((g) => (
            <Paper key={g.grupo} variant="outlined" sx={{ borderRadius: 2, overflow: "hidden" }}>
              <Stack direction="row" justifyContent="space-between" alignItems="baseline" sx={{ px: 2, py: 1.5, borderBottom: 1, borderColor: "divider" }}>
                <Typography component="h3" sx={{ fontWeight: 700 }}>{g.grupo}</Typography>
                <Typography variant="body2" color="text.secondary">
                  {g.itens.length === 1 ? "1 procedimento" : `${g.itens.length} procedimentos`}
                </Typography>
              </Stack>
              <TableContainer>
                <Table size="small" aria-label={`${g.grupo}: quantidade em fila por procedimento`} sx={{ minWidth: 560 }}>
                  <TableHead>
                    <TableRow>
                      <TableCell sx={{ width: 130 }}>Código SIGTAP</TableCell>
                      <TableCell>Procedimento</TableCell>
                      <TableCell align="right" sx={{ width: 120 }}>Quantidade</TableCell>
                      <TableCell align="right" sx={{ width: 130 }}>Valor unitário</TableCell>
                      <TableCell align="right" sx={{ width: 140 }}>Valor total</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {g.itens.map((p) => {
                      const indice = v.itens.findIndex((i) => i.sigtap === p.sigtap);
                      const texto = indice >= 0 ? v.itens[indice].quantidade : "";
                      const erro = e[`itens[${indice}].quantidade`];
                      const q = numeroOuNulo(texto, "inteiro") ?? 0;
                      return (
                        <TableRow key={p.sigtap} hover>
                          <TableCell sx={{ color: "text.secondary", fontSize: 13, whiteSpace: "nowrap" }}>{p.sigtapFormatado}</TableCell>
                          <TableCell>{p.nome}</TableCell>
                          <TableCell align="right">
                            <TextField
                              size="small"
                              value={texto}
                              placeholder="0"
                              onChange={(ev) => mudar(p.sigtap, ev.target.value)}
                              error={Boolean(erro)}
                              helperText={erro}
                              slotProps={{
                                htmlInput: {
                                  inputMode: "numeric", maxLength: 8, style: { textAlign: "right" },
                                  "aria-label": `Quantidade em fila: ${p.nome}`,
                                  "data-testid": `qtd-${p.sigtap}`,
                                },
                              }}
                              sx={{ width: 100 }}
                            />
                          </TableCell>
                          <TableCell align="right" sx={{ whiteSpace: "nowrap" }}>{formatarReais(p.valor)}</TableCell>
                          <TableCell align="right" sx={{ fontWeight: 700, whiteSpace: "nowrap", color: q > 0 ? "text.primary" : "text.disabled" }}>
                            {formatarReais(q * p.valor)}
                          </TableCell>
                        </TableRow>
                      );
                    })}
                  </TableBody>
                </Table>
              </TableContainer>
            </Paper>
          ))}

          {totais && (
            <Box
              data-testid="totais-do-bloco"
              sx={{
                position: "sticky", bottom: 0, zIndex: 2, bgcolor: "background.paper", borderTop: 3, borderColor: "secondary.main",
                py: 1.5, px: 2, display: "flex", justifyContent: "flex-end", gap: 3, flexWrap: "wrap", alignItems: "baseline",
              }}
            >
              <Typography sx={{ fontWeight: 700 }}>
                {rotuloTotal}: <Box component="span" sx={{ color: "primary.main", fontSize: 20 }}>{formatarInteiro(totais.pacientes)}</Box>
              </Typography>
              <Typography sx={{ fontWeight: 700 }}>
                Valor total: <Box component="span" sx={{ color: "primary.main", fontSize: 20 }}>{formatarReais(totais.valor)}</Box>
              </Typography>
            </Box>
          )}
        </Stack>
      )}
    </BlocoLayout>
  );
}
