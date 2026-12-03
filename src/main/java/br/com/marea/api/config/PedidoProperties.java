package br.com.marea.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "app.pedido")
public class PedidoProperties {

    private int minimoItens = 6;
    private BigDecimal minimoValor = new BigDecimal("300.00");
    private long expiracaoHoras = 24;
    private long expiracaoIntervaloMs = 900000;

    public int getMinimoItens() {
        return minimoItens;
    }

    public void setMinimoItens(int minimoItens) {
        this.minimoItens = minimoItens;
    }

    public BigDecimal getMinimoValor() {
        return minimoValor;
    }

    public void setMinimoValor(BigDecimal minimoValor) {
        this.minimoValor = minimoValor;
    }

    public long getExpiracaoHoras() {
        return expiracaoHoras;
    }

    public void setExpiracaoHoras(long expiracaoHoras) {
        this.expiracaoHoras = expiracaoHoras;
    }

    public long getExpiracaoIntervaloMs() {
        return expiracaoIntervaloMs;
    }

    public void setExpiracaoIntervaloMs(long expiracaoIntervaloMs) {
        this.expiracaoIntervaloMs = expiracaoIntervaloMs;
    }
}
