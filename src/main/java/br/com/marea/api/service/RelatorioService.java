package br.com.marea.api.service;

import br.com.marea.api.dto.relatorioDTOS.CadastroPorDiaDTO;
import br.com.marea.api.dto.relatorioDTOS.ClienteCadastradoDTO;
import br.com.marea.api.dto.relatorioDTOS.LucroPorDiaDTO;
import br.com.marea.api.dto.relatorioDTOS.LucroPorProdutoDTO;
import br.com.marea.api.dto.relatorioDTOS.ProdutoMaisVendidoDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioClientesResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioLucrosResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioVendasResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.ResumoStatusDTO;
import br.com.marea.api.dto.relatorioDTOS.VendaPorDiaDTO;
import br.com.marea.api.model.ItemPedido;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.enuns.TipoPerfil;
import br.com.marea.api.util.validator.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
@Transactional(readOnly = true)
public class RelatorioService {

    // Vendas confirmadas entram no relatório por padrão. Pedidos aguardando
    // pagamento e cancelados só aparecem quando o status é solicitado
    // explicitamente.
    private static final Set<StatusPedido> STATUS_VENDA = EnumSet.of(
            StatusPedido.PAGO,
            StatusPedido.EM_SEPARACAO,
            StatusPedido.ENVIADO,
            StatusPedido.ENTREGUE);

    private static final int LIMITE_PRODUTOS = 10;

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;

    public RelatorioService(
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // RELATÓRIO DE VENDAS

    public RelatorioVendasResponseDTO vendas(
            Instant inicio, Instant fim, StatusPedido status) {

        Validator.validarPeriodo(inicio, fim);

        List<Pedido> pedidos = buscarPedidos(inicio, fim, status);

        long totalPedidos = pedidos.size();
        long totalItens = 0;
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal frete = BigDecimal.ZERO;
        BigDecimal descontos = BigDecimal.ZERO;
        BigDecimal receitaTotal = BigDecimal.ZERO;

        Map<StatusPedido, Long> pedidosPorStatus = new EnumMap<>(StatusPedido.class);
        Map<StatusPedido, BigDecimal> receitaPorStatus = new EnumMap<>(StatusPedido.class);
        Map<LocalDate, Long> pedidosPorDia = new TreeMap<>();
        Map<LocalDate, BigDecimal> receitaPorDia = new TreeMap<>();
        Map<Long, ProdutoAcumulado> produtos = new HashMap<>();

        for (Pedido pedido : pedidos) {

            BigDecimal receitaPedido = nz(pedido.getTotal());
            LocalDate dia = data(pedido.getCriadoEm());

            subtotal = subtotal.add(nz(pedido.getSubtotal()));
            frete = frete.add(nz(pedido.getFrete()));
            descontos = descontos.add(nz(pedido.getDesconto()));
            receitaTotal = receitaTotal.add(receitaPedido);

            pedidosPorStatus.merge(pedido.getStatus(), 1L, Long::sum);
            receitaPorStatus.merge(pedido.getStatus(), receitaPedido, BigDecimal::add);
            pedidosPorDia.merge(dia, 1L, Long::sum);
            receitaPorDia.merge(dia, receitaPedido, BigDecimal::add);

            for (ItemPedido item : pedido.getItens()) {
                totalItens += item.getQuantidade();
                acumularProduto(produtos, item, item.getSubtotal());
            }
        }

        List<ResumoStatusDTO> resumoStatus = new ArrayList<>();

        for (StatusPedido statusPedido : pedidosPorStatus.keySet()) {
            resumoStatus.add(new ResumoStatusDTO(
                    statusPedido,
                    pedidosPorStatus.get(statusPedido),
                    arredondar(receitaPorStatus.get(statusPedido))));
        }

        List<VendaPorDiaDTO> resumoDia = new ArrayList<>();

        for (LocalDate dia : pedidosPorDia.keySet()) {
            resumoDia.add(new VendaPorDiaDTO(
                    dia,
                    pedidosPorDia.get(dia),
                    arredondar(receitaPorDia.get(dia))));
        }

        return new RelatorioVendasResponseDTO(
                inicio,
                fim,
                status,
                totalPedidos,
                totalItens,
                arredondar(subtotal),
                arredondar(frete),
                arredondar(descontos),
                arredondar(receitaTotal),
                calcularTicketMedio(receitaTotal, totalPedidos),
                resumoStatus,
                resumoDia,
                produtosMaisVendidos(produtos));
    }

    // RELATÓRIO DE CLIENTES

    public RelatorioClientesResponseDTO clientes(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        List<Usuario> clientes = usuarioRepository.findByTipoPerfil(TipoPerfil.CLIENTE);

        List<Usuario> novos = clientes.stream()
                .filter(cliente -> cliente.getCriadoEm() != null)
                .filter(cliente -> !cliente.getCriadoEm().isBefore(inicio)
                        && !cliente.getCriadoEm().isAfter(fim))
                .sorted(Comparator.comparing(Usuario::getCriadoEm).reversed())
                .toList();

        long ativos = clientes.stream().filter(Usuario::isAtivo).count();
        long inativos = clientes.size() - ativos;

        Map<LocalDate, Long> cadastrosPorDia = new TreeMap<>();

        for (Usuario cliente : novos) {
            cadastrosPorDia.merge(data(cliente.getCriadoEm()), 1L, Long::sum);
        }

        List<CadastroPorDiaDTO> porDia = cadastrosPorDia.entrySet().stream()
                .map(entrada -> new CadastroPorDiaDTO(
                        entrada.getKey(), entrada.getValue()))
                .toList();

        List<ClienteCadastradoDTO> cadastrados = novos.stream()
                .map(cliente -> new ClienteCadastradoDTO(
                        cliente.getId(),
                        cliente.getNome(),
                        cliente.getEmail(),
                        cliente.getTelefone(),
                        cliente.isAtivo(),
                        cliente.getCriadoEm()))
                .toList();

        return new RelatorioClientesResponseDTO(
                inicio,
                fim,
                novos.size(),
                clientes.size(),
                ativos,
                inativos,
                porDia,
                cadastrados);
    }

    // RELATÓRIO DE LUCROS

    public RelatorioLucrosResponseDTO lucros(
            Instant inicio, Instant fim, StatusPedido status) {

        Validator.validarPeriodo(inicio, fim);

        List<Pedido> pedidos = buscarPedidos(inicio, fim, status);

        long totalPedidos = pedidos.size();
        long totalItens = 0;
        BigDecimal receitaItens = BigDecimal.ZERO;
        BigDecimal custoItens = BigDecimal.ZERO;
        BigDecimal descontos = BigDecimal.ZERO;
        BigDecimal freteArrecadado = BigDecimal.ZERO;

        Map<Long, LucroProdutoAcumulado> produtos = new HashMap<>();
        Map<LocalDate, LucroDiaAcumulado> dias = new TreeMap<>();

        for (Pedido pedido : pedidos) {

            LocalDate dia = data(pedido.getCriadoEm());
            BigDecimal descontoPedido = nz(pedido.getDesconto());
            BigDecimal receitaPedido = BigDecimal.ZERO;
            BigDecimal custoPedido = BigDecimal.ZERO;

            freteArrecadado = freteArrecadado.add(nz(pedido.getFrete()));
            descontos = descontos.add(descontoPedido);

            for (ItemPedido item : pedido.getItens()) {

                BigDecimal receitaItem = item.getSubtotal();
                BigDecimal custoItem = nz(item.getCustoUnitario())
                        .multiply(BigDecimal.valueOf(item.getQuantidade()));

                totalItens += item.getQuantidade();
                receitaItens = receitaItens.add(receitaItem);
                custoItens = custoItens.add(custoItem);
                receitaPedido = receitaPedido.add(receitaItem);
                custoPedido = custoPedido.add(custoItem);

                acumularLucroProduto(produtos, item, receitaItem, custoItem);
            }

            LucroDiaAcumulado acumuladoDia = dias.computeIfAbsent(
                    dia, ignorado -> new LucroDiaAcumulado());

            acumuladoDia.receita = acumuladoDia.receita.add(receitaPedido);
            acumuladoDia.custo = acumuladoDia.custo.add(custoPedido);
            acumuladoDia.descontos = acumuladoDia.descontos.add(descontoPedido);
            acumuladoDia.lucro = acumuladoDia.lucro
                    .add(receitaPedido)
                    .subtract(custoPedido)
                    .subtract(descontoPedido);
        }

        BigDecimal lucroBruto = receitaItens
                .subtract(custoItens)
                .subtract(descontos);

        List<LucroPorProdutoDTO> porProduto = produtos.values().stream()
                .sorted(Comparator.comparing(
                        (LucroProdutoAcumulado acumulado) -> acumulado.lucro)
                        .reversed())
                .map(acumulado -> new LucroPorProdutoDTO(
                        acumulado.produtoId,
                        acumulado.produtoNome,
                        acumulado.variacaoId,
                        acumulado.sku,
                        acumulado.quantidade,
                        arredondar(acumulado.receita),
                        arredondar(acumulado.custo),
                        arredondar(acumulado.lucro)))
                .toList();

        List<LucroPorDiaDTO> porDia = dias.entrySet().stream()
                .map(entrada -> new LucroPorDiaDTO(
                        entrada.getKey(),
                        arredondar(entrada.getValue().receita),
                        arredondar(entrada.getValue().custo),
                        arredondar(entrada.getValue().descontos),
                        arredondar(entrada.getValue().lucro)))
                .toList();

        return new RelatorioLucrosResponseDTO(
                inicio,
                fim,
                status,
                totalPedidos,
                totalItens,
                arredondar(receitaItens),
                arredondar(custoItens),
                arredondar(descontos),
                arredondar(freteArrecadado),
                arredondar(lucroBruto),
                calcularMargem(lucroBruto, receitaItens),
                porProduto,
                porDia);
    }

    // MÉTODOS AUXILIARES

    // BUSCAR PEDIDOS DO PERÍODO, APLICANDO O FILTRO DE STATUS
    private List<Pedido> buscarPedidos(
            Instant inicio, Instant fim, StatusPedido status) {

        List<Pedido> pedidos = pedidoRepository.findComItensPorPeriodo(inicio, fim);

        if (status != null) {
            return pedidos.stream()
                    .filter(pedido -> pedido.getStatus() == status)
                    .toList();
        }

        return pedidos.stream()
                .filter(pedido -> STATUS_VENDA.contains(pedido.getStatus()))
                .toList();
    }

    // ACUMULAR VENDAS POR VARIAÇÃO DE PRODUTO
    private void acumularProduto(
            Map<Long, ProdutoAcumulado> produtos,
            ItemPedido item,
            BigDecimal receita) {

        ProdutoVariacao variacao = item.getVariacao();

        if (variacao == null) {
            return;
        }

        Long chave = variacao.getId();

        ProdutoAcumulado acumulado = produtos.computeIfAbsent(
                chave, ignorado -> new ProdutoAcumulado(
                        variacao.getProduto().getId(),
                        variacao.getProduto().getNome(),
                        variacao.getId(),
                        variacao.getSku()));

        acumulado.quantidade += item.getQuantidade();
        acumulado.receita = acumulado.receita.add(nz(receita));
    }

    // ACUMULAR LUCRO POR VARIAÇÃO DE PRODUTO
    private void acumularLucroProduto(
            Map<Long, LucroProdutoAcumulado> produtos,
            ItemPedido item,
            BigDecimal receita,
            BigDecimal custo) {

        ProdutoVariacao variacao = item.getVariacao();

        if (variacao == null) {
            return;
        }

        Long chave = variacao.getId();

        LucroProdutoAcumulado acumulado = produtos.computeIfAbsent(
                chave, ignorado -> new LucroProdutoAcumulado(
                        variacao.getProduto().getId(),
                        variacao.getProduto().getNome(),
                        variacao.getId(),
                        variacao.getSku()));

        acumulado.quantidade += item.getQuantidade();
        acumulado.receita = acumulado.receita.add(nz(receita));
        acumulado.custo = acumulado.custo.add(nz(custo));
        acumulado.lucro = acumulado.lucro.add(nz(receita)).subtract(nz(custo));
    }

    // LIMITAR A LISTA DE PRODUTOS MAIS VENDIDOS
    private List<ProdutoMaisVendidoDTO> produtosMaisVendidos(
            Map<Long, ProdutoAcumulado> produtos) {

        return produtos.values().stream()
                .sorted(Comparator.comparing(
                        (ProdutoAcumulado acumulado) -> acumulado.receita)
                        .reversed()
                        .thenComparing(
                                acumulado -> acumulado.quantidade,
                                Comparator.reverseOrder()))
                .limit(LIMITE_PRODUTOS)
                .map(acumulado -> new ProdutoMaisVendidoDTO(
                        acumulado.produtoId,
                        acumulado.produtoNome,
                        acumulado.variacaoId,
                        acumulado.sku,
                        acumulado.quantidade,
                        arredondar(acumulado.receita)))
                .toList();
    }

    private LocalDate data(Instant instante) {

        if (instante == null) {
            return LocalDate.ofInstant(Instant.EPOCH, ZoneOffset.UTC);
        }

        return LocalDate.ofInstant(instante, ZoneOffset.UTC);
    }

    private BigDecimal calcularTicketMedio(BigDecimal receita, long pedidos) {

        if (pedidos == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return receita.divide(
                BigDecimal.valueOf(pedidos), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularMargem(BigDecimal lucro, BigDecimal receita) {

        if (receita.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return lucro.multiply(BigDecimal.valueOf(100))
                .divide(receita, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private BigDecimal arredondar(BigDecimal valor) {
        return nz(valor).setScale(2, RoundingMode.HALF_UP);
    }

    // ACUMULADORES INTERNOS

    private static final class ProdutoAcumulado {

        private final Long produtoId;
        private final String produtoNome;
        private final Long variacaoId;
        private final String sku;
        private long quantidade;
        private BigDecimal receita = BigDecimal.ZERO;

        private ProdutoAcumulado(
                Long produtoId, String produtoNome, Long variacaoId, String sku) {
            this.produtoId = produtoId;
            this.produtoNome = produtoNome;
            this.variacaoId = variacaoId;
            this.sku = sku;
        }
    }

    private static final class LucroProdutoAcumulado {

        private final Long produtoId;
        private final String produtoNome;
        private final Long variacaoId;
        private final String sku;
        private long quantidade;
        private BigDecimal receita = BigDecimal.ZERO;
        private BigDecimal custo = BigDecimal.ZERO;
        private BigDecimal lucro = BigDecimal.ZERO;

        private LucroProdutoAcumulado(
                Long produtoId, String produtoNome, Long variacaoId, String sku) {
            this.produtoId = produtoId;
            this.produtoNome = produtoNome;
            this.variacaoId = variacaoId;
            this.sku = sku;
        }
    }

    private static final class LucroDiaAcumulado {

        private BigDecimal receita = BigDecimal.ZERO;
        private BigDecimal custo = BigDecimal.ZERO;
        private BigDecimal descontos = BigDecimal.ZERO;
        private BigDecimal lucro = BigDecimal.ZERO;
    }
}
