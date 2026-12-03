package br.com.marea.api.service;

import br.com.marea.api.dto.produtoDTOS.ProdutoDetalhadoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoUpdateDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoVariacaoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoVariacaoResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ItemPedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.util.validator.ProdutoValidator;
import br.com.marea.api.util.validator.Validator;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class ProdutoService extends BaseService<Produto> {

    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ItemPedidoRepository itemPedidoRepository;
    private final ProdutoVariacaoRepository produtoVariacaoRepository;

    public ProdutoService(
            ProdutoRepository produtoRepository,
            CategoriaRepository categoriaRepository,
            ItemPedidoRepository itemPedidoRepository,
            ProdutoVariacaoRepository produtoVariacaoRepository
    ) {
        super(produtoRepository);

        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
        this.itemPedidoRepository = itemPedidoRepository;
        this.produtoVariacaoRepository = produtoVariacaoRepository;
    }

    // CADASTRO

    // CADASTRAR PRODUTO
    public ProdutoResponseDTO cadastrar(ProdutoRequestDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome do produto");
        Validator.validarString(dto.getSlug(), "Slug");

        String nomeNormalizado = dto.getNome().trim();
        String slugNormalizado = dto.getSlug().trim();

        Categoria categoria = buscarCategoria(dto.getCategoriaId());

        ProdutoValidator.validarCategoria(categoria);
        ProdutoValidator.validarPreco(dto.getPreco());
        ProdutoValidator.validarSlugCadastrado(slugNormalizado, produtoRepository);

        Produto produto = criarProduto(dto, categoria, nomeNormalizado, slugNormalizado);

        produtoRepository.save(produto);

        return converterParaResponseDTO(produto);
    }

    // BUSCAS SIMPLES

    // BUSCAR POR SLUG
    @Transactional(readOnly = true)
    public Produto buscarPorSlug(String slug) {

        Validator.validarString(slug, "Slug");

        return produtoRepository.findBySlug(slug.trim())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Produto não encontrado com o slug: " + slug));
    }

    // FILTROS SIMPLES

    // FILTRAR POR NOME
    @Transactional(readOnly = true)
    public List<Produto> filtrarPorNome(String nome) {

        Validator.validarString(nome, "Nome do produto");

        return produtoRepository.findByNomeContainingIgnoreCase(nome.trim());
    }

    // FILTRAR POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<Produto> filtrarPorAtivo(boolean ativo) {
        return produtoRepository.findByAtivo(ativo);
    }

    // FILTRAR POR CATEGORIA
    @Transactional(readOnly = true)
    public List<Produto> filtrarPorCategoria(Long categoriaId) {

        buscarCategoria(categoriaId);

        return produtoRepository.findByCategoriaId(categoriaId);
    }

    // FILTRAR POR FAIXA DE PREÇO
    @Transactional(readOnly = true)
    public List<Produto> filtrarPorPreco(BigDecimal precoMinimo, BigDecimal precoMaximo) {

        validarFaixaDePreco(precoMinimo, precoMaximo);

        return produtoRepository.findByPrecoBetween(precoMinimo, precoMaximo);
    }

    // BUSCAS DETALHADAS

    // BUSCAR DETALHADA POR ID
    @Transactional(readOnly = true)
    public ProdutoDetalhadoResponseDTO buscarDetalhadoPorId(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        return converterParaDetalhadaResponseDTO(produto);
    }

    // BUSCAR DETALHADA POR SLUG
    @Transactional(readOnly = true)
    public ProdutoDetalhadoResponseDTO buscarDetalhadoPorSlug(String slug) {
        return converterParaDetalhadaResponseDTO(buscarPorSlug(slug));
    }

    // BUSCAR DETALHADA POR ID PARA O CATÁLOGO PÚBLICO
    @Transactional(readOnly = true)
    public ProdutoDetalhadoResponseDTO buscarDetalhadoPublicoPorId(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        validarVisivelPublicamente(
                produto, "Produto não encontrado com o ID: " + id);

        return converterParaDetalhadaResponseDTO(produto);
    }

    // BUSCAR DETALHADA POR SLUG PARA O CATÁLOGO PÚBLICO
    @Transactional(readOnly = true)
    public ProdutoDetalhadoResponseDTO buscarDetalhadoPublicoPorSlug(String slug) {

        Produto produto = buscarPorSlug(slug);

        validarVisivelPublicamente(
                produto, "Produto não encontrado com o slug: " + slug);

        return converterParaDetalhadaResponseDTO(produto);
    }

    // LISTAR PRODUTOS VISÍVEIS NO CATÁLOGO PÚBLICO
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> listarPublicosDetalhados() {

        return produtoRepository.findAll()
                .stream()
                .filter(this::visivelPublicamente)
                .map(this::converterParaDetalhadaResponseDTO)
                .toList();
    }

    // LISTAR TODOS DETALHADAMENTE
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> listarTodosDetalhados() {

        return produtoRepository.findAll()
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // LISTAR DETALHADOS COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<ProdutoDetalhadoResponseDTO> listarDetalhados(
            boolean publico,
            String nome,
            Boolean ativo,
            Long categoriaId,
            BigDecimal precoMinimo,
            BigDecimal precoMaximo,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte,
            Pageable pageable) {

        // A vitrine nunca expõe produtos inativos; pedir ativo=false
        // publicamente devolve uma página vazia.
        if (publico && Boolean.FALSE.equals(ativo)) {
            return Page.empty(pageable);
        }

        // Mantém o 404 ao filtrar por categoria inexistente no catálogo
        // administrativo. Na vitrine, o filtro apenas não encontra nada.
        if (!publico && categoriaId != null) {
            buscarCategoria(categoriaId);
        }

        Specification<Produto> filtro = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (publico) {
                predicates.add(cb.isTrue(root.get("ativo")));
                predicates.add(cb.isTrue(root.get("publicado")));

                Join<Produto, Categoria> categoria = root.join("categoria");
                predicates.add(cb.isTrue(categoria.get("ativo")));
            } else if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }

            if (nome != null && !nome.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("nome")),
                        "%" + nome.toLowerCase(Locale.ROOT) + "%"));
            }

            if (categoriaId != null) {
                predicates.add(cb.equal(
                        root.get("categoria").get("id"), categoriaId));
            }

            if (precoMinimo != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("preco"), precoMinimo));
            }

            if (precoMaximo != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("preco"), precoMaximo));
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

        return produtoRepository.findAll(filtro, pageable)
                .map(this::converterParaDetalhadaResponseDTO);
    }

    // FILTRAR DETALHADOS POR NOME
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorNome(String nome) {

        Validator.validarString(nome, "Nome do produto");

        return produtoRepository.findByNomeContainingIgnoreCase(nome.trim())
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorAtivo(boolean ativo) {

        return produtoRepository.findByAtivo(ativo)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR CATEGORIA
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorCategoria(Long categoriaId) {

        buscarCategoria(categoriaId);

        return produtoRepository.findByCategoriaId(categoriaId)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR FAIXA DE PREÇO
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorPreco(
            BigDecimal precoMinimo, BigDecimal precoMaximo) {

        validarFaixaDePreco(precoMinimo, precoMaximo);

        return produtoRepository.findByPrecoBetween(precoMinimo, precoMaximo)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE CRIAÇÃO
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorCriacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return produtoRepository.findByCriadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE ATUALIZAÇÃO
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> filtrarDetalhadosPorAtualizacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return produtoRepository.findByAtualizadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
    }

    // LISTAR TODOS SIMPLES
    @Transactional(readOnly = true)
    public List<ProdutoResponseDTO> listarTodosSimples() {

        return produtoRepository.findAll()
                .stream().map(this::converterParaResponseDTO).toList();
    }

    // BUSCAR SIMPLES POR ID
    @Transactional(readOnly = true)
    public ProdutoResponseDTO buscarSimplesPorId(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        return converterParaResponseDTO(produto);
    }

    // ATUALIZAÇÃO

    // ATUALIZAR PRODUTO
    public ProdutoResponseDTO atualizar(Long id, ProdutoUpdateDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome do produto");
        Validator.validarString(dto.getSlug(), "Slug");

        Produto produto = buscarPorId(id, "Produto");

        String nomeNormalizado = dto.getNome().trim();
        String slugNormalizado = dto.getSlug().trim();

        Categoria categoria = buscarCategoria(dto.getCategoriaId());

        ProdutoValidator.validarCategoria(categoria);
        ProdutoValidator.validarPreco(dto.getPreco());
        ProdutoValidator.validarSlugDisponivel(slugNormalizado, produto, produtoRepository);

        modificarProduto(produto, dto, categoria, nomeNormalizado, slugNormalizado);

        if (produto.isPublicado()) {
            ProdutoValidator.validarPublicacao(produto);
        }

        produtoRepository.save(produto);

        return converterParaResponseDTO(produto);
    }

    // DESATIVAR PRODUTO
    public ProdutoResponseDTO desativar(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        if (!produto.isAtivo()) {
            throw new IllegalArgumentException("Este produto já está desativado");
        }

        produto.setAtivo(false);

        produtoRepository.save(produto);

        return converterParaResponseDTO(produto);
    }

    // ATIVAR PRODUTO
    public ProdutoResponseDTO ativar(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        if (produto.isAtivo()) {
            throw new IllegalArgumentException("Este produto já está ativo");
        }

        produto.setAtivo(true);

        produtoRepository.save(produto);

        return converterParaResponseDTO(produto);
    }

    // PUBLICAR PRODUTO
    public ProdutoResponseDTO publicar(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        if (produto.isPublicado()) {
            throw new IllegalArgumentException("Este produto já está publicado");
        }

        ProdutoValidator.validarPublicacao(produto);

        produto.setPublicado(true);

        produtoRepository.save(produto);

        return converterParaResponseDTO(produto);
    }

    // EXCLUSÃO

    // EXCLUIR PRODUTO DEFINITIVAMENTE
    public void excluir(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        ProdutoValidator.validarProdutoSemItens(
                itemPedidoRepository.existsByVariacaoProdutoId(id));

        produtoRepository.delete(produto);
    }

    // CONVERSORES

    // CONVERTER PARA RESPONSE DTO
    private ProdutoResponseDTO converterParaResponseDTO(Produto produto) {

        return new ProdutoResponseDTO(
                produto.getId(),
                produto.getCategoria().getId(),
                produto.getNome(),
                produto.getSlug(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.getEstoqueTotal(),
                produto.getImagemUrl(),
                produto.getGuiaMedidas(),
                produto.isAtivo(),
                produto.isPublicado(),
                converterVariacoes(produto)
        );
    }

    // CONVERTER PARA RESPONSE DETALHADO DTO
    private ProdutoDetalhadoResponseDTO converterParaDetalhadaResponseDTO(Produto produto) {

        return new ProdutoDetalhadoResponseDTO(
                produto.getId(),
                produto.getCategoria().getId(),
                produto.getCategoria().getNome(),
                produto.getNome(),
                produto.getSlug(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.getEstoqueTotal(),
                produto.getImagemUrl(),
                produto.getGuiaMedidas(),
                produto.isAtivo(),
                produto.isPublicado(),
                converterVariacoes(produto),
                produto.getCriadoEm(),
                produto.getAtualizadoEm()
        );
    }

    // CONVERTER VARIAÇÕES
    private List<ProdutoVariacaoResponseDTO> converterVariacoes(Produto produto) {

        return produto.getVariacoes().stream()
                .map(variacao -> new ProdutoVariacaoResponseDTO(
                        variacao.getId(),
                        variacao.getCor(),
                        variacao.getTamanho(),
                        variacao.getSku(),
                        variacao.getEstoque(),
                        variacao.isAtivo()))
                .toList();
    }

    // MÉTODOS AUXILIARES

    // BUSCAR CATEGORIA
    private Categoria buscarCategoria(Long categoriaId) {

        Validator.validarId(categoriaId);

        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria não encontrada com o ID: " + categoriaId));
    }

    // CRIAR PRODUTO
    private Produto criarProduto(ProdutoRequestDTO dto, Categoria categoria,
            String nome, String slug) {

        Produto produto = new Produto();

        produto.setCategoria(categoria);
        produto.setNome(nome);
        produto.setSlug(slug);
        produto.setDescricao(normalizarOpcional(dto.getDescricao()));
        produto.setPreco(dto.getPreco());
        produto.setImagemUrl(normalizarOpcional(dto.getImagemUrl()));
        produto.setGuiaMedidas(normalizarOpcional(dto.getGuiaMedidas()));
        produto.setAtivo(true);
        produto.setPublicado(false);

        adicionarVariacoes(produto, dto.getVariacoes());

        return produto;
    }

    // MODIFICAR PRODUTO
    private void modificarProduto(Produto produto, ProdutoUpdateDTO dto, Categoria categoria,
            String nome, String slug) {

        produto.setCategoria(categoria);
        produto.setNome(nome);
        produto.setSlug(slug);
        produto.setDescricao(normalizarOpcional(dto.getDescricao()));
        produto.setPreco(dto.getPreco());
        produto.setImagemUrl(normalizarOpcional(dto.getImagemUrl()));
        produto.setGuiaMedidas(normalizarOpcional(dto.getGuiaMedidas()));

        sincronizarVariacoes(produto, dto.getVariacoes());
    }

    // ADICIONAR VARIAÇÕES NO CADASTRO
    private void adicionarVariacoes(
            Produto produto, List<ProdutoVariacaoRequestDTO> variacoesDTO) {

        if (variacoesDTO == null || variacoesDTO.isEmpty()) {
            return;
        }

        Set<String> skusInformados = new HashSet<>();

        for (ProdutoVariacaoRequestDTO dto : variacoesDTO) {
            Validator.validarEntidade(dto, "Variação do produto");

            String sku = dto.getSku().trim();

            if (!skusInformados.add(sku)) {
                throw new IllegalArgumentException(
                        "O SKU " + sku + " está repetido no cadastro");
            }

            ProdutoValidator.validarSkuCadastrado(
                    sku, null, produtoVariacaoRepository);
            validarEstoqueVariacao(dto.getEstoque());

            ProdutoVariacao variacao = new ProdutoVariacao();

            variacao.setProduto(produto);
            variacao.setCor(dto.getCor().trim());
            variacao.setTamanho(dto.getTamanho().trim());
            variacao.setSku(sku);
            variacao.setEstoque(dto.getEstoque());
            variacao.setAtivo(true);

            produto.getVariacoes().add(variacao);
        }
    }

    // SINCRONIZAR VARIAÇÕES NA ATUALIZAÇÃO
    private void sincronizarVariacoes(
            Produto produto, List<ProdutoVariacaoRequestDTO> variacoesDTO) {

        if (variacoesDTO == null) {
            return;
        }

        Set<String> skusInformados = new HashSet<>();
        Set<ProdutoVariacao> variacoesMantidas = new HashSet<>();

        for (ProdutoVariacaoRequestDTO dto : variacoesDTO) {
            Validator.validarEntidade(dto, "Variação do produto");

            String sku = dto.getSku().trim();

            if (!skusInformados.add(sku)) {
                throw new IllegalArgumentException(
                        "O SKU " + sku + " está repetido no cadastro");
            }

            ProdutoVariacao variacao;
            boolean nova = dto.getId() == null;

            if (nova) {
                variacao = new ProdutoVariacao();
                variacao.setProduto(produto);
            } else {
                variacao = produto.getVariacoes().stream()
                        .filter(v -> dto.getId().equals(v.getId()))
                        .findFirst()
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Variação não encontrada com o ID: " + dto.getId()));
            }

            ProdutoValidator.validarSkuCadastrado(
                    sku, variacao.getId(), produtoVariacaoRepository);
            validarEstoqueVariacao(dto.getEstoque());

            variacao.setCor(dto.getCor().trim());
            variacao.setTamanho(dto.getTamanho().trim());
            variacao.setSku(sku);
            variacao.setEstoque(dto.getEstoque());
            variacao.setAtivo(true);

            if (nova) {
                produto.getVariacoes().add(variacao);
            }

            variacoesMantidas.add(variacao);
        }

        for (ProdutoVariacao variacao : produto.getVariacoes()) {
            if (!variacoesMantidas.contains(variacao)) {
                variacao.setAtivo(false);
            }
        }
    }

    private void validarEstoqueVariacao(Integer estoque) {

        if (estoque == null || estoque < 0) {
            throw new IllegalArgumentException(
                    "O estoque da variação não pode ser negativo");
        }
    }

    // VALIDAR VISIBILIDADE PÚBLICA
    private boolean visivelPublicamente(Produto produto) {
        return produto.isAtivo()
                && produto.isPublicado()
                && produto.getCategoria().isAtivo();
    }

    private void validarVisivelPublicamente(Produto produto, String mensagem) {

        if (!visivelPublicamente(produto)) {
            throw new RecursoNaoEncontradoException(mensagem);
        }
    }

    // VALIDAR FAIXA DE PREÇO
    private void validarFaixaDePreco(BigDecimal precoMinimo, BigDecimal precoMaximo) {

        Validator.validarEntidade(precoMinimo, "Preço mínimo");
        Validator.validarEntidade(precoMaximo, "Preço máximo");

        if (precoMinimo.compareTo(BigDecimal.ZERO) < 0
                || precoMaximo.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException("Os preços não podem ser negativos");
        }

        if (precoMinimo.compareTo(precoMaximo) > 0) {
            throw new IllegalArgumentException(
                    "O preço mínimo não pode ser maior que o preço máximo");
        }
    }

    // NORMALIZAR CAMPO OPCIONAL
    private String normalizarOpcional(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}
