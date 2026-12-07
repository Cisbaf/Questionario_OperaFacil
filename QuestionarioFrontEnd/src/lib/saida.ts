import type { MouseEvent } from "react";

/**
 * Aviso ao trocar de parte com alterações não salvas. A parte aberta (BlocoLayout) registra uma guarda enquanto está
 * "suja"; os menus e botões de navegação perguntam a ela antes de sair. A guarda devolve false quando vai perguntar à
 * pessoa e, se ela quiser, navegar por conta própria.
 */
type Guarda = (destino: string) => boolean;

let guarda: Guarda | null = null;

export function registrarGuardaDeSaida(g: Guarda): () => void {
  guarda = g;
  return () => {
    if (guarda === g) guarda = null;
  };
}

/** true: pode navegar agora. false: a parte aberta vai perguntar e navegar ela mesma. */
export function podeSairPara(destino: string): boolean {
  return guarda ? guarda(destino) : true;
}

/** onClick de um link: segura a navegação se a parte aberta tem alterações não salvas (Ctrl/Cmd+clique segue livre). */
export function segurarLink(destino: string) {
  return (evento: MouseEvent) => {
    if (evento.button !== 0 || evento.metaKey || evento.ctrlKey || evento.shiftKey || evento.altKey) return;
    if (!podeSairPara(destino)) evento.preventDefault();
  };
}
