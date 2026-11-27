package br.com.marea.api.controller;

import br.com.marea.api.util.validator.Validator;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

/**
 * Utilitários compartilhados pelos controllers.
 */
final class ControllerSupport {

    private ControllerSupport() {
    }

    /**
     * Monta a URI de um recurso recém-criado a partir de um caminho absoluto.
     */
    static URI location(String caminho, Long id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(caminho)
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }

    /**
     * Monta a URI de um recurso recém-criado a partir da requisição atual.
     * Indicado para recursos aninhados, cujo caminho da coleção já é o da requisição.
     */
    static URI locationAtual(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }

    /**
     * Indica se ao menos uma das datas do período foi informada.
     */
    static boolean periodoInformado(Instant inicio, Instant fim) {
        return inicio != null || fim != null;
    }

    /**
     * Garante que as duas datas foram informadas e que o período é válido.
     */
    static void validarPeriodo(Instant inicio, Instant fim) {
        if (inicio == null || fim == null) {
            throw new IllegalArgumentException(
                    "Informe as duas datas do período (início e fim)");
        }
        Validator.validarPeriodo(inicio, fim);
    }

    /**
     * Impede o uso simultâneo dos períodos de criação e de atualização.
     */
    static void validarPeriodoUnico(boolean porCriacao, boolean porAtualizacao) {
        if (porCriacao && porAtualizacao) {
            throw new IllegalArgumentException(
                    "Informe apenas um período: de criação ou de atualização");
        }
    }

    /**
     * Verifica se o instante está dentro do período informado (inclusive).
     */
    static boolean dentroDoPeriodo(Instant valor, Instant inicio, Instant fim) {
        return !valor.isBefore(inicio) && !valor.isAfter(fim);
    }

    /**
     * Valida e normaliza um filtro textual opcional.
     */
    static String textoOpcional(String valor, String nome) {
        if (valor == null) {
            return null;
        }
        Validator.validarString(valor, nome);
        return valor.trim();
    }
}
