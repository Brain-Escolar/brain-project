"use client";
import { useSegmentoMutations } from "@/app/(private)/segmento/useSegmentoMutations";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import { RoutesEnum } from "@/enums";
import { useSegmentos } from "@/hooks/useSegmentos";
import { Add, Delete, Edit } from "@mui/icons-material";
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  IconButton,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from "@mui/material";
import { useRouter } from "next/navigation";
import { useState } from "react";

export default function ListaSegmentoPage() {
  const router = useRouter();
  const { segmentos, loading, error, refetch } = useSegmentos();
  const { deleteSegmento } = useSegmentoMutations();
  const [paraExcluir, setParaExcluir] = useState<{ id: string; nome: string } | null>(null);

  async function confirmarExclusao() {
    if (!paraExcluir) return;
    try {
      await deleteSegmento.mutateAsync(paraExcluir.id);
      setParaExcluir(null);
    } catch (e) {
      // A mensagem (ex.: segmento em uso) já sai no toast da mutation.
      console.error("Erro ao excluir segmento:", e);
    }
  }

  return (
    <PageScaffold
      title="Lista de Segmentos"
      description="Segmentos de ensino: cada série pertence a um, e cada segmento tem seus horários por turno"
      actions={
        <Button
          variant="contained"
          startIcon={<Add />}
          onClick={() => router.push(RoutesEnum.SEGMENTO_CADASTRO)}
          sx={{ height: "fit-content" }}
        >
          Novo Segmento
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
          <Table sx={{ minWidth: { xs: 0, sm: 650 } }} aria-label="tabela de segmentos">
            <TableHead>
              <TableRow sx={{ backgroundColor: "#f5f5f5" }}>
                <TableCell sx={{ fontWeight: "bold" }}>Nome</TableCell>
                <TableCell sx={{ fontWeight: "bold", textAlign: "center" }}>Ações</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {segmentos.map((segmento) => (
                <TableRow key={segmento.id} sx={{ "&:last-child td, &:last-child th": { border: 0 } }}>
                  <TableCell component="th" scope="row">
                    <Typography variant="body2" sx={{ fontWeight: 500 }}>
                      {segmento.nome}
                    </Typography>
                  </TableCell>
                  <TableCell>
                    <Box sx={{ display: "flex", justifyContent: "center", gap: 1 }}>
                      <IconButton
                        size="small"
                        onClick={() => router.push(`${RoutesEnum.SEGMENTO_CADASTRO}?id=${segmento.id}`)}
                        sx={{ color: "primary.main" }}
                        title="Editar"
                      >
                        <Edit fontSize="small" />
                      </IconButton>
                      <IconButton
                        size="small"
                        onClick={() => setParaExcluir({ id: String(segmento.id), nome: segmento.nome })}
                        sx={{ color: "error.main" }}
                        title="Excluir"
                      >
                        <Delete fontSize="small" />
                      </IconButton>
                    </Box>
                  </TableCell>
                </TableRow>
              ))}
              {segmentos.length === 0 && (
                <TableRow>
                  <TableCell colSpan={2} sx={{ textAlign: "center", color: "text.secondary" }}>
                    Nenhum segmento cadastrado.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      <Dialog open={!!paraExcluir} onClose={() => setParaExcluir(null)}>
        <DialogTitle>Confirmar Exclusão</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Tem certeza que deseja excluir o segmento <strong>{paraExcluir?.nome}</strong>?
            <br />
            Só é possível excluir um segmento sem séries nem horários.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button
            variant="outlined"
            onClick={() => setParaExcluir(null)}
            color="inherit"
            disabled={deleteSegmento.isPending}
          >
            Cancelar
          </Button>
          <Button
            onClick={confirmarExclusao}
            color="error"
            variant="contained"
            disabled={deleteSegmento.isPending}
            startIcon={deleteSegmento.isPending ? <CircularProgress size={16} /> : <Delete />}
          >
            {deleteSegmento.isPending ? "Excluindo..." : "Excluir"}
          </Button>
        </DialogActions>
      </Dialog>
    </PageScaffold>
  );
}
