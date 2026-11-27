package br.com.marea.api.security;

import br.com.marea.api.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Carrega usuários para autenticação por e-mail e para o filtro JWT (por id).
 */
@Service
@Transactional(readOnly = true)
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String emailNormalizado = email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);

        return usuarioRepository.findByEmail(emailNormalizado)
                .map(UsuarioDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado"));
    }

    public UsuarioDetails carregarPorId(Long id) {
        return usuarioRepository.findById(id)
                .map(UsuarioDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado"));
    }
}
