package br.com.marea.api.repository;

import br.com.marea.api.model.Cupom;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CupomRepository extends BaseRepository<Cupom> {

    Optional<Cupom> findByCodigo(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cupom c where c.codigo = :codigo")
    Optional<Cupom> findByCodigoParaAtualizacao(@Param("codigo") String codigo);
}
