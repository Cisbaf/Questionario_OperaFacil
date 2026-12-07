import PassoDoQuestionario from "@/components/PassoDoQuestionario";
import { BLOCOS, interpretarPasso } from "@/lib/blocos";
import type { Metadata } from "next";

/** Título da aba por passo ("Parte 2: Adultos · Opera Fácil"): com várias abas abertas, cada uma diz onde está. */
export async function generateMetadata({ params }: { params: Promise<{ passo: string }> }): Promise<Metadata> {
  const passo = interpretarPasso((await params).passo);
  if (passo === null) return { title: "Passo não encontrado" };
  if (typeof passo === "number") return { title: `Parte ${passo}: ${BLOCOS[passo - 1].titulo.split(" (")[0]}` };
  return { title: "Revisão e envio" };
}

export default function PassoPage() {
  return <PassoDoQuestionario />;
}
