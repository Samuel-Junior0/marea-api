package br.com.marea.api.pedidoTests;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRastreioUpdateDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoUpdateDTO;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.CupomRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.CupomService;
import br.com.marea.api.service.EnderecoService;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.service.ProdutoService;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.enuns.TipoDescontoCupom;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:pedido-service-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class PedidoServiceTest {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private EnderecoService enderecoService;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EnderecoRepository enderecoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ProdutoVariacaoRepository produtoVariacaoRepository;

    @Autowired
    private CupomService cupomService;

    @Autowired
    private CupomRepository cupomRepository;

    private Usuario criarUsuario(String identificador) {
        Usuario usuario = new Usuario();
        usuario.setNome("Cliente " + identificador);
        usuario.setEmail("cliente" + identificador + "@teste.com");
        usuario.setSenhaHash("senha-hash");
        usuario.setCpf(null);
        usuario.setTelefone("11999999999");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);

        return usuarioRepository.save(usuario);
    }

    private Endereco criarEndereco(Usuario usuario) {
        Endereco endereco = new Endereco();
        endereco.setUsuario(usuario);
        endereco.setApelido("Casa");
        endereco.setDestinatario(usuario.getNome());
        endereco.setCep("58000000");
        endereco.setLogradouro("Rua Principal");
        endereco.setNumero("100");
        endereco.setBairro("Centro");
        endereco.setCidade("João Pessoa");
        endereco.setUf("PB");
        endereco.setPrincipal(true);
        endereco.setAtivo(true);

        return enderecoRepository.save(endereco);
    }

    private ProdutoVariacao criarProduto(int estoque, boolean ativo) {
        String identificador = String.valueOf(System.nanoTime());

        Categoria categoria = new Categoria();
        categoria.setNome("Categoria " + identificador);
        categoria.setSlug("categoria-" + identificador);
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Produto " + identificador);
        produto.setSlug("produto-" + identificador);
        produto.setDescricao("Produto de teste");
        produto.setPreco(new BigDecimal("100.00"));
        produto.setAtivo(ativo);
        produto.setPublicado(true);

        produtoRepository.save(produto);

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku("SKU-" + identificador);
        variacao.setEstoque(estoque);
        variacao.setAtivo(true);

        return produtoVariacaoRepository.save(variacao);
    }

    private PedidoRequestDTO criarRequest(Long enderecoId, Long variacaoId, int quantidade) {
        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacaoId);
        item.setQuantidade(quantidade);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(enderecoId);
        dto.setFrete(new BigDecimal("20.00"));
        dto.setItens(List.of(item));

        return dto;
    }

    private CupomResponseDTO criarCupom(
            String codigo,
            TipoDescontoCupom tipo,
            String valor,
            Integer quantidadeMaxima) {

        CupomRequestDTO dto = new CupomRequestDTO();
        dto.setCodigo(codigo);
        dto.setDescricao("Cupom de teste");
        dto.setTipoDesconto(tipo);
        dto.setValor(new BigDecimal(valor));
        dto.setInicioEm(Instant.now().minus(1, ChronoUnit.HOURS));
        dto.setFimEm(Instant.now().plus(1, ChronoUnit.DAYS));
        dto.setQuantidadeMaxima(quantidadeMaxima);

        return cupomService.cadastrar(dto);
    }

    private PedidoStatusUpdateDTO status(StatusPedido status) {
        PedidoStatusUpdateDTO dto = new PedidoStatusUpdateDTO();
        dto.setStatus(status);
        return dto;
    }

    private PedidoRastreioUpdateDTO rastreio(String codigo) {
        PedidoRastreioUpdateDTO dto = new PedidoRastreioUpdateDTO();
        dto.setCodigoRastreio(codigo);
        return dto;
    }

    private EnderecoUpdateDTO criarUpdateEndereco(Endereco endereco) {
        EnderecoUpdateDTO dto = new EnderecoUpdateDTO();
        dto.setApelido(endereco.getApelido());
        dto.setDestinatario(endereco.getDestinatario());
        dto.setCep(endereco.getCep());
        dto.setLogradouro(endereco.getLogradouro());
        dto.setNumero(endereco.getNumero());
        dto.setComplemento(endereco.getComplemento());
        dto.setBairro(endereco.getBairro());
        dto.setCidade(endereco.getCidade());
        dto.setUf(endereco.getUf());
        dto.setPrincipal(endereco.isPrincipal());

        return dto;
    }

    @Test
    void deveCadastrarPedidoECalcularValores() {
        Usuario usuario = criarUsuario("calculo");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        PedidoResponseDTO resposta = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 2));

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, resposta.getStatus());
        assertEquals(new BigDecimal("200.00"), resposta.getSubtotal());
        assertEquals(new BigDecimal("20.00"), resposta.getFrete());
        assertEquals(new BigDecimal("220.00"), resposta.getTotal());

        ProdutoVariacao atualizada = produtoVariacaoRepository
                .findById(variacao.getId()).orElseThrow();
        assertEquals(8, atualizada.getEstoque());
    }

    @Test
    void deveRegistrarCodigoDeRastreio() {
        Usuario usuario = criarUsuario("rastreio");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 1));

        PedidoDetalhadoResponseDTO detalhado = pedidoService.alterarRastreio(
                pedido.getId(), rastreio("BR123456789"));

        assertEquals("BR123456789", detalhado.getCodigoRastreio());
        assertEquals(
                "BR123456789",
                pedidoRepository.findById(pedido.getId())
                        .orElseThrow()
                        .getCodigoRastreio());
    }

    @Test
    void deveImpedirRastreioVazio() {
        Usuario usuario = criarUsuario("rastreio-vazio");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.alterarRastreio(pedido.getId(), rastreio("   ")));
    }

    @Test
    void deveImpedirPedidoComEstoqueInsuficiente() {
        Usuario usuario = criarUsuario("estoque");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(1, true);

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 2)));
    }

    @Test
    void deveImpedirPedidoComProdutoInativo() {
        Usuario usuario = criarUsuario("inativo");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, false);

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 1)));
    }

    @Test
    void deveImpedirPedidoComProdutoNaoPublicado() {
        Usuario usuario = criarUsuario("rascunho");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        Produto produto = variacao.getProduto();
        produto.setPublicado(false);
        produtoRepository.save(produto);

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        usuario.getId(), criarRequest(endereco.getId(), variacao.getId(), 1)));
    }

    @Test
    void deveImpedirPedidoComEnderecoDeOutroUsuario() {
        Usuario usuario = criarUsuario("dono");
        Usuario outroUsuario = criarUsuario("outro");
        Endereco enderecoOutro = criarEndereco(outroUsuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        usuario.getId(), criarRequest(enderecoOutro.getId(), variacao.getId(), 1)));
    }

    @Test
    void deveImpedirPedidoSemItens() {
        Usuario usuario = criarUsuario("sem-itens");
        Endereco endereco = criarEndereco(usuario);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(endereco.getId());
        dto.setItens(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(usuario.getId(), dto));
    }

    @Test
    void deveImpedirProdutoDuplicadoNoPedido() {
        Usuario usuario = criarUsuario("duplicado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao variacao = criarProduto(10, true);

        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacao.getId());
        item.setQuantidade(1);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(endereco.getId());
        dto.setItens(List.of(item, item));

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(usuario.getId(), dto));
    }

    @Test
    void deveAlterarStatusSeguindoFluxoPermitido() {
        Usuario usuario = criarUsuario("fluxo");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.PAGO));
        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.EM_SEPARACAO));
        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.ENVIADO));

        PedidoResponseDTO entregue = pedidoService.alterarStatus(
                pedido.getId(), status(StatusPedido.ENTREGUE));

        assertEquals(StatusPedido.ENTREGUE, entregue.getStatus());
    }

    @Test
    void deveImpedirTransicaoDeStatusInvalida() {
        Usuario usuario = criarUsuario("transicao");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.alterarStatus(
                        pedido.getId(), status(StatusPedido.ENVIADO)));
    }

    @Test
    void deveRestaurarEstoqueAoCancelarPedido() {
        Usuario usuario = criarUsuario("cancelamento");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 3));

        assertEquals(7, produtoVariacaoRepository.findById(produto.getId())
                .orElseThrow().getEstoque());

        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.CANCELADO));

        assertEquals(10, produtoVariacaoRepository.findById(produto.getId())
                .orElseThrow().getEstoque());
    }

    @Test
    void deveImpedirCancelamentoAposEnvio() {
        Usuario usuario = criarUsuario("envio");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.PAGO));
        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.EM_SEPARACAO));
        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.ENVIADO));

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.alterarStatus(
                        pedido.getId(), status(StatusPedido.CANCELADO)));
    }

    @Test
    void deveImpedirExclusaoDePedidoNaoCancelado() {
        Usuario usuario = criarUsuario("exclusao-nao-cancelado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.excluir(pedido.getId()));
    }

    @Test
    void deveExcluirPedidoCancelado() {
        Usuario usuario = criarUsuario("exclusao-cancelado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.CANCELADO));
        pedidoService.excluir(pedido.getId());

        assertFalse(pedidoRepository.existsById(pedido.getId()));
    }

    @Test
    void deveImpedirExclusaoDeProdutoUtilizadoEmPedido() {
        Usuario usuario = criarUsuario("produto-usado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.excluir(produto.getProduto().getId()));
    }

    @Test
    void deveImpedirAlteracaoDeEnderecoUtilizadoEmPedido() {
        Usuario usuario = criarUsuario("endereco-alterado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> enderecoService.atualizar(
                        usuario.getId(), endereco.getId(),
                        criarUpdateEndereco(endereco)));
    }

    @Test
    void deveImpedirExclusaoDeEnderecoUtilizadoEmPedido() {
        Usuario usuario = criarUsuario("endereco-excluido");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertThrows(IllegalArgumentException.class,
                () -> enderecoService.excluir(usuario.getId(), endereco.getId()));
    }

    @Test
    void deveBuscarPedidosDoUsuario() {
        Usuario usuario = criarUsuario("busca");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), criarRequest(endereco.getId(), produto.getId(), 1));

        assertFalse(pedidoService.buscarPorUsuario(usuario.getId()).isEmpty());
        assertNotNull(pedidoService.buscarDetalhadoPorId(pedido.getId()));
        assertNotNull(pedidoService.buscarDetalhadoPorUsuarioEId(
                usuario.getId(), pedido.getId()));
    }

    @Test
    void deveAplicarCupomPercentualEDevolverUsoAoCancelar() {

        Usuario usuario = criarUsuario("cupom-percentual");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        CupomResponseDTO cupom = criarCupom(
                "PROMO10", TipoDescontoCupom.PERCENTUAL, "10.00", 1);

        PedidoRequestDTO dto = criarRequest(
                endereco.getId(), produto.getId(), 2);
        dto.setCupomCodigo("promo10");

        PedidoResponseDTO pedido = pedidoService.cadastrar(usuario.getId(), dto);

        assertEquals(new BigDecimal("200.00"), pedido.getSubtotal());
        assertEquals(new BigDecimal("20.00"), pedido.getDesconto());
        assertEquals("PROMO10", pedido.getCupomCodigo());
        assertEquals(new BigDecimal("200.00"), pedido.getTotal());

        Cupom usado = cupomRepository.findById(cupom.getId()).orElseThrow();
        assertEquals(1, usado.getQuantidadeUsada());

        pedidoService.alterarStatus(pedido.getId(), status(StatusPedido.CANCELADO));

        Cupom devolvido = cupomRepository.findById(cupom.getId()).orElseThrow();
        assertEquals(0, devolvido.getQuantidadeUsada());
    }

    @Test
    void deveAplicarCupomDeValorFixoLimitadoAoSubtotal() {

        Usuario usuario = criarUsuario("cupom-fixo");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        criarCupom("FIXO150", TipoDescontoCupom.VALOR_FIXO, "150.00", null);

        PedidoRequestDTO dto = criarRequest(
                endereco.getId(), produto.getId(), 1);
        dto.setCupomCodigo("FIXO150");

        PedidoResponseDTO pedido = pedidoService.cadastrar(usuario.getId(), dto);

        assertEquals(new BigDecimal("100.00"), pedido.getSubtotal());
        assertEquals(new BigDecimal("100.00"), pedido.getDesconto());
        assertEquals(new BigDecimal("20.00"), pedido.getTotal());
    }

    @Test
    void deveImpedirUsoDeCupomEsgotado() {

        Usuario usuario = criarUsuario("cupom-esgotado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        criarCupom("UNICO", TipoDescontoCupom.PERCENTUAL, "10.00", 1);

        PedidoRequestDTO primeiro = criarRequest(
                endereco.getId(), produto.getId(), 1);
        primeiro.setCupomCodigo("UNICO");

        pedidoService.cadastrar(usuario.getId(), primeiro);

        PedidoRequestDTO segundo = criarRequest(
                endereco.getId(), produto.getId(), 1);
        segundo.setCupomCodigo("UNICO");

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(usuario.getId(), segundo));
    }

    @Test
    void deveImpedirUsoDeCupomExpirado() {

        Usuario usuario = criarUsuario("cupom-expirado");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        CupomResponseDTO cupom = criarCupom(
                "VENCIDO", TipoDescontoCupom.PERCENTUAL, "10.00", null);

        Cupom entidade = cupomRepository.findById(cupom.getId()).orElseThrow();
        entidade.setInicioEm(Instant.now().minus(2, ChronoUnit.DAYS));
        entidade.setFimEm(Instant.now().minus(1, ChronoUnit.DAYS));
        cupomRepository.save(entidade);

        PedidoRequestDTO dto = criarRequest(
                endereco.getId(), produto.getId(), 1);
        dto.setCupomCodigo("VENCIDO");

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(usuario.getId(), dto));
    }

    @Test
    void deveImpedirUsoDeCupomInexistente() {

        Usuario usuario = criarUsuario("cupom-inexistente");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto(10, true);

        PedidoRequestDTO dto = criarRequest(
                endereco.getId(), produto.getId(), 1);
        dto.setCupomCodigo("NAOEXISTE");

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(usuario.getId(), dto));
    }
}
