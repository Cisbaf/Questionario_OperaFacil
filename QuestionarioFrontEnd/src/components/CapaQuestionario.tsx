import { formatarData } from "@/lib/formatters";
import type { Levantamento } from "@/types";
import { Box, Paper, Typography } from "@mui/material";

const TITULO_PADRAO = "Levantamento da fila de cirurgias eletivas do Programa Opera Fácil";

/** Título do levantamento, o que ele pede e a chamada ("Planejamento 2027"). */
export function CabecalhoDoQuestionario({ levantamento }: { levantamento: Levantamento | null }) {
  return (
    <Box sx={{ mb: 3 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        {levantamento?.titulo ?? TITULO_PADRAO}
      </Typography>
      <Typography variant="h6" component="p" sx={{ fontWeight: 600 }}>
        Quantos pacientes aguardam cada procedimento, separando adultos e crianças
      </Typography>
      <Typography color="text.secondary" sx={{ fontStyle: "italic" }}>
        {levantamento?.chamada ?? "Planejamento 2027"} · continuidade do Programa Opera Fácil
      </Typography>
    </Box>
  );
}

function Campo({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.04em" }}>
        {rotulo}
      </Typography>
      <Typography>{valor}</Typography>
    </Box>
  );
}

/** Prazo e contato são opcionais: o quadro só aparece se a equipe preencher algum (LEVANTAMENTO_PRAZO_DEVOLUCAO / _ENVIAR_PARA). */
export function QuadroDeDatas({ levantamento }: { levantamento: Levantamento }) {
  const prazo = formatarData(levantamento.prazoDevolucao);
  const contato = levantamento.enviarPara;
  if (!prazo && !contato) return null;
  return (
    <Paper variant="outlined" sx={{ p: 2.5, mb: 3 }}>
      <Box sx={{ display: "grid", gap: 2.5, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
        {prazo && <Campo rotulo="Prazo de resposta" valor={prazo} />}
        {contato && <Campo rotulo="Dúvidas (Diretoria Técnica)" valor={contato} />}
      </Box>
    </Paper>
  );
}

/** Os textos de abertura do formulário e como preencher. */
export function InstrucoesDoQuestionario() {
  return (
    <Box>
      <Typography variant="h6" component="h2" gutterBottom>
        Por que estamos pedindo estas informações
      </Typography>
      <Typography sx={{ mb: 2 }}>
        O CISBAF está planejando a continuidade do Programa Opera Fácil em 2027. Pedimos a cada município consorciado
        que informe quantos pacientes aguardam hoje cada procedimento, separando adultos (maiores de 14 anos) e crianças
        (de 4 meses a 14 anos).
      </Typography>

      <Typography variant="h6" component="h2" gutterBottom sx={{ mt: 4 }}>
        Como preencher
      </Typography>
      <Box component="ul" sx={{ pl: 3, m: 0, "& li": { mb: 1.25 } }}>
        <li>
          <Typography>
            São cinco partes: identificação do município, adultos, crianças, outros procedimentos em fila e
            observações. No fim, você confere os totais e envia.
          </Typography>
        </li>
        <li>
          <Typography>
            Nas tabelas, preencha a coluna <strong>Quantidade</strong> em <strong>todas</strong> as linhas. Quando não
            houver fila para o procedimento, digite <strong>0</strong>: linha em branco não permite enviar. O valor unitário é o da tabela do edital, e o valor total é calculado automaticamente.
          </Typography>
        </li>
        <li>
          <Typography>
            <strong>Informe apenas quantidades.</strong> Não inclua nomes, documentos ou qualquer dado pessoal de
            pacientes (Lei nº 13.709/2018, LGPD). Conte cada paciente uma única vez, no procedimento principal indicado.
          </Typography>
        </li>
        <li>
          <Typography>
            Se houver fila de cirurgias eletivas de média complexidade que não estão nas listas dos editais, informe na
            parte &ldquo;Outros procedimentos em fila&rdquo;.
          </Typography>
        </li>
        <li>
          <Typography>
            Ao iniciar, o sistema gera um link da sua resposta. Guarde-o: é por ele que você, ou outra pessoa da sua
            equipe, volta ao preenchimento depois.
          </Typography>
        </li>
      </Box>
    </Box>
  );
}
