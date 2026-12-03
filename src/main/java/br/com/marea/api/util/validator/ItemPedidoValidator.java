package br.com.marea.api.util.validator;

import br.com.marea.api.model.ProdutoVariacao;

import java.util.Set;

public class ItemPedidoValidator {

    // VALIDAR VARIAÇÃO DO ITEM
    public static void validarVariacao(ProdutoVariacao variacao) {

        Validator.validarEntidade(variacao, "Variação do produto");

        if (!variacao.isAtivo()) {
            throw new IllegalArgumentException(
                    "A variação do produto está inativa");
        }

        ProdutoValidator.validarProdutoAtivo(variacao.getProduto());

        if (!variacao.getProduto().getCategoria().isAtivo()) {
            throw new IllegalArgumentException(
                    "A categoria do produto está inativa");
        }
    }

    // VALIDAR QUANTIDADE
    public static void validarQuantidade(Integer quantidade) {

        Validator.validarEntidade(quantidade, "Quantidade");

        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero");
        }
    }

    // VALIDAR ESTOQUE DISPONÍVEL
    public static void validarEstoque(ProdutoVariacao variacao, int quantidade) {

        Validator.validarEntidade(variacao, "Variação do produto");
        validarQuantidade(quantidade);

        if (variacao.getEstoque() < quantidade) {
            throw new IllegalArgumentException(
                    "Estoque insuficiente para a variação SKU "
                            + variacao.getSku() + ". Disponível: "
                            + variacao.getEstoque());
        }
    }

    // VALIDAR VARIAÇÃO DUPLICADA NO PEDIDO
    public static void validarProdutoDuplicado(
            Set<Long> variacoesIds, Long variacaoId) {

        Validator.validarId(variacaoId);

        if (!variacoesIds.add(variacaoId)) {
            throw new IllegalArgumentException(
                    "O pedido não pode conter a mesma variação mais de uma vez");
        }
    }
}
