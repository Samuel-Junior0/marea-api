package br.com.marea.api.util.validator;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.util.enuns.TipoDescontoCupom;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

public class CupomValidator {

    private static final BigDecimal CEM = new BigDecimal("100.00");

    // VALIDAR CADASTRO
    public static void validarCadastro(CupomRequestDTO dto, Instant agora) {
        validarDados(dto, agora);
    }

    // VALIDAR ATUALIZAÇÃO
    public static void validarAtualizacao(
            CupomRequestDTO dto, Cupom cupom, Instant agora) {

        Validator.validarEntidade(cupom, "Cupom");

        validarDados(dto, agora);

        if (dto.getQuantidadeMaxima() != null
                && dto.getQuantidadeMaxima() < cupom.getQuantidadeUsada()) {
            throw new IllegalArgumentException(
                    "A quantidade máxima não pode ser menor que os usos já registrados ("
                            + cupom.getQuantidadeUsada() + ")");
        }
    }

    // VALIDAR REGRAS GERAIS DO CUPOM
    private static void validarDados(CupomRequestDTO dto, Instant agora) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getCodigo(), "Código do cupom");
        Validator.validarEntidade(dto.getTipoDesconto(), "Tipo de desconto");
        Validator.validarEntidade(dto.getValor(), "Valor do desconto");
        Validator.validarEntidade(dto.getFimEm(), "Fim da vigência");

        if (dto.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "O valor do desconto deve ser maior que zero");
        }

        if (dto.getTipoDesconto() == TipoDescontoCupom.PERCENTUAL
                && dto.getValor().compareTo(CEM) > 0) {
            throw new IllegalArgumentException(
                    "O desconto percentual não pode ser maior que 100%");
        }

        if (dto.getQuantidadeMaxima() != null && dto.getQuantidadeMaxima() <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade máxima de usos deve ser maior que zero");
        }

        if (dto.getInicioEm() != null
                && !dto.getInicioEm().isBefore(dto.getFimEm())) {
            throw new IllegalArgumentException(
                    "O início da vigência deve ser anterior ao fim");
        }

        if (!dto.getFimEm().isAfter(agora)) {
            throw new IllegalArgumentException(
                    "O fim da vigência deve ser uma data futura");
        }
    }

    // VALIDAR SE O CUPOM PODE SER USADO
    public static void validarUso(Cupom cupom, Instant agora) {

        Validator.validarEntidade(cupom, "Cupom");

        if (!cupom.isAtivo()) {
            throw new IllegalArgumentException("O cupom está inativo");
        }

        if (cupom.getInicioEm() != null && agora.isBefore(cupom.getInicioEm())) {
            throw new IllegalArgumentException(
                    "O cupom ainda não está vigente");
        }

        if (!agora.isBefore(cupom.getFimEm())) {
            throw new IllegalArgumentException("O cupom está expirado");
        }

        if (cupom.getQuantidadeMaxima() != null
                && cupom.getQuantidadeUsada() >= cupom.getQuantidadeMaxima()) {
            throw new IllegalArgumentException(
                    "O cupom atingiu o limite de usos");
        }
    }

    // CALCULAR DESCONTO SOBRE O SUBTOTAL
    public static BigDecimal calcularDesconto(Cupom cupom, BigDecimal subtotal) {

        Validator.validarEntidade(cupom, "Cupom");
        Validator.validarEntidade(subtotal, "Subtotal do pedido");

        BigDecimal desconto = cupom.getTipoDesconto() == TipoDescontoCupom.PERCENTUAL
                ? subtotal.multiply(cupom.getValor())
                        .divide(CEM, 2, RoundingMode.HALF_UP)
                : cupom.getValor();

        if (desconto.compareTo(subtotal) > 0) {
            desconto = subtotal;
        }

        if (desconto.signum() < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return desconto.setScale(2, RoundingMode.HALF_UP);
    }

    // INDICAR SE O CUPOM ESTÁ VIGENTE
    public static boolean vigente(Cupom cupom, Instant agora) {

        if (cupom == null || !cupom.isAtivo()) {
            return false;
        }

        if (cupom.getInicioEm() != null && agora.isBefore(cupom.getInicioEm())) {
            return false;
        }

        if (!agora.isBefore(cupom.getFimEm())) {
            return false;
        }

        return cupom.getQuantidadeMaxima() == null
                || cupom.getQuantidadeUsada() < cupom.getQuantidadeMaxima();
    }

    // CALCULAR USOS RESTANTES (NULL = ILIMITADO)
    public static Integer usosRestantes(Cupom cupom) {

        if (cupom.getQuantidadeMaxima() == null) {
            return null;
        }

        return Math.max(0, cupom.getQuantidadeMaxima() - cupom.getQuantidadeUsada());
    }
}
