"use client";
import { RoutesEnum } from "@/enums";
import {
  mapFormDataToHorarioPostRequest,
  mapFormDataToHorarioPutRequest,
  mapHorarioResponseToFormData,
} from "@/app/(private)/horario/horarioUtils";
import { useHorarioMutations } from "@/app/(private)/horario/useHorarioMutations";
import BrainButtonPrimary from "@/components/brainButtons/brainButtonPrimary/brainButtonPrimary";
import BrainButtonSecondary from "@/components/brainButtons/brainButtonSecondary/brainButtonSecondary";
import BrainFormProvider from "@/components/brainForms/brainFormProvider/brainFormProvider";
import { BrainTextFieldControlled } from "@/components/brainForms/brainTextFieldControlled";
import { BrainTextHorarioControlled } from "@/components/brainForms/brainTextHorarioControlled";
import ContainerSection from "@/components/containerSection/containerSection";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import { useBrainForm } from "@/hooks/useBrainForm";
import { useHorario } from "@/hooks/useHorario";
import { useSegmentos } from "@/hooks/useSegmentos";
import { BrainDropdownControlled } from "@/components/brainForms/brainDropdownControlled";
import { TIPOS_HORARIO, TURNOS } from "@/constants/turnos";
import { Alert, Box, CircularProgress } from "@mui/material";
import { useRouter } from "next/navigation";
import { useBrainSearchParams } from "@/hooks/useBrainSearchParams";
import { Suspense, useEffect } from "react";
import { horarioDefaultValues, HorarioFormData, horarioSchema } from "../schema";

function HorarioPageContent() {
  const router = useRouter();
  const horarioId = useBrainSearchParams("id");

  const { horario, loading: loadingHorario, error: errorHorario } = useHorario(horarioId);
  const { createHorario, updateHorario } = useHorarioMutations();
  const { segmentos } = useSegmentos();
  const segmentoOptions = segmentos.map((s) => ({ key: String(s.id), value: s.nome }));

  const isEditMode = !!horarioId;

  const { control, handleSubmit, onFormSubmit, isSubmitting, reset, methodsHookForm } =
    useBrainForm<HorarioFormData>({
      schema: horarioSchema,
      defaultValues: horarioDefaultValues,
      onSubmit: onSubmit,
      mode: "all",
    });

  useEffect(() => {
    if (horario && isEditMode) {
      const formData = mapHorarioResponseToFormData(horario);
      reset(formData);
    }
  }, [horario, isEditMode, reset]);

  async function onSubmit(data: HorarioFormData) {
    try {
      if (isEditMode && horarioId) {
        const horarioData = mapFormDataToHorarioPutRequest(data, horarioId);
        await updateHorario.mutateAsync(horarioData);
      } else {
        const horarioData = mapFormDataToHorarioPostRequest(data);
        await createHorario.mutateAsync(horarioData);
      }

      router.push(RoutesEnum.HORARIO_LISTA);
    } catch (error) {
      console.error("Erro ao salvar horário:", error);
    }
  }

  function handleCancel() {
    router.push(RoutesEnum.HORARIO_LISTA);
  }

  const QUANTITY_COLLUMNS_DEFAULT = 2;

  return (
    <PageScaffold
      title={isEditMode ? "Editar Horário" : "Cadastro de Horário"}
      description="Preencha os dados abaixo para completar o cadastro no sistema"
    >
      {loadingHorario && isEditMode ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      ) : errorHorario && isEditMode ? (
        <Alert severity="error" sx={{ mb: 2 }}>
          {errorHorario}
        </Alert>
      ) : (
        <>
          <BrainFormProvider
            methodsHookForm={methodsHookForm}
            onSubmit={handleSubmit(onFormSubmit)}
          >
            {/* Seção Informações Básicas */}
            <ContainerSection
              title="Grade"
              description="O horário vale para as turmas deste segmento neste turno"
              numberOfCollumns={QUANTITY_COLLUMNS_DEFAULT}
            >
              <BrainDropdownControlled
                name="segmentoId"
                control={control}
                label="Segmento"
                options={segmentoOptions}
                placeholder="Selecione o segmento"
                noOptionsText="Cadastre um segmento antes"
                required
              />

              <BrainDropdownControlled
                name="turno"
                control={control}
                label="Turno"
                options={TURNOS}
                placeholder="Selecione o turno"
                required
              />
            </ContainerSection>

            <ContainerSection
              title="Informações do Horário"
              description="Dados do período de aula"
              numberOfCollumns={QUANTITY_COLLUMNS_DEFAULT}
            >
              <BrainTextFieldControlled
                name="nome"
                control={control}
                label="Nome do Horário"
                placeholder="Ex: 1º tempo, Recreio"
                required
              />

              <BrainDropdownControlled
                name="tipo"
                control={control}
                label="Tipo"
                options={TIPOS_HORARIO}
                placeholder="Aula ou intervalo"
                required
              />

              <BrainTextHorarioControlled
                name="horarioInicio"
                control={control}
                label="Horário de Início"
                placeholder="08:00"
                required
              />

              <BrainTextHorarioControlled
                name="horarioFim"
                control={control}
                label="Horário de Fim"
                placeholder="18:00"
                required
              />
            </ContainerSection>

            <Box sx={{ display: "flex", justifyContent: "flex-end", gap: 2, mt: 4 }}>
              <BrainButtonSecondary onClick={handleCancel}>Cancelar</BrainButtonSecondary>
              <BrainButtonPrimary
                type="submit"
                disabled={isSubmitting || createHorario.isPending || updateHorario.isPending}
              >
                {createHorario.isPending || updateHorario.isPending ? "Salvando..." : "Salvar"}
              </BrainButtonPrimary>
            </Box>
          </BrainFormProvider>
        </>
      )}
    </PageScaffold>
  );
}

export default function HorarioPage() {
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
      <HorarioPageContent />
    </Suspense>
  );
}
