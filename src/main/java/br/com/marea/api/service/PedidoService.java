package br.com.marea.api.service;

import br.com.marea.api.config.PedidoProperties;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.EnderecoEntregaResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRastreioUpdateDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.EnderecoEntrega;
import br.com.marea.api.model.ItemPedido;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.notificacao.PedidoRastreioAtualizadoEvent;
import br.com.marea.api.notificacao.PedidoStatusAlteradoEvent;
import br.com.marea.api.repository.CupomRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.validator.CupomValidator;
import br.com.marea.api.util.validator.ItemPedidoValidator;
import br.com.marea.api.util.validator.PedidoValidator;
import br.com.marea.api.util.validator.Validator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class PedidoService extends BaseService<Pedido> {

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EnderecoRepository enderecoRepository;
    private final ProdutoVariacaoRepository produtoVariacaoRepository;
    private final CupomRepository cupomRepository;
    private final PedidoProperties pedidoProperties;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    public PedidoService(
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository,
            EnderecoRepository enderecoRepository,
            ProdutoVariacaoRepository produtoVariacaoRepository,
            CupomRepository cupomRepository,
            PedidoProperties pedidoProperties,
            Clock clock,
            ApplicationEventPublisher eventPublisher
    ) {
        super(pedidoRepository);

        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.enderecoRepository = enderecoRepository;
        this.produtoVariacaoRepository = produtoVariacaoRepository;
        this.cupomRepository = cupomRepository;
        this.pedidoProperties = pedidoProperties;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    // CADASTRO

    // CADASTRAR PEDIDO
    public PedidoResponseDTO cadastrar(Long usuarioId, PedidoRequestDTO dto) {
        return cadastrar(usuarioId, dto, null);
    }

    // CADASTRAR PEDIDO COM CHAVE DE IDEMPOTÊNCIA
    public PedidoResponseDTO cadastrar(
            Long usuarioId, PedidoRequestDTO dto, String idempotencyKey) {

        Validator.validarId(usuarioId);
        Validator.validarEntidade(dto, "DTO");

        String chave = normalizarIdempotencyKey(idempotencyKey);

        if (chave != null) {
            Optional<Pedido> existente = pedidoRepository
                    .findByUsuarioIdAndIdempotencyKey(usuarioId, chave);

            if (existente.isPresent()) {
                return converterParaResponseDTO(existente.get());
            }
        }

        PedidoValidator.validarItens(dto.getItens());
        PedidoValidator.validarFrete(dto.getFrete());

        Usuario usuario = buscarUsuario(usuarioId);

        PedidoValidator.validarUsuario(usuario);

        Endereco endereco = buscarEndereco(dto.getEnderecoId());

        PedidoValidator.validarEndereco(endereco, usuario);

        Pedido pedido = new Pedido();

        pedido.setUsuario(usuario);
        pedido.setEndereco(endereco);
        pedido.setEnderecoEntrega(EnderecoEntrega.de(endereco));
        pedido.setStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedido.setIdempotencyKey(chave);

        BigDecimal frete = dto.getFrete() == null ? BigDecimal.ZERO : dto.getFrete();

        pedido.setFrete(frete);

        BigDecimal subtotal = adicionarItens(pedido, dto.getItens());

        int totalItens = dto.getItens().stream()
                .mapToInt(ItemPedidoRequestDTO::getQuantidade)
                .sum();

        PedidoValidator.validarPedidoMinimo(
                totalItens,
                subtotal,
                pedidoProperties.getMinimoItens(),
                pedidoProperties.getMinimoValor());

        BigDecimal desconto = aplicarCupom(
                pedido, normalizarCupomCodigo(dto.getCupomCodigo()), subtotal);

        pedido.setSubtotal(subtotal);
        pedido.setDesconto(desconto);
        pedido.setTotal(subtotal.add(frete).subtract(desconto));

        pedidoRepository.save(pedido);

        publicarNotificacao(pedido);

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

    // LISTAR DETALHADOS COM FILTROS E PAGINAÇÃO (ADMIN)
    @Transactional(readOnly = true)
    public Page<PedidoDetalhadoResponseDTO> listarDetalhados(
            StatusPedido status,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte,
            Pageable pageable) {

        return pedidoRepository.findAll(
                filtroPedidos(null, status, criadoDe, criadoAte,
                        atualizadoDe, atualizadoAte),
                pageable).map(this::converterParaDetalhado);
    }

    // LISTAR DETALHADOS DO USUÁRIO COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<PedidoDetalhadoResponseDTO> listarDetalhadosPorUsuario(
            Long usuarioId, StatusPedido status, Pageable pageable) {

        buscarUsuario(usuarioId);

        return pedidoRepository.findAll(
                filtroPedidos(usuarioId, status, null, null, null, null),
                pageable).map(this::converterParaDetalhado);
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

        Pedido pedido = buscarPedidoParaAtualizacao(id);

        StatusPedido statusAtual = pedido.getStatus();

        PedidoValidator.validarTransicaoStatus(statusAtual, dto.getStatus());

        if (dto.getStatus() == StatusPedido.CANCELADO) {
            restaurarEstoque(pedido);
            restaurarCupom(pedido);
        }

        pedido.setStatus(dto.getStatus());

        pedidoRepository.save(pedido);

        publicarNotificacao(pedido);

        return converterParaResponseDTO(pedido);
    }

    // REGISTRAR CÓDIGO DE RASTREIO

    public PedidoDetalhadoResponseDTO alterarRastreio(
            Long id, PedidoRastreioUpdateDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getCodigoRastreio(), "Código de rastreio");

        Pedido pedido = buscarPedidoParaAtualizacao(id);

        pedido.setCodigoRastreio(dto.getCodigoRastreio().trim());

        pedidoRepository.save(pedido);

        publicarNotificacaoRastreio(pedido);

        return converterParaDetalhado(pedido);
    }

    // EXPIRAÇÃO DE PEDIDOS AGUARDANDO PAGAMENTO (RF-03)

    // CANCELAR PEDIDOS EXPIRADOS E RESTAURAR O ESTOQUE
    public int cancelarExpirados() {

        Instant limite = Instant.now(clock)
                .minus(pedidoProperties.getExpiracaoHoras(), ChronoUnit.HOURS);

        List<Long> idsExpirados = pedidoRepository
                .findIdsByStatusAndCriadoEmBefore(
                        StatusPedido.AGUARDANDO_PAGAMENTO, limite);

        int cancelados = 0;

        for (Long pedidoId : idsExpirados) {

            Pedido pedido = pedidoRepository
                    .findByIdParaAtualizacao(pedidoId)
                    .orElse(null);

            // Outra instância/job pode ter cancelado o pedido enquanto
            // esperávamos o lock: relê o estado e não restaura duas vezes.
            if (pedido == null
                    || pedido.getStatus() != StatusPedido.AGUARDANDO_PAGAMENTO) {
                continue;
            }

            restaurarEstoque(pedido);
            restaurarCupom(pedido);
            pedido.setStatus(StatusPedido.CANCELADO);
            pedidoRepository.save(pedido);
            publicarNotificacao(pedido);
            cancelados++;
        }

        return cancelados;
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
                pedido.getDesconto(),
                pedido.getCupomCodigo(),
                pedido.getTotal()
        );
    }

    // CONVERTER PARA RESPONSE DETALHADO DTO
    private PedidoDetalhadoResponseDTO converterParaDetalhado(Pedido pedido) {

        EnderecoEntrega entrega = pedido.getEnderecoEntrega();

        // Pedidos antigos podem não ter snapshot; usa o endereço atual como
        // fallback para não quebrar a consulta do histórico.
        if (entrega == null) {
            entrega = EnderecoEntrega.de(pedido.getEndereco());
        }

        return new PedidoDetalhadoResponseDTO(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getUsuario().getNome(),
                pedido.getEndereco().getId(),
                converterParaEnderecoEntrega(entrega),
                pedido.getStatus(),
                pedido.getCodigoRastreio(),
                pedido.getSubtotal(),
                pedido.getFrete(),
                pedido.getDesconto(),
                pedido.getCupomCodigo(),
                pedido.getTotal(),
                pedido.getItens().stream()
                        .map(this::converterParaItemResponseDTO)
                        .toList(),
                pedido.getCriadoEm(),
                pedido.getAtualizadoEm()
        );
    }

    // CONVERTER SNAPSHOT DE ENTREGA PARA RESPONSE DTO
    private EnderecoEntregaResponseDTO converterParaEnderecoEntrega(
            EnderecoEntrega entrega) {

        if (entrega == null) {
            return null;
        }

        return new EnderecoEntregaResponseDTO(
                entrega.getDestinatario(),
                entrega.getCep(),
                entrega.getLogradouro(),
                entrega.getNumero(),
                entrega.getComplemento(),
                entrega.getBairro(),
                entrega.getCidade(),
                entrega.getUf());
    }

    // CONVERTER ITEM PARA RESPONSE DTO
    private ItemPedidoResponseDTO converterParaItemResponseDTO(ItemPedido item) {

        ProdutoVariacao variacao = item.getVariacao();

        return new ItemPedidoResponseDTO(
                item.getId(),
                variacao.getProduto().getId(),
                variacao.getProduto().getNome(),
                variacao.getId(),
                variacao.getSku(),
                variacao.getCor(),
                variacao.getTamanho(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal()
        );
    }

    // MÉTODOS AUXILIARES

    // MONTAR FILTRO DE PEDIDOS
    private Specification<Pedido> filtroPedidos(
            Long usuarioId,
            StatusPedido status,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (usuarioId != null) {
                predicates.add(cb.equal(
                        root.get("usuario").get("id"), usuarioId));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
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
    }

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

    // BUSCAR VARIAÇÃO COM LOCK PESSIMISTA
    private ProdutoVariacao buscarVariacaoParaAtualizacao(Long variacaoId) {

        Validator.validarId(variacaoId);

        return produtoVariacaoRepository.findByIdParaAtualizacao(variacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Variação não encontrada com o ID: " + variacaoId));
    }

    // BUSCAR PEDIDO COM LOCK PESSIMISTA
    private Pedido buscarPedidoParaAtualizacao(Long pedidoId) {

        Validator.validarId(pedidoId);

        return pedidoRepository.findByIdParaAtualizacao(pedidoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pedido não encontrado com o ID: " + pedidoId));
    }

    // NORMALIZAR CHAVE DE IDEMPOTÊNCIA
    private String normalizarIdempotencyKey(String idempotencyKey) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }

        String chave = idempotencyKey.trim();

        if (chave.length() > 80) {
            throw new IllegalArgumentException(
                    "O cabeçalho Idempotency-Key deve ter no máximo 80 caracteres");
        }

        return chave;
    }

    // NORMALIZAR CÓDIGO DO CUPOM
    private String normalizarCupomCodigo(String cupomCodigo) {

        if (cupomCodigo == null || cupomCodigo.isBlank()) {
            return null;
        }

        String codigo = cupomCodigo.trim().toUpperCase(Locale.ROOT);

        if (codigo.length() > 40) {
            throw new IllegalArgumentException(
                    "O código do cupom deve ter no máximo 40 caracteres");
        }

        return codigo;
    }

    // APLICAR CUPOM AO PEDIDO
    private BigDecimal aplicarCupom(
            Pedido pedido, String cupomCodigo, BigDecimal subtotal) {

        if (cupomCodigo == null) {
            return BigDecimal.ZERO.setScale(2);
        }

        Cupom cupom = cupomRepository.findByCodigoParaAtualizacao(cupomCodigo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cupom inválido ou não encontrado"));

        CupomValidator.validarUso(cupom, Instant.now(clock));

        BigDecimal desconto = CupomValidator.calcularDesconto(cupom, subtotal);

        // O uso é reservado já na criação do pedido; cancelamentos e a
        // expiração automática devolvem o uso.
        cupom.setQuantidadeUsada(cupom.getQuantidadeUsada() + 1);
        cupomRepository.save(cupom);

        pedido.setCupom(cupom);
        pedido.setCupomCodigo(cupom.getCodigo());

        return desconto;
    }

    // BUSCAR PEDIDO DO USUÁRIO
    private Pedido buscarPedidoDoUsuario(Long usuarioId, Long pedidoId) {

        Validator.validarId(usuarioId);

        Pedido pedido = buscarPorId(pedidoId, "Pedido");

        if (pedido.getUsuario() == null || pedido.getUsuario().getId() == null
                || !pedido.getUsuario().getId().equals(usuarioId)) {

            // Não revela a existência do pedido de outro usuário.
            throw new RecursoNaoEncontradoException(
                    "Pedido não encontrado com o ID: " + pedidoId);
        }

        return pedido;
    }

    // ADICIONAR ITENS AO PEDIDO
    private BigDecimal adicionarItens(Pedido pedido, List<ItemPedidoRequestDTO> itensDTO) {

        Set<Long> variacoesIds = new HashSet<>();

        for (ItemPedidoRequestDTO itemDTO : itensDTO) {
            ItemPedidoValidator.validarProdutoDuplicado(
                    variacoesIds, itemDTO.getVariacaoId());
            ItemPedidoValidator.validarQuantidade(itemDTO.getQuantidade());
        }

        // Adquire os locks em ordem crescente de ID para evitar deadlock
        // entre pedidos concorrentes com os mesmos itens.
        Map<Long, ProdutoVariacao> variacoes = new HashMap<>();

        itensDTO.stream()
                .map(ItemPedidoRequestDTO::getVariacaoId)
                .sorted()
                .distinct()
                .forEach(id -> variacoes.put(
                        id, buscarVariacaoParaAtualizacao(id)));

        BigDecimal subtotal = BigDecimal.ZERO;

        for (ItemPedidoRequestDTO itemDTO : itensDTO) {

            ProdutoVariacao variacao = variacoes.get(itemDTO.getVariacaoId());

            ItemPedidoValidator.validarVariacao(variacao);
            ItemPedidoValidator.validarEstoque(variacao, itemDTO.getQuantidade());

            ItemPedido item = new ItemPedido();

            item.setPedido(pedido);
            item.setVariacao(variacao);
            item.setQuantidade(itemDTO.getQuantidade());
            item.setPrecoUnitario(variacao.getProduto().getPreco());
            item.setCustoUnitario(variacao.getProduto().getPrecoCusto() == null
                    ? BigDecimal.ZERO
                    : variacao.getProduto().getPrecoCusto());

            pedido.getItens().add(item);

            subtotal = subtotal.add(item.getSubtotal());

            variacao.setEstoque(variacao.getEstoque() - itemDTO.getQuantidade());

            produtoVariacaoRepository.save(variacao);
        }

        return subtotal;
    }

    // PUBLICAR NOTIFICAÇÃO DE STATUS (RF-07)
    private void publicarNotificacao(Pedido pedido) {

        if (pedido.getUsuario() == null || pedido.getUsuario().getEmail() == null) {
            return;
        }

        eventPublisher.publishEvent(new PedidoStatusAlteradoEvent(
                pedido.getId(),
                pedido.getUsuario().getEmail(),
                pedido.getUsuario().getNome(),
                pedido.getStatus()));
    }

    // PUBLICAR NOTIFICAÇÃO DE RASTREIO (RF-07)
    private void publicarNotificacaoRastreio(Pedido pedido) {

        if (pedido.getUsuario() == null
                || pedido.getUsuario().getEmail() == null
                || pedido.getCodigoRastreio() == null) {
            return;
        }

        eventPublisher.publishEvent(new PedidoRastreioAtualizadoEvent(
                pedido.getId(),
                pedido.getUsuario().getEmail(),
                pedido.getUsuario().getNome(),
                pedido.getCodigoRastreio()));
    }

    // DEVOLVER O USO DO CUPOM AO CANCELAR O PEDIDO
    private void restaurarCupom(Pedido pedido) {

        Cupom cupom = pedido.getCupom();

        if (cupom == null || cupom.getCodigo() == null) {
            return;
        }

        Cupom cupomAtual = cupomRepository
                .findByCodigoParaAtualizacao(cupom.getCodigo())
                .orElse(cupom);

        if (cupomAtual.getQuantidadeUsada() > 0) {
            cupomAtual.setQuantidadeUsada(cupomAtual.getQuantidadeUsada() - 1);
            cupomRepository.save(cupomAtual);
        }
    }

    // RESTAURAR ESTOQUE DE PEDIDO CANCELADO
    private void restaurarEstoque(Pedido pedido) {

        // Também adquire os locks em ordem crescente para não competir
        // com novas compras nem criar deadlocks.
        List<Long> variacoesIds = pedido.getItens().stream()
                .map(item -> item.getVariacao().getId())
                .distinct()
                .sorted()
                .toList();

        Map<Long, ProdutoVariacao> variacoes = new HashMap<>();

        for (Long variacaoId : variacoesIds) {
            variacoes.put(
                    variacaoId,
                    buscarVariacaoParaAtualizacao(variacaoId));
        }

        for (ItemPedido item : pedido.getItens()) {

            ProdutoVariacao variacao = variacoes.get(item.getVariacao().getId());

            variacao.setEstoque(variacao.getEstoque() + item.getQuantidade());

            produtoVariacaoRepository.save(variacao);
        }
    }
}
