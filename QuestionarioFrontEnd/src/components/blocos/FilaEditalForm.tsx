"use client";

import BlocoLayout from "@/components/BlocoLayout";
import { useQuestionario } from "@/components/QuestionarioContext";
import { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import { agruparPorGrupo, useCatalogo, type EditalCatalogo } from "@/lib/catalogo";
import { formatarInteiro, formatarReais } from "@/lib/formatters";
import { erroDeNumero, filtrarNumero, INTEIRO_ALTO, numeroOuNulo } from "@/lib/numeros";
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

/** Linhas ainda em branco: para enviar, toda linha precisa de número (0 quando não há fila). */
export const linhasEmBranco = (v: FilaValores) => v.itens.filter((i) => i.quantidade.trim() === "").length;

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

/** Colunas que só aparecem do tablet para cima: no celular a Quantidade precisa caber sem rolar para o lado. */
const SO_TELA_LARGA = { display: { xs: "none", sm: "table-cell" } } as const;

type Props = { numero: 2 | 3; edital: "adulto" | "pediatrico"; rotuloTotal: string };

/** Blocos 2 e 3: tabela do edital por grupo, só a quantidade é digitada; totais ao vivo. */
export default function FilaEditalForm({ numero, edital, rotuloTotal }: Props) {
  const { uuid, recarregarQuestionario } = useQuestionario();
  const { catalogo, erro: erroCatalogo, tentarDeNovo } = useCatalogo();
  const motor = useBlocoQuestionario<FilaValores, FilaServidor>({
    uuid, numero, deServidor: deServidorFila, paraServidor: paraServidorFila, validar: validarFila,
    aoSalvar: () => void recarregarQuestionario(),
  });
  const { valores: v, alterar, errosCampos: e, mostrarPendencias } = motor;
  const tabela = catalogo?.[edital] ?? null;

  const mudar = (sigtap: string, texto: string) =>
    alterar((atual) => ({ itens: atual.itens.map((i) => (i.sigtap === sigtap ? { ...i, quantidade: filtrarNumero(texto, "inteiro") } : i)) }));

  const totais = tabela && v ? somar(tabela, v) : null;
  const emBranco = v ? linhasEmBranco(v) : 0;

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
                <Table size="small" aria-label={`${g.grupo}: quantidade em fila por procedimento`} sx={{ minWidth: { sm: 560 } }}>
                  <TableHead>
                    <TableRow>
                      <TableCell sx={{ width: 130, ...SO_TELA_LARGA }}>Código SIGTAP</TableCell>
                      <TableCell>Procedimento</TableCell>
                      <TableCell align="right" sx={{ width: 120 }}>Quantidade</TableCell>
                      <TableCell align="right" sx={{ width: 130, ...SO_TELA_LARGA }}>Valor unitário</TableCell>
                      <TableCell align="right" sx={{ width: 140, ...SO_TELA_LARGA }}>Valor total</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {g.itens.map((p) => {
                      const indice = v.itens.findIndex((i) => i.sigtap === p.sigtap);
                      const texto = indice >= 0 ? v.itens[indice].quantidade : "";
                      const erro = e[`itens[${indice}].quantidade`];
                      const q = numeroOuNulo(texto, "inteiro") ?? 0;
                      // Número alto não impede de salvar, mas pede para conferir (um zero a mais muda o total do consórcio).
                      const alto = !erro && q >= INTEIRO_ALTO;
                      // Linha em branco só fica vermelha depois que a pessoa tentou salvar ou veio da revisão.
                      const faltando = mostrarPendencias && texto.trim() === "";
                      return (
                        <TableRow key={p.sigtap} hover>
                          <TableCell sx={{ color: "text.secondary", fontSize: 13, whiteSpace: "nowrap", ...SO_TELA_LARGA }}>{p.sigtapFormatado}</TableCell>
                          <TableCell>
                            {p.nome}
                            {/* No celular as colunas de código e valores somem; os dados vêm aqui, embaixo do nome. */}
                            <Typography component="span" variant="caption" color="text.secondary" sx={{ display: { xs: "block", sm: "none" } }}>
                              {p.sigtapFormatado} · {formatarReais(p.valor)}
                              {q > 0 && <><br /><Box component="span" sx={{ fontWeight: 700, color: "text.primary" }}>Total: {formatarReais(q * p.valor)}</Box></>}
                            </Typography>
                          </TableCell>
                          <TableCell align="right">
                            <TextField
                              size="small"
                              value={texto}
                              onChange={(ev) => mudar(p.sigtap, ev.target.value)}
                              error={Boolean(erro) || faltando}
                              helperText={erro ?? (faltando ? "Sem fila? Digite 0" : alto ? "Número alto: confira" : undefined)}
                              slotProps={{
                                formHelperText: faltando ? { sx: { mx: 0, textAlign: "right", whiteSpace: "nowrap" } } : alto ? { sx: { color: "warning.dark", fontWeight: 600, mx: 0, textAlign: "right" } } : undefined,
                                htmlInput: {
                                  inputMode: "numeric", maxLength: 10, style: { textAlign: "right" },
                                  "aria-label": `Quantidade em fila: ${p.nome}`,
                                  "data-testid": `qtd-${p.sigtap}`,
                                },
                              }}
                              sx={{ width: { xs: 84, sm: 100 } }}
                            />
                          </TableCell>
                          <TableCell align="right" sx={{ whiteSpace: "nowrap", ...SO_TELA_LARGA }}>{formatarReais(p.valor)}</TableCell>
                          <TableCell align="right" sx={{ fontWeight: 700, whiteSpace: "nowrap", color: q > 0 ? "text.primary" : "text.disabled", ...SO_TELA_LARGA }}>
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
                py: { xs: 1, sm: 1.5 }, px: { xs: 1, sm: 2 }, display: "flex", justifyContent: { xs: "space-between", sm: "flex-end" },
                gap: { xs: 1, sm: 3 }, alignItems: "baseline", flexWrap: "wrap",
              }}
            >
              {emBranco > 0 && (
                <Typography data-testid="linhas-em-branco" sx={{ fontWeight: 700, fontSize: { xs: 12, sm: 14 }, color: "warning.dark", mr: { sm: "auto" } }}>
                  {emBranco === 1 ? "Falta 1 linha" : `Faltam ${emBranco} linhas`}
                  <Box component="span" sx={{ display: { xs: "none", md: "inline" }, fontWeight: 400 }}> (digite 0 onde não houver fila)</Box>
                </Typography>
              )}
              <Typography sx={{ fontWeight: 700, fontSize: { xs: 13, sm: 16 } }}>
                {rotuloTotal}: <Box component="span" sx={{ color: "primary.main", fontSize: { xs: 16, sm: 20 } }}>{formatarInteiro(totais.pacientes)}</Box>
              </Typography>
              <Typography sx={{ fontWeight: 700, fontSize: { xs: 13, sm: 16 } }}>
                <Box component="span" sx={{ display: { xs: "none", sm: "inline" } }}>Valor total: </Box>
                <Box component="span" sx={{ color: "primary.main", fontSize: { xs: 16, sm: 20 } }}>{formatarReais(totais.valor)}</Box>
              </Typography>
            </Box>
          )}
        </Stack>
      )}
    </BlocoLayout>
  );
}
