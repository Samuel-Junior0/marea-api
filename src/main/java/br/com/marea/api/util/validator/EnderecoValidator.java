
package br.com.marea.api.util.validator;

import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;

public class EnderecoValidator {

    // VALIDAR USUÁRIO
    public static void validarUsuario(Usuario usuario) {

        Validator.validarEntidade(usuario, "Usuário");

        if (!usuario.isAtivo()) {
            throw new IllegalArgumentException(
                    "Não é possível cadastrar endereço para um usuário inativo");
        }
    }

    // VALIDAR VÍNCULO DO ENDEREÇO COM O USUÁRIO
    public static void validarVinculo(Endereco endereco, Long usuarioId) {

        Validator.validarEntidade(endereco, "Endereço");
        Validator.validarId(usuarioId);

        if (endereco.getUsuario() == null || endereco.getUsuario().getId() == null
                || !endereco.getUsuario().getId().equals(usuarioId)) {

            throw new IllegalArgumentException("Este endereço não pertence ao usuário informado");
        }
    }

    // VALIDAR ENDEREÇO UTILIZADO EM PEDIDOS
    public static void validarEnderecoSemPedidos(boolean possuiPedidos, String operacao) {

        if (possuiPedidos) {
            throw new IllegalArgumentException(
                    "Este endereço já foi utilizado em pedidos e não pode ser " + operacao
                            + "; desative-o e cadastre um novo endereço");
        }
    }

    // VALIDAR CEP
    public static void validarCep(String cep) {

        Validator.validarString(cep, "CEP");

        if (!cep.trim().matches("\\d{8}")) {
            throw new IllegalArgumentException("O CEP deve conter exatamente 8 números");
        }
    }

    // VALIDAR UF
    public static void validarUf(String uf) {

        Validator.validarString(uf, "UF");

        if (!uf.trim().matches("[a-zA-Z]{2}")) {
            throw new IllegalArgumentException("A UF deve conter exatamente 2 letras");
        }
    }

}
