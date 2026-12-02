"use client";

import { useEffect } from "react";
import { Alert, Button, Skeleton, Stack } from "@mui/material";
import { toast } from "react-toastify";
import { z } from "zod";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import ContainerSection from "@/components/containerSection/containerSection";
import BrainFormProvider from "@/components/brainForms/brainFormProvider/brainFormProvider";
import { BrainTextFieldControlled } from "@/components/brainForms/brainTextFieldControlled";
import { useCorEscola } from "@/contexts/CorEscolaContext";
import { useAtualizarEscola, useEscolaAtual } from "@/hooks/useEscolaAtual";
import { useBrainForm } from "@/hooks/useBrainForm";
import { useDebouncedValue } from "@/hooks/useDebouncedValue";
import { COR_PADRAO, normalizarHex, resolverCor } from "@/styles/coresEscola";
import { mensagemDoBackend } from "@/utils/erroApi";
import PreviaCor from "./PreviaCor";
import SecaoLogomarca from "./SecaoLogomarca";
import SeletorDeCor from "./SeletorDeCor";
import * as S from "./styles";

const schema = z.object({
  nome: z.string().trim().min(1, "Informe o nome da escola.").max(120, "Use até 120 caracteres."),
  cor: z.string().regex(/^#[0-9A-F]{6}$/i, "Use o formato #RRGGBB."),
});

type EscolaForm = z.infer<typeof schema>;

/**
 * Tela Escola: como a escola aparece no sistema. O nome, a logomarca e a cor;
 * cada assunto novo entra como mais uma seção. Só o administrador abre (D58).
 *
 * A cor escolhida já vale nesta aba, como prévia, antes de salvar; ao sair sem
 * salvar, volta a da escola. Guarda-se a cor escolhida; o ajuste de contraste
 * (styles/coresEscola.ts) é feito ao exibir, e esta tela avisa quando houver.
 */
export default function EscolaContent() {
  const { data: escola, isLoading, isError, refetch } = useEscolaAtual();
  const atualizar = useAtualizarEscola();
  const { previsualizarCor } = useCorEscola();

  const { control, handleSubmit, onFormSubmit, methodsHookForm, reset, watch, setValue, isDirty } =
    useBrainForm<EscolaForm>({
      schema,
      defaultValues: { nome: "", cor: COR_PADRAO },
      onSubmit: async (dados) => {
        try {
          await atualizar.mutateAsync({ nome: dados.nome, cor: normalizarHex(dados.cor) });
          toast.success("Dados da escola salvos.");
        } catch (erro) {
          toast.error(mensagemDoBackend(erro, "Não foi possível salvar os dados da escola."));
        }
      },
    });

  const valoresSalvos = escola ? { nome: escola.nome, cor: normalizarHex(escola.cor) } : null;

  // O formulário segue o que está salvo: ao carregar e depois de salvar.
  useEffect(() => {
    if (escola) reset({ nome: escola.nome, cor: normalizarHex(escola.cor) });
  }, [escola, reset]);

  const corEscolhida = normalizarHex(watch("cor"));
  const nomeDigitado = watch("nome");
  const resolvida = resolverCor(corEscolhida);
  const corMudou = !!valoresSalvos && corEscolhida !== valoresSalvos.cor;

  // Arrastando o seletor, a cor muda a cada pixel: o sistema inteiro só segue
  // quando ela para um instante (a prévia ao lado segue na hora).
  const corDaPrevia = useDebouncedValue(corEscolhida, 120);
  const corSalva = valoresSalvos?.cor;
  useEffect(() => {
    previsualizarCor(corSalva && corDaPrevia !== corSalva ? corDaPrevia : null);
  }, [corDaPrevia, corSalva, previsualizarCor]);

  // Saiu da tela sem salvar: some a prévia.
  useEffect(() => () => previsualizarCor(null), [previsualizarCor]);

  if (isError) {
    return (
      <PageScaffold title="Escola">
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={() => refetch()}>
              Tentar de novo
            </Button>
          }
        >
          Não foi possível carregar os dados da escola.
        </Alert>
      </PageScaffold>
    );
  }

  return (
    <PageScaffold
      title="Escola"
      description="Como a escola aparece no sistema. As mudanças valem para todos os usuários."
    >
      {isLoading || !valoresSalvos ? (
        <Stack gap={2.5}>
          <Skeleton variant="rounded" height={140} />
          <Skeleton variant="rounded" height={420} />
        </Stack>
      ) : (
        <BrainFormProvider methodsHookForm={methodsHookForm} onSubmit={handleSubmit(onFormSubmit)}>
          <ContainerSection
            title="Identificação"
            description="O nome aparece embaixo da logomarca, na aba do navegador, no login e no cabeçalho do boletim e do histórico."
          >
            <S.CampoNome>
              <BrainTextFieldControlled<EscolaForm>
                name="nome"
                control={control}
                label="Nome da escola"
                required
              />
            </S.CampoNome>
          </ContainerSection>

          <SecaoLogomarca
            logoUrl={escola?.logoUrl ?? null}
            nomeEscola={nomeDigitado.trim() || escola?.nome || ""}
          />

          <ContainerSection
            title="Cor do sistema"
            description="Usada em botões, links, menu e destaques, no nome da escola no topo, no login e nos documentos impressos."
          >
            <S.CorLayout>
              <div>
                <SeletorDeCor
                  cor={corEscolhida}
                  onChange={(cor) => setValue("cor", cor, { shouldDirty: true })}
                />
                {resolvida.ajustada && (
                  <Alert severity="info" sx={{ mt: 2, maxWidth: 420 }}>
                    Esta cor é clara demais para o texto branco dos botões. O sistema vai usar o tom
                    legível mais próximo dela:{" "}
                    <S.Amostra $cor={resolvida.paleta.claro.primary} $tamanho={14} aria-hidden />{" "}
                    <strong>{resolvida.paleta.claro.primary}</strong>.
                  </Alert>
                )}
              </div>

              <PreviaCor
                paleta={resolvida.paleta}
                nomeEscola={nomeDigitado.trim()}
                logoUrl={escola?.logoUrl}
              />
            </S.CorLayout>

            {corMudou && (
              <S.Aviso>
                Você já está vendo o sistema na cor nova. Para os outros usuários, ela muda depois
                que você salvar.
              </S.Aviso>
            )}
          </ContainerSection>

          <S.Rodape>
            <Button
              variant="outlined"
              disabled={!isDirty || atualizar.isPending}
              onClick={() => reset(valoresSalvos)}
            >
              Descartar
            </Button>
            <Button type="submit" variant="contained" disabled={!isDirty || atualizar.isPending}>
              {atualizar.isPending ? "Salvando…" : "Salvar"}
            </Button>
          </S.Rodape>
        </BrainFormProvider>
      )}
    </PageScaffold>
  );
}
