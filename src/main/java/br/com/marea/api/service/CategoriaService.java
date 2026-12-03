
package br.com.marea.api.service;

import br.com.marea.api.dto.CategoriaDTOS.CategoriaRequestDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaUpdateDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaDetalhadaResponseDTO;

import br.com.marea.api.exception.RecursoNaoEncontradoException;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ProdutoRepository;

import br.com.marea.api.util.validator.CategoriaValidator;
import br.com.marea.api.util.validator.Validator;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class CategoriaService extends BaseService<Categoria> {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository,
            ProdutoRepository produtoRepository) {

        super(categoriaRepository);

        this.categoriaRepository = categoriaRepository;
        this.produtoRepository = produtoRepository;
    }

    // CADASTRO

    // CADASTRAR CATEGORIA
    public CategoriaResponseDTO cadastrar(CategoriaRequestDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome da categoria");
        Validator.validarString(dto.getSlug(), "Slug");

        String nomeNormalizado = dto.getNome().trim();
        String slugNormalizado = dto.getSlug().trim();

        CategoriaValidator.validarNomeCadastrado(nomeNormalizado, categoriaRepository);

        CategoriaValidator.validarSlugCadastrado(slugNormalizado, categoriaRepository);

        Categoria categoria = criarCategoria(dto, nomeNormalizado, slugNormalizado);

        categoriaRepository.save(categoria);

        return converterParaResponseDTO(categoria);
    }

    // BUSCAS SIMPLES

    // BUSCAR POR NOME
    @Transactional(readOnly = true)
    public Categoria buscarPorNome(String nome) {

        Validator.validarString(nome, "Nome da categoria");

        return categoriaRepository.findByNomeIgnoreCase(nome.trim())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada com o nome: " + nome));
    }

    // BUSCAR POR SLUG
    @Transactional(readOnly = true)
    public Categoria buscarPorSlug(String slug) {

        Validator.validarString(slug, "Slug");

        return categoriaRepository.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException("Categoria não encontrada com o slug: " + slug));
    }

    // FILTROS SIMPLES

    // FILTRAR POR NOME
    @Transactional(readOnly = true)
    public List<Categoria> filtrarPorNome(String nome) {

        Validator.validarString(nome, "Nome da categoria");

        return categoriaRepository.findByNomeContainingIgnoreCase(
                nome.trim());
    }

    // FILTRAR POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<Categoria> filtrarPorAtivo(boolean ativo) {

        return categoriaRepository.findByAtivo(ativo);
    }

    // BUSCAS DETALHADAS

    // BUSCAR DETALHADA POR ID
    @Transactional(readOnly = true)
    public CategoriaDetalhadaResponseDTO buscarDetalhadaPorId(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        return converterParaDetalhadaResponseDTO(categoria);
    }

    // BUSCAR DETALHADA POR NOME
    @Transactional(readOnly = true)
    public CategoriaDetalhadaResponseDTO buscarDetalhadaPorNome(String nome) {

        Categoria categoria = buscarPorNome(nome);

        return converterParaDetalhadaResponseDTO(categoria);
    }

    // BUSCAR DETALHADA POR SLUG
    @Transactional(readOnly = true)
    public CategoriaDetalhadaResponseDTO buscarDetalhadaPorSlug(String slug) {

        Categoria categoria = buscarPorSlug(slug);

        return converterParaDetalhadaResponseDTO(categoria);
    }

    // BUSCAR DETALHADA POR ID PARA O CATÁLOGO PÚBLICO
    @Transactional(readOnly = true)
    public CategoriaDetalhadaResponseDTO buscarDetalhadaPublicaPorId(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        validarAtiva(categoria, "Categoria não encontrada com o ID: " + id);

        return converterParaDetalhadaResponseDTO(categoria);
    }

    // BUSCAR DETALHADA POR SLUG PARA O CATÁLOGO PÚBLICO
    @Transactional(readOnly = true)
    public CategoriaDetalhadaResponseDTO buscarDetalhadaPublicaPorSlug(String slug) {

        Categoria categoria = buscarPorSlug(slug);

        validarAtiva(categoria, "Categoria não encontrada com o slug: " + slug);

        return converterParaDetalhadaResponseDTO(categoria);
    }

    // LISTAR TODAS DETALHADAMENTE
    @Transactional(readOnly = true)
    public List<CategoriaDetalhadaResponseDTO> listarTodasDetalhadas() {

        return categoriaRepository.findAll()
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // LISTAR DETALHADAS COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<CategoriaDetalhadaResponseDTO> listarDetalhadas(
            boolean publico,
            String nome,
            Boolean ativo,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte,
            Pageable pageable) {

        // A vitrine nunca expõe categorias inativas; pedir ativo=false
        // publicamente devolve uma página vazia.
        if (publico && Boolean.FALSE.equals(ativo)) {
            return Page.empty(pageable);
        }

        Specification<Categoria> filtro = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (nome != null && !nome.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("nome")),
                        "%" + nome.toLowerCase(Locale.ROOT) + "%"));
            }

            if (publico) {
                predicates.add(cb.isTrue(root.get("ativo")));
            } else if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }

            if (criadoDe != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("criadoEm"), criadoDe));
            }

            if (criadoAte != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("criadoEm"), criadoAte));
            }

            if (atualizadoDe != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("atualizadoEm"), atualizadoDe));
            }

            if (atualizadoAte != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("atualizadoEm"), atualizadoAte));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return categoriaRepository.findAll(filtro, pageable)
                .map(this::converterParaDetalhadaResponseDTO);
    }

    // FILTRAR DETALHADAS POR NOME
    @Transactional(readOnly = true)
    public List<CategoriaDetalhadaResponseDTO> filtrarDetalhadasPorNome(String nome) {

        Validator.validarString(nome, "Nome da categoria");

        return categoriaRepository.findByNomeContainingIgnoreCase(nome.trim())
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADAS POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<CategoriaDetalhadaResponseDTO> filtrarDetalhadasPorAtivo(boolean ativo) {

        return categoriaRepository.findByAtivo(ativo)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADAS POR PERÍODO DE CRIAÇÃO
    @Transactional(readOnly = true)
    public List<CategoriaDetalhadaResponseDTO> filtrarDetalhadasPorCriacao(Instant inicio, Instant fim) {
        Validator.validarPeriodo(inicio, fim);

        return categoriaRepository.findByCriadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADAS POR PERÍODO DE ATUALIZAÇÃO
    @Transactional(readOnly = true)
    public List<CategoriaDetalhadaResponseDTO> filtrarDetalhadasPorAtualizacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return categoriaRepository.findByAtualizadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // LISTAR TODAS SIMPLES
    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> listarTodas() {

        return categoriaRepository.findAll()
                .stream().map(this::converterParaResponseDTO).toList();
    }

    // BUSCAR SIMPLES POR ID
    @Transactional(readOnly = true)
    public CategoriaResponseDTO buscarSimplesPorId(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        return converterParaResponseDTO(categoria);
    }

    // ATUALIZAÇÃO

    // ATUALIZAR CATEGORIA
    public CategoriaResponseDTO atualizar(Long id, CategoriaUpdateDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome da categoria");
        Validator.validarString(dto.getSlug(), "Slug");

        Categoria categoria = buscarPorId(id, "Categoria");

        String nomeNormalizado = dto.getNome().trim();
        String slugNormalizado = dto.getSlug().trim();

        CategoriaValidator.validarNomeDisponivel(nomeNormalizado, categoria, categoriaRepository);

        CategoriaValidator.validarSlugDisponivel(slugNormalizado, categoria, categoriaRepository);

        modificarCategoria(categoria, dto, nomeNormalizado, slugNormalizado);

        categoriaRepository.save(categoria);

        return converterParaResponseDTO(categoria);
    }

    // DESATIVAR CATEGORIA
    public CategoriaResponseDTO desativar(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        if (!categoria.isAtivo()) {
            throw new IllegalArgumentException(
                    "Esta categoria já está desativada");
        }

        categoria.setAtivo(false);

        categoriaRepository.save(categoria);

        return converterParaResponseDTO(categoria);
    }

    // ATIVAR CATEGORIA
    public CategoriaResponseDTO ativar(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        if (categoria.isAtivo()) {
            throw new IllegalArgumentException(
                    "Esta categoria já está ativa");
        }

        categoria.setAtivo(true);

        categoriaRepository.save(categoria);

        return converterParaResponseDTO(categoria);
    }

    // EXCLUSÃO

    // EXCLUIR CATEGORIA DEFINITIVAMENTE
    public void excluir(Long id) {

        Categoria categoria = buscarPorId(id, "Categoria");

        CategoriaValidator.validarCategoriaSemProdutos(
                produtoRepository.existsByCategoriaId(id));

        categoriaRepository.delete(categoria);
    }

    // CONVERSORES

    // CONVERTER PARA RESPONSE DTO
    private CategoriaResponseDTO converterParaResponseDTO(Categoria categoria) {

        return new CategoriaResponseDTO(categoria.getId(),
                categoria.getNome(), categoria.getSlug(),
                categoria.getDescricao(), categoria.isAtivo());
    }

    // CONVERTER PARA RESPONSE DETALHADO DTO
    private CategoriaDetalhadaResponseDTO converterParaDetalhadaResponseDTO(Categoria categoria) {

        return new CategoriaDetalhadaResponseDTO(categoria.getId(),
                categoria.getNome(), categoria.getSlug(),
                categoria.getDescricao(), categoria.isAtivo(),
                categoria.getCriadoEm(), categoria.getAtualizadoEm());
    }

    // MÉTODOS AUXILIARES

    // VALIDAR CATEGORIA VISÍVEL NO CATÁLOGO PÚBLICO
    private void validarAtiva(Categoria categoria, String mensagem) {

        if (!categoria.isAtivo()) {
            throw new RecursoNaoEncontradoException(mensagem);
        }
    }

    // CRIAR CATEGORIA
    private Categoria criarCategoria(CategoriaRequestDTO dto, String nome, String slug) {

        Categoria categoria = new Categoria();

        categoria.setNome(nome);
        categoria.setSlug(slug);
        categoria.setDescricao(dto.getDescricao());
        categoria.setAtivo(true);

        return categoria;
    }

    // MODIFICAR CATEGORIA
    private void modificarCategoria(Categoria categoria, CategoriaUpdateDTO dto, String nome,
            String slug) {

        categoria.setNome(nome);
        categoria.setSlug(slug);
        categoria.setDescricao(dto.getDescricao());
    }
}
