
package br.com.marea.api.util.validator;

import br.com.marea.api.dto.usuarioDTOS.UsuarioAlterarSenhaDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.exception.usuarioException.SenhaIncorretaException;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;

import java.util.regex.Pattern;

public class UsuarioValidator {

    private static final Pattern SENHA_FORTE =
            Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,64}$");

    // VALIDAR DISPONIBILIDADE DO E-MAIL NA ATUALIZAÇÃO
    public static void validarEmailDisponivel(String email, Usuario usuario,
            UsuarioRepository usuarioRepository) {

        Validator.validarString(email, "E-mail");
        Validator.validarEntidade(usuario, "Usuário");
        Validator.validarEntidade(usuarioRepository, "Repositório de usuários");

        if (!email.equalsIgnoreCase(usuario.getEmail()) && usuarioRepository.existsByEmail(email)) {

            throw new InformacaoJaCadastradaException("Este e-mail já está cadastrado");
        }
    }

    // VALIDAR E-MAIL JÁ CADASTRADO
    public static void validarEmailCadastrado(String email, UsuarioRepository usuarioRepository) {

        Validator.validarString(email, "E-mail");
        Validator.validarEntidade(usuarioRepository, "Repositório de usuários");

        if (usuarioRepository.existsByEmail(email)) {

            throw new InformacaoJaCadastradaException("Este e-mail já está cadastrado");
        }
    }

    // VALIDAR CPF JÁ CADASTRADO
    public static void validarCpfCadastrado(String cpf, UsuarioRepository usuarioRepository) {

        if (cpf == null || cpf.isBlank()) {
            return;
        }

        Validator.validarString(cpf, "CPF");
        Validator.validarEntidade(usuarioRepository, "Repositório de usuários");

        if (usuarioRepository.existsByCpf(cpf)) {

            throw new InformacaoJaCadastradaException(
                    "Este CPF já está cadastrado");
        }
    }

    // VALIDAR FORÇA DA SENHA
    public static void validarSenhaForte(String senha) {

        Validator.validarString(senha, "Senha");

        if (!SENHA_FORTE.matcher(senha).matches()) {
            throw new IllegalArgumentException(
                    "A senha deve ter entre 8 e 64 caracteres e conter "
                            + "ao menos uma letra e um número");
        }
    }

    // VALIDAR CONFIRMAÇÃO DA NOVA SENHA
    public static void validarNovaSenha(UsuarioAlterarSenhaDTO dto) {

        Validator.validarEntidade(dto, "DTO");

        Validator.validarString(dto.getNovaSenha(), "Nova senha");
        Validator.validarString(dto.getConfirmarSenha(), "Confirmação da senha");

        if (!dto.getNovaSenha().equals(dto.getConfirmarSenha())) {

            throw new SenhaIncorretaException("A confirmação da nova senha não corresponde");
        }
    }
}
