"use client";

import { formatarDataHora } from "@/lib/formatters";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack, Typography } from "@mui/material";

/** O que se sabe da versão que a outra pessoa salvou (null enquanto carrega ou se o servidor não respondeu). */
export type VersaoDoServidor = { atualizadoEm: string | null; diferencas: number };

type Props = {
  servidor: VersaoDoServidor | null;
  onRecarregar: () => void;
  onSobrescrever: () => void;
  onDecidirDepois: () => void;
};

/** 409 de versão (D6): outra pessoa, ou outra aba, salvou esta parte depois. As alterações locais continuam guardadas. */
export default function ConflitoVersaoDialog({ servidor, onRecarregar, onSobrescrever, onDecidirDepois }: Props) {
  const quando = formatarDataHora(servidor?.atualizadoEm);
  return (
    <Dialog open maxWidth="sm" fullWidth onClose={onDecidirDepois}>
      <DialogTitle>Esta parte foi alterada por outra pessoa</DialogTitle>
      <DialogContent>
        <DialogContentText sx={{ mb: 2 }}>
          Alguém salvou esta parte depois de você abri-la. O que você digitou continua guardado neste navegador. Escolha
          o que fazer:
        </DialogContentText>
        {servidor && (
          <Alert severity="info" sx={{ mb: 2 }} data-testid="conflito-detalhe">
            {quando ? `A outra versão foi salva em ${quando}. ` : ""}
            {servidor.diferencas === 0
              ? "Ela tem os mesmos valores que você digitou."
              : `Ela difere do que você digitou em ${servidor.diferencas === 1 ? "1 campo" : `${servidor.diferencas} campos`}.`}
          </Alert>
        )}
        <Stack spacing={1.5}>
          <Typography variant="body2">
            <strong>Carregar a versão do servidor:</strong> mostra o que a outra pessoa salvou e descarta as suas
            alterações.
          </Typography>
          <Typography variant="body2">
            <strong>Sobrescrever:</strong> grava as suas alterações por cima do que está no servidor.
          </Typography>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2, flexWrap: "wrap", gap: 1 }}>
        <Button onClick={onDecidirDepois}>Decidir depois</Button>
        <Button variant="outlined" onClick={onRecarregar}>Carregar a versão do servidor</Button>
        <Button variant="contained" color="warning" onClick={onSobrescrever}>Sobrescrever</Button>
      </DialogActions>
    </Dialog>
  );
}
