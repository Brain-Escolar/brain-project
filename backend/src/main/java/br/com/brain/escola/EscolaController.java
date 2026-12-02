package br.com.brain.escola;

import br.com.brain.escola.dto.AtualizacaoEscolaDto;
import br.com.brain.escola.dto.CadastroEscolaDto;
import br.com.brain.escola.dto.CadastroPrimeiroAdminDto;
import br.com.brain.escola.dto.DetalhamentoEscolaDto;
import br.com.brain.escola.dto.EscolaAtualDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/escola")
public class EscolaController {

    private final EscolaService escolaService;

    @PostMapping
    public ResponseEntity<DetalhamentoEscolaDto> cadastrar(@RequestBody @Valid CadastroEscolaDto dto) {
        return ResponseEntity.ok(escolaService.cadastrar(dto));
    }

    @GetMapping
    public ResponseEntity<List<DetalhamentoEscolaDto>> listar() {
        return ResponseEntity.ok(escolaService.listar());
    }

    /**
     * Nome, cor e logomarca da escola de quem está logado. Todo usuário lê, porque a cor e o
     * nome valem para o sistema inteiro; alterar é da tela Escola. Ver
     * SecurityConfigurations.
     */
    @GetMapping("/atual")
    public ResponseEntity<EscolaAtualDto> buscarAtual() {
        return ResponseEntity.ok(escolaService.buscarAtual());
    }

    @PutMapping("/atual")
    public ResponseEntity<EscolaAtualDto> atualizarAtual(@RequestBody @Valid AtualizacaoEscolaDto dto) {
        return ResponseEntity.ok(escolaService.atualizarAtual(dto));
    }

    /** Logomarca da escola (D58): PNG, JPG ou WebP, até 2 MB. Só o ADMIN (SecurityConfigurations). */
    @PutMapping(value = "/atual/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EscolaAtualDto> atualizarLogo(@RequestPart("arquivo") MultipartFile arquivo) {
        return ResponseEntity.ok(escolaService.atualizarLogo(arquivo));
    }

    @DeleteMapping("/atual/logo")
    public ResponseEntity<EscolaAtualDto> removerLogo() {
        return ResponseEntity.ok(escolaService.removerLogo());
    }

    @PostMapping("/{codigoEscola}/primeiro-admin")
    public ResponseEntity<Void> cadastrarPrimeiroAdmin(
            @PathVariable String codigoEscola,
            @RequestBody @Valid CadastroPrimeiroAdminDto dto) {
        escolaService.cadastrarPrimeiroAdmin(codigoEscola, dto);
        return ResponseEntity.ok().build();
    }
}
