"use client";

import { Suspense, useEffect, useState } from "react";
import NextLink from "next/link";
import { useTheme } from "next-themes";
import { Alert, Button, CircularProgress, InputAdornment, TextField } from "@mui/material";
import ArrowForwardRounded from "@mui/icons-material/ArrowForwardRounded";
import CheckCircleOutlineRounded from "@mui/icons-material/CheckCircleOutlineRounded";
import LockOutlined from "@mui/icons-material/LockOutlined";
import { usuarioApi } from "@/services/api";
import { useBrainSearchParams } from "@/hooks/useBrainSearchParams";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { InformacaoLinkSenhaResponse } from "@/services/domains/usuario";
import BrandAside from "../login/BrandAside";
import * as S from "../login/styles";

const TAMANHO_MINIMO = 8;

const BOTAO_SX = { borderRadius: "10px", py: 1.25 } as const;

const ADORNO_CADEADO = {
  input: {
    startAdornment: (
      <InputAdornment position="start">
        <LockOutlined fontSize="small" />
      </InputAdornment>
    ),
  },
};

/**
 * Página pública do link de senha (docs/permissoes.md, D48): primeiro acesso
 * ou redefinição. A escola vem dentro do token, então o link funciona sem
 * mais nada na URL. Mesmo layout do login.
 */
function NovaSenhaContent() {
  const { setTheme } = useTheme();
  const token = useBrainSearchParams("token");
  const [info, setInfo] = useState<InformacaoLinkSenhaResponse | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [linkInvalido, setLinkInvalido] = useState<string | null>(null);
  const [senha, setSenha] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [concluido, setConcluido] = useState(false);

  useEffect(() => {
    setTheme("light");
  }, [setTheme]);

  useEffect(() => {
    if (!token) {
      setLinkInvalido("Link incompleto. Abra de novo o link do e-mail.");
      setCarregando(false);
      return;
    }
    usuarioApi
      .informacaoLinkSenha(token)
      .then(setInfo)
      .catch((error) =>
        setLinkInvalido(mensagemDeErro(error, "Este link é inválido ou expirou. Peça um novo.")),
      )
      .finally(() => setCarregando(false));
  }, [token]);

  const curta = senha.length > 0 && senha.length < TAMANHO_MINIMO;
  const diferentes = confirmacao.length > 0 && senha !== confirmacao;

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    if (!token || curta || diferentes) return;
    setErro(null);
    try {
      setEnviando(true);
      await usuarioApi.definirSenha({ token, novaSenha: senha, novaSenhaConfirmacao: confirmacao });
      setConcluido(true);
    } catch (error) {
      setErro(mensagemDeErro(error, "Não foi possível salvar a senha."));
    } finally {
      setEnviando(false);
    }
  }

  const irParaLogin = (
    <Button
      component={NextLink}
      href="/login"
      variant="contained"
      fullWidth
      size="large"
      endIcon={<ArrowForwardRounded />}
      sx={BOTAO_SX}
    >
      Ir para o login
    </Button>
  );

  let conteudo: React.ReactNode;

  if (carregando) {
    conteudo = <CircularProgress sx={{ alignSelf: "center" }} />;
  } else if (linkInvalido || !info) {
    conteudo = (
      <>
        <div>
          <h1>Link indisponível</h1>
          <p className="lede">Use &quot;Esqueci a senha&quot; no login para receber um novo.</p>
        </div>
        <Alert severity="error">{linkInvalido ?? "Este link é inválido ou expirou."}</Alert>
        {irParaLogin}
      </>
    );
  } else if (concluido) {
    conteudo = (
      <>
        <CheckCircleOutlineRounded color="success" sx={{ fontSize: 48 }} />
        <div>
          <h1>Senha salva</h1>
          <p className="lede">
            Entre com o login <strong>{info.login}</strong> e a senha nova.
          </p>
        </div>
        {irParaLogin}
      </>
    );
  } else {
    conteudo = (
      <>
        <div>
          <h1>{info.finalidade === "DEFINIR" ? "Defina sua senha" : "Crie uma senha nova"}</h1>
          <p className="lede">
            Olá, {info.nome}. Seu login é <strong>{info.login}</strong>.
          </p>
        </div>

        <form onSubmit={salvar}>
          <TextField
            fullWidth
            label="Senha nova"
            type="password"
            margin="normal"
            placeholder="••••••••"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            error={curta}
            helperText={`Pelo menos ${TAMANHO_MINIMO} caracteres.`}
            autoComplete="new-password"
            required
            autoFocus
            disabled={enviando}
            slotProps={ADORNO_CADEADO}
          />
          <TextField
            fullWidth
            label="Repita a senha"
            type="password"
            margin="normal"
            placeholder="••••••••"
            value={confirmacao}
            onChange={(e) => setConfirmacao(e.target.value)}
            error={diferentes}
            helperText={diferentes ? "As senhas não coincidem." : " "}
            autoComplete="new-password"
            required
            disabled={enviando}
            slotProps={ADORNO_CADEADO}
          />
          {erro && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {erro}
            </Alert>
          )}
          <Button
            type="submit"
            variant="contained"
            fullWidth
            size="large"
            endIcon={!enviando && <ArrowForwardRounded />}
            sx={{ ...BOTAO_SX, mt: 1 }}
            disabled={enviando || !senha || !confirmacao || curta || diferentes}
          >
            {enviando ? <CircularProgress size={22} color="inherit" /> : "Salvar senha"}
          </Button>
        </form>
      </>
    );
  }

  return (
    <S.LoginWrapper>
      <BrandAside />
      <S.Main>
        <S.FormBox>{conteudo}</S.FormBox>
      </S.Main>
    </S.LoginWrapper>
  );
}

export default function NovaSenhaPage() {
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
      <NovaSenhaContent />
    </Suspense>
  );
}
