package br.com.marea.api.config;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminBootstrapTest {

    private final UsuarioRepository usuarioRepository =
            mock(UsuarioRepository.class);

    private final PasswordEncoder passwordEncoder =
            mock(PasswordEncoder.class);

    private final ApplicationArguments argumentos =
            mock(ApplicationArguments.class);

    @Test
    void naoDeveCriarQuandoCredenciaisNaoConfiguradas() {
        new AdminBootstrap(usuarioRepository, passwordEncoder, " ", "")
                .run(argumentos);

        verifyNoInteractions(usuarioRepository);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void naoDeveCriarQuandoJaExisteAdminAtivo() {
        when(usuarioRepository.findByTipoPerfilAndAtivo(TipoPerfil.ADMIN, true))
                .thenReturn(List.of(new Usuario()));

        new AdminBootstrap(usuarioRepository, passwordEncoder,
                "admin@marea.com.br", "SenhaForte123!").run(argumentos);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void naoDeveCriarQuandoEmailJaPertenceAOutroUsuario() {
        when(usuarioRepository.findByTipoPerfilAndAtivo(TipoPerfil.ADMIN, true))
                .thenReturn(List.of());
        when(usuarioRepository.existsByEmail("admin@marea.com.br"))
                .thenReturn(true);

        new AdminBootstrap(usuarioRepository, passwordEncoder,
                " Admin@Marea.com.br ", "SenhaForte123!").run(argumentos);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveRejeitarSenhaFraca() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> new AdminBootstrap(usuarioRepository, passwordEncoder,
                        "admin@marea.com.br", "Senha12345").run(argumentos));

        assertTrue(erro.getMessage().contains("ADMIN_PASSWORD fraca"));
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void deveCriarAdminQuandoTodosOsAdminsEstaoInativos() {
        when(usuarioRepository.findByTipoPerfilAndAtivo(TipoPerfil.ADMIN, true))
                .thenReturn(List.of());
        when(usuarioRepository.existsByEmail("admin@marea.com.br"))
                .thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123!")).thenReturn("hash");

        new AdminBootstrap(usuarioRepository, passwordEncoder,
                "admin@marea.com.br", "SenhaForte123!").run(argumentos);

        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void deveCriarPrimeiroAdminComEmailNormalizado() {
        when(usuarioRepository.findByTipoPerfilAndAtivo(TipoPerfil.ADMIN, true))
                .thenReturn(List.of());
        when(usuarioRepository.existsByEmail("admin@marea.com.br"))
                .thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123!")).thenReturn("hash");

        new AdminBootstrap(usuarioRepository, passwordEncoder,
                " Admin@Marea.com.br ", "SenhaForte123!").run(argumentos);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());

        Usuario admin = captor.getValue();

        assertEquals("Administrador", admin.getNome());
        assertEquals("admin@marea.com.br", admin.getEmail());
        assertEquals("hash", admin.getSenhaHash());
        assertEquals(TipoPerfil.ADMIN, admin.getTipoPerfil());
        assertTrue(admin.isAtivo());
    }
}
