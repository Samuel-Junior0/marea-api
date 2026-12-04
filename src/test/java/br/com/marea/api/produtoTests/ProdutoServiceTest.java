package br.com.marea.api.produtoTests;

import br.com.marea.api.dto.produtoDTOS.ProdutoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoUpdateDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoVariacaoRequestDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.service.CategoriaService;
import br.com.marea.api.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:produto-service-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class ProdutoServiceTest {

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    private Categoria criarCategoria(boolean ativo) {
        Categoria categoria = new Categoria();
        categoria.setNome("Categoria " + System.nanoTime());
        categoria.setSlug("categoria-" + System.nanoTime());
        categoria.setAtivo(ativo);

        return categoriaRepository.save(categoria);
    }

    private ProdutoVariacaoRequestDTO criarVariacao(String sku, int estoque) {
        ProdutoVariacaoRequestDTO variacao = new ProdutoVariacaoRequestDTO();
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku(sku);
        variacao.setEstoque(estoque);

        return variacao;
    }

    private ProdutoRequestDTO criarRequest(Categoria categoria, String slug) {
        ProdutoRequestDTO dto = new ProdutoRequestDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Teste");
        dto.setSlug(slug);
        dto.setDescricao("Descrição do produto");
        dto.setPreco(new BigDecimal("99.90"));
        dto.setImagemUrl("https://exemplo.com/produto.png");
        dto.setGuiaMedidas("Guia de medidas");
        dto.setVariacoes(List.of(criarVariacao("SKU-" + slug, 10)));

        return dto;
    }

    @Test
    void deveCadastrarProdutoAtivo() {
        Categoria categoria = criarCategoria(true);

        ProdutoResponseDTO resposta = produtoService.cadastrar(
                criarRequest(categoria, "produto-teste"));

        assertNotNull(resposta.getId());
        assertTrue(resposta.isAtivo());
        assertEquals(categoria.getId(), resposta.getCategoriaId());
        assertEquals(10, resposta.getEstoque());
    }

    @Test
    void deveImpedirSlugDuplicado() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-duplicado"));

        assertThrows(InformacaoJaCadastradaException.class,
                () -> produtoService.cadastrar(
                        criarRequest(categoria, "produto-duplicado")));
    }

    @Test
    void deveImpedirProdutoEmCategoriaInativa() {
        Categoria categoria = criarCategoria(false);

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(
                        criarRequest(categoria, "produto-categoria-inativa")));
    }

    @Test
    void deveImpedirPrecoNegativo() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-preco-negativo");
        dto.setPreco(new BigDecimal("-1.00"));

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(dto));
    }

    @Test
    void devePersistirCustoInternoNoCadastro() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-com-custo");
        dto.setPrecoCusto(new BigDecimal("40.00"));

        ProdutoResponseDTO resposta = produtoService.cadastrar(dto);

        Produto produto = produtoRepository.findById(resposta.getId()).orElseThrow();

        assertEquals(new BigDecimal("40.00"), produto.getPrecoCusto());
    }

    @Test
    void devePreservarCustoQuandoOmitidoNaAtualizacao() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO cadastro = criarRequest(categoria, "produto-custo-preservado");
        cadastro.setPrecoCusto(new BigDecimal("40.00"));

        ProdutoResponseDTO produto = produtoService.cadastrar(cadastro);

        ProdutoUpdateDTO dto = new ProdutoUpdateDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Teste");
        dto.setSlug("produto-custo-preservado");
        dto.setPreco(new BigDecimal("120.00"));
        dto.setVariacoes(List.of(
                criarVariacao("SKU-produto-custo-preservado-novo", 10)));

        produtoService.atualizar(produto.getId(), dto);

        Produto atualizado = produtoRepository.findById(produto.getId()).orElseThrow();

        assertEquals(new BigDecimal("40.00"), atualizado.getPrecoCusto());
    }

    @Test
    void deveImpedirCustoNegativo() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-custo-negativo");
        dto.setPrecoCusto(new BigDecimal("-0.01"));

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(dto));
    }

    @Test
    void deveImpedirEstoqueNegativo() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-estoque-negativo");
        dto.setVariacoes(List.of(criarVariacao("SKU-estoque-negativo", -1)));

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(dto));
    }

    @Test
    void deveAtualizarProduto() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-atualizar"));

        ProdutoUpdateDTO dto = new ProdutoUpdateDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Atualizado");
        dto.setSlug("produto-atualizado");
        dto.setDescricao("Nova descrição");
        dto.setPreco(new BigDecimal("150.00"));
        dto.setImagemUrl("https://exemplo.com/novo.png");
        dto.setGuiaMedidas("Novo guia");
        dto.setVariacoes(List.of(
                criarVariacao("SKU-produto-atualizado-novo", 20)));

        ProdutoResponseDTO atualizado = produtoService.atualizar(produto.getId(), dto);

        assertEquals("Produto Atualizado", atualizado.getNome());
        assertEquals(new BigDecimal("150.00"), atualizado.getPreco());
        assertEquals(20, atualizado.getEstoque());
    }

    @Test
    void deveImpedirAtualizacaoComSlugDeOutroProduto() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-um"));
        ProdutoResponseDTO produtoDois = produtoService.cadastrar(
                criarRequest(categoria, "produto-dois"));

        ProdutoUpdateDTO dto = new ProdutoUpdateDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Dois");
        dto.setSlug("produto-um");
        dto.setPreco(new BigDecimal("10.00"));

        assertThrows(InformacaoJaCadastradaException.class,
                () -> produtoService.atualizar(produtoDois.getId(), dto));
    }

    @Test
    void deveDesativarEAtivarProduto() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-situacao"));

        assertFalse(produtoService.desativar(produto.getId()).isAtivo());
        assertTrue(produtoService.ativar(produto.getId()).isAtivo());
    }

    @Test
    void deveFiltrarProdutosPorCategoriaEPreco() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-filtro"));

        List<Produto> porCategoria = produtoService.filtrarPorCategoria(categoria.getId());
        List<Produto> porPreco = produtoService.filtrarPorPreco(
                new BigDecimal("0.00"), new BigDecimal("100.00"));

        assertFalse(porCategoria.isEmpty());
        assertFalse(porPreco.isEmpty());
    }

    @Test
    void deveExcluirProdutoSemPedidos() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-excluir"));

        produtoService.excluir(produto.getId());

        assertFalse(produtoRepository.existsById(produto.getId()));
    }

    @Test
    void deveImpedirExclusaoDeCategoriaComProdutos() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-categoria-protegida"));

        assertThrows(IllegalArgumentException.class,
                () -> categoriaService.excluir(categoria.getId()));
    }

    @Test
    void deveSomarEstoqueDasVariacoes() {
        Categoria categoria = criarCategoria(true);

        ProdutoRequestDTO dto = criarRequest(categoria, "produto-variacoes");
        dto.setVariacoes(List.of(
                criarVariacao("SKU-variacoes-1", 4),
                criarVariacao("SKU-variacoes-2", 6)));

        ProdutoResponseDTO produto = produtoService.cadastrar(dto);

        assertEquals(2, produto.getVariacoes().size());
        assertEquals(10, produto.getEstoque());
    }

    @Test
    void deveImpedirSkuDuplicadoEntreProdutos() {
        Categoria categoria = criarCategoria(true);

        ProdutoRequestDTO primeiro = criarRequest(categoria, "produto-sku-um");
        primeiro.setVariacoes(List.of(criarVariacao("SKU-REPETIDO", 1)));
        produtoService.cadastrar(primeiro);

        ProdutoRequestDTO segundo = criarRequest(categoria, "produto-sku-dois");
        segundo.setVariacoes(List.of(criarVariacao("SKU-REPETIDO", 1)));

        assertThrows(InformacaoJaCadastradaException.class,
                () -> produtoService.cadastrar(segundo));
    }

    @Test
    void devePublicarSomenteProdutoCompleto() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-publicavel"));

        assertFalse(produto.isPublicado());

        ProdutoResponseDTO publicado = produtoService.publicar(produto.getId());

        assertTrue(publicado.isPublicado());
    }

    @Test
    void deveListarFaltantesAoImpedirPublicacaoIncompleta() {
        Categoria categoria = criarCategoria(true);

        ProdutoRequestDTO dto = criarRequest(categoria, "produto-incompleto");
        dto.setDescricao(null);
        dto.setImagemUrl(null);
        dto.setGuiaMedidas(null);

        ProdutoResponseDTO produto = produtoService.cadastrar(dto);

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> produtoService.publicar(produto.getId()));

        assertTrue(erro.getMessage().contains("descricao"));
        assertTrue(erro.getMessage().contains("imagemUrl"));
        assertTrue(erro.getMessage().contains("guiaMedidas"));
    }

    @Test
    void catalogoPublicoDeveOcultarRascunhosEDesativados() {
        Categoria categoria = criarCategoria(true);

        ProdutoResponseDTO rascunho = produtoService.cadastrar(
                criarRequest(categoria, "produto-rascunho"));

        ProdutoResponseDTO publicado = produtoService.cadastrar(
                criarRequest(categoria, "produto-publicado"));
        produtoService.publicar(publicado.getId());

        ProdutoResponseDTO inativo = produtoService.cadastrar(
                criarRequest(categoria, "produto-inativo"));
        produtoService.publicar(inativo.getId());
        produtoService.desativar(inativo.getId());

        List<String> slugs = produtoService.listarPublicosDetalhados().stream()
                .map(detalhado -> detalhado.getSlug())
                .toList();

        assertTrue(slugs.contains("produto-publicado"));
        assertFalse(slugs.contains("produto-rascunho"));
        assertFalse(slugs.contains("produto-inativo"));
    }

    @Test
    void deveDespublicarProdutoEPreservarCadastro() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-despublicar"));
        produtoService.publicar(produto.getId());

        ProdutoResponseDTO despublicado = produtoService.despublicar(produto.getId());

        assertFalse(despublicado.isPublicado());
        assertTrue(despublicado.isAtivo());
        assertEquals(produto.getEstoque(), despublicado.getEstoque());
    }

    @Test
    void deveImpedirDespublicarProdutoJaDespublicado() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-ja-despublicado"));

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> produtoService.despublicar(produto.getId()));

        assertTrue(erro.getMessage().contains("já está despublicado"));
    }

    @Test
    void produtoDespublicadoDeveSumirDoCatalogoPublicoEPoderSerRepublicado() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-some-da-vitrine"));
        produtoService.publicar(produto.getId());

        produtoService.despublicar(produto.getId());

        List<String> slugs = produtoService.listarPublicosDetalhados().stream()
                .map(detalhado -> detalhado.getSlug())
                .toList();

        assertFalse(slugs.contains("produto-some-da-vitrine"));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> produtoService.buscarDetalhadoPublicoPorSlug("produto-some-da-vitrine"));

        assertTrue(produtoService.publicar(produto.getId()).isPublicado());
    }

    @Test
    void deveRetornarErroAoDespublicarProdutoInexistente() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> produtoService.despublicar(999999L));
    }
}
