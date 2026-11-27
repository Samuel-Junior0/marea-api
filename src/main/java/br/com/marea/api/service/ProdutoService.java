package br.com.marea.api.service;

import br.com.marea.api.dto.produtoDTOS.ProdutoDetalhadoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoUpdateDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ItemPedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.util.validator.ProdutoValidator;
import br.com.marea.api.util.validator.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ProdutoService extends BaseService<Produto> {

    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ItemPedidoRepository itemPedidoRepository;

    public ProdutoService(
            ProdutoRepository produtoRepository,
            CategoriaRepository categoriaRepository,
            ItemPedidoRepository itemPedidoRepository
    ) {
        super(produtoRepository);

        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
        this.itemPedidoRepository = itemPedidoRepository;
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
        ProdutoValidator.validarEstoque(dto.getEstoque());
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

    // LISTAR TODOS DETALHADAMENTE
    @Transactional(readOnly = true)
    public List<ProdutoDetalhadoResponseDTO> listarTodosDetalhados() {

        return produtoRepository.findAll()
                .stream().map(this::converterParaDetalhadaResponseDTO).toList();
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
        ProdutoValidator.validarEstoque(dto.getEstoque());
        ProdutoValidator.validarSlugDisponivel(slugNormalizado, produto, produtoRepository);

        modificarProduto(produto, dto, categoria, nomeNormalizado, slugNormalizado);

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

    // EXCLUSÃO

    // EXCLUIR PRODUTO DEFINITIVAMENTE
    public void excluir(Long id) {

        Produto produto = buscarPorId(id, "Produto");

        ProdutoValidator.validarProdutoSemItens(
                itemPedidoRepository.existsByProdutoId(id));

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
                produto.getEstoque(),
                produto.getImagemUrl(),
                produto.isAtivo()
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
                produto.getEstoque(),
                produto.getImagemUrl(),
                produto.isAtivo(),
                produto.getCriadoEm(),
                produto.getAtualizadoEm()
        );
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
        produto.setEstoque(dto.getEstoque());
        produto.setImagemUrl(normalizarOpcional(dto.getImagemUrl()));
        produto.setAtivo(true);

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
        produto.setEstoque(dto.getEstoque());
        produto.setImagemUrl(normalizarOpcional(dto.getImagemUrl()));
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
