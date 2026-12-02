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
  InputAdornment,
  TextField,
} from "@mui/material";
import MailOutlineRounded from "@mui/icons-material/MailOutlineRounded";
import SchoolOutlined from "@mui/icons-material/SchoolOutlined";
import BrainDropdownField from "@/components/brainForms/_base/brainDropdownField/brainDropdownField";
import { usuarioApi } from "@/services/api";
import { EscolaLoginResponse } from "@/services/domains/escola/response";

interface EsqueciSenhaDialogProps {
  open: boolean;
  onClose: () => void;
  emailInicial: string;
  codigoEscola: string;
  escolas: EscolaLoginResponse[];
}

/**
 * "Esqueci a senha" (docs/permissoes.md, D48). O link vai para o e-mail
 * pessoal do cadastro, e a resposta é a mesma exista ou não o login, para a
 * tela não revelar quem tem conta.
 */
export default function EsqueciSenhaDialog({
  open,
  onClose,
  emailInicial,
  codigoEscola,
  escolas,
}: EsqueciSenhaDialogProps) {
  const [email, setEmail] = useState(emailInicial);
  const [escola, setEscola] = useState(codigoEscola);
  const [enviando, setEnviando] = useState(false);
  const [enviado, setEnviado] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    if (open) {
      setEmail(emailInicial);
      setEscola(codigoEscola);
      setEnviado(false);
      setErro(null);
    }
  }, [open, emailInicial, codigoEscola]);

  async function enviar(e: React.FormEvent) {
    e.preventDefault();
    setErro(null);
    try {
      setEnviando(true);
      await usuarioApi.esqueciSenha({ email: email.trim(), codigoEscola: escola });
      setEnviado(true);
    } catch {
      setErro("Não foi possível enviar agora. Confira a escola e tente de novo.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <form onSubmit={enviar}>
        <DialogTitle>Esqueci a senha</DialogTitle>
        <DialogContent>
          {enviado ? (
            <Alert severity="success">
              Se houver um login com esse e-mail, enviamos um link para o e-mail pessoal
              cadastrado. Ele vale por 1 hora; se não chegar, confira o spam ou fale com a
              secretaria.
            </Alert>
          ) : (
            <>
              <DialogContentText>
                Informe o e-mail que você usa para entrar. Enviaremos um link para criar uma senha
                nova.
              </DialogContentText>
              <BrainDropdownField
                label="Escola"
                size="medium"
                margin="normal"
                value={escola}
                onChange={(v) => setEscola(v ?? "")}
                disabled={enviando}
                required
                startAdornment={
                  <InputAdornment position="start">
                    <SchoolOutlined fontSize="small" />
                  </InputAdornment>
                }
                options={escolas.map((item) => ({ key: item.codigo, value: item.nome }))}
              />
              <TextField
                fullWidth
                label="E-mail"
                type="email"
                margin="normal"
                placeholder="seu.email@escola.edu.br"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                disabled={enviando}
                required
                autoFocus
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
              {erro && (
                <Alert severity="error" sx={{ mt: 1 }}>
                  {erro}
                </Alert>
              )}
            </>
          )}
        </DialogContent>
        <DialogActions>
          {enviado ? (
            <Button variant="contained" onClick={onClose}>
              Voltar ao login
            </Button>
          ) : (
            <>
              <Button variant="outlined" color="inherit" onClick={onClose} disabled={enviando}>
                Cancelar
              </Button>
              <Button
                type="submit"
                variant="contained"
                disabled={enviando || !email.trim() || !escola}
                startIcon={enviando ? <CircularProgress size={16} /> : undefined}
              >
                {enviando ? "Enviando..." : "Enviar link"}
              </Button>
            </>
          )}
        </DialogActions>
      </form>
    </Dialog>
  );
}
