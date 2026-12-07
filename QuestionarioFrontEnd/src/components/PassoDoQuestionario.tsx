"use client";

import Bloco1Form from "@/components/blocos/Bloco1Form";
import Bloco2Form from "@/components/blocos/Bloco2Form";
import Bloco3Form from "@/components/blocos/Bloco3Form";
import Bloco4Form from "@/components/blocos/Bloco4Form";
import Bloco5Form from "@/components/blocos/Bloco5Form";
import RevisaoEnvio from "@/components/RevisaoEnvio";
import { interpretarPasso } from "@/lib/blocos";
import { Alert, Button } from "@mui/material";
import Link from "next/link";
import { useParams } from "next/navigation";

/** O passo aberto (partes 1 a 5 ou a revisão). A página do App Router só envolve este componente para dar o título da aba. */
export default function PassoDoQuestionario() {
  const { uuid, passo } = useParams<{ uuid: string; passo: string }>();
  const atual = interpretarPasso(passo);

  if (atual === null) {
    return (
      <Alert severity="warning" action={<Button component={Link} href={`/questionario/${uuid}/1`} color="inherit" size="small">Ir à parte 1</Button>}>
        Passo não encontrado.
      </Alert>
    );
  }
  if (atual === 1) return <Bloco1Form key={uuid} />;
  if (atual === 2) return <Bloco2Form key={uuid} />;
  if (atual === 3) return <Bloco3Form key={uuid} />;
  if (atual === 4) return <Bloco4Form key={uuid} />;
  if (atual === 5) return <Bloco5Form key={uuid} />;
  return <RevisaoEnvio key={uuid} />;
}
