"use client";

import { useMemo, useState } from "react";
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
} from "@mui/material";
import FileDownloadOutlinedIcon from "@mui/icons-material/FileDownloadOutlined";
import FactCheckOutlinedIcon from "@mui/icons-material/FactCheckOutlined";
import CloudDoneOutlinedIcon from "@mui/icons-material/CloudDoneOutlined";
import ErrorOutlineIcon from "@mui/icons-material/ErrorOutline";
import CheckCircleOutlineIcon from "@mui/icons-material/CheckCircleOutline";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import FileUploadArea from "@/components/fileUploadArea";
import { useAnoLetivo } from "@/contexts/AnoLetivoContext";
import { useBaixarTemplateImplantacao, useImplantacaoMutations } from "@/hooks/useImplantacao";
import { ErroImplantacao, ResultadoImplantacaoResponse } from "@/services/domains/implantacao";
import * as S from "./styles";

const ABAS = [
  "Ano letivo e escala de notas",
  "Períodos (bimestres, trimestres…)",
  "Unidades, séries e grupos de disciplinas",
  "Disciplinas de cada série",
  "Horários das aulas",
  "Turmas",
  "Professores (cada um recebe o acesso por e-mail)",
  "Grade horária",
];

function agruparPorAba(erros: ErroImplantacao[]): [string, ErroImplantacao[]][] {
  const grupos = new Map<string, ErroImplantacao[]>();
  erros.forEach((erro) => grupos.set(erro.aba, [...(grupos.get(erro.aba) ?? []), erro]));
  return Array.from(grupos.entries());
}

function plural(n: number, singular: string, plural: string) {
  return `${n} ${n === 1 ? singular : plural}`;
}

/**
 * Gestão Escolar › Implantação: a escola baixa a planilha, preenche a
 * estrutura (unidades, séries, turmas, professores, grade) e envia. O sistema
 * confere tudo antes; a importação grava tudo de uma vez ou nada.
 */
export default function ImplantacaoContent() {
  const { anoVisto } = useAnoLetivo();
  const baixar = useBaixarTemplateImplantacao();
  const { validar, importar } = useImplantacaoMutations();

  const [arquivos, setArquivos] = useState<File[]>([]);
  const [resultado, setResultado] = useState<ResultadoImplantacaoResponse | null>(null);
  const [confirmando, setConfirmando] = useState(false);
  const arquivo = arquivos[0] ?? null;

  const errosPorAba = useMemo(() => agruparPorAba(resultado?.erros ?? []), [resultado]);
  const professoresNovos = resultado?.resumo.find((r) => r.aba === "Professores")?.novos ?? 0;
  const ocupado = validar.isPending || importar.isPending;

  function trocarArquivo(novos: File[]) {
    setArquivos(novos);
    setResultado(null);
  }

  function conferir() {
    if (arquivo) validar.mutate(arquivo, { onSuccess: setResultado });
  }

  function confirmarImportacao() {
    if (!arquivo) return;
    importar.mutate(arquivo, {
      onSuccess: setResultado,
      onSettled: () => setConfirmando(false),
    });
  }

  return (
    <PageScaffold
      title="Implantação"
      description="Cadastre a estrutura da escola de uma vez, por planilha, em vez de tela por tela."
    >
      <S.Passos>
        <S.Painel>
          <S.Titulo>
            <S.Numero>1</S.Numero>
            Baixe a planilha
          </S.Titulo>
          <S.Texto>
            A planilha vem com o que a escola já tem cadastrado
            {anoVisto ? ` em ${anoVisto.ano}` : ""}. Complete as abas na ordem: cada uma usa as
            anteriores, com listas para escolher.
          </S.Texto>
          <S.ListaAbas>
            {ABAS.map((aba) => (
              <li key={aba}>{aba}</li>
            ))}
          </S.ListaAbas>
          <S.Acoes>
            <Button
              variant="contained"
              startIcon={<FileDownloadOutlinedIcon />}
              disabled={baixar.isPending}
              onClick={() => baixar.mutate()}
            >
              {baixar.isPending ? "Gerando…" : "Baixar planilha"}
            </Button>
          </S.Acoes>
        </S.Painel>

        <S.Painel>
          <S.Titulo>
            <S.Numero>2</S.Numero>
            Envie a planilha preenchida
          </S.Titulo>
          <S.Texto>
            O sistema confere tudo antes de gravar e mostra, linha por linha, o que corrigir. O que
            já existe é reconhecido pelo nome e atualizado, sem duplicar. Nada é apagado.
          </S.Texto>
          <FileUploadArea
            files={arquivos}
            onChange={trocarArquivo}
            multiple={false}
            accept=".xlsx"
            label="Clique para selecionar a planilha (.xlsx)"
          />
          <S.Acoes>
            <Button
              variant="outlined"
              startIcon={<FactCheckOutlinedIcon />}
              disabled={!arquivo || ocupado}
              onClick={conferir}
            >
              {validar.isPending ? "Conferindo…" : "Conferir planilha"}
            </Button>
            {resultado?.valido && !resultado.importado && (
              <Button
                variant="contained"
                startIcon={<CloudDoneOutlinedIcon />}
                disabled={ocupado}
                onClick={() => setConfirmando(true)}
              >
                Importar
              </Button>
            )}
          </S.Acoes>
        </S.Painel>
      </S.Passos>

      {resultado && (
        <S.Resultado aria-live="polite">
          {resultado.importado ? (
            <S.Faixa $tom="sucesso">
              <CheckCircleOutlineIcon fontSize="small" />
              Importação concluída{resultado.ano ? ` para ${resultado.ano}` : ""}.
              {professoresNovos > 0 &&
                ` ${plural(professoresNovos, "professor recebe", "professores recebem")} o e-mail de acesso.`}
            </S.Faixa>
          ) : resultado.valido ? (
            <S.Faixa $tom="info">
              <CheckCircleOutlineIcon fontSize="small" />
              Planilha sem erros. Confira o resumo e clique em Importar.
            </S.Faixa>
          ) : (
            <S.Faixa $tom="erro">
              <ErrorOutlineIcon fontSize="small" />
              {plural(resultado.erros.length, "problema encontrado", "problemas encontrados")}.
              Corrija na planilha e envie de novo — nada foi gravado.
            </S.Faixa>
          )}

          {errosPorAba.map(([aba, erros]) => (
            <S.GrupoErros key={aba}>
              <S.NomeAba>{aba}</S.NomeAba>
              <S.ListaErros>
                {erros.map((erro, i) => (
                  <S.Erro key={i}>
                    <span>{erro.linha ? `Linha ${erro.linha}` : "Aba"}</span>
                    <span>{erro.mensagem}</span>
                  </S.Erro>
                ))}
              </S.ListaErros>
            </S.GrupoErros>
          ))}

          {resultado.resumo.length > 0 && (
            <S.Tabela>
              <thead>
                <tr>
                  <th>Aba</th>
                  <th className="numero">Novos</th>
                  <th className="numero">Já existentes</th>
                </tr>
              </thead>
              <tbody>
                {resultado.resumo.map((linha) => (
                  <tr key={linha.aba}>
                    <td>{linha.aba}</td>
                    <td className="numero">{linha.novos}</td>
                    <td className="numero">{linha.existentes}</td>
                  </tr>
                ))}
              </tbody>
            </S.Tabela>
          )}
        </S.Resultado>
      )}

      <Dialog open={confirmando} onClose={() => !importar.isPending && setConfirmando(false)}>
        <DialogTitle>
          Importar a planilha{resultado?.ano ? ` de ${resultado.ano}` : ""}?
        </DialogTitle>
        <DialogContent>
          <DialogContentText>
            Tudo é gravado de uma vez. Registros que já existem são atualizados com o que está na
            planilha.
            {professoresNovos > 0 &&
              ` ${plural(professoresNovos, "professor novo vai", "professores novos vão")} receber um e-mail com o acesso ao sistema.`}
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmando(false)} disabled={importar.isPending}>
            Cancelar
          </Button>
          <Button variant="contained" onClick={confirmarImportacao} disabled={importar.isPending}>
            {importar.isPending ? "Importando…" : "Importar"}
          </Button>
        </DialogActions>
      </Dialog>
    </PageScaffold>
  );
}
