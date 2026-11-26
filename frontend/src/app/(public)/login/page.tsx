"use client";
import { GoogleIcon } from "@/components/GoogleIcon";
import { useGoogleLogin } from "@/hooks/useGoogleLogin";
import { escolaApi, loginApi } from "@/services/api";
import { setAccessToken } from "@/utils/auth";
import {
  Alert,
  Button,
  Checkbox,
  CircularProgress,
  Divider,
  FormControlLabel,
  InputAdornment,
  TextField,
} from "@mui/material";
import ArrowForwardRounded from "@mui/icons-material/ArrowForwardRounded";
import LockOutlined from "@mui/icons-material/LockOutlined";
import MailOutlineRounded from "@mui/icons-material/MailOutlineRounded";
import SchoolOutlined from "@mui/icons-material/SchoolOutlined";
import { useQuery } from "@tanstack/react-query";
import Cookies from "js-cookie";
import { useTheme } from "next-themes";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { toast } from "react-toastify";
import * as S from "./styles";
import BrainDropdownField from "@/components/brainForms/_base/brainDropdownField/brainDropdownField";
import { rotaInicialDoPerfil } from "@/constants/routesConfig";
import { parseRoles, perfilPrincipal } from "@/utils/perfis";
import BrandAside from "./BrandAside";
import { useCorEscola } from "@/contexts/CorEscolaContext";
import EsqueciSenhaDialog from "./EsqueciSenhaDialog";

function decodificarPerfis(token: string): string | null {
  try {
    const base64 = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const json = decodeURIComponent(
      atob(base64)
        .split("")
        .map((c) => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2))
        .join(""),
    );
    return JSON.parse(json).role ?? null;
  } catch {
    return null;
  }
}

function LoginContent() {
  const { setTheme } = useTheme();
  const searchParams = useSearchParams();
  const [isLoading, setIsLoading] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [esqueciAberto, setEsqueciAberto] = useState(false);
  // Vem do cliente HTTP quando o login foi desativado com a sessão aberta.
  const sessaoDesativada = searchParams.get("sessao") === "desativada";
  const { loginWithGoogle, isLoading: googleLoading } = useGoogleLogin();

  // TEMPORÁRIO: seleção manual da escola no login. Remover quando a escola
  // passar a ser identificada automaticamente (ex.: subdomínio).
  const [codigoEscola, setCodigoEscola] = useState(searchParams.get("codigoEscola") || "sigma");
  const { data: escolas = [], isLoading: carregandoEscolas } = useQuery({
    queryKey: ["escolas-login"],
    queryFn: () => escolaApi.listarParaLogin(),
  });
  const escolaValida = escolas.some((escola) => escola.codigo === codigoEscola);

  // O login aparece na cor da escola escolhida. A cor fica guardada, então a
  // primeira tela depois de entrar (por senha ou pelo Google) já abre nela.
  const { aplicarCor } = useCorEscola();
  const corDaEscola = escolas.find((escola) => escola.codigo === codigoEscola)?.cor;
  useEffect(() => {
    if (corDaEscola) aplicarCor(corDaEscola);
  }, [corDaEscola, aplicarCor]);

  useEffect(() => {
    setTheme("light");
  }, [setTheme]);

  async function onSubmitLogin(e: React.FormEvent) {
    e.preventDefault();
    if (!escolaValida) {
      toast.error("Selecione a escola");
      return;
    }
    try {
      setIsLoading(true);
      const response = await loginApi.login({
        email,
        senha: password,
        codigoEscola,
      });

      if (!response || !response.tokenAcesso || !response.refreshToken) {
        throw new Error("Credenciais inválidas");
      }

      Cookies.set("token", response.tokenAcesso);
      Cookies.set("refreshToken", response.refreshToken);

      // Salva também no localStorage para as requisições automáticas
      setAccessToken(response.tokenAcesso);

      // Cada perfil vai para a rota inicial dele, a mesma do middleware. Ler só o
      // primeiro perfil da claim deixava quem acumula perfis, a secretaria e o
      // admin presos em "Redirecionando...".
      const perfis = parseRoles(decodificarPerfis(response.tokenAcesso));
      toast.success("Login realizado com sucesso!");
      window.location.href = perfis.length > 0 ? rotaInicialDoPerfil(perfilPrincipal(perfis)) : "/";
    } catch (error) {
      if (error instanceof Error) {
        console.log("message", error.message);
        toast.error(error.message);
        return;
      }

      console.log("Erro ao realizar login:", error);
      const messageError = "Credenciais inválidas";
      toast.error(messageError);
    } finally {
      setIsLoading(false);
    }
  }

  async function onGoogleLogin() {
    await loginWithGoogle();
  }

  const disabled = isLoading || googleLoading;

  return (
    <S.LoginWrapper>
      <BrandAside />

      <S.Main>
        <S.FormBox>
          <div>
            <h1>Bem-vindo de volta</h1>
            <p className="lede">Entre com sua conta institucional para continuar.</p>
          </div>

          {sessaoDesativada && (
            <Alert severity="warning">
              Seu login foi desativado e a sessão foi encerrada. Fale com a secretaria da escola.
            </Alert>
          )}

          <form onSubmit={onSubmitLogin}>
            {/* TEMPORÁRIO: seleção manual da escola — remover junto com o state codigoEscola. */}
            <BrainDropdownField
              label="Escola"
              size="medium"
              margin="normal"
              value={escolaValida ? codigoEscola : ""}
              onChange={(v) => setCodigoEscola(v ?? "")}
              disabled={disabled || carregandoEscolas}
              startAdornment={
                <InputAdornment position="start">
                  <SchoolOutlined fontSize="small" />
                </InputAdornment>
              }
              options={escolas.map((escola) => ({ key: escola.codigo, value: escola.nome }))}
            />
            <TextField
              fullWidth
              label="E-mail"
              type="email"
              margin="normal"
              variant="outlined"
              placeholder="seu.email@escola.edu.br"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              disabled={disabled}
              slotProps={{
                input: {
                  startAdornment: (
                    <InputAdornment position="start">
                      <MailOutlineRounded fontSize="small" />
                    </InputAdornment>
                  ),
                },
              }}
            />
            <TextField
              fullWidth
              label="Senha"
              type="password"
              margin="normal"
              variant="outlined"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              disabled={disabled}
              slotProps={{
                input: {
                  startAdornment: (
                    <InputAdornment position="start">
                      <LockOutlined fontSize="small" />
                    </InputAdornment>
                  ),
                },
              }}
            />

            <S.Row>
              <FormControlLabel
                control={<Checkbox size="small" defaultChecked disabled={disabled} />}
                label="Manter conectada"
                slotProps={{ typography: { fontSize: "0.833rem" } }}
              />
              <S.MiniLink type="button" onClick={() => setEsqueciAberto(true)} disabled={disabled}>
                Esqueci a senha
              </S.MiniLink>
            </S.Row>

            <Button
              type="submit"
              variant="contained"
              fullWidth
              size="large"
              endIcon={!disabled && <ArrowForwardRounded />}
              sx={{ borderRadius: "10px", py: 1.25 }}
              disabled={disabled}
            >
              {isLoading ? <CircularProgress size={22} color="inherit" /> : "Entrar"}
            </Button>
          </form>

          <Divider sx={{ fontSize: "0.833rem", color: "text.secondary" }}>ou</Divider>

          <Button
            onClick={onGoogleLogin}
            variant="outlined"
            fullWidth
            size="large"
            sx={{
              borderRadius: "10px",
              border: "1px solid #dadce0",
              color: "#3c4043",
              backgroundColor: "transparent",
              textTransform: "none",
              fontSize: ".9rem",
              gap: 1,
              "&:hover": {
                backgroundColor: "#f7f8f8",
                border: "1px solid #dadce0",
              },
            }}
            disabled={disabled}
          >
            <GoogleIcon size={20} />
            Continuar com Google
          </Button>
        </S.FormBox>
        <EsqueciSenhaDialog
          open={esqueciAberto}
          onClose={() => setEsqueciAberto(false)}
          emailInicial={email}
          codigoEscola={escolaValida ? codigoEscola : ""}
          escolas={escolas}
        />
      </S.Main>
    </S.LoginWrapper>
  );
}

export default function LoginPage() {
  return (
    <Suspense
      fallback={
        <S.LoginWrapper>
          <BrandAside />
          <S.Main>
            <CircularProgress />
          </S.Main>
        </S.LoginWrapper>
      }
    >
      <LoginContent />
    </Suspense>
  );
}
