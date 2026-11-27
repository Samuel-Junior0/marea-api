
package br.com.marea.api.util.validator;

import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.repository.CategoriaRepository;

public class CategoriaValidator {

    public static void validarNomeCadastrado(String nome, CategoriaRepository categoriaRepository) {

        Validator.validarString(nome, "Nome da categoria");
        Validator.validarEntidade(categoriaRepository, "Repositório de categorias");

        if (categoriaRepository.existsByNomeIgnoreCase(nome)) {

            throw new InformacaoJaCadastradaException(
                    "Este nome de categoria já está cadastrado");
        }
    }

    // VALIDAR SLUG JÁ CADASTRADO
    public static void validarSlugCadastrado(String slug, CategoriaRepository categoriaRepository) {

        Validator.validarString(slug, "Slug");
        Validator.validarEntidade(categoriaRepository, "Repositório de categorias");

        if (categoriaRepository.existsBySlugIgnoreCase(slug)) {
            throw new InformacaoJaCadastradaException("Este slug já está cadastrado");
        }
    }

    // VALIDAR DISPONIBILIDADE DO NOME NA ATUALIZAÇÃO
    public static void validarNomeDisponivel(String nome, Categoria categoria, CategoriaRepository categoriaRepository) {

        Validator.validarString(nome, "Nome da categoria");
        Validator.validarEntidade(categoria, "Categoria");
        Validator.validarEntidade(categoriaRepository, "Repositório de categorias");

        if (!nome.equalsIgnoreCase(categoria.getNome()) && categoriaRepository.existsByNomeIgnoreCase(nome)) {

            throw new InformacaoJaCadastradaException("Este nome de categoria já está cadastrado");
        }
    }

    // VALIDAR DISPONIBILIDADE DO SLUG NA ATUALIZAÇÃO
    public static void validarSlugDisponivel(String slug, Categoria categoria, CategoriaRepository categoriaRepository) {

        Validator.validarString(slug, "Slug");
        Validator.validarEntidade(categoria, "Categoria");
        Validator.validarEntidade(categoriaRepository, "Repositório de categorias");

        if (!slug.equalsIgnoreCase(categoria.getSlug())
                && categoriaRepository.existsBySlugIgnoreCase(slug)) {

            throw new InformacaoJaCadastradaException("Este slug já está cadastrado");
        }
    }

    // VALIDAR EXCLUSÃO DE CATEGORIA COM PRODUTOS
    public static void validarCategoriaSemProdutos(boolean possuiProdutos) {

        if (possuiProdutos) {
            throw new IllegalArgumentException(
                    "Esta categoria possui produtos cadastrados e não pode ser excluída; desative-a");
        }
    }
}
