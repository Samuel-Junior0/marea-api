package br.com.marea.api.util.validator;

import br.com.marea.api.model.Produto;

import java.util.Set;

public class ItemPedidoValidator {

    // VALIDAR PRODUTO DO ITEM
    public static void validarProduto(Produto produto) {
        ProdutoValidator.validarProdutoAtivo(produto);
    }

    // VALIDAR QUANTIDADE
    public static void validarQuantidade(Integer quantidade) {

        Validator.validarEntidade(quantidade, "Quantidade");

        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero");
        }
    }

    // VALIDAR ESTOQUE DISPONÍVEL
    public static void validarEstoque(Produto produto, int quantidade) {

        Validator.validarEntidade(produto, "Produto");
        validarQuantidade(quantidade);

        if (produto.getEstoque() < quantidade) {
            throw new IllegalArgumentException(
                    "Estoque insuficiente para o produto: " + produto.getNome()
                            + ". Disponível: " + produto.getEstoque());
        }
    }

    // VALIDAR PRODUTO DUPLICADO NO PEDIDO
    public static void validarProdutoDuplicado(Set<Long> produtosIds, Long produtoId) {

        Validator.validarId(produtoId);

        if (!produtosIds.add(produtoId)) {
            throw new IllegalArgumentException(
                    "O pedido não pode conter o mesmo produto mais de uma vez");
        }
    }
}
