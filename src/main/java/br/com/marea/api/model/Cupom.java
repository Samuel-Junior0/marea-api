package br.com.marea.api.model;

import br.com.marea.api.util.enuns.TipoDescontoCupom;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
        name = "cupons",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_cupons_codigo",
                columnNames = "codigo"))
public class Cupom extends BaseModel {

    @Column(nullable = false, length = 40)
    private String codigo;

    @Column(length = 255)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_desconto", nullable = false, length = 20)
    private TipoDescontoCupom tipoDesconto;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "inicio_em")
    private Instant inicioEm;

    @Column(name = "fim_em", nullable = false)
    private Instant fimEm;

    @Column(name = "quantidade_maxima")
    private Integer quantidadeMaxima;

    @Column(name = "quantidade_usada", nullable = false)
    private int quantidadeUsada = 0;

    @Column(nullable = false)
    private boolean ativo = true;
}
