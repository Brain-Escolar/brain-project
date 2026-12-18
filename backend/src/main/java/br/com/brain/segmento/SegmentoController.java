package br.com.brain.segmento;

import br.com.brain.segmento.dto.CadastroSegmentoDto;
import br.com.brain.segmento.dto.ListagemSegmentoDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
@RequestMapping("segmento")
public class SegmentoController {

    private final SegmentoService service;

    @PostMapping
    public ResponseEntity<ListagemSegmentoDto> cadastrar(@RequestBody @Valid CadastroSegmentoDto dados,
            UriComponentsBuilder uriBuilder) {
        var segmento = service.cadastrar(dados);
        var uri = uriBuilder.path("/segmento/{id}").buildAndExpand(segmento.getId()).toUri();
        return ResponseEntity.created(uri).body(new ListagemSegmentoDto(segmento));
    }

    @GetMapping
    public ResponseEntity<Page<ListagemSegmentoDto>> listar(
            @PageableDefault(size = 50, sort = { "id" }) Pageable paginacao) {
        return ResponseEntity.ok(service.listar(paginacao));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListagemSegmentoDto> detalhar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ListagemSegmentoDto(service.detalhar(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListagemSegmentoDto> atualizar(@PathVariable("id") Long id,
            @RequestBody @Valid CadastroSegmentoDto dados) {
        return ResponseEntity.ok(new ListagemSegmentoDto(service.atualizar(id, dados)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable("id") Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
