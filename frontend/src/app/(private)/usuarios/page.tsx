"use client";

import { Fragment, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Alert,
  Avatar,
  Box,
  Button,
  CircularProgress,
  Divider,
  IconButton,
  InputAdornment,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Typography,
} from "@mui/material";
import { visuallyHidden } from "@mui/utils";
import SearchIcon from "@mui/icons-material/Search";
import WarningAmberIcon from "@mui/icons-material/WarningAmber";
import PersonAddAltOutlinedIcon from "@mui/icons-material/PersonAddAltOutlined";
import MoreVertIcon from "@mui/icons-material/MoreVert";
import OpenInNewIcon from "@mui/icons-material/OpenInNew";
import LockResetIcon from "@mui/icons-material/LockReset";
import PersonOffOutlinedIcon from "@mui/icons-material/PersonOffOutlined";
import HowToRegOutlinedIcon from "@mui/icons-material/HowToRegOutlined";
import FileDownloadOutlinedIcon from "@mui/icons-material/FileDownloadOutlined";
import { toast } from "react-toastify";
import Badge from "@/components/badge";
import BrainDropdownField from "@/components/brainForms/_base/brainDropdownField/brainDropdownField";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import BrainResultNotFound from "@/components/resultNotFound/resultNotFound";
import { RoutesEnum } from "@/enums";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import { useDebouncedValue } from "@/hooks/useDebouncedValue";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { useGruposParaFiltro, useUsuarios } from "@/hooks/useUsuarios";
import { SituacaoLogin, UsuarioListaResponse } from "@/services/domains/usuario";
import { iniciais } from "@/utils/utils";
import { PERFIS_COM_GRUPO, nomeDoPerfil } from "../grupos-usuarios/perfisDeGrupo";
import NovoUsuarioMenu from "./NovoUsuarioMenu";
import { AcaoLogin, DialogoAcaoLogin, motivoSemRedefinir } from "./acoesLogin";
import { exportarUsuarios } from "./exportarUsuarios";
import { BadgeSituacao, NOME_SITUACAO, partesDataHora, ultimoAcessoPorExtenso } from "./situacaoLogin";
import * as S from "./styles";

/** Espera entre a digitação e a chamada à API. */
const DEBOUNCE_MS = 350;
/** Opções de tamanho de página oferecidas no rodapé da tabela. */
const LINHAS_POR_PAGINA = [10, 25, 50];
const PERFIS_DO_FILTRO: PerfilNomeEnum[] = [PerfilNomeEnum.ADMIN, ...PERFIS_COM_GRUPO];
const SITUACOES: SituacaoLogin[] = ["ATIVO", "AGUARDANDO_VERIFICACAO", "DESATIVADO"];
/** Colunas que somem no celular; os perfis passam para baixo do e-mail. */
const SO_TELA_LARGA = { display: { xs: "none", sm: "table-cell" } } as const;

/** Lista de quem tem login na escola (docs/permissoes.md, seção 9.8). */
export default function UsuariosPage() {
  const router = useRouter();
  const [busca, setBusca] = useState("");
  const buscaAplicada = useDebouncedValue(busca.trim(), DEBOUNCE_MS);
  const [perfil, setPerfil] = useState<PerfilNomeEnum | undefined>();
  const [grupoId, setGrupoId] = useState<number | undefined>();
  const [situacao, setSituacao] = useState<SituacaoLogin | undefined>();
  const [semAcesso, setSemAcesso] = useState(false);
  const [comAcessoIndividual, setComAcessoIndividual] = useState(false);
  const [pagina, setPagina] = useState(0);
  const [linhasPorPagina, setLinhasPorPagina] = useState(LINHAS_POR_PAGINA[0]);
  const [acaoNaLinha, setAcaoNaLinha] = useState<{
    usuario: UsuarioListaResponse;
    acao: AcaoLogin;
  } | null>(null);
  const [exportando, setExportando] = useState(false);
  const grupos = useGruposParaFiltro();

  const gruposDoFiltro = useMemo(
    () => (perfil ? grupos.filter((g) => g.perfil === perfil) : grupos),
    [grupos, perfil],
  );

  const filtro = {
    busca: buscaAplicada || undefined,
    perfil,
    grupoId,
    situacao,
    semAcesso: semAcesso || undefined,
    comAcessoIndividual: comAcessoIndividual || undefined,
  };
  const { usuarios, total, loading, atualizando, error, refetch } = useUsuarios({
    ...filtro,
    page: pagina,
    size: linhasPorPagina,
  });

  async function exportar() {
    setExportando(true);
    try {
      const quantos = await exportarUsuarios(filtro);
      toast.success(`${quantos} ${quantos === 1 ? "usuário exportado" : "usuários exportados"}.`);
    } catch (e) {
      toast.error(mensagemDeErro(e, "Erro ao exportar os usuários."));
    } finally {
      setExportando(false);
    }
  }

  // Qualquer mudança de critério invalida a página atual.
  useEffect(
    () => setPagina(0),
    [buscaAplicada, perfil, grupoId, situacao, semAcesso, comAcessoIndividual],
  );

  // Trocar o perfil tira do filtro o grupo de outro perfil.
  useEffect(() => {
    if (grupoId != null && !gruposDoFiltro.some((g) => g.id === grupoId)) setGrupoId(undefined);
  }, [gruposDoFiltro, grupoId]);

  const temCriterio =
    busca.trim() !== "" ||
    perfil != null ||
    grupoId != null ||
    situacao != null ||
    semAcesso ||
    comAcessoIndividual;

  function limparFiltros() {
    setBusca("");
    setPerfil(undefined);
    setGrupoId(undefined);
    setSituacao(undefined);
    setSemAcesso(false);
    setComAcessoIndividual(false);
  }

  const abrir = (usuario: UsuarioListaResponse) =>
    router.push(`${RoutesEnum.USUARIOS}/${usuario.dadosPessoaisId}`);

  return (
    <PageScaffold
      title="Usuários"
      description="Consulte quem tem login na escola e gerencie o acesso de cada pessoa."
      actions={<NovoUsuarioMenu />}
    >
      <S.Stack>
        <S.FiltrosCard>
          <S.FiltrosHeader>
            <S.FiltrosResumo>
              {loading
                ? "Carregando usuários..."
                : `${total} ${total === 1 ? "usuário" : "usuários"}`}
            </S.FiltrosResumo>
            <S.FiltrosAcoes>
              {temCriterio && (
                <S.LinkButton type="button" onClick={limparFiltros}>
                  Limpar filtros
                </S.LinkButton>
              )}
              <Button
                variant="outlined"
                size="small"
                startIcon={
                  exportando ? <CircularProgress size={16} /> : <FileDownloadOutlinedIcon />
                }
                onClick={exportar}
                disabled={exportando || loading || total === 0}
              >
                {exportando ? "Exportando..." : "Exportar"}
              </Button>
            </S.FiltrosAcoes>
          </S.FiltrosHeader>

          <TextField
            fullWidth
            size="small"
            placeholder="Nome, nome social ou e-mail..."
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            slotProps={{
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <SearchIcon fontSize="small" color="action" />
                  </InputAdornment>
                ),
              },
              htmlInput: { "aria-label": "Buscar usuários" },
            }}
          />

          <S.FiltroRow>
            <BrainDropdownField<PerfilNomeEnum>
              label="Perfil"
              placeholder="Todos"
              value={perfil}
              onChange={(v) => setPerfil(v ?? undefined)}
              options={PERFIS_DO_FILTRO.map((p) => ({ key: p, value: nomeDoPerfil(p) }))}
            />
            <BrainDropdownField<number>
              label="Grupo"
              placeholder="Todos"
              value={grupoId}
              onChange={(v) => setGrupoId(v ?? undefined)}
              options={gruposDoFiltro.map((g) => ({
                key: g.id,
                value: `${g.nome}${perfil ? "" : ` · ${nomeDoPerfil(g.perfil)}`}${
                  g.ativo ? "" : " (inativo)"
                }`,
              }))}
            />
            <BrainDropdownField<SituacaoLogin>
              label="Situação do login"
              placeholder="Todas"
              value={situacao}
              onChange={(v) => setSituacao(v ?? undefined)}
              options={SITUACOES.map((s) => ({ key: s, value: NOME_SITUACAO[s] }))}
            />
          </S.FiltroRow>

          <S.AtalhoRow>
            <S.AtalhoChip
              type="button"
              $ativo={semAcesso}
              aria-pressed={semAcesso}
              onClick={() => setSemAcesso((atual) => !atual)}
            >
              <WarningAmberIcon />
              Sem acesso em algum perfil
            </S.AtalhoChip>
            <S.AtalhoChip
              type="button"
              $ativo={comAcessoIndividual}
              aria-pressed={comAcessoIndividual}
              onClick={() => setComAcessoIndividual((atual) => !atual)}
            >
              <PersonAddAltOutlinedIcon />
              Com acesso individual
            </S.AtalhoChip>
          </S.AtalhoRow>
        </S.FiltrosCard>

        {error && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={() => refetch()}>
                Tentar novamente
              </Button>
            }
          >
            {error}
          </Alert>
        )}

        {!error && loading && (
          <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
            <CircularProgress />
          </Box>
        )}

        {!error && !loading && usuarios.length === 0 && (
          <BrainResultNotFound
            message="Nenhum usuário encontrado"
            description={
              temCriterio
                ? "Ajuste a busca ou os filtros para encontrar a pessoa."
                : "Ninguém tem login na escola ainda."
            }
          />
        )}

        {!error && !loading && usuarios.length > 0 && (
          <TableContainer
            component={Paper}
            aria-busy={atualizando}
            sx={{ boxShadow: 1, opacity: atualizando ? 0.6 : 1, transition: "opacity 150ms" }}
          >
            <Table
              aria-label="tabela de usuários"
              sx={{
                minWidth: { xs: 0, sm: 720 },
                // No celular a tabela encolhe em vez de rolar de lado.
                "& th, & td": { px: { xs: 1, sm: 2 } },
              }}
            >
              <TableHead>
                <TableRow sx={{ backgroundColor: "action.hover" }}>
                  <TableCell sx={{ fontWeight: "bold", width: { sm: 300 } }}>Usuário</TableCell>
                  <TableCell sx={{ fontWeight: "bold", ...SO_TELA_LARGA }}>Perfis</TableCell>
                  <TableCell sx={{ fontWeight: "bold", ...SO_TELA_LARGA }}>Grupos</TableCell>
                  <TableCell sx={{ fontWeight: "bold" }}>Login</TableCell>
                  <TableCell sx={{ fontWeight: "bold", ...SO_TELA_LARGA }}>Último acesso</TableCell>
                  <TableCell sx={{ width: 48 }}>
                    <Box component="span" style={visuallyHidden}>
                      Ações
                    </Box>
                  </TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {usuarios.map((usuario) => (
                  <LinhaUsuario
                    key={usuario.dadosPessoaisId}
                    usuario={usuario}
                    onAbrir={() => abrir(usuario)}
                    onAcao={(acao) => setAcaoNaLinha({ usuario, acao })}
                  />
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={total}
              page={pagina}
              onPageChange={(_, novaPagina) => setPagina(novaPagina)}
              rowsPerPage={linhasPorPagina}
              onRowsPerPageChange={(e) => {
                setLinhasPorPagina(Number(e.target.value));
                setPagina(0);
              }}
              rowsPerPageOptions={LINHAS_POR_PAGINA}
              labelRowsPerPage="Linhas por página"
              labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`}
            />
          </TableContainer>
        )}
      </S.Stack>

      <DialogoAcaoLogin
        alvo={
          acaoNaLinha
            ? {
                dadosPessoaisId: acaoNaLinha.usuario.dadosPessoaisId,
                nome: acaoNaLinha.usuario.nomeSocial?.trim() || acaoNaLinha.usuario.nome,
                situacao: acaoNaLinha.usuario.situacao,
                emailPessoalMascarado: acaoNaLinha.usuario.emailPessoalMascarado,
              }
            : null
        }
        acao={acaoNaLinha?.acao ?? null}
        onClose={() => setAcaoNaLinha(null)}
      />
    </PageScaffold>
  );
}

function LinhaUsuario({
  usuario,
  onAbrir,
  onAcao,
}: {
  usuario: UsuarioListaResponse;
  onAbrir: () => void;
  onAcao: (acao: AcaoLogin) => void;
}) {
  const nomeExibido = usuario.nomeSocial?.trim() || usuario.nome;
  const temIndividual = usuario.perfisComAcessoIndividual.length > 0;

  return (
    <TableRow
      hover
      tabIndex={0}
      role="link"
      aria-label={`Abrir detalhes de ${nomeExibido}`}
      onClick={onAbrir}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onAbrir();
        }
      }}
      sx={{ cursor: "pointer", "&:last-child td": { border: 0 } }}
    >
      <TableCell>
        <Box sx={{ display: "flex", alignItems: "center", gap: 1.5, minWidth: 0 }}>
          <Avatar sx={{ width: 32, height: 32, fontSize: 12, flexShrink: 0 }}>
            {iniciais(nomeExibido)}
          </Avatar>
          <Box sx={{ minWidth: 0 }}>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>
              {nomeExibido}
            </Typography>
            <Typography
              variant="caption"
              color="text.secondary"
              display="block"
              sx={{ wordBreak: "break-all" }}
            >
              {usuario.email}
            </Typography>
            <Typography
              variant="caption"
              color={usuario.perfisSemAcesso.length > 0 ? "warning.main" : "text.secondary"}
              sx={{ display: { xs: "block", sm: "none" } }}
            >
              {usuario.perfis.map(nomeDoPerfil).join(" · ")}
            </Typography>
          </Box>
        </Box>
      </TableCell>
      <TableCell sx={SO_TELA_LARGA}>
        <S.BadgeRow>
          {usuario.perfis.map((p) =>
            usuario.perfisSemAcesso.includes(p) ? (
              <Badge
                key={p}
                $tone="warning"
                title="Sem grupo ativo nem acesso individual: não abre nenhuma tela deste perfil."
              >
                <WarningAmberIcon sx={{ fontSize: 14 }} />
                {nomeDoPerfil(p)}
              </Badge>
            ) : (
              <Badge key={p} $tone="neutral">
                {nomeDoPerfil(p)}
              </Badge>
            ),
          )}
        </S.BadgeRow>
      </TableCell>
      <TableCell sx={SO_TELA_LARGA}>
        {usuario.grupos.length === 0 && !temIndividual ? (
          "—"
        ) : (
          <S.BadgeRow>
            {usuario.grupos.length > 0 && (
              <Typography variant="body2" component="span">
                {usuario.grupos.map((g, i) => (
                  <Fragment key={g.id}>
                    {i > 0 && ", "}
                    {g.ativo ? g.nome : <S.TextoSecundario>{g.nome} (inativo)</S.TextoSecundario>}
                  </Fragment>
                ))}
              </Typography>
            )}
            {temIndividual && (
              <Badge
                $tone="primary"
                title={usuario.perfisComAcessoIndividual.map(nomeDoPerfil).join(", ")}
              >
                Individual
              </Badge>
            )}
          </S.BadgeRow>
        )}
      </TableCell>
      <TableCell>
        <BadgeSituacao situacao={usuario.situacao} motivo={usuario.motivoDesativacao} />
      </TableCell>
      <TableCell sx={SO_TELA_LARGA}>
        {usuario.ultimoAcesso ? (
          <Typography
            variant="body2"
            component="span"
            title={ultimoAcessoPorExtenso(usuario.ultimoAcesso)}
          >
            {partesDataHora(usuario.ultimoAcesso).data}
          </Typography>
        ) : (
          <S.TextoSecundario>Sem registro</S.TextoSecundario>
        )}
      </TableCell>
      <TableCell sx={{ textAlign: "center" }}>
        <MenuAcoesUsuario
          usuario={usuario}
          nome={nomeExibido}
          onAbrir={onAbrir}
          onAcao={onAcao}
        />
      </TableCell>
    </TableRow>
  );
}

/** Não deixa o clique nem o Enter do menu chegarem à linha, que abre a pessoa. */
const naoPropaga = {
  onClick: (e: React.SyntheticEvent) => e.stopPropagation(),
  onKeyDown: (e: React.SyntheticEvent) => e.stopPropagation(),
};

/**
 * Menu de três pontinhos da linha: as mesmas ações de login do detalhe, com o
 * motivo quando não dá. O Menu fica num portal, mas o evento do React sobe
 * pela árvore de componentes até a linha, por isso o naoPropaga nele também.
 */
function MenuAcoesUsuario({
  usuario,
  nome,
  onAbrir,
  onAcao,
}: {
  usuario: UsuarioListaResponse;
  nome: string;
  onAbrir: () => void;
  onAcao: (acao: AcaoLogin) => void;
}) {
  const [ancora, setAncora] = useState<HTMLElement | null>(null);
  const { acoes } = usuario;
  const semRedefinir = motivoSemRedefinir(acoes, usuario.situacao);
  const mostraRedefinir = !acoes.bloqueio && usuario.situacao !== "DESATIVADO";
  const temAcao = mostraRedefinir || acoes.desativar || acoes.reativar;

  const escolher = (acao: AcaoLogin) => {
    setAncora(null);
    onAcao(acao);
  };

  return (
    <>
      <IconButton
        size="small"
        aria-label={`Ações de ${nome}`}
        aria-haspopup="menu"
        aria-expanded={ancora ? "true" : undefined}
        {...naoPropaga}
        onClick={(e) => {
          e.stopPropagation();
          setAncora(e.currentTarget);
        }}
      >
        <MoreVertIcon fontSize="small" />
      </IconButton>
      <Menu
        anchorEl={ancora}
        open={ancora !== null}
        onClose={() => setAncora(null)}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
        transformOrigin={{ vertical: "top", horizontal: "right" }}
        {...naoPropaga}
        slotProps={{ paper: { sx: { minWidth: 220, maxWidth: 300 } } }}
      >
        <MenuItem
          onClick={() => {
            setAncora(null);
            onAbrir();
          }}
        >
          <ListItemIcon>
            <OpenInNewIcon fontSize="small" />
          </ListItemIcon>
          <ListItemText>Ver detalhes</ListItemText>
        </MenuItem>

        {(temAcao || acoes.bloqueio) && <Divider />}

        {acoes.bloqueio && (
          <MenuItem disabled sx={{ whiteSpace: "normal", "&.Mui-disabled": { opacity: 0.8 } }}>
            <ListItemText
              primary="Sem ações de login"
              secondary={acoes.bloqueio}
              slotProps={{ secondary: { sx: { whiteSpace: "normal" } } }}
            />
          </MenuItem>
        )}

        {mostraRedefinir && (
          <MenuItem disabled={!acoes.redefinirSenha} onClick={() => escolher("redefinirSenha")}>
            <ListItemIcon>
              <LockResetIcon fontSize="small" />
            </ListItemIcon>
            <ListItemText
              primary="Redefinir senha"
              secondary={semRedefinir ? `${semRedefinir} Cadastre na página da pessoa.` : undefined}
              slotProps={{ secondary: { sx: { whiteSpace: "normal" } } }}
            />
          </MenuItem>
        )}
        {acoes.desativar && (
          <MenuItem onClick={() => escolher("desativar")} sx={{ color: "error.main" }}>
            <ListItemIcon sx={{ color: "inherit" }}>
              <PersonOffOutlinedIcon fontSize="small" />
            </ListItemIcon>
            <ListItemText>Desativar login</ListItemText>
          </MenuItem>
        )}
        {acoes.reativar && (
          <MenuItem onClick={() => escolher("reativar")}>
            <ListItemIcon>
              <HowToRegOutlinedIcon fontSize="small" />
            </ListItemIcon>
            <ListItemText>Reativar login</ListItemText>
          </MenuItem>
        )}
      </Menu>
    </>
  );
}
