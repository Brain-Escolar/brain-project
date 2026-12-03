package br.com.brain.implantacao;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.mock.web.MockMultipartFile;

/** Planilha de implantação preenchida no teste, como a escola faria no Excel. */
final class PlanilhaDeTeste {

    private final Workbook planilha;

    private PlanilhaDeTeste(Workbook planilha) {
        this.planilha = planilha;
    }

    /** O template de uma escola sem nada cadastrado. */
    static PlanilhaDeTeste vazia(int ano) throws IOException {
        var bytes = GeradorTemplateImplantacao.gerar(new CadastroAtual(ano));
        return new PlanilhaDeTeste(new XSSFWorkbook(new ByteArrayInputStream(bytes)));
    }

    Workbook workbook() {
        return planilha;
    }

    /** Linha 1 é a primeira de dados (a 0 é o cabecalho). Texto vazio deixa a célula em branco. */
    PlanilhaDeTeste preencher(String aba, int linha, String... valores) {
        Sheet folha = planilha.getSheet(aba);
        Row row = folha.getRow(linha) != null ? folha.getRow(linha) : folha.createRow(linha);
        for (int i = 0; i < valores.length; i++) {
            if (!valores[i].isEmpty()) {
                row.createCell(i).setCellValue(valores[i]);
            }
        }
        return this;
    }

    byte[] bytes() throws IOException {
        var saida = new ByteArrayOutputStream();
        planilha.write(saida);
        return saida.toByteArray();
    }

    MockMultipartFile arquivo() throws IOException {
        return new MockMultipartFile("arquivo", "implantacao.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes());
    }

    LeitorPlanilhaImplantacao.Leitura ler() throws IOException {
        return LeitorPlanilhaImplantacao.ler(new ByteArrayInputStream(bytes()));
    }
}
