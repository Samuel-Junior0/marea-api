package br.com.marea.api.util.validator;

import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.repository.ProdutoRepository;

import java.math.BigDecimal;

public class ProdutoValidator {

    // VALIDAR CATEGORIA DO PRODUTO
    public static void validarCategoria(Categoria categoria) {

        Validator.validarEntidade(categoria, "Categoria");

        if (!categoria.isAtivo()) {
            throw new IllegalArgumentException(
                    "Não é possível cadastrar ou atualizar produto em uma categoria inativa");
        }
    }

    // VALIDAR SLUG JÁ CADASTRADO
    public static void validarSlugCadastrado(String slug, ProdutoRepository produtoRepository) {

        Validator.validarString(slug, "Slug");
        Validator.validarEntidade(produtoRepository, "Repositório de produtos");

        if (produtoRepository.existsBySlug(slug)) {
            throw new InformacaoJaCadastradaException("Este slug de produto já está cadastrado");
        }
    }

    // VALIDAR DISPONIBILIDADE DO SLUG NA ATUALIZAÇÃO
    public static void validarSlugDisponivel(String slug, Produto produto,
            ProdutoRepository produtoRepository) {

        Validator.validarString(slug, "Slug");
        Validator.validarEntidade(produto, "Produto");
        Validator.validarEntidade(produtoRepository, "Repositório de produtos");

        if (!slug.equals(produto.getSlug()) && produtoRepository.existsBySlug(slug)) {
            throw new InformacaoJaCadastradaException("Este slug de produto já está cadastrado");
        }
    }

    // VALIDAR PREÇO
    public static void validarPreco(BigDecimal preco) {

        Validator.validarEntidade(preco, "Preço");

        if (preco.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O preço não pode ser negativo");
        }
    }

    // VALIDAR ESTOQUE
    public static void validarEstoque(Integer estoque) {

        Validator.validarEntidade(estoque, "Estoque");

        if (estoque < 0) {
            throw new IllegalArgumentException("O estoque não pode ser negativo");
        }
    }

    // VALIDAR PRODUTO ATIVO
    public static void validarProdutoAtivo(Produto produto) {

        Validator.validarEntidade(produto, "Produto");

        if (!produto.isAtivo()) {
            throw new IllegalArgumentException("O produto está inativo");
        }
    }

    // VALIDAR EXCLUSÃO DE PRODUTO UTILIZADO EM PEDIDOS
    public static void validarProdutoSemItens(boolean possuiItens) {

        if (possuiItens) {
            throw new IllegalArgumentException(
                    "Este produto já foi utilizado em pedidos e não pode ser excluído; desative-o");
        }
    }
}
