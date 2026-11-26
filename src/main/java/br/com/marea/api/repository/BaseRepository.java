package br.com.marea.api.repository;

import br.com.marea.api.model.BaseModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.time.Instant;
import java.util.List;

@NoRepositoryBean
public interface BaseRepository<T extends BaseModel> extends JpaRepository<T, Long> {

    List<T> findByCriadoEmBetween(Instant inicio, Instant fim);

    List<T> findByAtualizadoEmBetween(Instant inicio, Instant fim);


}
