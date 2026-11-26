"use client";

import { useEffect, useState } from "react";
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  TextField,
} from "@mui/material";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { useAlterarEmailPessoal } from "@/hooks/useUsuarios";
import { UsuarioDetalheResponse } from "@/services/domains/usuario";

/** Mesma regra do @Email do servidor, só para avisar antes de enviar. */
const FORMATO_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
/** Tamanho da coluna dados_pessoais.email. */
const TAMANHO_MAXIMO = 100;

/**
 * Cadastra ou corrige o e-mail pessoal, para onde vão os links de senha. É o
 * mesmo campo do cadastro de origem; o e-mail de login não muda.
 */
export default function DialogoEmailPessoal({
  usuario,
  aberto,
  onClose,
}: {
  usuario: UsuarioDetalheResponse;
  aberto: boolean;
  onClose: () => void;
}) {
  const alterar = useAlterarEmailPessoal();
  const [email, setEmail] = useState("");
  const [tocado, setTocado] = useState(false);
  const cadastrando = !usuario.emailPessoalMascarado;

  // Cada abertura começa limpa: o e-mail atual vem mascarado e não serve de valor inicial.
  useEffect(() => {
    if (aberto) {
      setEmail("");
      setTocado(false);
      alterar.reset();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [aberto]);

  const valor = email.trim();
  const erroLocal =
    valor === ""
      ? "Informe o e-mail."
      : valor.length > TAMANHO_MAXIMO
        ? `O e-mail pode ter até ${TAMANHO_MAXIMO} caracteres.`
        : !FORMATO_EMAIL.test(valor)
          ? "E-mail inválido."
          : null;

  async function salvar() {
    setTocado(true);
    if (erroLocal) return;
    try {
      await alterar.mutateAsync({ dadosPessoaisId: usuario.dadosPessoaisId, email: valor });
      onClose();
    } catch {
      // O motivo aparece no Alert abaixo, a partir de alterar.error.
    }
  }

  return (
    <Dialog
      open={aberto}
      onClose={alterar.isPending ? undefined : onClose}
      fullWidth
      maxWidth="xs"
      aria-labelledby="email-pessoal-titulo"
    >
      <DialogTitle id="email-pessoal-titulo">
        {cadastrando ? "Cadastrar e-mail pessoal" : "Alterar e-mail pessoal"}
      </DialogTitle>
      <DialogContent sx={{ display: "flex", flexDirection: "column", gap: 2 }}>
        <DialogContentText>
          Os links de senha vão para este e-mail. A pessoa continua entrando com o e-mail de login{" "}
          <strong>{usuario.email}</strong>
          {cadastrando ? "." : ", e um link enviado antes deixa de valer."}
        </DialogContentText>
        {!cadastrando && (
          <DialogContentText variant="body2">
            Atual: <strong>{usuario.emailPessoalMascarado}</strong>
          </DialogContentText>
        )}
        <TextField
          autoFocus
          fullWidth
          size="small"
          type="email"
          label="Novo e-mail pessoal"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          onBlur={() => setTocado(true)}
          onKeyDown={(e) => {
            if (e.key === "Enter") {
              e.preventDefault();
              salvar();
            }
          }}
          error={tocado && !!erroLocal}
          helperText={tocado ? erroLocal ?? " " : " "}
          disabled={alterar.isPending}
          slotProps={{ htmlInput: { maxLength: TAMANHO_MAXIMO + 20, autoComplete: "off" } }}
        />
        {alterar.error && (
          <Alert severity="error">
            {mensagemDeErro(alterar.error, "Erro ao salvar o e-mail pessoal.")}
          </Alert>
        )}
      </DialogContent>
      <DialogActions>
        <Button variant="outlined" color="inherit" onClick={onClose} disabled={alterar.isPending}>
          Cancelar
        </Button>
        <Button
          variant="contained"
          onClick={salvar}
          disabled={alterar.isPending}
          startIcon={alterar.isPending ? <CircularProgress size={16} /> : undefined}
        >
          {alterar.isPending ? "Salvando..." : "Salvar"}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
