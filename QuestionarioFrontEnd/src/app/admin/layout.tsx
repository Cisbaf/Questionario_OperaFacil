import AdminMoldura from "@/components/admin/AdminMoldura";
import type { Metadata } from "next";
import type { ReactNode } from "react";

export const metadata: Metadata = { title: "Área do CISBAF" };

export default function AdminLayout({ children }: { children: ReactNode }) {
  return <AdminMoldura>{children}</AdminMoldura>;
}
