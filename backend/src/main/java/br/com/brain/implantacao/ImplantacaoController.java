package br.com.brain.implantacao;

import br.com.brain.implantacao.dto.ResultadoImplantacaoDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Planilha de implantação (Gestão Escolar › Implantação). Só Direção e Admin:
 * a importação cria turmas, grade e logins de professor de uma vez.
 *
 * Validar e importar respondem 200 com o resultado mesmo quando há erro na
 * planilha — erro de preenchimento é a resposta esperada, não falha da chamada.
 */
@RestController
@RequestMapping("implantacao")
@RequiredArgsConstructor
public class ImplantacaoController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ImplantacaoService service;

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        var disposicao = ContentDisposition.attachment().filename("implantacao-brain.xlsx").build();
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(service.gerarTemplate());
    }

    @PostMapping(value = "/validar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoImplantacaoDto> validar(@RequestParam("arquivo") MultipartFile arquivo) {
        return ResponseEntity.ok(service.validar(arquivo));
    }

    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoImplantacaoDto> importar(@RequestParam("arquivo") MultipartFile arquivo) {
        return ResponseEntity.ok(service.importar(arquivo));
    }
}
