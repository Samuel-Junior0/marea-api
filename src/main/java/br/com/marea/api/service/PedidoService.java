package br.com.marea.api.service;

import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.ItemPedido;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.validator.ItemPedidoValidator;
import br.com.marea.api.util.validator.PedidoValidator;
import br.com.marea.api.util.validator.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class PedidoService extends BaseService<Pedido> {

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EnderecoRepository enderecoRepository;
    private final ProdutoRepository produtoRepository;

    public PedidoService(
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository,
            EnderecoRepository enderecoRepository,
            ProdutoRepository produtoRepository
    ) {
        super(pedidoRepository);

        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.enderecoRepository = enderecoRepository;
        this.produtoRepository = produtoRepository;
    }

    // CADASTRO

    // CADASTRAR PEDIDO
    public PedidoResponseDTO cadastrar(Long usuarioId, PedidoRequestDTO dto) {

        Validator.validarId(usuarioId);
        Validator.validarEntidade(dto, "DTO");

        PedidoValidator.validarItens(dto.getItens());
        PedidoValidator.validarFrete(dto.getFrete());

        Usuario usuario = buscarUsuario(usuarioId);

        PedidoValidator.validarUsuario(usuario);

        Endereco endereco = buscarEndereco(dto.getEnderecoId());

        PedidoValidator.validarEndereco(endereco, usuario);

        Pedido pedido = new Pedido();

        pedido.setUsuario(usuario);
        pedido.setEndereco(endereco);
        pedido.setStatus(StatusPedido.AGUARDANDO_PAGAMENTO);

        BigDecimal frete = dto.getFrete() == null ? BigDecimal.ZERO : dto.getFrete();

        pedido.setFrete(frete);

        BigDecimal subtotal = adicionarItens(pedido, dto.getItens());

        pedido.setSubtotal(subtotal);
        pedido.setTotal(subtotal.add(frete));

        pedidoRepository.save(pedido);

        return converterParaResponseDTO(pedido);
    }

    // BUSCAS SIMPLES

    // BUSCAR POR USUÁRIO E ID
    @Transactional(readOnly = true)
    public PedidoResponseDTO buscarPorUsuarioEId(Long usuarioId, Long pedidoId) {
        return converterParaResponseDTO(buscarPedidoDoUsuario(usuarioId, pedidoId));
    }

    // BUSCAR POR USUÁRIO
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> buscarPorUsuario(Long usuarioId) {

        buscarUsuario(usuarioId);

        return pedidoRepository.findByUsuarioId(usuarioId)
                .stream().map(this::converterParaResponseDTO).toList();
    }

    // FILTROS SIMPLES

    // FILTRAR POR STATUS
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> filtrarPorStatus(StatusPedido status) {

        PedidoValidator.validarStatus(status);

        return pedidoRepository.findByStatus(status)
                .stream().map(this::converterParaResponseDTO).toList();
    }

    // FILTRAR POR USUÁRIO E STATUS
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> filtrarPorUsuarioEStatus(Long usuarioId, StatusPedido status) {

        buscarUsuario(usuarioId);
        PedidoValidator.validarStatus(status);

        return pedidoRepository.findByUsuarioIdAndStatus(usuarioId, status)
                .stream().map(this::converterParaResponseDTO).toList();
    }

    // BUSCAS DETALHADAS

    // BUSCAR DETALHADO POR ID
    @Transactional(readOnly = true)
    public PedidoDetalhadoResponseDTO buscarDetalhadoPorId(Long id) {

        Pedido pedido = buscarPorId(id, "Pedido");

        return converterParaDetalhado(pedido);
    }

    // BUSCAR DETALHADO POR USUÁRIO E ID
    @Transactional(readOnly = true)
    public PedidoDetalhadoResponseDTO buscarDetalhadoPorUsuarioEId(Long usuarioId, Long pedidoId) {
        return converterParaDetalhado(buscarPedidoDoUsuario(usuarioId, pedidoId));
    }

    // LISTAR TODOS DETALHADAMENTE
    @Transactional(readOnly = true)
    public List<PedidoDetalhadoResponseDTO> listarTodosDetalhados() {

        return pedidoRepository.findAll()
                .stream().map(this::converterParaDetalhado).toList();
    }

    // FILTRAR DETALHADOS POR USUÁRIO
    @Transactional(readOnly = true)
    public List<PedidoDetalhadoResponseDTO> filtrarDetalhadosPorUsuario(Long usuarioId) {

        buscarUsuario(usuarioId);

        return pedidoRepository.findByUsuarioId(usuarioId)
                .stream().map(this::converterParaDetalhado).toList();
    }

    // FILTRAR DETALHADOS POR STATUS
    @Transactional(readOnly = true)
    public List<PedidoDetalhadoResponseDTO> filtrarDetalhadosPorStatus(StatusPedido status) {

        PedidoValidator.validarStatus(status);

        return pedidoRepository.findByStatus(status)
                .stream().map(this::converterParaDetalhado).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE CRIAÇÃO
    @Transactional(readOnly = true)
    public List<PedidoDetalhadoResponseDTO> filtrarDetalhadosPorCriacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return pedidoRepository.findByCriadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhado).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE ATUALIZAÇÃO
    @Transactional(readOnly = true)
    public List<PedidoDetalhadoResponseDTO> filtrarDetalhadosPorAtualizacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return pedidoRepository.findByAtualizadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhado).toList();
    }

    // ATUALIZAÇÃO DE STATUS

    // ALTERAR STATUS DO PEDIDO
    public PedidoResponseDTO alterarStatus(Long id, PedidoStatusUpdateDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        PedidoValidator.validarStatus(dto.getStatus());

        Pedido pedido = buscarPorId(id, "Pedido");

        StatusPedido statusAtual = pedido.getStatus();

        PedidoValidator.validarTransicaoStatus(statusAtual, dto.getStatus());

        if (dto.getStatus() == StatusPedido.CANCELADO) {
            restaurarEstoque(pedido);
        }

        pedido.setStatus(dto.getStatus());

        pedidoRepository.save(pedido);

        return converterParaResponseDTO(pedido);
    }

    // EXCLUSÃO

    // EXCLUIR PEDIDO CANCELADO
    public void excluir(Long id) {

        Pedido pedido = buscarPorId(id, "Pedido");

        PedidoValidator.validarPedidoExcluivel(pedido);

        pedidoRepository.delete(pedido);
    }

    // CONVERSORES

    // CONVERTER PARA RESPONSE DTO
    private PedidoResponseDTO converterParaResponseDTO(Pedido pedido) {

        return new PedidoResponseDTO(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getEndereco().getId(),
                pedido.getStatus(),
                pedido.getSubtotal(),
                pedido.getFrete(),
                pedido.getTotal()
        );
    }

    // CONVERTER PARA RESPONSE DETALHADO DTO
    private PedidoDetalhadoResponseDTO converterParaDetalhado(Pedido pedido) {

        return new PedidoDetalhadoResponseDTO(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getUsuario().getNome(),
                pedido.getEndereco().getId(),
                pedido.getStatus(),
                pedido.getSubtotal(),
                pedido.getFrete(),
                pedido.getTotal(),
                pedido.getItens().stream()
                        .map(this::converterParaItemResponseDTO)
                        .toList(),
                pedido.getCriadoEm(),
                pedido.getAtualizadoEm()
        );
    }

    // CONVERTER ITEM PARA RESPONSE DTO
    private ItemPedidoResponseDTO converterParaItemResponseDTO(ItemPedido item) {

        return new ItemPedidoResponseDTO(
                item.getId(),
                item.getProduto().getId(),
                item.getProduto().getNome(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal()
        );
    }

    // MÉTODOS AUXILIARES

    // BUSCAR USUÁRIO
    private Usuario buscarUsuario(Long usuarioId) {

        Validator.validarId(usuarioId);

        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Usuário não encontrado com o ID: " + usuarioId));
    }

    // BUSCAR ENDEREÇO
    private Endereco buscarEndereco(Long enderecoId) {

        Validator.validarId(enderecoId);

        return enderecoRepository.findById(enderecoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Endereço não encontrado com o ID: " + enderecoId));
    }

    // BUSCAR PRODUTO
    private Produto buscarProduto(Long produtoId) {

        Validator.validarId(produtoId);

        return produtoRepository.findById(produtoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Produto não encontrado com o ID: " + produtoId));
    }

    // BUSCAR PEDIDO DO USUÁRIO
    private Pedido buscarPedidoDoUsuario(Long usuarioId, Long pedidoId) {

        Validator.validarId(usuarioId);

        Pedido pedido = buscarPorId(pedidoId, "Pedido");

        if (pedido.getUsuario() == null || pedido.getUsuario().getId() == null
                || !pedido.getUsuario().getId().equals(usuarioId)) {

            throw new IllegalArgumentException(
                    "Este pedido não pertence ao usuário informado");
        }

        return pedido;
    }

    // ADICIONAR ITENS AO PEDIDO
    private BigDecimal adicionarItens(Pedido pedido, List<ItemPedidoRequestDTO> itensDTO) {

        BigDecimal subtotal = BigDecimal.ZERO;
        Set<Long> produtosIds = new HashSet<>();

        for (ItemPedidoRequestDTO itemDTO : itensDTO) {

            ItemPedidoValidator.validarProdutoDuplicado(produtosIds, itemDTO.getProdutoId());
            ItemPedidoValidator.validarQuantidade(itemDTO.getQuantidade());

            Produto produto = buscarProduto(itemDTO.getProdutoId());

            ItemPedidoValidator.validarProduto(produto);
            ItemPedidoValidator.validarEstoque(produto, itemDTO.getQuantidade());

            ItemPedido item = new ItemPedido();

            item.setPedido(pedido);
            item.setProduto(produto);
            item.setQuantidade(itemDTO.getQuantidade());
            item.setPrecoUnitario(produto.getPreco());

            pedido.getItens().add(item);

            subtotal = subtotal.add(item.getSubtotal());

            produto.setEstoque(produto.getEstoque() - itemDTO.getQuantidade());

            produtoRepository.save(produto);
        }

        return subtotal;
    }

    // RESTAURAR ESTOQUE DE PEDIDO CANCELADO
    private void restaurarEstoque(Pedido pedido) {

        for (ItemPedido item : pedido.getItens()) {

            Produto produto = item.getProduto();

            produto.setEstoque(produto.getEstoque() + item.getQuantidade());

            produtoRepository.save(produto);
        }
    }
}
