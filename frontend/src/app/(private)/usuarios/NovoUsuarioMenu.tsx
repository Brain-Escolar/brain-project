"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  Box,
  Button,
  Divider,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Typography,
} from "@mui/material";
import AddIcon from "@mui/icons-material/Add";
import KeyboardArrowDownIcon from "@mui/icons-material/KeyboardArrowDown";
import SchoolOutlinedIcon from "@mui/icons-material/SchoolOutlined";
import CoPresentOutlinedIcon from "@mui/icons-material/CoPresentOutlined";
import SupportAgentOutlinedIcon from "@mui/icons-material/SupportAgentOutlined";
import { RoutesEnum } from "@/enums";
import { usePermissoes } from "@/hooks/usePermissoes";
import { comOrigem } from "@/utils/origemDeNavegacao";

/**
 * Perfis que têm tela de cadastro (D57). A tela de Usuários não cria pessoas:
 * leva ao cadastro da área, que cria a pessoa e o login, e volta para cá.
 * Cada opção só aparece para quem abre a tela de cadastro dela.
 */
const OPCOES = [
  {
    tela: "ALUNO_CADASTRO",
    rota: RoutesEnum.ALUNO_CADASTRO,
    rotulo: "Aluno",
    detalhe: "O login do aluno nasce na matrícula. Os responsáveis ganham o deles ao salvar.",
    icone: <SchoolOutlinedIcon fontSize="small" />,
  },
  {
    tela: "PROFESSOR_CADASTRO",
    rota: RoutesEnum.PROFESSOR_CADASTRO,
    rotulo: "Professor",
    detalhe: "Ganha o acesso ao salvar.",
    icone: <CoPresentOutlinedIcon fontSize="small" />,
  },
  {
    tela: "SECRETARIO_CADASTRO",
    rota: RoutesEnum.SECRETARIO_CADASTRO,
    rotulo: "Secretário",
    detalhe: "Ganha o acesso ao salvar.",
    icone: <SupportAgentOutlinedIcon fontSize="small" />,
  },
] as const;

/** "Novo usuário": menu com os cadastros que quem vê pode abrir. Some se não houver nenhum. */
export default function NovoUsuarioMenu() {
  const router = useRouter();
  const { podeTelaEmAlgumPerfil, carregando } = usePermissoes();
  const [ancora, setAncora] = useState<HTMLElement | null>(null);

  // A guarda de rota aceita a tela em qualquer perfil da pessoa; o menu segue a mesma regra.
  const opcoes = OPCOES.filter((opcao) => podeTelaEmAlgumPerfil(opcao.tela));
  if (carregando || opcoes.length === 0) return null;

  const abrir = (rota: string) => {
    setAncora(null);
    router.push(comOrigem(rota, "usuarios"));
  };

  return (
    <>
      <Button
        variant="contained"
        size="small"
        startIcon={<AddIcon />}
        endIcon={<KeyboardArrowDownIcon />}
        aria-haspopup="menu"
        aria-expanded={ancora ? "true" : undefined}
        aria-controls={ancora ? "novo-usuario-menu" : undefined}
        onClick={(e) => setAncora(e.currentTarget)}
      >
        Novo usuário
      </Button>
      <Menu
        id="novo-usuario-menu"
        anchorEl={ancora}
        open={ancora !== null}
        onClose={() => setAncora(null)}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
        transformOrigin={{ vertical: "top", horizontal: "right" }}
        slotProps={{ paper: { sx: { width: 320, maxWidth: "calc(100vw - 32px)" } } }}
      >
        {opcoes.map((opcao) => (
          <MenuItem key={opcao.tela} onClick={() => abrir(opcao.rota)} sx={{ alignItems: "flex-start" }}>
            <ListItemIcon sx={{ mt: 0.5 }}>{opcao.icone}</ListItemIcon>
            <ListItemText
              primary={opcao.rotulo}
              secondary={opcao.detalhe}
              slotProps={{ secondary: { sx: { whiteSpace: "normal" } } }}
            />
          </MenuItem>
        ))}
        <Divider />
        <Box component="li" role="none" sx={{ px: 2, py: 1 }}>
          <Typography variant="caption" color="text.secondary" component="p">
            Responsáveis são cadastrados junto com o aluno. Diretor e Orientação não têm cadastro:
            são dados a quem já tem login, na seção Perfis da página da pessoa.
          </Typography>
        </Box>
      </Menu>
    </>
  );
}
