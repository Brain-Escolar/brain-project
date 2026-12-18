"use client";
import { RoutesEnum } from "@/enums";
import { useTurmas } from "@/hooks/useTurmas";
import { useTurmaMutations } from "@/app/(private)/turma/useTurmaMutations";
import { TurmaListaResponse } from "@/services/domains/turma/response";
import { useState } from "react";
import {
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Button,
  Box,
  Typography,
  IconButton,
  CircularProgress,
  Alert,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
} from "@mui/material";
import { Edit, Delete, Add, CalendarMonth } from "@mui/icons-material";
import { useRouter } from "next/navigation";
import PageScaffold from "@/components/pageScaffold/PageScaffold";

export default function ListaTurmaPage() {
  const router = useRouter();
  const { turmas, loading, error, refetch } = useTurmas();
  const { deleteTurma } = useTurmaMutations();

  // Estado para o modal de confirmação
  const [deleteModalOpen, setDeleteModalOpen] = useState(false);
  const [turmaToDelete, setTurmaToDelete] = useState<{
    id: string;
    nome: string;
  } | null>(null);

  const handleEditTurma = (turmaId: string) => {
    router.push(`${RoutesEnum.TURMA_CADASTRO}?id=${turmaId}`);
  };

  const handleDeleteTurma = (turmaId: string, turmaNome: string) => {
    setTurmaToDelete({ id: turmaId, nome: turmaNome });
    setDeleteModalOpen(true);
  };

  const handleConfirmDelete = async () => {
    if (turmaToDelete) {
      try {
        await deleteTurma.mutateAsync(turmaToDelete.id);
        setDeleteModalOpen(false);
        setTurmaToDelete(null);
      } catch (error) {
        // O erro é tratado no hook useTurmaMutations
        console.error("Erro ao deletar turma:", error);
      }
    }
  };

  const handleCancelDelete = () => {
    setDeleteModalOpen(false);
    setTurmaToDelete(null);
  };

  const handleNewTurma = () => {
    router.push(RoutesEnum.TURMA_CADASTRO);
  };

  return (
    <PageScaffold
      title="Lista de Turmas"
      description="Gerencie as turmas cadastradas no sistema"
      actions={
        <Button variant="contained" startIcon={<Add />} onClick={handleNewTurma} sx={{ height: "fit-content" }}>
          Nova Turma
        </Button>
      }
    >
      {loading && (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      )}

      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
          <Button onClick={() => refetch()} sx={{ ml: 2 }}>
            Tentar novamente
          </Button>
        </Alert>
      )}

      {!loading && !error && (
        <TableContainer component={Paper} sx={{ boxShadow: 1 }}>
          <Table sx={{ minWidth: { xs: 0, sm: 650 } }} aria-label="tabela de turmas">
            <TableHead>
              <TableRow sx={{ backgroundColor: "#f5f5f5" }}>
                <TableCell sx={{ fontWeight: "bold" }}>Nome</TableCell>
                <TableCell sx={{ fontWeight: "bold", textAlign: "center" }}>Ações</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {turmas.map((turma: TurmaListaResponse) => (
                <TableRow
                  key={turma.id}
                  sx={{ "&:last-child td, &:last-child th": { border: 0 } }}
                >
                  <TableCell component="th" scope="row">
                    <Typography variant="body2" sx={{ fontWeight: 500 }}>
                      {turma.nome}
                    </Typography>
                  </TableCell>
                  <TableCell>
                    <Box sx={{ display: "flex", justifyContent: "center", gap: 1 }}>
                      <IconButton
                        size="small"
                        onClick={() => router.push(`${RoutesEnum.TURMA_DEFINIR_HORARIOS}?turmaId=${turma.id}`)}
                        sx={{ color: "primary.main" }}
                        title="Grade horária"
                      >
                        <CalendarMonth fontSize="small" />
                      </IconButton>
                      <IconButton
                        size="small"
                        onClick={() => handleEditTurma(turma.id.toString())}
                        sx={{ color: "primary.main" }}
                        title="Editar"
                      >
                        <Edit fontSize="small" />
                      </IconButton>
                      <IconButton
                        size="small"
                        onClick={() => handleDeleteTurma(turma.id.toString(), turma.nome)}
                        sx={{ color: "error.main" }}
                        title="Excluir"
                      >
                        <Delete fontSize="small" />
                      </IconButton>
                    </Box>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Modal de confirmação para deletar turma */}
      <Dialog
        open={deleteModalOpen}
        onClose={handleCancelDelete}
        aria-labelledby="delete-dialog-title"
        aria-describedby="delete-dialog-description"
      >
        <DialogTitle id="delete-dialog-title">Confirmar Exclusão</DialogTitle>
        <DialogContent>
          <DialogContentText id="delete-dialog-description">
            Tem certeza que deseja excluir a turma <strong>{turmaToDelete?.nome}</strong>?
            <br />
            Esta ação não pode ser desfeita.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button variant="outlined" onClick={handleCancelDelete} color="inherit" disabled={deleteTurma.isPending}>
            Cancelar
          </Button>
          <Button
            onClick={handleConfirmDelete}
            color="error"
            variant="contained"
            disabled={deleteTurma.isPending}
            startIcon={deleteTurma.isPending ? <CircularProgress size={16} /> : <Delete />}
          >
            {deleteTurma.isPending ? "Excluindo..." : "Excluir"}
          </Button>
        </DialogActions>
      </Dialog>
    </PageScaffold>
  );
}
