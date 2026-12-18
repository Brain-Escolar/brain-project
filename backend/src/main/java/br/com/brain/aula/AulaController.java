package br.com.brain.aula;

import br.com.brain.shared.DataDto;
import br.com.brain.aluno.dto.AlunosAulaDto;
import br.com.brain.anotacao.dto.AnotacaoAulaDto;
import br.com.brain.aula.dto.AtualizacaoAulaDto;
import br.com.brain.aula.dto.CadastroAulaDto;
import br.com.brain.aula.dto.ListagemAulaDto;
import br.com.brain.aula.dto.ProximaAulaDto;
import br.com.brain.aula.dto.AulaAtualDto;
import br.com.brain.tarefa.dto.ListagemTarefaDto;
import br.com.brain.anotacao.AnotacaoService;
import br.com.brain.tarefa.TarefaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
@RequestMapping("aula")
public class AulaController {

    private final AulaService service;
    private final AnotacaoService anotacaoService;
    private final TarefaService tarefaService;

    @PostMapping
    public ResponseEntity<ListagemAulaDto> cadastrar(
            @RequestBody @Valid CadastroAulaDto dados, UriComponentsBuilder uriBuilder) {
        var aula = service.cadastrarAula(dados);
        var uri = uriBuilder
                .path("/aula/{id}")
                .buildAndExpand(aula.getId()).toUri();
        return ResponseEntity.created(uri).body(new ListagemAulaDto(aula));
    }

    @GetMapping
    public ResponseEntity<Page<ListagemAulaDto>> listar(
            @PageableDefault(size = 10, sort = { "turma" }) Pageable paginacao) {
        var page = service.listar(paginacao);
        return ResponseEntity.ok(page);
    }

    @GetMapping("{id}")
    public ResponseEntity<ListagemAulaDto> detalhar(@PathVariable("id") Long id) {
        var aula = service.detalhar(id);
        return ResponseEntity.ok(new ListagemAulaDto(aula));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListagemAulaDto> atualizar(@PathVariable("id") Long id,
            @RequestBody @Valid AtualizacaoAulaDto dados) {
        var aula = service.atualizar(dados, id);
        return ResponseEntity.ok(new ListagemAulaDto(aula));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable("id") Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("{id}/alunos")
    public ResponseEntity<List<AlunosAulaDto>> recuperarAlunos(@PathVariable("id") Long aulaId) {
        var disciplina = service.recuperarDisciplina(aulaId);
        var alunos = service.recuperarAlunos(aulaId);
        var alunosDto = anotacaoService.recuperarAnotacoesPorDisciplina(disciplina.getId(), alunos);
        return ResponseEntity.ok(alunosDto);
    }

    @PostMapping("{id}/anotacoes")
    public ResponseEntity<List<AnotacaoAulaDto>> recuperarAnotacoes(@PathVariable("id") Long aulaId,
            @RequestBody DataDto data) {
        var alunosDto = anotacaoService.recuperarAnotacoesPorAula(aulaId, data.data());
        return ResponseEntity.ok(alunosDto);
    }

    @PostMapping("{id}/proxima-aula")
    public ResponseEntity<ProximaAulaDto> recuperarProximaAula(@PathVariable("id") Long aulaId,
            @RequestBody @Valid AulaAtualDto dados) {
        var proximaAula = service.recuperarProximaAula(aulaId, dados.data(), dados.horario());
        return ResponseEntity.ok(proximaAula);
    }

    @GetMapping("{id}/tarefas")
    public ResponseEntity<List<ListagemTarefaDto>> listarTarefas(
            @PathVariable("id") Long aulaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return ResponseEntity.ok(tarefaService.listarTarefasPorAula(aulaId, data));
    }

    @GetMapping("{id}/tarefas/datas")
    public ResponseEntity<List<String>> listarDatasComTarefas(@PathVariable("id") Long aulaId) {
        return ResponseEntity.ok(tarefaService.listarDatasComTarefas(aulaId));
    }

    @GetMapping("{id}/tarefa-diario/{data}")
    public ResponseEntity<ListagemTarefaDto> buscarTarefaDiario(
            @PathVariable("id") Long aulaId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return tarefaService.buscarDiarioPorAulaEData(aulaId, data)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
