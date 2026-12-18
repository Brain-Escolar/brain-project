"use client";
import { useSegmentoMutations } from "@/app/(private)/segmento/useSegmentoMutations";
import BrainButtonPrimary from "@/components/brainButtons/brainButtonPrimary/brainButtonPrimary";
import BrainButtonSecondary from "@/components/brainButtons/brainButtonSecondary/brainButtonSecondary";
import BrainFormProvider from "@/components/brainForms/brainFormProvider/brainFormProvider";
import { BrainTextFieldControlled } from "@/components/brainForms/brainTextFieldControlled";
import ContainerSection from "@/components/containerSection/containerSection";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import { RoutesEnum } from "@/enums";
import { useBrainForm } from "@/hooks/useBrainForm";
import { useBrainSearchParams } from "@/hooks/useBrainSearchParams";
import { useSegmento } from "@/hooks/useSegmentos";
import { Alert, Box, CircularProgress } from "@mui/material";
import { useRouter } from "next/navigation";
import { Suspense, useEffect } from "react";
import { segmentoDefaultValues, SegmentoFormData, segmentoSchema } from "../schema";

function SegmentoPageContent() {
  const router = useRouter();
  const segmentoId = useBrainSearchParams("id");
  const isEditMode = !!segmentoId;

  const { segmento, loading, error } = useSegmento(segmentoId);
  const { createSegmento, updateSegmento } = useSegmentoMutations();

  const { control, handleSubmit, onFormSubmit, isSubmitting, reset, methodsHookForm } =
    useBrainForm<SegmentoFormData>({
      schema: segmentoSchema,
      defaultValues: segmentoDefaultValues,
      onSubmit,
      mode: "all",
    });

  useEffect(() => {
    if (segmento && isEditMode) {
      reset({ nome: segmento.nome || "" });
    }
  }, [segmento, isEditMode, reset]);

  async function onSubmit(data: SegmentoFormData) {
    try {
      if (isEditMode && segmentoId) {
        await updateSegmento.mutateAsync({ id: segmentoId, nome: data.nome });
      } else {
        await createSegmento.mutateAsync({ nome: data.nome });
      }
      router.push(RoutesEnum.SEGMENTO_LISTA);
    } catch (e) {
      console.error("Erro ao salvar segmento:", e);
    }
  }

  const salvando = createSegmento.isPending || updateSegmento.isPending;

  return (
    <PageScaffold
      title={isEditMode ? "Editar Segmento" : "Cadastro de Segmento"}
      description="Segmento de ensino: Educação Infantil, Ensino Fundamental I, Ensino Médio..."
    >
      {loading && isEditMode ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      ) : error && isEditMode ? (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      ) : (
        <BrainFormProvider methodsHookForm={methodsHookForm} onSubmit={handleSubmit(onFormSubmit)}>
          <ContainerSection
            title="Informações Básicas"
            description="As séries e os horários são agrupados por segmento"
            numberOfCollumns={1}
          >
            <BrainTextFieldControlled
              name="nome"
              control={control}
              label="Nome do Segmento"
              placeholder="Ex.: Ensino Fundamental II"
              required
            />
          </ContainerSection>

          <Box sx={{ display: "flex", justifyContent: "flex-end", gap: 2, mt: 4 }}>
            <BrainButtonSecondary onClick={() => router.push(RoutesEnum.SEGMENTO_LISTA)}>
              Cancelar
            </BrainButtonSecondary>
            <BrainButtonPrimary type="submit" disabled={isSubmitting || salvando}>
              {salvando ? "Salvando..." : "Salvar"}
            </BrainButtonPrimary>
          </Box>
        </BrainFormProvider>
      )}
    </PageScaffold>
  );
}

export default function SegmentoPage() {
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
      <SegmentoPageContent />
    </Suspense>
  );
}
