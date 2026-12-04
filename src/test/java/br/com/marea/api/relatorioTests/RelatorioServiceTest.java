package br.com.marea.api.relatorioTests;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioClientesResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioLucrosResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioVendasResponseDTO;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.CupomService;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.service.RelatorioService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:relatorio-service-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class RelatorioServiceTest {

    @Autowired
    private RelatorioService relatorioService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private CupomService cupomService;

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

    private Usuario criarUsuario(String identificador) {
        Usuario usuario = new Usuario();
        usuario.setNome("Cliente " + identificador);
        usuario.setEmail("relatorio" + identificador + "@teste.com");
        usuario.setSenhaHash("senha-hash");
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

    private ProdutoVariacao criarProduto(String preco, String custo) {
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
        produto.setPreco(new BigDecimal(preco));
        produto.setPrecoCusto(new BigDecimal(custo));
        produto.setAtivo(true);
        produto.setPublicado(true);

        produtoRepository.save(produto);

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku("SKU-REL-" + identificador);
        variacao.setEstoque(10);
        variacao.setAtivo(true);

        return produtoVariacaoRepository.save(variacao);
    }

    private PedidoRequestDTO request(
            Long enderecoId, Long variacaoId, int quantidade) {

        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacaoId);
        item.setQuantidade(quantidade);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(enderecoId);
        dto.setFrete(new BigDecimal("15.00"));
        dto.setItens(List.of(item));

        return dto;
    }

    private void alterarStatus(Long pedidoId, StatusPedido status) {
        PedidoStatusUpdateDTO dto = new PedidoStatusUpdateDTO();
        dto.setStatus(status);
        pedidoService.alterarStatus(pedidoId, dto);
    }

    private CupomRequestDTO cupomRequest(String codigo) {
        CupomRequestDTO dto = new CupomRequestDTO();
        dto.setCodigo(codigo);
        dto.setDescricao("Cupom do relatório");
        dto.setTipoDesconto(TipoDescontoCupom.PERCENTUAL);
        dto.setValor(new BigDecimal("10.00"));
        dto.setInicioEm(Instant.now().minus(1, ChronoUnit.HOURS));
        dto.setFimEm(Instant.now().plus(1, ChronoUnit.DAYS));
        return dto;
    }

    private Instant inicio() {
        return Instant.now().minus(1, ChronoUnit.DAYS);
    }

    private Instant fim() {
        return Instant.now().plus(1, ChronoUnit.DAYS);
    }

    @Test
    void deveGerarRelatorioDeVendasELucros() {

        Usuario usuario = criarUsuario("vendas");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto("100.00", "60.00");

        cupomService.cadastrar(cupomRequest("DESC10"));

        PedidoRequestDTO dto = request(endereco.getId(), produto.getId(), 2);
        dto.setCupomCodigo("DESC10");

        PedidoResponseDTO pedido = pedidoService.cadastrar(usuario.getId(), dto);
        alterarStatus(pedido.getId(), StatusPedido.PAGO);

        RelatorioVendasResponseDTO vendas = relatorioService.vendas(
                inicio(), fim(), null);

        assertEquals(1, vendas.getTotalPedidos());
        assertEquals(2, vendas.getTotalItens());
        assertEquals(new BigDecimal("200.00"), vendas.getSubtotal());
        assertEquals(new BigDecimal("15.00"), vendas.getFrete());
        assertEquals(new BigDecimal("20.00"), vendas.getDescontos());
        assertEquals(new BigDecimal("195.00"), vendas.getReceitaTotal());
        assertEquals(new BigDecimal("195.00"), vendas.getTicketMedio());
        assertEquals(1, vendas.getPorStatus().size());
        assertEquals(StatusPedido.PAGO, vendas.getPorStatus().get(0).getStatus());
        assertEquals(1, vendas.getPorDia().size());
        assertEquals(1, vendas.getProdutosMaisVendidos().size());
        assertEquals(2, vendas.getProdutosMaisVendidos().get(0).getQuantidade());

        RelatorioLucrosResponseDTO lucros = relatorioService.lucros(
                inicio(), fim(), null);

        assertEquals(1, lucros.getTotalPedidos());
        assertEquals(2, lucros.getTotalItens());
        assertEquals(new BigDecimal("200.00"), lucros.getReceitaItens());
        assertEquals(new BigDecimal("120.00"), lucros.getCustoItens());
        assertEquals(new BigDecimal("20.00"), lucros.getDescontos());
        assertEquals(new BigDecimal("15.00"), lucros.getFreteArrecadado());
        assertEquals(new BigDecimal("60.00"), lucros.getLucroBruto());
        assertEquals(new BigDecimal("30.00"), lucros.getMargemBrutaPercentual());
        assertEquals(1, lucros.getPorProduto().size());
        assertEquals(new BigDecimal("80.00"), lucros.getPorProduto().get(0).getLucro());
        assertEquals(1, lucros.getPorDia().size());
        assertEquals(new BigDecimal("60.00"), lucros.getPorDia().get(0).getLucro());
    }

    @Test
    void deveGerarRelatorioDeCadastrosDeClientes() {

        Usuario primeiro = criarUsuario("cadastro1");
        Usuario segundo = criarUsuario("cadastro2");
        segundo.setAtivo(false);
        usuarioRepository.save(segundo);

        RelatorioClientesResponseDTO relatorio = relatorioService.clientes(
                inicio(), fim());

        assertEquals(2, relatorio.getNovosCadastros());
        assertEquals(2, relatorio.getTotalClientes());
        assertEquals(1, relatorio.getClientesAtivos());
        assertEquals(1, relatorio.getClientesInativos());
        assertEquals(2, relatorio.getClientes().size());
        assertTrue(relatorio.getClientes().stream()
                .anyMatch(cliente -> cliente.getEmail().equals(primeiro.getEmail())));
        assertFalse(relatorio.getPorDia().isEmpty());
    }

    @Test
    void deveExcluirPedidosNaoConfirmadosDoRelatorioPadrao() {

        Usuario usuario = criarUsuario("pendente");
        Endereco endereco = criarEndereco(usuario);
        ProdutoVariacao produto = criarProduto("100.00", "50.00");

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                usuario.getId(), request(endereco.getId(), produto.getId(), 1));

        RelatorioVendasResponseDTO padrao = relatorioService.vendas(
                inicio(), fim(), null);
        assertEquals(0, padrao.getTotalPedidos());

        RelatorioVendasResponseDTO aguardando = relatorioService.vendas(
                inicio(), fim(), StatusPedido.AGUARDANDO_PAGAMENTO);
        assertEquals(1, aguardando.getTotalPedidos());

        alterarStatus(pedido.getId(), StatusPedido.CANCELADO);

        RelatorioVendasResponseDTO cancelados = relatorioService.vendas(
                inicio(), fim(), StatusPedido.CANCELADO);

        assertEquals(1, cancelados.getTotalPedidos());
        assertEquals(new BigDecimal("115.00"), cancelados.getReceitaTotal());
    }
}
