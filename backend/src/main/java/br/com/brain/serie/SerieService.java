package br.com.brain.serie;

import br.com.brain.serie.dto.AtualizacaoSerieDto;
import br.com.brain.serie.dto.CadastroSerieDto;
import br.com.brain.serie.dto.ListagemSerieDto;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.segmento.Segmento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SerieService {

    private final SerieRepository repository;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public Serie cadastrarSerie(CadastroSerieDto dados) {

        var serie = new Serie();
        serie.setNome(dados.nome());
        serie.setSegmento(segmento(dados.segmentoId()));

        repository.save(serie);

        return serie;
    }

    public Page<ListagemSerieDto> listar(Pageable paginacao) {
        return repository.findAll(paginacao).map(ListagemSerieDto::new);
    }

    @Transactional
    public Serie atualizar(Long id, AtualizacaoSerieDto dados) {
        var serie = repository
                .findById(id)
                .orElseThrow(
                        () -> ErrosSistema.RecursoNaoEncontradoException.para("Série", id));

        if (dados.nome() != null) {
            serie.setNome(dados.nome());
        }
        if (dados.segmentoId() != null) {
            serie.setSegmento(segmento(dados.segmentoId()));
        }
        repository.save(serie);

        return serie;
    }

    @Transactional
    public void excluir(Long id) {
        var serie = repository
                .findById(id)
                .orElseThrow(
                        () -> ErrosSistema.RecursoNaoEncontradoException.para("Série", id));
        repository.delete(serie);
    }

    public Serie detalhar(Long id) {
        return repository
                .findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Série", id));
    }

    private Segmento segmento(Long id) {
        if (id == null) {
            return null;
        }
        var segmento = em.find(Segmento.class, id);
        if (segmento == null) {
            throw ErrosSistema.RecursoNaoEncontradoException.para("Segmento", id);
        }
        return segmento;
    }
}
