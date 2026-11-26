import CustomProviderTheme from "@/styles/Providers";
import BrainMuiThemeProvider from "@/styles/BrainMuiThemeProvider";
import { CorEscolaProvider } from "@/contexts/CorEscolaContext";
import { SCRIPT_COR_ESCOLA } from "@/styles/coresEscola";
import { AuthProvider } from "@/hooks/useAuth";
import { AppRouterCacheProvider } from "@mui/material-nextjs/v15-appRouter";
import CssBaseline from "@mui/material/CssBaseline";
import type { Metadata } from "next";
import { Hanken_Grotesk } from "next/font/google";
import { ThemeProvider } from "next-themes";
import { SpeedInsights } from "@vercel/speed-insights/next";
import { ToastContainer } from "react-toastify";

const hankenGrotesk = Hanken_Grotesk({
  variable: "--font-hanken",
  subsets: ["latin"],
  display: "swap",
});

export const metadata: Metadata = {
  title: "Brain",
  description: "Brain",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    // suppressHydrationWarning: o next-themes e o script da cor da escola mexem
    // nos atributos do <html> antes do React subir.
    <html suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: SCRIPT_COR_ESCOLA }} />
      </head>
      <body className={hankenGrotesk.variable}>
        <ThemeProvider>
          <AppRouterCacheProvider>
            <CorEscolaProvider>
              <BrainMuiThemeProvider>
                <CustomProviderTheme>
                  <AuthProvider>
                    <CssBaseline />
                    <div className="app">
                      {children}
                      <ToastContainer />
                    </div>
                  </AuthProvider>
                </CustomProviderTheme>
              </BrainMuiThemeProvider>
            </CorEscolaProvider>
          </AppRouterCacheProvider>
        </ThemeProvider>
        <SpeedInsights />
      </body>
    </html>
  );
}
