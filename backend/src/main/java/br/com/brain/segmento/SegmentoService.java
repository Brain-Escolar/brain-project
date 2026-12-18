package br.com.brain.segmento;

import br.com.brain.exception.ErrosSistema;
import br.com.brain.segmento.dto.CadastroSegmentoDto;
import br.com.brain.segmento.dto.ListagemSegmentoDto;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SegmentoService {

    private final SegmentoRepository repository;

    @Transactional
    public Segmento cadastrar(CadastroSegmentoDto dados) {
        exigirNomeLivre(dados.nome(), null);
        var segmento = new Segmento();
        segmento.setNome(dados.nome().trim());
        return repository.save(segmento);
    }

    public Page<ListagemSegmentoDto> listar(Pageable paginacao) {
        return repository.findAll(paginacao).map(ListagemSegmentoDto::new);
    }

    @Transactional
    public Segmento atualizar(Long id, CadastroSegmentoDto dados) {
        var segmento = detalhar(id);
        exigirNomeLivre(dados.nome(), id);
        segmento.setNome(dados.nome().trim());
        return repository.save(segmento);
    }

    /** Só sai se nenhuma série nem horário apontar para ele: senão a grade dessas turmas some. */
    @Transactional
    public void excluir(Long id) {
        var segmento = detalhar(id);
        long series = repository.contarSeries(id);
        long horarios = repository.contarHorarios(id);
        if (series > 0 || horarios > 0) {
            throw ErrosSistema.OperacaoInvalidaException.com("O segmento " + segmento.getNome() + " está em uso ("
                    + series + " série(s) e " + horarios + " horário(s)). Mude-os de segmento antes de excluir.");
        }
        repository.delete(segmento);
    }

    public Segmento detalhar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Segmento", id));
    }

    private void exigirNomeLivre(String nome, Long ignorarId) {
        if (repository.existeComNome(nome, ignorarId == null ? -1L : ignorarId)) {
            throw ErrosSistema.OperacaoInvalidaException.com("Já existe um segmento chamado " + nome.trim() + ".");
        }
    }
}
