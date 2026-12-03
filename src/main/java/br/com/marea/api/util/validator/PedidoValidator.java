package br.com.marea.api.util.validator;

import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.util.enuns.StatusPedido;

import java.math.BigDecimal;
import java.util.List;

public class PedidoValidator {

    // VALIDAR USUÁRIO DO PEDIDO
    public static void validarUsuario(Usuario usuario) {

        Validator.validarEntidade(usuario, "Usuário");

        if (!usuario.isAtivo()) {
            throw new IllegalArgumentException(
                    "Não é possível criar pedido para um usuário inativo");
        }
    }

    // VALIDAR ENDEREÇO DO PEDIDO
    public static void validarEndereco(Endereco endereco, Usuario usuario) {

        Validator.validarEntidade(endereco, "Endereço");
        Validator.validarEntidade(usuario, "Usuário");

        EnderecoValidator.validarVinculo(endereco, usuario.getId());

        if (!endereco.isAtivo()) {
            throw new IllegalArgumentException(
                    "Não é possível usar um endereço inativo em um pedido");
        }
    }

    // VALIDAR ITENS DO PEDIDO
    public static void validarItens(List<ItemPedidoRequestDTO> itens) {

        Validator.validarEntidade(itens, "Itens do pedido");

        if (itens.isEmpty()) {
            throw new IllegalArgumentException("O pedido deve conter ao menos um item");
        }

        for (ItemPedidoRequestDTO item : itens) {
            Validator.validarEntidade(item, "Item do pedido");
            Validator.validarId(item.getVariacaoId());
            ItemPedidoValidator.validarQuantidade(item.getQuantidade());
        }
    }

    // VALIDAR PEDIDO MÍNIMO
    public static void validarPedidoMinimo(
            int totalItens,
            BigDecimal subtotal,
            int minimoItens,
            BigDecimal minimoValor) {

        Validator.validarEntidade(subtotal, "Subtotal do pedido");

        boolean quantidadeSuficiente = minimoItens <= 0 || totalItens >= minimoItens;

        boolean valorSuficiente = minimoValor == null
                || minimoValor.signum() <= 0
                || subtotal.compareTo(minimoValor) >= 0;

        if (!quantidadeSuficiente && !valorSuficiente) {
            throw new IllegalArgumentException(
                    "O pedido mínimo é de " + minimoItens + " peças ou R$ "
                            + minimoValor.toPlainString()
                            + ". Itens: " + totalItens
                            + ", subtotal: R$ " + subtotal.toPlainString());
        }
    }

    // VALIDAR FRETE
    public static void validarFrete(BigDecimal frete) {

        if (frete != null && frete.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O frete não pode ser negativo");
        }
    }

    // VALIDAR STATUS
    public static void validarStatus(StatusPedido status) {
        Validator.validarEntidade(status, "Status do pedido");
    }

    // VALIDAR TRANSIÇÃO DE STATUS
    public static void validarTransicaoStatus(StatusPedido statusAtual, StatusPedido novoStatus) {

        validarStatus(statusAtual);
        validarStatus(novoStatus);

        if (statusAtual == novoStatus) {
            throw new IllegalArgumentException("O pedido já está com o status: " + statusAtual);
        }

        boolean permitida = switch (statusAtual) {
            case AGUARDANDO_PAGAMENTO -> novoStatus == StatusPedido.PAGO
                    || novoStatus == StatusPedido.CANCELADO;
            case PAGO -> novoStatus == StatusPedido.EM_SEPARACAO
                    || novoStatus == StatusPedido.CANCELADO;
            case EM_SEPARACAO -> novoStatus == StatusPedido.ENVIADO
                    || novoStatus == StatusPedido.CANCELADO;
            case ENVIADO -> novoStatus == StatusPedido.ENTREGUE;
            case ENTREGUE, CANCELADO -> false;
        };

        if (!permitida) {
            throw new IllegalArgumentException(
                    "Não é permitido alterar o status de " + statusAtual + " para " + novoStatus);
        }
    }

    // VALIDAR EXCLUSÃO DO PEDIDO
    public static void validarPedidoExcluivel(Pedido pedido) {

        Validator.validarEntidade(pedido, "Pedido");

        if (pedido.getStatus() != StatusPedido.CANCELADO) {
            throw new IllegalArgumentException(
                    "Apenas pedidos cancelados podem ser excluídos; cancele o pedido antes");
        }
    }
}
