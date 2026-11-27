package br.com.marea.api.util.validator;

import java.time.Instant;

public class Validator {

    public static void validarData(Instant data, String tipoData) {
        validarEntidade(data, "A data de " + tipoData);
    }

    public static void validarEntidade(Object entidade, String nomeEntidade) {

        if (entidade == null) {
            throw new IllegalArgumentException(nomeEntidade + " não pode ser nulo");
        }
    }

    public static void validarPeriodo(Instant inicio, Instant fim) {
        validarData(inicio, "início");
        validarData(fim, "fim");

        if(inicio.isAfter(fim)) {
            throw new IllegalArgumentException("A data inicial não pode ser posterior à data final");
        }
    }

    public static void validarString(String texto, String nome) {

        validarEntidade(texto, nome);

        if (texto.isBlank()) {
            throw new IllegalArgumentException(nome + " não pode ser vazio ou conter apenas espaços");
        }
    }
    public static void validarId(Long id) {

        validarEntidade(id, "ID");

        if (id <= 0) {
            throw new IllegalArgumentException("O ID deve ser maior que zero");
        }
    }

    public static String normalizarOpcional(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}
