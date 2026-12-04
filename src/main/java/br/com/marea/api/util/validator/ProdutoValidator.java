package br.com.marea.api.util.validator;

import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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

    // VALIDAR CUSTO INTERNO
    public static void validarPrecoCusto(BigDecimal precoCusto) {

        if (precoCusto != null && precoCusto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O custo não pode ser negativo");
        }
    }

    // VALIDAR ESTOQUE
    public static void validarEstoque(Integer estoque) {

        Validator.validarEntidade(estoque, "Estoque");

        if (estoque < 0) {
            throw new IllegalArgumentException("O estoque não pode ser negativo");
        }
    }

    // VALIDAR SKU JÁ CADASTRADO
    public static void validarSkuCadastrado(
            String sku,
            Long idAtual,
            ProdutoVariacaoRepository produtoVariacaoRepository) {

        Validator.validarString(sku, "SKU");
        Validator.validarEntidade(
                produtoVariacaoRepository, "Repositório de variações");

        boolean existe = idAtual == null
                ? produtoVariacaoRepository.existsBySku(sku)
                : produtoVariacaoRepository.existsBySkuAndIdNot(sku, idAtual);

        if (existe) {
            throw new InformacaoJaCadastradaException(
                    "Este SKU de variação já está cadastrado");
        }
    }

    // VALIDAR PUBLICAÇÃO DO PRODUTO
    public static void validarPublicacao(Produto produto) {

        Validator.validarEntidade(produto, "Produto");

        List<String> camposFaltantes = new ArrayList<>();

        if (textoVazio(produto.getDescricao())) {
            camposFaltantes.add("descricao");
        }
        if (textoVazio(produto.getImagemUrl())) {
            camposFaltantes.add("imagemUrl");
        }
        if (textoVazio(produto.getGuiaMedidas())) {
            camposFaltantes.add("guiaMedidas");
        }
        if (produto.getVariacoes().stream().noneMatch(ProdutoVariacao::isAtivo)) {
            camposFaltantes.add("variacoes");
        }

        if (!camposFaltantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Não é possível publicar o produto. Campos obrigatórios: "
                            + String.join(", ", camposFaltantes));
        }
    }

    // VALIDAR PRODUTO ATIVO
    public static void validarProdutoAtivo(Produto produto) {

        Validator.validarEntidade(produto, "Produto");

        if (!produto.isAtivo()) {
            throw new IllegalArgumentException("O produto está inativo");
        }
        if (!produto.isPublicado()) {
            throw new IllegalArgumentException("O produto não está publicado");
        }
    }

    // VALIDAR EXCLUSÃO DE PRODUTO UTILIZADO EM PEDIDOS
    public static void validarProdutoSemItens(boolean possuiItens) {

        if (possuiItens) {
            throw new IllegalArgumentException(
                    "Este produto já foi utilizado em pedidos e não pode ser excluído; desative-o");
        }
    }

    private static boolean textoVazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
