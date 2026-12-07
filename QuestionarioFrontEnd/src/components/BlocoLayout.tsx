"use client";

import BarraDoBloco from "@/components/BarraDoBloco";
import ConflitoVersaoDialog from "@/components/ConflitoVersaoDialog";
import RascunhoRecuperarDialog from "@/components/RascunhoRecuperarDialog";
import { useQuestionario } from "@/components/QuestionarioContext";
import type { useBlocoQuestionario } from "@/hooks/useBlocoQuestionario";
import { BLOCOS, PASSO_REVISAO, TOTAL_BLOCOS } from "@/lib/blocos";
import type { RespostaDoBloco } from "@/types";
import { registrarGuardaDeSaida } from "@/lib/saida";
import {
  Alert, Box, Button, CircularProgress, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack, Typography,
} from "@mui/material";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { type ReactNode, useEffect, useState } from "react";

/**
 * O que a moldura precisa do motor. Fica de fora tudo que depende dos campos do bloco (alterar, os valores
 * tipados), por isso qualquer bloco, com qualquer conjunto de campos, encaixa aqui sem conversão.
 */
export type MotorDoBloco = Omit<
  ReturnType<typeof useBlocoQuestionario<object, RespostaDoBloco>>,
  "alterar" | "valores" | "decisaoRascunho"
> & {
  valores: object | null;
  decisaoRascunho: { savedLocallyAt: string } | null;
};

type Props = {
  numero: number;
  motor: MotorDoBloco;
  /** Os campos do bloco. Só são montados depois que o bloco carregou. */
  children: ReactNode;
};

/**
 * Moldura comum dos 5 blocos: título, carregando/erro, aviso de servidor fora do ar, diálogos de rascunho e de
 * conflito, e a barra Anterior / Salvar / Salvar e avançar. Cada bloco só fornece os seus campos.
 */
export default function BlocoLayout({ numero, motor, children }: Props) {
  const { uuid, questionario, recarregarQuestionario } = useQuestionario();
  const enviado = questionario?.status === "ENVIADO";
  const router = useRouter();
  const info = BLOCOS[numero - 1];

  // O botão "Salvar rascunho" do topo da página pede para salvar o bloco aberto.
  const salvarBloco = motor.salvar;
  useEffect(() => {
    if (enviado) return;
    const aoPedir = () => void salvarBloco();
    window.addEventListener("opf:salvar", aoPedir);
    return () => window.removeEventListener("opf:salvar", aoPedir);
  }, [salvarBloco, enviado]);

  // Trocar de parte (menu, etapas, Anterior) com alterações não salvas: pergunta antes de sair.
  const [destino, setDestino] = useState<string | null>(null);
  const [salvandoParaSair, setSalvandoParaSair] = useState(false);
  const sujo = motor.sujo && !enviado;
  useEffect(() => {
    if (!sujo) return;
    return registrarGuardaDeSaida((d) => {
      if (d === window.location.pathname) return true;
      setDestino(d);
      return false;
    });
  }, [sujo]);

  async function salvarESair() {
    if (!destino) return;
    setSalvandoParaSair(true);
    const ok = await motor.salvar();
    setSalvandoParaSair(false);
    const indo = destino;
    setDestino(null);
    if (ok) router.push(indo);
  }

  function sairSemSalvar() {
    const indo = destino;
    setDestino(null);
    if (indo) router.push(indo);
  }

  /** Recarrega o bloco e, junto, a situação dos blocos do Stepper (o servidor pode ter voltado). */
  function tentarDeNovo() {
    void motor.recarregar();
    void recarregarQuestionario();
  }

  async function salvarEAvancar() {
    if (await motor.salvar()) {
      router.push(`/questionario/${uuid}/${numero === TOTAL_BLOCOS ? PASSO_REVISAO : numero + 1}`);
    }
  }

  return (
    <Box>
      <Typography sx={{ fontSize: 11, fontWeight: 700, letterSpacing: "0.14em", color: "text.secondary", mb: 0.5 }}>
        PARTE {numero} DE {TOTAL_BLOCOS}
      </Typography>
      <Typography variant="h4" component="h2" sx={{ fontWeight: 800 }}>{info.titulo}</Typography>
      <Box sx={{ mt: 1, mb: 4, pb: 3, borderBottom: 1, borderColor: "divider" }}>
        <Typography color="text.secondary">{info.descricao}</Typography>
        {info.introducao?.map((p) => <Typography key={p} sx={{ mt: 1.5 }}>{p}</Typography>)}
      </Box>

      {motor.fase === "carregando" && (
        <Stack direction="row" spacing={2} alignItems="center">
          <CircularProgress size={20} />
          <Typography>Abrindo…</Typography>
        </Stack>
      )}

      {motor.fase === "nao-encontrado" && (
        <Alert severity="warning">Questionário não encontrado. Confira se o link foi copiado por inteiro.</Alert>
      )}

      {motor.fase === "erro" && (
        <Alert severity="error" action={<Button color="inherit" size="small" onClick={tentarDeNovo}>Tentar de novo</Button>}>
          {motor.erroCarga}
        </Alert>
      )}

      {motor.fase === "pronto" && motor.valores && (
        <>
          {motor.offline && (
            <Alert
              severity="warning"
              sx={{ mb: 3 }}
              action={<Button color="inherit" size="small" onClick={tentarDeNovo}>Tentar reconectar</Button>}
            >
              Sem conexão com o servidor. Você está vendo as alterações guardadas neste navegador; elas só serão
              salvas quando a conexão voltar.
            </Alert>
          )}

          {!enviado && motor.pendencias.length > 0 && (
            <Alert severity="warning" sx={{ mb: 3 }} data-testid="pendencias-do-bloco">
              <Typography variant="body2" sx={{ fontWeight: 600, mb: 0.5 }}>
                Para poder enviar a resposta, ainda falta{motor.pendencias.length === 1 ? " 1 ponto" : `m ${motor.pendencias.length} pontos`} nesta parte:
              </Typography>
              <ul style={{ margin: 0, paddingLeft: 20 }}>
                {motor.pendencias.map((p) => (
                  <li key={p.campo}>
                    {p.mensagem}{p.tipo === "COERENCIA" ? " (números que não batem)" : ""}
                  </li>
                ))}
              </ul>
            </Alert>
          )}

          {enviado && (
            <Alert severity="info" sx={{ mb: 3 }} data-testid="aviso-somente-leitura">
              Esta resposta já foi enviada e não pode mais ser alterada. Você está apenas consultando.
            </Alert>
          )}

          <Box component="fieldset" disabled={enviado} sx={{ border: 0, p: 0, m: 0, minWidth: 0 }}>
            {children}
          </Box>

          {enviado ? (
            <Stack direction="row" spacing={1.5} justifyContent="space-between" sx={{ mt: 4 }}>
              <Button component={Link} href={numero > 1 ? `/questionario/${uuid}/${numero - 1}` : `/questionario/${uuid}/${PASSO_REVISAO}`}>
                {numero > 1 ? "Anterior" : "Ir à revisão"}
              </Button>
              <Button component={Link} href={`/questionario/${uuid}/${numero === TOTAL_BLOCOS ? PASSO_REVISAO : numero + 1}`}>
                {numero === TOTAL_BLOCOS ? "Ir à revisão" : "Próximo"}
              </Button>
            </Stack>
          ) : (
          <BarraDoBloco
            uuid={uuid}
            numero={numero}
            salvando={motor.salvando}
            sujo={motor.sujo}
            semArmazenamento={motor.semArmazenamento}
            salvoEm={motor.salvoEm}
            erro={motor.erroSalvar}
            onSalvar={() => void motor.salvar()}
            onSalvarEAvancar={() => void salvarEAvancar()}
          />
          )}
        </>
      )}

      {motor.decisaoRascunho && (
        <RascunhoRecuperarDialog
          guardadoEm={motor.decisaoRascunho.savedLocallyAt}
          desatualizado={motor.rascunhoDesatualizado}
          onRecuperar={motor.recuperarRascunho}
          onDescartar={motor.descartarRascunho}
        />
      )}

      <Dialog open={destino !== null} onClose={() => !salvandoParaSair && setDestino(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Sair sem salvar esta parte?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Há alterações não salvas na parte {numero}. Elas ficam guardadas neste navegador, mas só contam para o envio
            depois de salvas.
          </DialogContentText>
          {motor.erroSalvar && <Alert severity="error" sx={{ mt: 2 }}>{motor.erroSalvar}</Alert>}
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2, flexWrap: "wrap", gap: 1 }}>
          <Button onClick={() => setDestino(null)} disabled={salvandoParaSair}>Continuar aqui</Button>
          <Button onClick={sairSemSalvar} disabled={salvandoParaSair}>Sair sem salvar</Button>
          <Button variant="contained" onClick={() => void salvarESair()} disabled={salvandoParaSair}
            startIcon={salvandoParaSair ? <CircularProgress size={16} /> : undefined}>
            Salvar e sair
          </Button>
        </DialogActions>
      </Dialog>

      {motor.conflito && (
        <ConflitoVersaoDialog
          servidor={motor.versaoDoServidor}
          onRecarregar={() => void motor.recarregarDoServidor()}
          onSobrescrever={() => void motor.sobrescrever()}
          onDecidirDepois={motor.dispensarConflito}
        />
      )}
    </Box>
  );
}
