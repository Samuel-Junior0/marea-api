
package br.com.marea.api.service;

import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.BaseModel;
import br.com.marea.api.repository.BaseRepository;
import br.com.marea.api.util.validator.Validator;

public abstract class BaseService<T extends BaseModel> {

    protected final BaseRepository<T> repository;

    protected BaseService(BaseRepository<T> repository) {
        this.repository = repository;
    }

    protected T buscarPorId(Long id, String nomeEntidade) {

        Validator.validarId(id);

        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        nomeEntidade + " não encontrado com o ID: " + id));
    }
}
