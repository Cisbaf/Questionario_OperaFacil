import { AppRouterCacheProvider } from "@mui/material-nextjs/v13-appRouter";
import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";
import Providers from "./providers";

export const metadata: Metadata = {
  // As páginas internas dão o próprio título ("Parte 2: Adultos"), e o modelo acrescenta o nome do programa.
  title: { default: "Opera Fácil | Levantamento da fila de cirurgias eletivas", template: "%s · Opera Fácil" },
  description: "CISBAF · Planejamento 2027 do Programa Opera Fácil",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="pt-BR">
      <body>
        <AppRouterCacheProvider>
          <Providers>{children}</Providers>
        </AppRouterCacheProvider>
      </body>
    </html>
  );
}
