"use client";

import { useAdmin } from "@/components/admin/AdminContext";
import { ApiError, deleteJson, downloadFile, getJson } from "@/lib/api";
import { mensagemDeErro } from "@/lib/erros";
import { formatarDataHora, formatarInteiro, formatarReais } from "@/lib/formatters";
import type { AdminResumo, FiltroStatus } from "@/types/admin";
import DeleteIcon from "@mui/icons-material/Delete";
import DownloadIcon from "@mui/icons-material/Download";
import PictureAsPdfIcon from "@mui/icons-material/PictureAsPdf";
import VisibilityIcon from "@mui/icons-material/Visibility";
import {
  Alert, Box, Button, Chip, CircularProgress, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Menu, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead,
  TablePagination, TableRow, TextField, ToggleButton, ToggleButtonGroup, Tooltip, Typography,
} from "@mui/material";
import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";

const semAcento = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

const FILTROS: { valor: FiltroStatus; rotulo: string }[] = [
  { valor: "TODOS", rotulo: "Todos" },
  { valor: "ENVIADO", rotulo: "Enviados" },
  { valor: "RASCUNHO", rotulo: "Em preenchimento" },
];

const CONSOLIDADOS = [
  { chave: "excel-enviados", formato: "excel", status: "ENVIADO", rotulo: "Excel · só enviados", arquivo: "opera-facil-consolidado-enviado.xlsx" },
  { chave: "excel-todos", formato: "excel", status: "TODOS", rotulo: "Excel · todos", arquivo: "opera-facil-consolidado-todos.xlsx" },
  { chave: "pdf-enviados", formato: "pdf", status: "ENVIADO", rotulo: "PDF · só enviados", arquivo: "opera-facil-consolidado-enviado.pdf" },
  { chave: "pdf-todos", formato: "pdf", status: "TODOS", rotulo: "PDF · todos", arquivo: "opera-facil-consolidado-todos.pdf" },
] as const;

/** Lista das respostas recebidas, com totais, Ver, Excel e PDF (por município e consolidado). */
export default function AdminPage() {
  const { sessaoExpirou } = useAdmin();
  const [filtro, setFiltro] = useState<FiltroStatus>("TODOS");
  const [lista, setLista] = useState<AdminResumo[] | null>(null);
  const [erro, setErro] = useState("");
  const [baixando, setBaixando] = useState("");
  const [excluindo, setExcluindo] = useState<AdminResumo | null>(null);
  const [apagando, setApagando] = useState(false);
  const [menuConsolidado, setMenuConsolidado] = useState<HTMLElement | null>(null);
  const [busca, setBusca] = useState("");
  const [pagina, setPagina] = useState(0);
  const [porPagina, setPorPagina] = useState(25);

  const tratar = useCallback((e: unknown) => {
    if (e instanceof ApiError && e.status === 401) sessaoExpirou();
    else setErro(mensagemDeErro(e));
  }, [sessaoExpirou]);

  const carregar = useCallback(async () => {
    setErro("");
    try {
      setLista(await getJson<AdminResumo[]>(`/admin/questionarios?status=${filtro}`));
    } catch (e) {
      tratar(e);
    }
  }, [filtro, tratar]);

  useEffect(() => { void carregar(); }, [carregar]);

  async function baixar(chave: string, caminho: string, nome: string) {
    setBaixando(chave);
    setErro("");
    try {
      await downloadFile(caminho, nome);
    } catch (e) {
      tratar(e);
    } finally {
      setBaixando("");
    }
  }

  async function confirmarExclusao() {
    if (!excluindo) return;
    setApagando(true);
    setErro("");
    try {
      await deleteJson(`/admin/questionarios/${excluindo.publicId}`);
      setExcluindo(null);
      await carregar();
    } catch (e) {
      setExcluindo(null);
      tratar(e);
    } finally {
      setApagando(false);
    }
  }

  // Busca por município (sem acento e sem diferença de maiúscula) e paginação, feitas aqui: a lista é pequena.
  const filtrada = useMemo(() => {
    const termo = semAcento(busca.trim());
    const itens = lista ?? [];
    return termo === "" ? itens : itens.filter((q) => semAcento(q.municipio ?? "(sem município)").includes(termo));
  }, [lista, busca]);
  const paginaAtual = Math.min(pagina, Math.max(0, Math.ceil(filtrada.length / porPagina) - 1));
  const visiveis = filtrada.slice(paginaAtual * porPagina, (paginaAtual + 1) * porPagina);

  const resumo = useMemo(() => {
    const itens = lista ?? [];
    return {
      total: itens.length,
      enviados: itens.filter((i) => i.status === "ENVIADO").length,
      repetidos: itens.filter((i) => i.municipioRepetido).length,
      semMunicipio: itens.filter((i) => i.semMunicipio).length,
      // Soma só os enviados, para não contar duas vezes um município que tem rascunho repetido.
      pacientesEnviados: itens.filter((i) => i.status === "ENVIADO").reduce((n, i) => n + i.totais.total, 0),
      valorEnviados: itens.filter((i) => i.status === "ENVIADO").reduce((n, i) => n + i.totais.valorTotal, 0),
    };
  }, [lista]);

  return (
    <Box>
      <Stack direction={{ xs: "column", md: "row" }} justifyContent="space-between" alignItems={{ md: "center" }} spacing={2} sx={{ mb: 3 }}>
        <Box>
          <Typography variant="h4" component="h1">Respostas recebidas</Typography>
          <Typography color="text.secondary">
            {lista === null ? "Carregando…" : `${resumo.total} no filtro atual, ${resumo.enviados} enviada(s). Nas enviadas: ${formatarInteiro(resumo.pacientesEnviados)} pacientes em fila, ${formatarReais(resumo.valorEnviados)} pelos editais.`}
          </Typography>
        </Box>
        <Box>
          <Button variant="contained" startIcon={<DownloadIcon />} disabled={baixando !== ""} data-testid="consolidado"
            onClick={(e) => setMenuConsolidado(e.currentTarget)}>
            {baixando.startsWith("c") ? "Gerando…" : "Baixar consolidado"}
          </Button>
          <Menu anchorEl={menuConsolidado} open={menuConsolidado !== null} onClose={() => setMenuConsolidado(null)}>
            {CONSOLIDADOS.map((c) => (
              <MenuItem key={c.chave} data-testid={`consolidado-${c.chave}`} onClick={() => {
                setMenuConsolidado(null);
                void baixar(`c-${c.chave}`, `/admin/questionarios/${c.formato}?status=${c.status}`, c.arquivo);
              }}>
                {c.formato === "pdf" ? <PictureAsPdfIcon fontSize="small" sx={{ mr: 1 }} /> : <DownloadIcon fontSize="small" sx={{ mr: 1 }} />}
                {c.rotulo}
              </MenuItem>
            ))}
          </Menu>
        </Box>
      </Stack>

      <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap sx={{ mb: 2 }}>
        <ToggleButtonGroup exclusive size="small" value={filtro} onChange={(_, v: FiltroStatus | null) => v && setFiltro(v)} aria-label="Filtro por situação">
          {FILTROS.map((f) => <ToggleButton key={f.valor} value={f.valor}>{f.rotulo}</ToggleButton>)}
        </ToggleButtonGroup>
        <TextField size="small" label="Buscar município" value={busca} sx={{ minWidth: 220 }}
          onChange={(e) => { setBusca(e.target.value); setPagina(0); }} slotProps={{ htmlInput: { "data-testid": "busca-municipio" } }} />
        {resumo.repetidos > 0 && <Chip color="warning" size="small" label={`${resumo.repetidos} com município repetido`} />}
        {resumo.semMunicipio > 0 && <Chip color="warning" size="small" variant="outlined" label={`${resumo.semMunicipio} sem município`} />}
      </Stack>

      {erro && <Alert severity="error" sx={{ mb: 2 }} role="alert">{erro}</Alert>}
      {lista === null && !erro && <Stack alignItems="center" sx={{ py: 6 }}><CircularProgress /></Stack>}

      {lista !== null && (
        <TableContainer component={Paper} variant="outlined">
          <Table size="small" aria-label="Respostas recebidas" data-testid="tabela-questionarios">
            <TableHead>
              <TableRow>
                <TableCell>Município</TableCell>
                <TableCell>Situação</TableCell>
                <TableCell align="right">Adultos</TableCell>
                <TableCell align="right">Crianças</TableCell>
                <TableCell align="right">Outros</TableCell>
                <TableCell align="right">Total</TableCell>
                <TableCell align="right">Valor (editais)</TableCell>
                <TableCell align="center">Pendências</TableCell>
                <TableCell>Última atualização</TableCell>
                <TableCell>Enviado em</TableCell>
                <TableCell align="right">Ações</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {filtrada.length === 0 && (
                <TableRow><TableCell colSpan={11} align="center" sx={{ py: 5, color: "text.secondary" }}>
                  {busca.trim() ? `Nenhum município com "${busca.trim()}" neste filtro.` : "Nenhuma resposta neste filtro."}
                </TableCell></TableRow>
              )}
              {visiveis.map((q) => (
                <TableRow key={q.publicId} hover data-testid={`linha-${q.publicId}`}>
                  <TableCell>
                    <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap" useFlexGap>
                      <Typography sx={{ fontWeight: 600 }} color={q.municipio ? "text.primary" : "text.disabled"}>
                        {q.municipio ?? "(sem município)"}
                      </Typography>
                      {q.municipioRepetido && (
                        <Tooltip title="Outra resposta traz o mesmo município. Escolha qual usar (e apague a outra, se for o caso).">
                          <Chip size="small" color="warning" label="Repetido" />
                        </Tooltip>
                      )}
                    </Stack>
                  </TableCell>
                  <TableCell>
                    <Chip size="small" color={q.status === "ENVIADO" ? "success" : "default"} label={q.status === "ENVIADO" ? "Enviado" : "Em preenchimento"} />
                  </TableCell>
                  <TableCell align="right">{formatarInteiro(q.totais.adultos)}</TableCell>
                  <TableCell align="right">{formatarInteiro(q.totais.criancas)}</TableCell>
                  <TableCell align="right">{formatarInteiro(q.totais.outros)}</TableCell>
                  <TableCell align="right" sx={{ fontWeight: 700 }}>{formatarInteiro(q.totais.total)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: "nowrap" }}>{formatarReais(q.totais.valorTotal)}</TableCell>
                  <TableCell align="center">{q.pendencias === 0 ? "—" : q.pendencias}</TableCell>
                  <TableCell>{formatarDataHora(q.atualizadoEm)}</TableCell>
                  <TableCell>{formatarDataHora(q.enviadoEm) ?? "—"}</TableCell>
                  <TableCell align="right">
                    <Stack direction="row" spacing={1} justifyContent="flex-end">
                      <Button size="small" component={Link} href={`/admin/questionarios/${q.publicId}`} startIcon={<VisibilityIcon />}>Ver</Button>
                      <Button size="small" startIcon={<DownloadIcon />} disabled={baixando !== ""}
                        onClick={() => void baixar(`${q.publicId}-x`, `/admin/questionarios/${q.publicId}/excel`, "opera-facil.xlsx")}>
                        {baixando === `${q.publicId}-x` ? "Gerando…" : "Excel"}
                      </Button>
                      <Button size="small" startIcon={<PictureAsPdfIcon />} disabled={baixando !== ""}
                        onClick={() => void baixar(`${q.publicId}-p`, `/admin/questionarios/${q.publicId}/pdf`, "opera-facil.pdf")}>
                        {baixando === `${q.publicId}-p` ? "Gerando…" : "PDF"}
                      </Button>
                      <Button size="small" color="error" startIcon={<DeleteIcon />} disabled={baixando !== ""}
                        data-testid={`excluir-${q.publicId}`} onClick={() => setExcluindo(q)}>
                        Apagar
                      </Button>
                    </Stack>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          {filtrada.length > 10 && (
            <TablePagination
              component="div"
              count={filtrada.length}
              page={paginaAtual}
              onPageChange={(_, p) => setPagina(p)}
              rowsPerPage={porPagina}
              onRowsPerPageChange={(e) => { setPorPagina(Number(e.target.value)); setPagina(0); }}
              rowsPerPageOptions={[10, 25, 50, 100]}
              labelRowsPerPage="Por página"
              labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
            />
          )}
        </TableContainer>
      )}

      <Dialog open={excluindo !== null} onClose={() => !apagando && setExcluindo(null)}>
        <DialogTitle>Apagar resposta?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            A resposta de {excluindo?.municipio ?? "(sem município)"} será apagada de forma definitiva.
            Esta ação não pode ser desfeita.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setExcluindo(null)} disabled={apagando}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={() => void confirmarExclusao()} disabled={apagando} data-testid="confirmar-exclusao">
            {apagando ? "Apagando…" : "Apagar"}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
