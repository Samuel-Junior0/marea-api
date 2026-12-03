package br.com.marea.api.pedidoTests;

import br.com.marea.api.util.validator.PedidoValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PedidoMinimoValidatorTest {

    private static final int MINIMO_ITENS = 6;
    private static final BigDecimal MINIMO_VALOR = new BigDecimal("300.00");

    @Test
    void deveRecusarPedidoAbaixoDosDoisMinimos() {
        assertThrows(IllegalArgumentException.class,
                () -> PedidoValidator.validarPedidoMinimo(
                        5, new BigDecimal("299.99"),
                        MINIMO_ITENS, MINIMO_VALOR));
    }

    @Test
    void deveAceitarPedidoComQuantidadeMinima() {
        assertDoesNotThrow(() -> PedidoValidator.validarPedidoMinimo(
                6, new BigDecimal("10.00"),
                MINIMO_ITENS, MINIMO_VALOR));
    }

    @Test
    void deveAceitarPedidoComValorMinimo() {
        assertDoesNotThrow(() -> PedidoValidator.validarPedidoMinimo(
                1, new BigDecimal("300.00"),
                MINIMO_ITENS, MINIMO_VALOR));
    }

    @Test
    void deveAceitarPedidoNoLimiteDosDoisCriterios() {
        assertDoesNotThrow(() -> PedidoValidator.validarPedidoMinimo(
                6, new BigDecimal("300.00"),
                MINIMO_ITENS, MINIMO_VALOR));
    }
}
