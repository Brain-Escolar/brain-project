"use client";
import { RoutesEnum } from "@/enums";
import { useHorarios } from "@/hooks/useHorarios";
import { useHorarioMutations } from "@/app/(private)/horario/useHorarioMutations";
import { HorarioListaResponse } from "@/services/domains/horario/response";
import { useMemo, useState } from "react";
import BrainDropdownField from "@/components/brainForms/_base/brainDropdownField/brainDropdownField";
import { useSegmentos } from "@/hooks/useSegmentos";
import { rotuloTurno, TURNOS } from "@/constants/turnos";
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
  Chip,
} from "@mui/material";
import { Edit, Delete, Add, Schedule } from "@mui/icons-material";
import { useRouter } from "next/navigation";
import PageScaffold from "@/components/pageScaffold/PageScaffold";

export default function ListaHorarioPage() {
  const router = useRouter();
  const { horarios, loading, error, refetch } = useHorarios();
  const { deleteHorario } = useHorarioMutations();
  const { segmentos } = useSegmentos();
  const [filtroSegmento, setFiltroSegmento] = useState<string>("");
  const [filtroTurno, setFiltroTurno] = useState<string>("");

  const ordemTurno = (turno?: string | null) => {
    const i = TURNOS.findIndex((t) => t.key === turno);
    return i < 0 ? TURNOS.length : i;
  };

  // Agrupados como a grade das turmas: segmento, turno e hora de início.
  // Sem segmento (horários antigos) por último, para a escola classificar.
  const horariosVisiveis = useMemo(
    () =>
      horarios
        .filter((h) => !filtroSegmento || String(h.segmentoId) === filtroSegmento)
        .filter((h) => !filtroTurno || h.turno === filtroTurno)
        .sort(
          (a, b) =>
            (a.segmento ?? "\uffff").localeCompare(b.segmento ?? "\uffff") ||
            ordemTurno(a.turno) - ordemTurno(b.turno) ||
            a.horarioInicio.localeCompare(b.horarioInicio),
        ),
    [horarios, filtroSegmento, filtroTurno],
  );
  const semSegmento = horarios.filter((h) => !h.segmentoId || !h.turno).length;

  // Estado para o modal de confirmação
  const [deleteModalOpen, setDeleteModalOpen] = useState(false);
  const [horarioToDelete, setHorarioToDelete] = useState<{
    id: string;
    nome: string;
  } | null>(null);

  const handleEditHorario = (horarioId: string) => {
    router.push(`${RoutesEnum.HORARIO_CADASTRO}?id=${horarioId}`);
  };

  const handleDeleteHorario = (horarioId: string, horarioNome: string) => {
    setHorarioToDelete({ id: horarioId, nome: horarioNome });
    setDeleteModalOpen(true);
  };

  const handleConfirmDelete = async () => {
    if (horarioToDelete) {
      try {
        await deleteHorario.mutateAsync(horarioToDelete.id);
        setDeleteModalOpen(false);
        setHorarioToDelete(null);
      } catch (error) {
        console.error("Erro ao deletar horário:", error);
      }
    }
  };

  const handleCancelDelete = () => {
    setDeleteModalOpen(false);
    setHorarioToDelete(null);
  };

  const handleNewHorario = () => {
    router.push(RoutesEnum.HORARIO_CADASTRO);
  };

  return (
    <PageScaffold
      title="Lista de Horários"
      description="Gerencie os horários cadastrados no sistema"
      actions={
        <Button variant="contained" startIcon={<Add />} onClick={handleNewHorario} sx={{ height: "fit-content" }}>
          Novo Horário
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

      {!loading && !error && semSegmento > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          {semSegmento} horário(s) ainda sem segmento ou turno. Edite-os para que apareçam na grade
          das turmas.
        </Alert>
      )}

      {!loading && !error && (
        <Box sx={{ display: "flex", gap: 2, mb: 2, flexWrap: "wrap" }}>
          <Box sx={{ minWidth: 260 }}>
            <BrainDropdownField<string>
              label="Segmento"
              placeholder="Todos"
              value={filtroSegmento}
              onChange={(v) => setFiltroSegmento(v ?? "")}
              options={segmentos.map((s) => ({ key: String(s.id), value: s.nome }))}
            />
          </Box>
          <Box sx={{ minWidth: 200 }}>
            <BrainDropdownField<string>
              label="Turno"
              placeholder="Todos"
              value={filtroTurno}
              onChange={(v) => setFiltroTurno(v ?? "")}
              options={TURNOS}
            />
          </Box>
        </Box>
      )}

      {!loading && !error && (
        <TableContainer component={Paper} sx={{ boxShadow: 1 }}>
          <Table sx={{ minWidth: { xs: 0, sm: 650 } }} aria-label="tabela de horários">
            <TableHead>
              <TableRow sx={{ backgroundColor: "#f5f5f5" }}>
                <TableCell sx={{ fontWeight: "bold" }}>Segmento</TableCell>
                <TableCell sx={{ fontWeight: "bold" }}>Turno</TableCell>
                <TableCell sx={{ fontWeight: "bold" }}>Nome</TableCell>
                <TableCell sx={{ fontWeight: "bold" }}>Horário de Início</TableCell>
                <TableCell sx={{ fontWeight: "bold" }}>Horário de Fim</TableCell>
                <TableCell sx={{ fontWeight: "bold" }}>Duração</TableCell>
                <TableCell sx={{ fontWeight: "bold", textAlign: "center" }}>Ações</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {horariosVisiveis.map((horario: HorarioListaResponse) => {
                // Calcular duração
                const [inicioHora, inicioMin] = horario.horarioInicio.split(":").map(Number);
                const [fimHora, fimMin] = horario.horarioFim.split(":").map(Number);
                const duracaoMinutos = fimHora * 60 + fimMin - (inicioHora * 60 + inicioMin);
                const duracaoHoras = Math.floor(duracaoMinutos / 60);
                const duracaoMin = duracaoMinutos % 60;
                const duracaoTexto =
                  duracaoHoras > 0 ? `${duracaoHoras}h ${duracaoMin}min` : `${duracaoMin}min`;

                return (
                  <TableRow
                    key={horario.id}
                    sx={{ "&:last-child td, &:last-child th": { border: 0 } }}
                  >
                    <TableCell>
                      {horario.segmento ? (
                        <Typography variant="body2">{horario.segmento}</Typography>
                      ) : (
                        <Typography variant="body2" sx={{ color: "warning.main" }}>
                          Sem segmento
                        </Typography>
                      )}
                    </TableCell>
                    <TableCell>
                      <Typography variant="body2">{horario.turno ? rotuloTurno(horario.turno) : "—"}</Typography>
                    </TableCell>
                    <TableCell component="th" scope="row">
                      <Box sx={{ display: "flex", alignItems: "center", gap: 1 }}>
                        <Typography variant="body2" sx={{ fontWeight: 500 }}>
                          {horario.nome}
                        </Typography>
                        {horario.tipo === "INTERVALO" && (
                          <Chip label="Intervalo" size="small" color="warning" variant="outlined" />
                        )}
                      </Box>
                    </TableCell>
                    <TableCell>
                      <Box sx={{ display: "flex", alignItems: "center", gap: 1 }}>
                        <Schedule fontSize="small" color="action" />
                        <Typography variant="body2">{horario.horarioInicio}</Typography>
                      </Box>
                    </TableCell>
                    <TableCell>
                      <Box sx={{ display: "flex", alignItems: "center", gap: 1 }}>
                        <Schedule fontSize="small" color="action" />
                        <Typography variant="body2">{horario.horarioFim}</Typography>
                      </Box>
                    </TableCell>
                    <TableCell>
                      <Chip label={duracaoTexto} size="small" color="info" variant="outlined" />
                    </TableCell>
                    <TableCell>
                      <Box sx={{ display: "flex", justifyContent: "center", gap: 1 }}>
                        <IconButton
                          size="small"
                          onClick={() => handleEditHorario(horario.id.toString())}
                          sx={{ color: "primary.main" }}
                          title="Editar"
                        >
                          <Edit fontSize="small" />
                        </IconButton>
                        <IconButton
                          size="small"
                          onClick={() => handleDeleteHorario(horario.id.toString(), horario.nome)}
                          sx={{ color: "error.main" }}
                          title="Excluir"
                        >
                          <Delete fontSize="small" />
                        </IconButton>
                      </Box>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Modal de confirmação para deletar horário */}
      <Dialog
        open={deleteModalOpen}
        onClose={handleCancelDelete}
        aria-labelledby="delete-dialog-title"
        aria-describedby="delete-dialog-description"
      >
        <DialogTitle id="delete-dialog-title">Confirmar Exclusão</DialogTitle>
        <DialogContent>
          <DialogContentText id="delete-dialog-description">
            Tem certeza que deseja excluir o horário <strong>{horarioToDelete?.nome}</strong>?
            <br />
            Esta ação não pode ser desfeita.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button variant="outlined" onClick={handleCancelDelete} color="inherit" disabled={deleteHorario.isPending}>
            Cancelar
          </Button>
          <Button
            onClick={handleConfirmDelete}
            color="error"
            variant="contained"
            disabled={deleteHorario.isPending}
            startIcon={deleteHorario.isPending ? <CircularProgress size={16} /> : <Delete />}
          >
            {deleteHorario.isPending ? "Excluindo..." : "Excluir"}
          </Button>
        </DialogActions>
      </Dialog>
    </PageScaffold>
  );
}
