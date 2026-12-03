
package br.com.marea.api.service;

import br.com.marea.api.dto.usuarioDTOS.UsuarioRequestDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioUpdateDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioAlterarSenhaDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;

import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.exception.usuarioException.SenhaIncorretaException;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;

import br.com.marea.api.util.validator.UsuarioValidator;
import br.com.marea.api.util.validator.Validator;
import br.com.marea.api.util.enuns.TipoPerfil;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class UsuarioService extends BaseService<Usuario> {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {

        super(usuarioRepository);

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // CADASTRO

    // CADASTRAR CLIENTE
    public UsuarioResponseDTO cadastrarCliente(UsuarioRequestDTO dto) {
        return cadastrar(dto, TipoPerfil.CLIENTE);
    }

    // CADASTRAR ADMINISTRADOR
    public UsuarioResponseDTO cadastrarAdministrador(UsuarioRequestDTO dto) {
        return cadastrar(dto, TipoPerfil.ADMIN);
    }

    // ALTERAÇÃO DE SENHA

    public void alterarSenha(Long id, UsuarioAlterarSenhaDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getSenhaAtual(), "Senha atual");

        UsuarioValidator.validarNovaSenha(dto);

        Usuario usuario = buscarPorId(id, "Usuário");

        if (!passwordEncoder.matches(dto.getSenhaAtual(), usuario.getSenhaHash())) {

            throw new SenhaIncorretaException(
                    "A senha atual está incorreta");
        }

        if (passwordEncoder.matches(dto.getNovaSenha(), usuario.getSenhaHash())) {

            throw new SenhaIncorretaException("A nova senha não pode ser igual à senha atual");
        }

        usuario.setSenhaHash(passwordEncoder.encode(dto.getNovaSenha()));
        usuario.setTokenVersion(usuario.getTokenVersion() + 1);

        usuarioRepository.save(usuario);
    }

    // BUSCAS SIMPLES

    // BUSCAR POR EMAIL
    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorEmail(String email) {
        return converterParaResponseDTO(buscarEntidadePorEmail(email));
    }

    // FILTROS SIMPLES

    // FILTRAR POR NOME
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> filtrarPorNome(String nome) {

        Validator.validarString(nome, "Nome");

        return usuarioRepository.findByNomeContainingIgnoreCase(
                        nome.trim())
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // FILTRAR POR TELEFONE
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> filtrarPorTelefone(String telefone) {

        Validator.validarString(telefone, "Telefone");

        return usuarioRepository.findByTelefone(telefone.trim())
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // FILTRAR POR PERFIL
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> filtrarPorPerfil(TipoPerfil tipoPerfil) {

        Validator.validarEntidade(tipoPerfil, "Tipo de perfil");

        return usuarioRepository.findByTipoPerfil(tipoPerfil)
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // FILTRAR POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> filtrarPorAtivo(boolean ativo) {

        return usuarioRepository.findByAtivo(ativo)
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // FILTRAR POR PERFIL E SITUAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> filtrarPorPerfilEAtivo(TipoPerfil tipoPerfil, boolean ativo) {

        Validator.validarEntidade(tipoPerfil, "Tipo de perfil");

        return usuarioRepository.findByTipoPerfilAndAtivo(tipoPerfil, ativo)
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // BUSCAS DETALHADAS

    // BUSCAR DETALHADO POR ID
    @Transactional(readOnly = true)
    public UsuarioDetalhadoResponseDTO buscarDetalhadoPorId(Long id) {

        Usuario usuario = buscarPorId(id, "Usuário");

        return converterParaDetalhadoResponseDTO(usuario);
    }

    // BUSCAR DETALHADO POR EMAIL
    @Transactional(readOnly = true)
    public UsuarioDetalhadoResponseDTO buscarDetalhadoPorEmail(String email) {
        return converterParaDetalhadoResponseDTO(buscarEntidadePorEmail(email));
    }

    // LISTAR TODOS SIMPLES
    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarTodosSimples() {

        return usuarioRepository.findAll()
                .stream()
                .map(this::converterParaResponseDTO)
                .toList();
    }

    // LISTAR TODOS DETALHADAMENTE
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> listarTodosDetalhados() {

        return usuarioRepository.findAll()
                .stream()
                .map(this::converterParaDetalhadoResponseDTO)
                .toList();
    }

    // LISTAR DETALHADOS COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<UsuarioDetalhadoResponseDTO> listarDetalhados(
            String nome,
            String telefone,
            TipoPerfil tipoPerfil,
            Boolean ativo,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte,
            Pageable pageable) {

        Specification<Usuario> filtro = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (nome != null && !nome.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("nome")),
                        "%" + nome.toLowerCase(Locale.ROOT) + "%"));
            }

            if (telefone != null && !telefone.isBlank()) {
                predicates.add(cb.equal(root.get("telefone"), telefone));
            }

            if (tipoPerfil != null) {
                predicates.add(cb.equal(root.get("tipoPerfil"), tipoPerfil));
            }

            if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }

            if (criadoDe != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("criadoEm"), criadoDe));
            }

            if (criadoAte != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("criadoEm"), criadoAte));
            }

            if (atualizadoDe != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("atualizadoEm"), atualizadoDe));
            }

            if (atualizadoAte != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("atualizadoEm"), atualizadoAte));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return usuarioRepository.findAll(filtro, pageable)
                .map(this::converterParaDetalhadoResponseDTO);
    }

    // FILTRAR DETALHADOS POR NOME
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorNome(
            String nome) {

        Validator.validarString(nome, "Nome");

        return usuarioRepository.findByNomeContainingIgnoreCase(nome.trim())
                .stream()
                .map(this::converterParaDetalhadoResponseDTO)
                .toList();
    }

    // FILTRAR DETALHADOS POR TELEFONE
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorTelefone(
            String telefone) {

        Validator.validarString(telefone, "Telefone");

        return usuarioRepository.findByTelefone(telefone.trim())
                .stream()
                .map(this::converterParaDetalhadoResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR PERFIL
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorPerfil(
            TipoPerfil tipoPerfil) {

        Validator.validarEntidade(tipoPerfil, "Tipo de perfil");

        return usuarioRepository.findByTipoPerfil(tipoPerfil)
                .stream().map(this::converterParaDetalhadoResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR SITUAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorAtivo(
            boolean ativo) {

        return usuarioRepository.findByAtivo(ativo)
                .stream()
                .map(this::converterParaDetalhadoResponseDTO)
                .toList();
    }

    // FILTRAR DETALHADOS POR PERFIL E SITUAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorPerfilEAtivo(TipoPerfil tipoPerfil, boolean ativo) {

        Validator.validarEntidade(tipoPerfil, "Tipo de perfil");

        return usuarioRepository.findByTipoPerfilAndAtivo(
                        tipoPerfil, ativo)
                .stream().map(this::converterParaDetalhadoResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE CRIAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorCriacao(
            Instant inicio,
            Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return usuarioRepository.findByCriadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadoResponseDTO).toList();
    }

    // FILTRAR DETALHADOS POR PERÍODO DE ATUALIZAÇÃO
    @Transactional(readOnly = true)
    public List<UsuarioDetalhadoResponseDTO> filtrarDetalhadosPorAtualizacao(Instant inicio, Instant fim) {

        Validator.validarPeriodo(inicio, fim);

        return usuarioRepository.findByAtualizadoEmBetween(inicio, fim)
                .stream().map(this::converterParaDetalhadoResponseDTO).toList();
    }

    // ATUALIZAÇÃO
    public UsuarioResponseDTO atualizarUsuario(Long id, UsuarioUpdateDTO dto) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome");
        Validator.validarString(dto.getEmail(), "E-mail");

        Usuario usuario = buscarPorId(id, "Usuário");

        String emailNormalizado = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        UsuarioValidator.validarEmailDisponivel(emailNormalizado, usuario, usuarioRepository);

        modificarUsuario(usuario, dto, emailNormalizado);

        usuarioRepository.save(usuario);

        return converterParaResponseDTO(usuario);
    }

    // DESATIVAR USUÁRIO
    public UsuarioResponseDTO desativarUsuario(Long id) {

        Usuario usuario = buscarPorId(id, "Usuário");

        if (!usuario.isAtivo()) {
            throw new IllegalArgumentException("Este usuário já está desativado");

        }

        usuario.setAtivo(false);
        usuario.setTokenVersion(usuario.getTokenVersion() + 1);

        usuarioRepository.save(usuario);

        return converterParaResponseDTO(usuario);
    }

    // ATIVAR USUÁRIO
    public UsuarioResponseDTO ativarUsuario(Long id) {

        Usuario usuario = buscarPorId(id, "Usuário");

        if (usuario.isAtivo()) {
            throw new IllegalArgumentException("Este usuário já está ativo");
        }

        usuario.setAtivo(true);

        usuarioRepository.save(usuario);

        return converterParaResponseDTO(usuario);
    }

    // CONVERSORES

    // CONVERTER PARA RESPONSE DTO
    private UsuarioResponseDTO converterParaResponseDTO(Usuario usuario) {

        return new UsuarioResponseDTO(usuario.getId(), usuario.getNome(),
                usuario.getEmail(), usuario.getTipoPerfil(), usuario.isAtivo());
    }

    // CONVERTER PARA RESPONSE DETALHADO DTO
    private UsuarioDetalhadoResponseDTO converterParaDetalhadoResponseDTO(
            Usuario usuario) {

        return new UsuarioDetalhadoResponseDTO(usuario.getId(), usuario.getNome(),
                usuario.getEmail(), usuario.getCpf(),
                usuario.getTelefone(), usuario.getTipoPerfil(),
                usuario.isAtivo(), usuario.getCriadoEm(), usuario.getAtualizadoEm());
    }


    // MÉTODOS AUXILIARES

    // BUSCAR ENTIDADE POR E-MAIL
    private Usuario buscarEntidadePorEmail(String email) {

        Validator.validarString(email, "E-mail");

        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

        return usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() ->
                        new RecursoNaoEncontradoException(
                                "Usuário não encontrado com o e-mail: " + emailNormalizado));
    }

    private void modificarUsuario(Usuario usuario, UsuarioUpdateDTO dto, String email) {

        usuario.setNome(dto.getNome());
        usuario.setEmail(email);
        usuario.setTelefone(Validator.normalizarOpcional(dto.getTelefone()));
    }

    // CADASTRAR USUÁRIO
    private UsuarioResponseDTO cadastrar(UsuarioRequestDTO dto, TipoPerfil tipoPerfil) {

        Validator.validarEntidade(dto, "DTO");
        Validator.validarString(dto.getNome(), "Nome");
        Validator.validarString(dto.getEmail(), "E-mail");
        Validator.validarString(dto.getSenha(), "Senha");
        Validator.validarEntidade(tipoPerfil, "Tipo de perfil");

        String emailNormalizado = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        String cpfNormalizado = Validator.normalizarOpcional(dto.getCpf());

        UsuarioValidator.validarEmailCadastrado(emailNormalizado, usuarioRepository);

        UsuarioValidator.validarCpfCadastrado(cpfNormalizado, usuarioRepository);

        Usuario usuario = criarUsuario(dto, tipoPerfil, emailNormalizado, cpfNormalizado);

        usuarioRepository.save(usuario);

        return converterParaResponseDTO(usuario);
    }

    // CRIAR ENTIDADE USUÁRIO
    private Usuario criarUsuario(UsuarioRequestDTO dto, TipoPerfil tipoPerfil, String email,
            String cpf) {

        Usuario usuario = new Usuario();

        usuario.setNome(dto.getNome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(dto.getSenha()));
        usuario.setCpf(cpf);
        usuario.setTelefone(Validator.normalizarOpcional(dto.getTelefone()));
        usuario.setTipoPerfil(tipoPerfil);

        return usuario;
    }
}
