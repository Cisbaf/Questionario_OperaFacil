"use client";

import { useQuestionario } from "@/components/QuestionarioContext";
import { ApiError, downloadFile, getJson, postJson } from "@/lib/api";
import { mensagemDeErro } from "@/lib/erros";
import { formatarDataHora } from "@/lib/formatters";
import { lerRascunho } from "@/lib/rascunhoLocal";
import { definirUltimoEnviado, limparQuestionarioAtual } from "@/lib/questionarioAtual";
import { resumirRespostas } from "@/lib/resumo";
import { BLOCOS, TOTAL_BLOCOS } from "@/lib/blocos";
import { useCatalogo } from "@/lib/catalogo";
import { formatarInteiro, formatarReais } from "@/lib/formatters";
import type { Pendencia, Questionario, Respostas, Totais } from "@/types";
import {
  Alert, Box, Button, Card, CircularProgress, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack,
  Typography,
} from "@mui/material";
import PictureAsPdfIcon from "@mui/icons-material/PictureAsPdf";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";

function CartaoTotal({ rotulo, pacientes, valor, destaque }: { rotulo: string; pacientes: number; valor?: number; destaque?: boolean }) {
  return (
    <Card variant="outlined" sx={{ p: 2, borderRadius: 2, ...(destaque ? { borderColor: "primary.main", borderWidth: 2 } : {}) }}>
      <Typography sx={{ fontWeight: 600 }}>{rotulo}</Typography>
      <Typography sx={{ fontSize: 32, fontWeight: 800, color: "primary.main", lineHeight: 1.2 }}>{formatarInteiro(pacientes)}</Typography>
      <Typography variant="body2" sx={{ fontWeight: 700, color: "text.secondary" }}>
        {valor === undefined ? "sem valor de edital" : formatarReais(valor)}
      </Typography>
    </Card>
  );
}

/** Os totais do formulário: adultos, crianças, outros e total geral (valores só dos editais). */
export function QuadroDeTotais({ t }: { t: Totais }) {
  return (
    <Box data-testid="quadro-totais" sx={{ display: "grid", gap: 1.5, gridTemplateColumns: { xs: "1fr 1fr", md: "repeat(4, 1fr)" } }}>
      <CartaoTotal rotulo="Adultos" pacientes={t.adultos} valor={t.valorAdultos} />
      <CartaoTotal rotulo="Crianças" pacientes={t.criancas} valor={t.valorCriancas} />
      <CartaoTotal rotulo="Outros" pacientes={t.outros} />
      <CartaoTotal rotulo="Total" pacientes={t.total} valor={t.valorTotal} destaque />
    </Box>
  );
}

/** Passo final: totais, resumo do que foi respondido, o que ainda falta e o botão que envia de vez. */
export default function RevisaoEnvio() {
  const { uuid, questionario, recarregarQuestionario } = useQuestionario();
  const { catalogo } = useCatalogo();
  const [respostas, setRespostas] = useState<Respostas | null>(null);
  const [pendencias, setPendencias] = useState<Pendencia[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [rascunhosLocais, setRascunhosLocais] = useState<number[]>([]);
  const [enviadoAgora, setEnviadoAgora] = useState<Questionario | null>(null);
  const [confirmando, setConfirmando] = useState(false);
  const [baixando, setBaixando] = useState(false);

  const base = `/questionarios/${encodeURIComponent(uuid)}`;

  const carregar = useCallback(async () => {
    setCarregando(true);
    setErro("");
    try {
      const [r, p] = await Promise.all([getJson<Respostas>(`${base}/respostas`), getJson<Pendencia[]>(`${base}/pendencias`)]);
      setRespostas(r);
      setPendencias(p);
      setRascunhosLocais(BLOCOS.map((b) => b.numero).filter((n) => lerRascunho(uuid, n) !== null));
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setCarregando(false);
    }
  }, [base, uuid]);

  useEffect(() => { void carregar(); }, [carregar]);

  async function enviar() {
    setConfirmando(false);
    setEnviando(true);
    setErro("");
    try {
      const resposta = await postJson<Questionario>(`${base}/enviar`);
      limparQuestionarioAtual();
      definirUltimoEnviado(resposta.publicId);
      setEnviadoAgora(resposta);
      await recarregarQuestionario();
      await carregar();
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        setErro(e.message);
        await carregar(); // a lista de pendências pode ter mudado
      } else {
        setErro(mensagemDeErro(e));
      }
    } finally {
      setEnviando(false);
    }
  }

  async function baixarComprovante() {
    setBaixando(true);
    setErro("");
    try {
      await downloadFile(`${base}/comprovante`, "comprovante-opera-facil.pdf");
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setBaixando(false);
    }
  }

  const enviado = (questionario?.status ?? respostas?.status) === "ENVIADO";
  const enviadoEm = enviadoAgora?.enviadoEm ?? questionario?.enviadoEm ?? respostas?.enviadoEm ?? null;
  const bloqueado = pendencias.length > 0 || rascunhosLocais.length > 0;

  return (
    <Box>
      <Typography sx={{ fontSize: 11, fontWeight: 700, letterSpacing: "0.14em", color: "text.secondary", mb: 0.5 }}>
        ÚLTIMO PASSO
      </Typography>
      <Typography variant="h4" component="h2" sx={{ fontWeight: 800 }}>Envio da resposta</Typography>
      <Typography color="text.secondary" sx={{ mt: 1, mb: 4, pb: 3, borderBottom: 1, borderColor: "divider" }}>
        Confira os totais e o resumo de cada parte. Quando não houver nada pendente, envie a resposta para a Diretoria Técnica do CISBAF.
      </Typography>

      {carregando && !respostas && (
        <Stack direction="row" spacing={2} alignItems="center"><CircularProgress size={20} /><Typography>Reunindo as respostas…</Typography></Stack>
      )}
      {erro && <Alert severity="error" sx={{ mb: 3 }}>{erro}</Alert>}

      {enviado && (
        <Alert severity="success" sx={{ mb: 3 }} data-testid="aviso-enviado">
          Resposta enviada{enviadoEm ? ` em ${formatarDataHora(enviadoEm)}` : ""}. Obrigado! Ela não pode mais ser alterada.
          Guarde o link desta página caso queira consultá-la, e baixe o comprovante para os seus registros.
          <Box sx={{ mt: 1.5 }}>
            <Button variant="outlined" color="success" size="small" startIcon={baixando ? <CircularProgress size={14} /> : <PictureAsPdfIcon />}
              disabled={baixando} onClick={() => void baixarComprovante()} data-testid="baixar-comprovante">
              {baixando ? "Gerando…" : "Baixar comprovante (PDF)"}
            </Button>
          </Box>
        </Alert>
      )}

      {respostas && (
        <Box sx={{ mb: 4 }}>
          <QuadroDeTotais t={respostas.totais} />
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
            Os valores somam apenas os procedimentos dos editais, pela tabela do CISBAF. Os procedimentos informados em
            &ldquo;Outros&rdquo; entram na quantidade, mas não no valor.
          </Typography>
          {!enviado && pendencias.length === 0 && respostas.totais.total === 0 && (
            <Alert severity="info" sx={{ mt: 2 }} data-testid="aviso-sem-fila">
              Todas as quantidades estão em 0. Se o município realmente não tem fila nestes procedimentos, pode enviar
              assim; se não, volte às partes 2, 3 e 4 e corrija as quantidades.
            </Alert>
          )}
        </Box>
      )}

      {respostas && (
        <Stack spacing={2} sx={{ mb: 4 }}>
          {resumirRespostas(respostas, catalogo).map((b) => (
            <Card key={b.numero} variant="outlined" sx={{ p: 2 }}>
              <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={2}>
                <Typography variant="subtitle1" component="h3" sx={{ fontWeight: 700 }}>{b.numero}. {b.titulo}</Typography>
                <Button component={Link} href={`/questionario/${uuid}/${b.numero}`} size="small">{enviado ? "Ver" : "Editar"}</Button>
              </Stack>
              <ul style={{ margin: "4px 0 0", paddingLeft: 20 }}>
                {b.linhas.map((l) => <li key={l}><Typography variant="body2">{l}</Typography></li>)}
              </ul>
            </Card>
          ))}
        </Stack>
      )}

      {!enviado && respostas && (
        <>
          {rascunhosLocais.length > 0 && (
            <Alert severity="warning" sx={{ mb: 2 }} data-testid="aviso-rascunhos">
              Há alterações guardadas só neste navegador, ainda não salvas, na{rascunhosLocais.length > 1 ? "s" : ""} parte
              {rascunhosLocais.length > 1 ? "s" : ""}{" "}
              {rascunhosLocais.map((n, i) => (
                <span key={n}>{i > 0 ? ", " : ""}<Link href={`/questionario/${uuid}/${n}`}>{n}</Link></span>
              ))}
              . Abra e salve antes de enviar.
            </Alert>
          )}

          {pendencias.length > 0 ? (
            <Alert severity="warning" sx={{ mb: 3 }} data-testid="lista-pendencias">
              <Typography variant="body2" sx={{ fontWeight: 600, mb: 0.5 }}>
                Falta resolver {pendencias.length === 1 ? "1 ponto" : `${pendencias.length} pontos`} para poder enviar:
              </Typography>
              <ul style={{ margin: 0, paddingLeft: 20 }}>
                {pendencias.map((p) => (
                  <li key={`${p.bloco}-${p.campo}`}>
                    <Link href={`/questionario/${uuid}/${p.bloco}?pendencias=1`}>Parte {p.bloco}</Link>: {p.mensagem}
                    {p.tipo === "COERENCIA" ? " (números que não batem)" : ""}
                  </li>
                ))}
              </ul>
            </Alert>
          ) : (
            rascunhosLocais.length === 0 && <Alert severity="success" sx={{ mb: 3 }}>Tudo preenchido. Você já pode enviar.</Alert>
          )}

          <Stack direction="row" spacing={1.5} justifyContent="space-between" alignItems="center">
            <Button component={Link} href={`/questionario/${uuid}/${TOTAL_BLOCOS}`}>Anterior</Button>
            <Button variant="contained" onClick={() => setConfirmando(true)} disabled={bloqueado || enviando}
              startIcon={enviando ? <CircularProgress size={16} /> : undefined}>
              Enviar resposta
            </Button>
          </Stack>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
            Depois de enviada, a resposta não pode mais ser alterada.
          </Typography>
        </>
      )}

      {respostas && (
        <Dialog open={confirmando} onClose={() => setConfirmando(false)} aria-labelledby="titulo-confirmar-envio">
          <DialogTitle id="titulo-confirmar-envio">Enviar a resposta de {respostas.bloco1.municipio ?? "seu município"}?</DialogTitle>
          <DialogContent>
            <DialogContentText component="div">
              <ul style={{ margin: "0 0 12px", paddingLeft: 20 }}>
                <li>Adultos: {formatarInteiro(respostas.totais.adultos)}</li>
                <li>Crianças: {formatarInteiro(respostas.totais.criancas)}</li>
                <li>Outros procedimentos: {formatarInteiro(respostas.totais.outros)}</li>
                <li><strong>Total: {formatarInteiro(respostas.totais.total)} pacientes · {formatarReais(respostas.totais.valorTotal)}</strong></li>
              </ul>
              Depois de enviada, a resposta não pode mais ser alterada. Confira os números antes de confirmar.
            </DialogContentText>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setConfirmando(false)}>Voltar e conferir</Button>
            <Button variant="contained" onClick={() => void enviar()} data-testid="confirmar-envio">Confirmar envio</Button>
          </DialogActions>
        </Dialog>
      )}
    </Box>
  );
}
