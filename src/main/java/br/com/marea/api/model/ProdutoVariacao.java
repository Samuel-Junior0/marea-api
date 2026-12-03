package br.com.marea.api.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
        name = "produto_variacoes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_produto_variacoes_sku",
                columnNames = "sku"))
public class ProdutoVariacao extends BaseModel {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(nullable = false, length = 50)
    private String cor;

    @Column(nullable = false, length = 20)
    private String tamanho;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @Column(nullable = false)
    private int estoque = 0;

    @Column(nullable = false)
    private boolean ativo = true;
}
