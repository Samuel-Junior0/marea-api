package br.com.marea.api.service;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.repository.CupomRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.util.validator.CupomValidator;
import br.com.marea.api.util.validator.Validator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class CupomService extends BaseService<Cupom> {

    private final CupomRepository cupomRepository;
    private final PedidoRepository pedidoRepository;
    private final Clock clock;

    public CupomService(
            CupomRepository cupomRepository,
            PedidoRepository pedidoRepository,
            Clock clock) {
        super(cupomRepository);

        this.cupomRepository = cupomRepository;
        this.pedidoRepository = pedidoRepository;
        this.clock = clock;
    }

    // CADASTRO

    // CADASTRAR CUPOM
    public CupomResponseDTO cadastrar(CupomRequestDTO dto) {

        CupomValidator.validarCadastro(dto, Instant.now(clock));

        String codigo = normalizarCodigo(dto.getCodigo());

        if (cupomRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new InformacaoJaCadastradaException(
                    "Este código de cupom já está cadastrado");
        }

        Cupom cupom = new Cupom();

        cupom.setCodigo(codigo);
        cupom.setQuantidadeUsada(0);
        cupom.setAtivo(true);
        aplicarDados(cupom, dto);

        cupomRepository.save(cupom);

        return converterParaResponseDTO(cupom);
    }

    // BUSCAS

    // BUSCAR POR ID
    @Transactional(readOnly = true)
    public CupomResponseDTO buscarPorId(Long id) {
        return converterParaResponseDTO(buscarPorId(id, "Cupom"));
    }

    // LISTAR COM FILTROS E PAGINAÇÃO
    @Transactional(readOnly = true)
    public Page<CupomResponseDTO> listar(
            String codigo,
            Boolean ativo,
            Boolean vigente,
            Instant criadoDe,
            Instant criadoAte,
            Pageable pageable) {

        Instant agora = Instant.now(clock);

        Specification<Cupom> filtro = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (codigo != null && !codigo.isBlank()) {
                predicates.add(cb.like(
                        cb.upper(root.get("codigo")),
                        "%" + codigo.trim().toUpperCase(Locale.ROOT) + "%"));
            }

            if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }

            if (vigente != null) {
                Predicate estaVigente = cb.and(
                        cb.isTrue(root.get("ativo")),
                        cb.or(
                                cb.isNull(root.get("inicioEm")),
                                cb.lessThanOrEqualTo(root.get("inicioEm"), agora)),
                        cb.greaterThan(root.get("fimEm"), agora),
                        cb.or(
                                cb.isNull(root.get("quantidadeMaxima")),
                                cb.greaterThan(
                                        root.<Integer>get("quantidadeMaxima"),
                                        root.<Integer>get("quantidadeUsada"))));

                predicates.add(Boolean.TRUE.equals(vigente)
                        ? estaVigente
                        : cb.not(estaVigente));
            }

            if (criadoDe != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("criadoEm"), criadoDe));
            }

            if (criadoAte != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("criadoEm"), criadoAte));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return cupomRepository.findAll(filtro, pageable)
                .map(this::converterParaResponseDTO);
    }

    // ATUALIZAÇÃO

    // ATUALIZAR CUPOM
    public CupomResponseDTO atualizar(Long id, CupomRequestDTO dto) {

        Cupom cupom = buscarPorId(id, "Cupom");

        CupomValidator.validarAtualizacao(dto, cupom, Instant.now(clock));

        String codigo = normalizarCodigo(dto.getCodigo());

        if (cupomRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new InformacaoJaCadastradaException(
                    "Este código de cupom já está cadastrado");
        }

        cupom.setCodigo(codigo);
        aplicarDados(cupom, dto);

        cupomRepository.save(cupom);

        return converterParaResponseDTO(cupom);
    }

    // ATIVAR CUPOM
    public CupomResponseDTO ativar(Long id) {

        Cupom cupom = buscarPorId(id, "Cupom");

        if (cupom.isAtivo()) {
            throw new IllegalArgumentException("Este cupom já está ativo");
        }

        cupom.setAtivo(true);
        cupomRepository.save(cupom);

        return converterParaResponseDTO(cupom);
    }

    // DESATIVAR CUPOM
    public CupomResponseDTO desativar(Long id) {

        Cupom cupom = buscarPorId(id, "Cupom");

        if (!cupom.isAtivo()) {
            throw new IllegalArgumentException("Este cupom já está desativado");
        }

        cupom.setAtivo(false);
        cupomRepository.save(cupom);

        return converterParaResponseDTO(cupom);
    }

    // EXCLUSÃO

    // EXCLUIR CUPOM AINDA NÃO UTILIZADO
    public void excluir(Long id) {

        Cupom cupom = buscarPorId(id, "Cupom");

        if (cupom.getQuantidadeUsada() > 0 || pedidoRepository.existsByCupomId(id)) {
            throw new IllegalArgumentException(
                    "Este cupom já foi utilizado e não pode ser excluído; desative-o");
        }

        cupomRepository.delete(cupom);
    }

    // MÉTODOS AUXILIARES

    // APLICAR DADOS DO DTO NA ENTIDADE
    private void aplicarDados(Cupom cupom, CupomRequestDTO dto) {

        cupom.setDescricao(normalizarOpcional(dto.getDescricao()));
        cupom.setTipoDesconto(dto.getTipoDesconto());
        cupom.setValor(dto.getValor());
        cupom.setInicioEm(dto.getInicioEm());
        cupom.setFimEm(dto.getFimEm());
        cupom.setQuantidadeMaxima(dto.getQuantidadeMaxima());
    }

    // NORMALIZAR CÓDIGO
    private String normalizarCodigo(String codigo) {

        Validator.validarString(codigo, "Código do cupom");

        String normalizado = codigo.trim().toUpperCase(Locale.ROOT);

        if (normalizado.length() > 40) {
            throw new IllegalArgumentException(
                    "O código do cupom deve ter no máximo 40 caracteres");
        }

        return normalizado;
    }

    // NORMALIZAR CAMPO OPCIONAL
    private String normalizarOpcional(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }

    // CONVERTER PARA RESPONSE DTO
    private CupomResponseDTO converterParaResponseDTO(Cupom cupom) {

        Instant agora = Instant.now(clock);

        return new CupomResponseDTO(
                cupom.getId(),
                cupom.getCodigo(),
                cupom.getDescricao(),
                cupom.getTipoDesconto(),
                cupom.getValor(),
                cupom.getInicioEm(),
                cupom.getFimEm(),
                cupom.getQuantidadeMaxima(),
                cupom.getQuantidadeUsada(),
                CupomValidator.usosRestantes(cupom),
                cupom.isAtivo(),
                CupomValidator.vigente(cupom, agora),
                cupom.getCriadoEm(),
                cupom.getAtualizadoEm());
    }
}
