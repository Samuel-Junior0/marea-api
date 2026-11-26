
package br.com.marea.api.service;

import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.BaseModel;
import br.com.marea.api.repository.BaseRepository;
import br.com.marea.api.util.validator.Validator;

import java.time.Instant;
import java.util.List;

public abstract class BaseService<T extends BaseModel> {

    protected final BaseRepository<T> repository;

    protected BaseService(BaseRepository<T> repository) {
        this.repository = repository;
    }

    public T buscarPorId(Long id, String nomeEntidade) {

        Validator.validarId(id);

        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        nomeEntidade + " não encontrado com o ID: " + id));
    }

    public List<T> listarTodos() {
        return repository.findAll();
    }

    public List<T> buscarPorPeriodoCriacao(Instant inicio, Instant fim) {
        Validator.validarPeriodo(inicio, fim);
        return repository.findByCriadoEmBetween(inicio, fim);
    }

    public List<T> buscarPorPeriodoAtualizacao(Instant inicio, Instant fim) {
        Validator.validarPeriodo(inicio, fim);
        return repository.findByAtualizadoEmBetween(inicio, fim);
    }

    public void excluir(Long id, String nomeEntidade) {
        T entidade = buscarPorId(id, nomeEntidade);
        repository.delete(entidade);
    }


}
