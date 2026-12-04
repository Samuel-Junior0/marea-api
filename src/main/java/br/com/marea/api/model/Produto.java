package br.com.marea.api.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "produtos")
public class Produto extends BaseModel {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, length = 160)
    private String nome;

    @Column(nullable = false, unique = true, length = 180)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    // Custo interno, usado para calcular o lucro dos relatórios.
    // Não é exposto nas respostas públicas do catálogo.
    @Column(name = "preco_custo", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoCusto = BigDecimal.ZERO;

    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    @Column(name = "guia_medidas", columnDefinition = "TEXT")
    private String guiaMedidas;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(nullable = false)
    private boolean publicado = false;

    @OneToMany(
            mappedBy = "produto",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<ProdutoVariacao> variacoes = new ArrayList<>();

    @Transient
    public int getEstoqueTotal() {
        return variacoes.stream()
                .filter(ProdutoVariacao::isAtivo)
                .mapToInt(ProdutoVariacao::getEstoque)
                .sum();
    }
}
