"use client";

import { QuadroDeTotais } from "@/components/RevisaoEnvio";
import { agruparPorGrupo, formatarSigtap, useCatalogo, type EditalCatalogo } from "@/lib/catalogo";
import { formatarData, formatarInteiro, formatarReais } from "@/lib/formatters";
import { FONTES_INFORMACAO, PUBLICOS, rotuloDe } from "@/lib/rotulos";
import type { FilaServidor, Respostas } from "@/types";
import {
  Box, FormControlLabel, Paper, Switch, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography,
} from "@mui/material";
import { useState, type ReactNode } from "react";

const NAO_INFORMADO = <Typography component="span" color="text.disabled" sx={{ fontStyle: "italic" }}>não informado</Typography>;

function Bloco({ numero, titulo, children }: { numero: number; titulo: string; children: ReactNode }) {
  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, md: 3 }, mb: 3 }} component="section" aria-labelledby={`adm-b${numero}`}>
      <Typography id={`adm-b${numero}`} variant="h5" component="h2" sx={{ fontWeight: 800, mb: 2 }}>
        {numero}. {titulo}
      </Typography>
      {children}
    </Paper>
  );
}

/** Pergunta e resposta em texto. */
function Campo({ rotulo, children }: { rotulo: string; children: ReactNode }) {
  return (
    <Box sx={{ mb: 1.5 }}>
      <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.04em" }}>{rotulo}</Typography>
      <Typography component="div" sx={{ whiteSpace: "pre-wrap" }}>{children === null || children === undefined || children === "" ? NAO_INFORMADO : children}</Typography>
    </Box>
  );
}

/** Tabela de um edital: por padrão só os procedimentos com fila; a chave mostra todos (como no formulário). */
function TabelaDoEdital({ edital, fila, todos }: { edital: EditalCatalogo | undefined; fila: FilaServidor; todos: boolean }) {
  if (!edital) return <Typography color="text.secondary">Carregando a tabela de procedimentos…</Typography>;
  const qtd = new Map((fila.itens ?? []).map((i) => [i.sigtap, i.quantidade ?? 0]));
  const grupos = agruparPorGrupo(edital.procedimentos)
    .map((g) => ({ ...g, itens: g.itens.filter((p) => todos || (qtd.get(p.sigtap) ?? 0) > 0) }))
    .filter((g) => g.itens.length > 0);
  if (grupos.length === 0) return <Typography color="text.secondary" sx={{ fontStyle: "italic" }}>Nenhum paciente informado.</Typography>;
  let pacientes = 0;
  let valor = 0;
  for (const p of edital.procedimentos) {
    pacientes += qtd.get(p.sigtap) ?? 0;
    valor += (qtd.get(p.sigtap) ?? 0) * p.valor;
  }
  return (
    <TableContainer>
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Código SIGTAP</TableCell>
            <TableCell>Procedimento</TableCell>
            <TableCell align="right">Quantidade</TableCell>
            <TableCell align="right">Valor unitário</TableCell>
            <TableCell align="right">Valor total</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {grupos.map((g) => [
            <TableRow key={g.grupo}>
              <TableCell colSpan={5} sx={{ fontWeight: 700, bgcolor: "#FAF8EF" }}>{g.grupo}</TableCell>
            </TableRow>,
            ...g.itens.map((p) => {
              const q = qtd.get(p.sigtap) ?? 0;
              return (
                <TableRow key={p.sigtap}>
                  <TableCell sx={{ color: "text.secondary", whiteSpace: "nowrap" }}>{p.sigtapFormatado}</TableCell>
                  <TableCell>{p.nome}</TableCell>
                  <TableCell align="right">{formatarInteiro(q)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: "nowrap" }}>{formatarReais(p.valor)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: "nowrap", fontWeight: 700 }}>{formatarReais(q * p.valor)}</TableCell>
                </TableRow>
              );
            }),
          ])}
          <TableRow>
            <TableCell colSpan={2} sx={{ fontWeight: 800 }}>Total</TableCell>
            <TableCell align="right" sx={{ fontWeight: 800 }}>{formatarInteiro(pacientes)}</TableCell>
            <TableCell />
            <TableCell align="right" sx={{ fontWeight: 800, whiteSpace: "nowrap" }}>{formatarReais(valor)}</TableCell>
          </TableRow>
        </TableBody>
      </Table>
    </TableContainer>
  );
}

/** Todas as respostas de um município em leitura, na ordem do formulário. */
export default function RespostasCompletas({ r }: { r: Respostas }) {
  const { catalogo } = useCatalogo();
  const [todos, setTodos] = useState(false);
  const b1 = r.bloco1;
  const fonte = b1.fonte === "OUTRA" ? `Outra${b1.fonteOutra ? `: ${b1.fonteOutra}` : ""}` : rotuloDe(FONTES_INFORMACAO, b1.fonte);

  return (
    <Box data-testid="respostas-completas">
      <Box sx={{ mb: 3 }}>
        <QuadroDeTotais t={r.totais} />
      </Box>

      <Bloco numero={1} titulo="Identificação do município">
        <Box sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", md: "1fr 1fr" }, columnGap: 4 }}>
          <Campo rotulo="Município">{b1.municipio}</Campo>
          <Campo rotulo="Data de referência da fila">{formatarData(b1.dataReferencia)}</Campo>
          <Campo rotulo="Fonte da informação">{fonte}</Campo>
          <Campo rotulo="Responsável pelo preenchimento">{b1.responsavel}</Campo>
          <Campo rotulo="Cargo ou setor">{b1.cargoSetor}</Campo>
          <Campo rotulo="E-mail para contato">{b1.email}</Campo>
          <Campo rotulo="Telefone">{b1.telefone}</Campo>
        </Box>
      </Bloco>

      <FormControlLabel
        control={<Switch checked={todos} onChange={(e) => setTodos(e.target.checked)} />}
        label="Mostrar também os procedimentos sem fila"
        sx={{ mb: 1 }}
      />

      <Bloco numero={2} titulo="Adultos (maiores de 14 anos)">
        <TabelaDoEdital edital={catalogo?.adulto} fila={r.bloco2} todos={todos} />
      </Bloco>

      <Bloco numero={3} titulo="Crianças (de 4 meses a 14 anos)">
        <TabelaDoEdital edital={catalogo?.pediatrico} fila={r.bloco3} todos={todos} />
      </Bloco>

      <Bloco numero={4} titulo="Outros procedimentos em fila">
        {(r.bloco4.outros ?? []).length === 0 ? (
          <Typography color="text.secondary" sx={{ fontStyle: "italic" }}>Nenhum procedimento informado.</Typography>
        ) : (
          <TableContainer>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Código SIGTAP</TableCell>
                  <TableCell>Procedimento</TableCell>
                  <TableCell>Público</TableCell>
                  <TableCell align="right">Quantidade</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {(r.bloco4.outros ?? []).map((o, i) => (
                  <TableRow key={i}>
                    <TableCell sx={{ whiteSpace: "nowrap" }}>{o.sigtap ? formatarSigtap(o.sigtap) : "—"}</TableCell>
                    <TableCell>{o.procedimento ?? "—"}</TableCell>
                    <TableCell>{rotuloDe(PUBLICOS, o.publico) || "—"}</TableCell>
                    <TableCell align="right">{o.quantidade === null ? "—" : formatarInteiro(o.quantidade)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Bloco>

      <Bloco numero={5} titulo="Observações">
        <Campo rotulo="Resposta">{r.bloco5.observacoes}</Campo>
      </Bloco>
    </Box>
  );
}
