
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
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

        EnderecoValidator.validarCep(dto.getCep());
        EnderecoValidator.validarUf(dto.getUf());

        Usuario usuario = buscarUsuario(usuarioId);
        EnderecoValidator.validarUsuario(usuario);

        Endereco endereco = criarEndereco(dto, usuario);

        boolean jaExistePrincipalAtivo = existePrincipalAtivo(usuarioId);

        if (endereco.isPrincipal()) {
            removerPrincipalAnterior(usuarioId, null);
        } else if (!jaExistePrincipalAtivo) {
            // O primeiro endereço ativo vira principal automaticamente.
            removerPrincipalAnterior(usuarioId, null);
            endereco.setPrincipal(true);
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
        EnderecoValidator.validarCep(cep);

        return enderecoRepository.findByCep(cep.trim())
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
        EnderecoValidator.validarUf(uf);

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

    // LISTAR DETALHADOS COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<EnderecoDetalhadoResponseDTO> listarDetalhados(
            Long usuarioId,
            Boolean ativo,
            String cep,
            String cidade,
            String uf,
            Instant criadoDe,
            Instant criadoAte,
            Instant atualizadoDe,
            Instant atualizadoAte,
            Pageable pageable) {

        buscarUsuario(usuarioId);

        Specification<Endereco> filtro = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // A consulta sempre é restrita ao usuário informado.
            predicates.add(cb.equal(root.get("usuario").get("id"), usuarioId));

            if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }

            if (cep != null && !cep.isBlank()) {
                predicates.add(cb.equal(root.get("cep"), cep));
            }

            if (cidade != null && !cidade.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("cidade")),
                        cidade.toLowerCase(Locale.ROOT)));
            }

            if (uf != null && !uf.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("uf")),
                        uf.toLowerCase(Locale.ROOT)));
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

        return enderecoRepository.findAll(filtro, pageable)
                .map(this::converterParaDetalhado);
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

        return enderecoRepository.findByUsuarioIdAndCriadoEmBetween(
                        usuarioId, inicio, fim)
                .stream()
                .map(this::converterParaDetalhado)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnderecoDetalhadoResponseDTO> filtrarDetalhadosPorAtualizacao(
            Long usuarioId, Instant inicio, Instant fim) {
        buscarUsuario(usuarioId);
        Validator.validarPeriodo(inicio, fim);

        return enderecoRepository.findByUsuarioIdAndAtualizadoEmBetween(
                        usuarioId, inicio, fim)
                .stream()
                .map(this::converterParaDetalhado)
                .toList();
    }

    // ATUALIZAÇÃO

    public EnderecoResponseDTO atualizar(Long usuarioId, Long enderecoId, EnderecoUpdateDTO dto) {
        Validator.validarId(usuarioId);
        Validator.validarId(enderecoId);
        Validator.validarEntidade(dto, "DTO");

        EnderecoValidator.validarCep(dto.getCep());
        EnderecoValidator.validarUf(dto.getUf());

        Usuario usuario = buscarUsuario(usuarioId);
        EnderecoValidator.validarUsuario(usuario);

        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        if (!endereco.isAtivo()) {
            throw new IllegalArgumentException("Não é possível atualizar um endereço desativado");
        }

        EnderecoValidator.validarEnderecoSemPedidos(
                pedidoRepository.existsByEnderecoId(enderecoId), "alterado");

        boolean eraPrincipal = endereco.isPrincipal();

        if (Boolean.TRUE.equals(dto.getPrincipal())) {
            removerPrincipalAnterior(usuarioId, enderecoId);
        }

        modificarEndereco(endereco, dto);

        // Desmarcar o principal só é permitido se outro endereço ativo
        // assumir; caso contrário, o endereço continua principal.
        if (Boolean.FALSE.equals(dto.getPrincipal()) && eraPrincipal) {
            endereco.setPrincipal(false);

            if (!promoverOutroPrincipal(usuarioId, enderecoId)) {
                endereco.setPrincipal(true);
            }
        }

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

        boolean eraPrincipal = endereco.isPrincipal();

        endereco.setAtivo(false);
        endereco.setPrincipal(false);

        EnderecoResponseDTO resposta = converterParaResponse(
                enderecoRepository.saveAndFlush(endereco));

        if (eraPrincipal) {
            promoverOutroPrincipal(usuarioId, enderecoId);
        }

        return resposta;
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

        if (!existePrincipalAtivo(usuarioId)) {
            removerPrincipalAnterior(usuarioId, enderecoId);
            endereco.setPrincipal(true);
        }

        return converterParaResponse(enderecoRepository.save(endereco));
    }

    // EXCLUSÃO

    public void excluir(Long usuarioId, Long enderecoId) {
        Endereco endereco = buscarEnderecoDoUsuario(usuarioId, enderecoId);

        EnderecoValidator.validarEnderecoSemPedidos(
                pedidoRepository.existsByEnderecoId(enderecoId), "excluído");

        boolean eraPrincipal = endereco.isPrincipal();

        enderecoRepository.delete(endereco);
        enderecoRepository.flush();

        if (eraPrincipal) {
            promoverOutroPrincipal(usuarioId, enderecoId);
        }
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
        endereco.setApelido(Validator.normalizarOpcional(dto.getApelido()));
        endereco.setDestinatario(dto.getDestinatario().trim());
        endereco.setCep(dto.getCep().trim());
        endereco.setLogradouro(dto.getLogradouro().trim());
        endereco.setNumero(dto.getNumero().trim());
        endereco.setComplemento(Validator.normalizarOpcional(dto.getComplemento()));
        endereco.setBairro(dto.getBairro().trim());
        endereco.setCidade(dto.getCidade().trim());
        endereco.setUf(dto.getUf().trim().toUpperCase());
        endereco.setPrincipal(dto.isPrincipal());
        endereco.setAtivo(true);

        return endereco;
    }

    private void modificarEndereco(Endereco endereco, EnderecoUpdateDTO dto
    ) {
        endereco.setApelido(Validator.normalizarOpcional(dto.getApelido()));
        endereco.setDestinatario(dto.getDestinatario().trim());
        endereco.setCep(dto.getCep().trim());
        endereco.setLogradouro(dto.getLogradouro().trim());
        endereco.setNumero(dto.getNumero().trim());
        endereco.setComplemento(Validator.normalizarOpcional(dto.getComplemento()));
        endereco.setBairro(dto.getBairro().trim());
        endereco.setCidade(dto.getCidade().trim());
        endereco.setUf(dto.getUf().trim().toUpperCase());
        endereco.setPrincipal(dto.getPrincipal());
    }

    private boolean existePrincipalAtivo(Long usuarioId) {
        return enderecoRepository.findByUsuarioIdAndAtivo(usuarioId, true)
                .stream()
                .anyMatch(Endereco::isPrincipal);
    }

    private boolean promoverOutroPrincipal(Long usuarioId, Long enderecoIgnoradoId) {

        if (existePrincipalAtivo(usuarioId)) {
            return true;
        }

        var candidato = enderecoRepository
                .findByUsuarioIdAndAtivo(usuarioId, true)
                .stream()
                .filter(endereco -> !endereco.getId().equals(enderecoIgnoradoId))
                .findFirst();

        if (candidato.isEmpty()) {
            return false;
        }

        removerPrincipalAnterior(usuarioId, enderecoIgnoradoId);

        Endereco endereco = candidato.get();
        endereco.setPrincipal(true);
        enderecoRepository.save(endereco);

        return true;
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
}
