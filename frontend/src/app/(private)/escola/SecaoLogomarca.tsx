"use client";

import { ChangeEvent, useRef, useState } from "react";
import { Alert, Button, CircularProgress } from "@mui/material";
import UploadOutlinedIcon from "@mui/icons-material/UploadOutlined";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";
import { toast } from "react-toastify";
import ContainerSection from "@/components/containerSection/containerSection";
import { useLogoEscola } from "@/hooks/useEscolaAtual";
import { mensagemDoBackend } from "@/utils/erroApi";
import * as S from "./styles";

const TIPOS_ACEITOS = ["image/png", "image/jpeg", "image/webp"];
const TAMANHO_MAXIMO = 2 * 1024 * 1024;

/**
 * Logomarca da escola (D58). Aparece no topo do sistema e no menu do celular,
 * no lugar do logo Brain. Vale assim que é enviada, sem o Salvar do resto da
 * tela: é um arquivo, e não um campo do formulário. O servidor confere o tipo
 * pelo conteúdo; aqui a checagem só evita mandar o que ele recusaria.
 */
export default function SecaoLogomarca({ logoUrl, nomeEscola }: { logoUrl: string | null; nomeEscola: string }) {
  const { enviar, remover } = useLogoEscola();
  const entrada = useRef<HTMLInputElement>(null);
  const [erro, setErro] = useState<string | null>(null);
  const ocupado = enviar.isPending || remover.isPending;

  const aoEscolher = (evento: ChangeEvent<HTMLInputElement>) => {
    const arquivo = evento.target.files?.[0];
    evento.target.value = "";
    if (!arquivo) return;
    if (!TIPOS_ACEITOS.includes(arquivo.type)) {
      setErro("Use uma imagem PNG, JPG ou WebP.");
      return;
    }
    if (arquivo.size > TAMANHO_MAXIMO) {
      setErro("A logomarca deve ter até 2 MB.");
      return;
    }
    setErro(null);
    enviar.mutate(arquivo, {
      onSuccess: () => toast.success("Logomarca salva."),
      onError: (e) => setErro(mensagemDoBackend(e, "Não foi possível enviar a logomarca.")),
    });
  };

  const aoRemover = () => {
    setErro(null);
    remover.mutate(undefined, {
      onSuccess: () => toast.success("Logomarca removida."),
      onError: (e) => setErro(mensagemDoBackend(e, "Não foi possível remover a logomarca.")),
    });
  };

  return (
    <ContainerSection
      title="Logomarca"
      description="Aparece no topo do sistema e no menu do celular, com o nome da escola embaixo. Sem logomarca, aparece só o nome."
    >
      <S.LogoLayout>
        <S.LogoMoldura aria-live="polite">
          {ocupado ? (
            <CircularProgress size={24} />
          ) : logoUrl ? (
            // eslint-disable-next-line @next/next/no-img-element -- link temporário do S3
            <img src={logoUrl} alt={`Logomarca de ${nomeEscola}`} />
          ) : (
            <span className="vazio">Sem logomarca</span>
          )}
        </S.LogoMoldura>

        <S.LogoAcoes>
          <input
            ref={entrada}
            type="file"
            accept={TIPOS_ACEITOS.join(",")}
            hidden
            onChange={aoEscolher}
            aria-label="Arquivo da logomarca"
          />
          <S.LogoBotoes>
            <Button
              variant="outlined"
              startIcon={<UploadOutlinedIcon />}
              disabled={ocupado}
              onClick={() => entrada.current?.click()}
            >
              {logoUrl ? "Trocar logomarca" : "Enviar logomarca"}
            </Button>
            {logoUrl && (
              <Button
                variant="outlined"
                color="error"
                startIcon={<DeleteOutlineIcon />}
                disabled={ocupado}
                onClick={aoRemover}
              >
                Remover
              </Button>
            )}
          </S.LogoBotoes>
          <S.LogoDica>PNG, JPG ou WebP, até 2 MB. Prefira fundo transparente e formato horizontal.</S.LogoDica>
          {erro && <Alert severity="error">{erro}</Alert>}
        </S.LogoAcoes>
      </S.LogoLayout>
    </ContainerSection>
  );
}
