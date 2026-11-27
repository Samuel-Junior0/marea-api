
package br.com.marea.api.service;

import br.com.marea.api.dto.enderecoDTOS.EnderecoDetalhadoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoRequestDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoUpdateDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.validator.Validator;
import br.com.marea.api.util.validator.EnderecoValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class EnderecoService extends BaseService<Endereco> {

    private final EnderecoRepository enderecoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public EnderecoService(
            EnderecoRepository enderecoRepository,
            UsuarioRepository usuarioRepository,
            PedidoRepository pedidoRepository
    ) {
        super(enderecoRepository);
        this.enderecoRepository = enderecoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    // CADASTRO

    public EnderecoResponseDTO cadastrar(Long usuarioId, EnderecoRequestDTO dto) {
        Validator.validarId(usuarioId);
        Validator.validarEntidade(dto, "DTO");

        Usuario usuario = buscarUsuario(usuarioId);
        EnderecoValidator.validarUsuario(usuario);

        Endereco endereco = criarEndereco(dto, usuario);

        if (endereco.isPrincipal()) {
            removerPrincipalAnterior(usuarioId, null);
        }

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // BUSCAS SIMPLES

    @Transactional(readOnly = true)
    public EnderecoResponseDTO buscarPorUsuarioEId(Long usuarioId, Long enderecoId) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        return converterParaResponse(endereco);
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponseDTO> buscarPorUsuario(Long usuarioId) {
        buscarUsuario(usuarioId);

        return enderecoRepository.findByUsuarioId(usuarioId).stream()
                .map(this::converterParaResponse).toList();
    }

    @Transactional(readOnly = true)
    public EnderecoResponseDTO buscarPrincipalPorUsuario(Long usuarioId) {
        buscarUsuario(usuarioId);

        Endereco endereco = enderecoRepository
                .findByUsuarioIdAndPrincipalTrue(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Endereço principal não encontrado para este usuário"));

        return converterParaResponse(endereco);
    }

    // FILTROS SIMPLES

    @Transactional(readOnly = true)
    public List<EnderecoResponseDTO> filtrarPorAtivo(Long usuarioId, boolean ativo) {
        buscarUsuario(usuarioId);

        return enderecoRepository.findByUsuarioIdAndAtivo(usuarioId, ativo)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponseDTO> filtrarPorCep(String cep) {
        Validator.validarString(cep, "CEP");

        if (!cep.matches("\\d{8}")) {
            throw new IllegalArgumentException("O CEP deve conter exatamente 8 números");
        }

        return enderecoRepository.findByCep(cep)
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponseDTO> filtrarPorCidade(String cidade) {
        Validator.validarString(cidade, "Cidade");

        return enderecoRepository.findByCidadeIgnoreCase(cidade.trim())
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponseDTO> filtrarPorUf(String uf) {
        Validator.validarString(uf, "UF");

        if (!uf.matches("[a-zA-Z]{2}")) {
            throw new IllegalArgumentException("A UF deve conter exatamente 2 letras");
        }

        return enderecoRepository.findByUfIgnoreCase(uf.trim())
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    // BUSCAS DETALHADAS

    @Transactional(readOnly = true)
    public EnderecoDetalhadoResponseDTO buscarDetalhadoPorId(Long usuarioId, Long enderecoId
    ) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        return converterParaDetalhado(endereco);
    }

    @Transactional(readOnly = true)
    public List<EnderecoDetalhadoResponseDTO> listarTodosDetalhados(Long usuarioId) {
        buscarUsuario(usuarioId);

        return enderecoRepository.findByUsuarioId(usuarioId)
                .stream()
                .map(this::converterParaDetalhado)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoDetalhadoResponseDTO> filtrarDetalhadosPorAtivo(Long usuarioId, boolean ativo
    ) {
        buscarUsuario(usuarioId);

        return enderecoRepository.findByUsuarioIdAndAtivo(usuarioId, ativo)
                .stream()
                .map(this::converterParaDetalhado)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoDetalhadoResponseDTO> filtrarDetalhadosPorCriacao(
            Long usuarioId, Instant inicio, Instant fim
    ) {
        buscarUsuario(usuarioId);
        Validator.validarPeriodo(inicio, fim);

        return enderecoRepository.findByUsuarioId(usuarioId)
                .stream()
                .filter(endereco ->
                        !endereco.getCriadoEm().isBefore(inicio)
                                && !endereco.getCriadoEm().isAfter(fim)
                )
                .map(this::converterParaDetalhado)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoDetalhadoResponseDTO> filtrarDetalhadosPorAtualizacao(
            Long usuarioId, Instant inicio, Instant fim) {
        buscarUsuario(usuarioId);
        Validator.validarPeriodo(inicio, fim);

        return enderecoRepository.findByUsuarioId(usuarioId)
                .stream()
                .filter(endereco ->
                        !endereco.getAtualizadoEm().isBefore(inicio)
                                && !endereco.getAtualizadoEm().isAfter(fim)
                )
                .map(this::converterParaDetalhado).toList();
    }

    // ATUALIZAÇÃO

    public EnderecoResponseDTO atualizar(Long usuarioId, Long enderecoId, EnderecoUpdateDTO dto) {
        Validator.validarId(usuarioId);
        Validator.validarId(enderecoId);
        Validator.validarEntidade(dto, "DTO");

        Usuario usuario = buscarUsuario(usuarioId);
        EnderecoValidator.validarUsuario(usuario);

        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        if (!endereco.isAtivo()) {
            throw new IllegalArgumentException("Não é possível atualizar um endereço desativado");
        }

        EnderecoValidator.validarEnderecoSemPedidos(
                pedidoRepository.existsByEnderecoId(enderecoId), "alterado");

        if (Boolean.TRUE.equals(dto.getPrincipal())) {
            removerPrincipalAnterior(usuarioId, enderecoId);
        }

        modificarEndereco(endereco, dto);

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // DEFINIR ENDEREÇO PRINCIPAL

    public EnderecoResponseDTO definirPrincipal(Long usuarioId, Long enderecoId
    ) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        if (!endereco.isAtivo()) {
            throw new IllegalArgumentException("Não é possível definir um endereço inativo como principal");
        }

        // Verifica antes de modificar qualquer endereço.
        if (endereco.isPrincipal()) {
            throw new IllegalArgumentException("Este endereço já é o principal");
        }

        // Primeiro remove o principal anterior e envia a alteração ao banco.
        removerPrincipalAnterior(usuarioId, enderecoId);

        // Depois define o novo endereço principal.
        endereco.setPrincipal(true);

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // DESATIVAR

    public EnderecoResponseDTO desativar(
            Long usuarioId,
            Long enderecoId
    ) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        if (!endereco.isAtivo()) {
            throw new IllegalArgumentException("Este endereço já está desativado");
        }

        endereco.setAtivo(false);
        endereco.setPrincipal(false);

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // ATIVAR

    public EnderecoResponseDTO ativar(Long usuarioId, Long enderecoId
    ) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        if (endereco.isAtivo()) {
            throw new IllegalArgumentException(
                    "Este endereço já está ativo"
            );
        }

        endereco.setAtivo(true);

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // EXCLUSÃO

    public void excluir(Long usuarioId, Long enderecoId) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        EnderecoValidator.validarEnderecoSemPedidos(
                pedidoRepository.existsByEnderecoId(enderecoId), "excluído");

        enderecoRepository.delete(endereco);
    }

    // CONVERSORES

    private EnderecoResponseDTO converterParaResponse(Endereco endereco) {
        return new EnderecoResponseDTO(
                endereco.getId(),
                endereco.getApelido(),
                endereco.getDestinatario(),
                endereco.getCep(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getComplemento(),
                endereco.getBairro(),
                endereco.getCidade(),
                endereco.getUf(),
                endereco.isPrincipal()
        );
    }

    private EnderecoDetalhadoResponseDTO converterParaDetalhado(Endereco endereco) {
        return new EnderecoDetalhadoResponseDTO(
                endereco.getId(),
                endereco.getApelido(),
                endereco.getDestinatario(),
                endereco.getCep(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getComplemento(),
                endereco.getBairro(),
                endereco.getCidade(),
                endereco.getUf(),
                endereco.isPrincipal(),
                endereco.isAtivo(),
                endereco.getCriadoEm(),
                endereco.getAtualizadoEm()
        );
    }

    // MÉTODOS AUXILIARES

    private Usuario buscarUsuario(Long usuarioId) {
        Validator.validarId(usuarioId);

        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com o ID: " + usuarioId));
    }

    private Endereco buscarEnderecoDoUsuario(Long usuarioId, Long enderecoId) {
        Validator.validarId(usuarioId);
        Validator.validarId(enderecoId);

        Endereco endereco = buscarPorId(enderecoId, "Endereço");

        EnderecoValidator.validarVinculo(endereco, usuarioId);

        return endereco;
    }

    private Endereco criarEndereco(EnderecoRequestDTO dto, Usuario usuario
    ) {
        Endereco endereco = new Endereco();

        endereco.setUsuario(usuario);
        endereco.setApelido(normalizarOpcional(dto.getApelido()));
        endereco.setDestinatario(dto.getDestinatario().trim());
        endereco.setCep(dto.getCep().trim());
        endereco.setLogradouro(dto.getLogradouro().trim());
        endereco.setNumero(dto.getNumero().trim());
        endereco.setComplemento(normalizarOpcional(dto.getComplemento()));
        endereco.setBairro(dto.getBairro().trim());
        endereco.setCidade(dto.getCidade().trim());
        endereco.setUf(dto.getUf().trim().toUpperCase());
        endereco.setPrincipal(dto.isPrincipal());
        endereco.setAtivo(true);

        return endereco;
    }

    private void modificarEndereco(Endereco endereco, EnderecoUpdateDTO dto
    ) {
        endereco.setApelido(normalizarOpcional(dto.getApelido()));
        endereco.setDestinatario(dto.getDestinatario().trim());
        endereco.setCep(dto.getCep().trim());
        endereco.setLogradouro(dto.getLogradouro().trim());
        endereco.setNumero(dto.getNumero().trim());
        endereco.setComplemento(normalizarOpcional(dto.getComplemento()));
        endereco.setBairro(dto.getBairro().trim());
        endereco.setCidade(dto.getCidade().trim());
        endereco.setUf(dto.getUf().trim().toUpperCase());
        endereco.setPrincipal(dto.getPrincipal());
    }

    private void removerPrincipalAnterior(Long usuarioId, Long enderecoAtualId
    ) {
        enderecoRepository.findByUsuarioIdAndPrincipalTrue(usuarioId)
                .ifPresent(enderecoPrincipal -> {

                    if (enderecoAtualId == null || !enderecoPrincipal.getId().equals(enderecoAtualId)) {

                        enderecoPrincipal.setPrincipal(false);

                        // Garante que o banco atualize o endereço anterior
                        // antes de o novo endereço ser definido como principal.
                        enderecoRepository.saveAndFlush(enderecoPrincipal);
                    }
                });
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}
