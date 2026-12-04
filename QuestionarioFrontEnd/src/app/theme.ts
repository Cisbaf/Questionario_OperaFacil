"use client";

import { createTheme } from "@mui/material/styles";

export const theme = createTheme({
  palette: {
    mode: "light",
    primary: { main: "#962A22", dark: "#6E1E18", light: "#F7E9E7" },
    secondary: { main: "#E8DA00", contrastText: "#3A3A3A" },
    background: { default: "#F7F6F1", paper: "#FFFFFF" },
  },
  typography: {
    fontFamily: "Inter, Arial, sans-serif",
    h4: { fontWeight: 750, letterSpacing: "-0.03em" },
    h6: { fontWeight: 700 },
    button: { fontWeight: 700, textTransform: "none" },
  },
  shape: { borderRadius: 12 },
  components: {
    MuiPaper: { styleOverrides: { root: { backgroundImage: "none" } } },
    MuiButton: { defaultProps: { disableElevation: true } },
    MuiTableCell: { styleOverrides: { head: { fontWeight: 700, color: "#526071", background: "#F8FAFC" } } },
  },
});
