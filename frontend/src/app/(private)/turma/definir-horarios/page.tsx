"use client";
import BrainDropdownField from "@/components/brainForms/_base/brainDropdownField/brainDropdownField";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import { QUERY_KEYS } from "@/constants/queryKeys";
import { rotuloTurno } from "@/constants/turnos";
import { RoutesEnum } from "@/enums";
import { useBrainSearchParams } from "@/hooks/useBrainSearchParams";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { useProfessores } from "@/hooks/useProfessores";
import { useTurmas } from "@/hooks/useTurmas";
import { aulaApi, turmaApi } from "@/services/api";
import { DiaSemana } from "@/services/domains/aula/request";
import { AulaDaGradeResponse, HorarioDaGradeResponse } from "@/services/domains/turma/response";
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  Switch,
  Typography,
} from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Suspense, useMemo, useState } from "react";
import { toast } from "react-toastify";
import * as S from "./styles";

const DIAS: { key: DiaSemana; label: string }[] = [
  { key: "MONDAY", label: "Segunda" },
  { key: "TUESDAY", label: "Terça" },
  { key: "WEDNESDAY", label: "Quarta" },
  { key: "THURSDAY", label: "Quinta" },
  { key: "FRIDAY", label: "Sexta" },
  { key: "SATURDAY", label: "Sábado" },
];

const rotuloDia = (dia: string) => DIAS.find((d) => d.key === dia)?.label ?? dia;

/** O slot clicado: um dia e um horário da grade, com a aula que já está lá (se houver). */
interface Slot {
  dia: DiaSemana;
  horario: HorarioDaGradeResponse;
  aula: AulaDaGradeResponse | null;
}

function GradeHorariaContent() {
  const router = useRouter();
  const turmaId = useBrainSearchParams("turmaId");
  const queryClient = useQueryClient();

  const { turmas, loading: loadingTurmas } = useTurmas();
  const { professores } = useProfessores();

  const {
    data: grade,
    isLoading: loadingGrade,
    error: erroGrade,
  } = useQuery({
    queryKey: QUERY_KEYS.horarios.gradeTurma(turmaId ?? ""),
    queryFn: () => turmaApi.getGradeHoraria(turmaId!),
    enabled: !!turmaId,
    refetchOnWindowFocus: false,
  });

  const [mostrarSabado, setMostrarSabado] = useState(false);
  const [slot, setSlot] = useState<Slot | null>(null);
  const [disciplinaId, setDisciplinaId] = useState<number | "">("");
  const [professorId, setProfessorId] = useState<number | "">("");

  const aulaPorSlot = useMemo(() => {
    const mapa = new Map<string, AulaDaGradeResponse>();
    grade?.aulas.forEach((a) => mapa.set(`${a.diaSemana}|${a.horarioId}`, a));
    return mapa;
  }, [grade]);

  // Aulas em horários que não são linhas desta grade (horário antigo, sem
  // segmento, ou de outro turno): aparecem à parte para a escola resolver.
  const aulasForaDaGrade = useMemo(() => {
    const ids = new Set(grade?.horarios.map((h) => h.id));
    return grade?.aulas.filter((a) => !ids.has(a.horarioId)) ?? [];
  }, [grade]);

  const temSabado = mostrarSabado || !!grade?.aulas.some((a) => a.diaSemana === "SATURDAY");
  const dias = temSabado ? DIAS : DIAS.filter((d) => d.key !== "SATURDAY");

  const porDisciplina = useMemo(() => {
    const contagem = new Map<string, number>();
    grade?.aulas.forEach((a) => contagem.set(a.disciplina, (contagem.get(a.disciplina) ?? 0) + 1));
    return [...contagem.entries()].sort((a, b) => a[0].localeCompare(b[0]));
  }, [grade]);

  const turmaOptions = useMemo(
    () =>
      turmas
        .map((t) => ({
          key: String(t.id),
          value: `${t.serie} ${t.nome} – ${t.unidade}${t.turno ? ` (${rotuloTurno(t.turno)})` : ""}`,
        }))
        .sort((a, b) => a.value.localeCompare(b.value)),
    [turmas],
  );

  function invalidar() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.horarios.gradeTurma(turmaId ?? "") });
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.aulas.all });
  }

  const salvar = useMutation({
    mutationFn: async () => {
      if (!slot || !turmaId || !disciplinaId) return;
      if (slot.aula) {
        await aulaApi.atualizarAula({
          id: String(slot.aula.id),
          disciplinaId: Number(disciplinaId),
          ...(professorId ? { professorId: Number(professorId) } : { semProfessor: true }),
        });
      } else {
        await aulaApi.criarAula({
          turmaId: Number(turmaId),
          diaSemana: slot.dia,
          horarioId: slot.horario.id,
          disciplinaId: Number(disciplinaId),
          professorId: professorId ? Number(professorId) : null,
        });
      }
    },
    onSuccess: () => {
      invalidar();
      toast.success(slot?.aula ? "Aula atualizada." : "Aula cadastrada.");
      fecharDialogo();
    },
    // A regra violada (professor em outra turma, tempo ocupado...) vem do backend.
    onError: (error) => toast.error(mensagemDeErro(error, "Não foi possível salvar a aula.")),
  });

  const remover = useMutation({
    mutationFn: (aulaId: number) => aulaApi.deleteAula(String(aulaId)),
    onSuccess: () => {
      invalidar();
      toast.success("Aula removida da grade.");
      fecharDialogo();
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Não foi possível remover a aula.")),
  });

  function abrirSlot(dia: DiaSemana, horario: HorarioDaGradeResponse) {
    const aula = aulaPorSlot.get(`${dia}|${horario.id}`) ?? null;
    setSlot({ dia, horario, aula });
    setDisciplinaId(aula?.disciplinaId ?? "");
    setProfessorId(aula?.professorId ?? "");
  }

  function fecharDialogo() {
    setSlot(null);
    setDisciplinaId("");
    setProfessorId("");
  }

  function selecionarTurma(id: string | null) {
    router.replace(id ? `${RoutesEnum.TURMA_DEFINIR_HORARIOS}?turmaId=${id}` : RoutesEnum.TURMA_DEFINIR_HORARIOS);
  }

  const ocupado = salvar.isPending || remover.isPending;

  return (
    <PageScaffold
      title="Grade horária"
      description="Escolha a turma e clique num horário vazio para cadastrar uma aula, ou numa aula para alterá-la."
    >
      <Box sx={{ maxWidth: 480, mb: 3 }}>
        <BrainDropdownField<string>
          label="Turma"
          placeholder={loadingTurmas ? "Carregando turmas..." : "Selecione a turma"}
          value={turmaId ?? ""}
          onChange={selecionarTurma}
          options={turmaOptions}
          noOptionsText="Nenhuma turma no ano letivo"
        />
      </Box>

      {!turmaId && <Alert severity="info">Selecione uma turma para ver a grade da semana.</Alert>}

      {turmaId && loadingGrade && (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      )}

      {turmaId && erroGrade && (
        <Alert severity="error">{mensagemDeErro(erroGrade, "Erro ao carregar a grade da turma.")}</Alert>
      )}

      {grade && (
        <>
          <Box sx={{ display: "flex", gap: 1, flexWrap: "wrap", alignItems: "center", mb: 2 }}>
            <Chip label={grade.serie ?? "Sem série"} size="small" />
            <Chip
              label={grade.segmento ?? "Sem segmento"}
              size="small"
              color={grade.segmento ? "primary" : "warning"}
              variant="outlined"
            />
            <Chip label={rotuloTurno(grade.turno)} size="small" variant="outlined" />
            {grade.unidade && <Chip label={grade.unidade} size="small" variant="outlined" />}
            <Box sx={{ flex: 1 }} />
            <FormControlLabel
              control={
                <Switch
                  size="small"
                  checked={temSabado}
                  disabled={grade.aulas.some((a) => a.diaSemana === "SATURDAY")}
                  onChange={(e) => setMostrarSabado(e.target.checked)}
                />
              }
              label="Sábado"
            />
          </Box>

          {!grade.segmentoId && (
            <Alert severity="warning" sx={{ mb: 2 }}>
              A série {grade.serie} ainda não tem segmento, então não há horários para montar a grade.{" "}
              {grade.serieId && (
                <Link href={`${RoutesEnum.SERIE_CADASTRO}?id=${grade.serieId}`}>Definir o segmento da série</Link>
              )}
            </Alert>
          )}

          {grade.segmentoId && grade.horarios.length === 0 && (
            <Alert severity="info" sx={{ mb: 2 }}>
              Não há horários cadastrados para {grade.segmento} no turno {rotuloTurno(grade.turno)}.{" "}
              <Link href={RoutesEnum.HORARIO_CADASTRO}>Cadastrar horário</Link>
            </Alert>
          )}

          {aulasForaDaGrade.length > 0 && (
            <Alert severity="warning" sx={{ mb: 2 }}>
              <Typography variant="body2" sx={{ mb: 1 }}>
                {aulasForaDaGrade.length} aula(s) estão em horários que não pertencem a {grade.segmento ?? "este segmento"}{" "}
                – {rotuloTurno(grade.turno)}. Classifique o horário em{" "}
                <Link href={RoutesEnum.HORARIO_LISTA}>Horários</Link> ou remova a aula.
              </Typography>
              {aulasForaDaGrade.map((a) => (
                <Box key={a.id} sx={{ display: "flex", alignItems: "center", gap: 1 }}>
                  <Typography variant="body2">
                    {rotuloDia(a.diaSemana)}, {a.horario} ({a.horarioInicio}–{a.horarioFim}): {a.disciplina}
                    {a.professor ? ` · ${a.professor}` : ""}
                  </Typography>
                  <Button size="small" color="error" disabled={ocupado} onClick={() => remover.mutate(a.id)}>
                    Remover
                  </Button>
                </Box>
              ))}
            </Alert>
          )}

          {grade.horarios.length > 0 && (
            <S.PageLayout>
              <S.HorarioGrid>
                <S.GridTable>
                  <thead>
                    <tr>
                      <th>Horário</th>
                      {dias.map((dia) => (
                        <th key={dia.key}>{dia.label}</th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {grade.horarios.map((horario) => (
                      <tr key={horario.id}>
                        <td>
                          <S.HorarioLabel>
                            <div className="horario-nome">{horario.nome}</div>
                            <div className="horario-periodo">
                              {horario.horarioInicio} - {horario.horarioFim}
                            </div>
                          </S.HorarioLabel>
                        </td>
                        {horario.tipo === "INTERVALO" ? (
                          <td colSpan={dias.length}>
                            <S.IntervaloRow>{horario.nome}</S.IntervaloRow>
                          </td>
                        ) : (
                          dias.map((dia) => {
                            const aula = aulaPorSlot.get(`${dia.key}|${horario.id}`);
                            return (
                              <td key={dia.key}>
                                <S.CellContent
                                  $filled={!!aula}
                                  role="button"
                                  tabIndex={0}
                                  onClick={() => abrirSlot(dia.key, horario)}
                                  onKeyDown={(e) => {
                                    if (e.key === "Enter" || e.key === " ") abrirSlot(dia.key, horario);
                                  }}
                                >
                                  {aula ? (
                                    <>
                                      <span className="cell-disciplina">{aula.disciplina}</span>
                                      <span className="cell-professor">{aula.professor ?? "Sem professor"}</span>
                                    </>
                                  ) : (
                                    <span className="cell-empty">+</span>
                                  )}
                                </S.CellContent>
                              </td>
                            );
                          })
                        )}
                      </tr>
                    ))}
                  </tbody>
                </S.GridTable>
              </S.HorarioGrid>

              <S.SidebarCard>
                <S.SidebarHeader>
                  <h4>Resumo</h4>
                </S.SidebarHeader>
                <S.ResumoItem>
                  <span className="resumo-label">Aulas na semana</span>
                  <span className="resumo-value">{grade.aulas.length}</span>
                </S.ResumoItem>
                <S.ResumoItem>
                  <span className="resumo-label">Sem professor</span>
                  <span className="resumo-value">{grade.aulas.filter((a) => !a.professorId).length}</span>
                </S.ResumoItem>
                {porDisciplina.length > 0 && (
                  <>
                    <S.SidebarHeader>
                      <h4>Por disciplina</h4>
                    </S.SidebarHeader>
                    {porDisciplina.map(([disciplina, quantidade]) => (
                      <S.ResumoItem key={disciplina}>
                        <span className="resumo-label">{disciplina}</span>
                        <span className="resumo-value">{quantidade}</span>
                      </S.ResumoItem>
                    ))}
                  </>
                )}
              </S.SidebarCard>
            </S.PageLayout>
          )}

          <Dialog open={!!slot} onClose={() => !ocupado && fecharDialogo()} maxWidth="xs" fullWidth>
            <DialogTitle>
              {slot?.aula ? "Alterar aula" : "Nova aula"} — {slot && rotuloDia(slot.dia)},{" "}
              {slot?.horario.nome} ({slot?.horario.horarioInicio}–{slot?.horario.horarioFim})
            </DialogTitle>
            <DialogContent>
              <Box sx={{ display: "flex", flexDirection: "column", gap: 2, mt: 1 }}>
                <BrainDropdownField<number>
                  label="Disciplina"
                  required
                  value={disciplinaId}
                  onChange={(v) => setDisciplinaId(v ?? "")}
                  options={grade.disciplinas.map((d) => ({ key: d.id, value: d.nome }))}
                  noOptionsText="A série não tem disciplinas cadastradas"
                />
                <BrainDropdownField<number>
                  label="Professor"
                  placeholder="Sem professor"
                  value={professorId}
                  onChange={(v) => setProfessorId(v ?? "")}
                  options={professores.map((p) => ({ key: p.id, value: p.nome }))}
                />
              </Box>
            </DialogContent>
            <DialogActions>
              {slot?.aula && (
                <Button
                  variant="outlined"
                  color="error"
                  disabled={ocupado}
                  onClick={() => slot.aula && remover.mutate(slot.aula.id)}
                  sx={{ mr: "auto" }}
                >
                  Remover aula
                </Button>
              )}
              <Button variant="outlined" color="inherit" disabled={ocupado} onClick={fecharDialogo}>
                Cancelar
              </Button>
              <Button variant="contained" disabled={!disciplinaId || ocupado} onClick={() => salvar.mutate()}>
                {salvar.isPending ? "Salvando..." : "Salvar"}
              </Button>
            </DialogActions>
          </Dialog>
        </>
      )}
    </PageScaffold>
  );
}

export default function GradeHorariaPage() {
  return (
    <Suspense
      fallback={
        <PageScaffold>
          <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
            <CircularProgress />
          </Box>
        </PageScaffold>
      }
    >
      <GradeHorariaContent />
    </Suspense>
  );
}
