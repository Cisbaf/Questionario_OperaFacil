"use client";

import { BLOCOS, PASSO_REVISAO } from "@/lib/blocos";
import { assinarRascunhos, blocosComRascunho } from "@/lib/rascunhoLocal";
import { segurarLink } from "@/lib/saida";
import type { BlocoSituacao } from "@/types";
import CheckIcon from "@mui/icons-material/Check";
import { Box, Typography } from "@mui/material";
import Link from "next/link";
import { useSyncExternalStore } from "react";

type Props = {
  uuid: string;
  passoAtual: number | typeof PASSO_REVISAO;
  situacao: BlocoSituacao[] | null;
  /** Blocos com pendência no servidor (null: não foi possível saber). */
  incompletos: number[] | null;
  enviado: boolean;
};

const FUNDO = "#5E1A15";
const ATIVO = "rgba(255,255,255,0.10)";

/** Menu lateral (telas grandes): a marca, os 5 blocos e a revisão, cada um com a sua situação. */
export default function QuestionarioMenu({ uuid, passoAtual, situacao, incompletos, enviado }: Props) {
  const pendentesTexto = useSyncExternalStore(
    assinarRascunhos,
    () => blocosComRascunho(uuid).join(","),
    () => "",
  );
  const pendentes = pendentesTexto ? pendentesTexto.split(",").map(Number) : [];
  const salvo = (n: number) => situacao?.find((b) => b.numero === n)?.version != null;
  // "Feito" = salvo e sem nenhuma pendência; salvo com pendência é "em andamento".
  const feito = (n: number) => salvo(n) && !(incompletos ?? []).includes(n);

  const itens = [
    ...BLOCOS.map((b) => ({
      id: b.numero as number | typeof PASSO_REVISAO, rotulo: b.titulo, numero: String(b.numero),
      estado: pendentes.includes(b.numero) ? "pendente" : feito(b.numero) ? "salvo" : salvo(b.numero) ? "andamento" : "vazio",
    })),
    { id: PASSO_REVISAO as number | typeof PASSO_REVISAO, rotulo: enviado ? "Resposta enviada" : "Revisão e envio", numero: String(BLOCOS.length + 1), estado: enviado ? "salvo" : "vazio" },
  ];

  return (
    <Box
      component="nav"
      aria-label="Passos do questionário"
      sx={{ bgcolor: FUNDO, color: "#F6E7E5", display: "flex", flexDirection: "column", height: "100%", p: 3, overflowY: "auto" }}
    >
      <Box sx={{ bgcolor: "#fff", borderRadius: 2, p: 1.5, mb: 4, display: "flex", alignItems: "center", justifyContent: "space-between", gap: 1 }}>
        <Box component="img" src="/opera-facil.png" alt="Opera Fácil" sx={{ height: 46, width: "auto" }} />
        <Box component="img" src="/cisbaf.png" alt="CISBAF" sx={{ height: 46, width: "auto" }} />
      </Box>

      <Typography sx={{ fontSize: 11, fontWeight: 700, letterSpacing: "0.14em", color: "#E3B8B3", mb: 1.5, px: 1 }}>
        FILA DE CIRURGIAS ELETIVAS
      </Typography>

      <Box component="ol" sx={{ listStyle: "none", m: 0, p: 0, display: "grid", gap: 0.5 }}>
        {itens.map((item) => {
          const ativo = item.id === passoAtual;
          return (
            <li key={item.id}>
              <Box
                component={Link}
                href={`/questionario/${uuid}/${item.id}`}
                onClick={segurarLink(`/questionario/${uuid}/${item.id}`)}
                aria-current={ativo ? "step" : undefined}
                aria-label={`${item.id === PASSO_REVISAO ? "" : `Parte ${item.numero}: `}${item.rotulo}. ${item.estado === "salvo" ? "Completo" : item.estado === "andamento" ? "Em andamento, com pendências" : item.estado === "pendente" ? "Alterações não salvas" : "Não iniciado"}`}
                sx={{
                  display: "flex", alignItems: "center", gap: 1.5, px: 1.5, py: 1.25, borderRadius: 2,
                  bgcolor: ativo ? ATIVO : "transparent", color: ativo ? "#fff" : "#E3C6C2",
                  "&:hover": { bgcolor: ativo ? ATIVO : "rgba(255,255,255,0.06)", color: "#fff" },
                }}
              >
                <Box
                  sx={{
                    flex: "none", width: 26, height: 26, borderRadius: "50%", display: "grid", placeItems: "center",
                    fontSize: 12, fontWeight: 700,
                    bgcolor: ativo ? "#E8DA00" : item.estado === "salvo" ? "#A8463D" : "transparent",
                    color: ativo ? "#5E1A15" : "#F6E7E5",
                    border: ativo || item.estado === "salvo" ? "none" : "1.5px solid rgba(255,255,255,0.35)",
                    ...(item.estado === "pendente" && !ativo ? { borderColor: "#E8DA00", color: "#E8DA00" } : {}),
                    ...(item.estado === "andamento" && !ativo ? { borderColor: "#F0C9C4", color: "#F0C9C4", borderStyle: "dashed" } : {}),
                  }}
                >
                  {item.estado === "salvo" && !ativo ? <CheckIcon sx={{ fontSize: 16 }} /> : item.numero}
                </Box>
                <Typography sx={{ fontSize: 14, fontWeight: ativo ? 700 : 500, lineHeight: 1.3 }}>{item.rotulo}</Typography>
              </Box>
            </li>
          );
        })}
      </Box>

      <Box sx={{ mt: "auto", pt: 4, px: 1 }}>
        <Typography sx={{ fontWeight: 700, fontSize: 14, color: "#fff" }}>Planejamento 2027</Typography>
        <Typography sx={{ fontSize: 12, color: "#E3B8B3" }}>Programa Opera Fácil · CISBAF</Typography>
      </Box>
    </Box>
  );
}
