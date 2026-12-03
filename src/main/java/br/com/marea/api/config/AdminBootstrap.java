package br.com.marea.api.config;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Cria o primeiro ADMIN em bancos novos, a partir de ADMIN_EMAIL/ADMIN_PASSWORD.
 *
 * <p>Não executa no profile de testes.</p>
 *
 * <p>A senha precisa ter pelo menos 12 caracteres, com maiúscula, minúscula,
 * número e caractere especial. A verificação considera apenas admins ativos:
 * se todos estiverem desativados, um novo ADMIN pode ser criado com outro
 * e-mail para recuperar o acesso.</p>
 */
@Component
@Profile("!test")
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AdminBootstrap.class);

    private static final int SENHA_MINIMA = 12;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.info("ADMIN_EMAIL/ADMIN_PASSWORD não configurados; bootstrap de ADMIN ignorado");
            return;
        }

        validarSenhaAdmin(adminPassword);

        // Só admins ativos impedem o bootstrap: se todos foram desativados,
        // outro ADMIN pode ser criado para recuperar o acesso.
        if (!usuarioRepository
                .findByTipoPerfilAndAtivo(TipoPerfil.ADMIN, true).isEmpty()) {
            return;
        }

        String emailNormalizado = adminEmail.trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            log.warn("ADMIN_EMAIL já pertence a um usuário existente "
                    + "(possivelmente um ADMIN inativo); reative-o ou use outro "
                    + "ADMIN_EMAIL. Bootstrap ignorado");
            return;
        }

        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(emailNormalizado);
        admin.setSenhaHash(passwordEncoder.encode(adminPassword));
        admin.setTipoPerfil(TipoPerfil.ADMIN);
        admin.setAtivo(true);

        usuarioRepository.save(admin);

        log.info("Primeiro ADMIN criado a partir de ADMIN_EMAIL");
    }

    private void validarSenhaAdmin(String senha) {

        boolean tamanhoOk = senha.length() >= SENHA_MINIMA;
        boolean temMaiuscula = senha.chars().anyMatch(Character::isUpperCase);
        boolean temMinuscula = senha.chars().anyMatch(Character::isLowerCase);
        boolean temNumero = senha.chars().anyMatch(Character::isDigit);
        boolean temEspecial = senha.chars().anyMatch(
                caractere -> !Character.isLetterOrDigit(caractere));

        if (tamanhoOk && temMaiuscula && temMinuscula && temNumero && temEspecial) {
            return;
        }

        throw new IllegalStateException(
                "ADMIN_PASSWORD fraca: use pelo menos " + SENHA_MINIMA
                        + " caracteres, com maiúscula, minúscula, número e "
                        + "caractere especial");
    }
}
