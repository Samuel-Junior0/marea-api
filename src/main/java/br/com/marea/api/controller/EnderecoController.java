package br.com.marea.api.controller;

import br.com.marea.api.dto.enderecoDTOS.EnderecoDetalhadoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoRequestDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoUpdateDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.EnderecoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios/{usuarioId}/enderecos")
@Tag(name = "Endereços", description = "Endereços vinculados a um usuário.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#usuarioId)")
public class EnderecoController {

    private final EnderecoService enderecoService;

    public EnderecoController(EnderecoService enderecoService) {
        this.enderecoService = enderecoService;
    }

    // CADASTRO

    @PostMapping
    @Operation(
            summary = "Cadastrar endereço",
            description = "Cadastra um endereço para o usuário informado.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Endereço cadastrado",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos ou usuário inativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<EnderecoResponseDTO> cadastrar(
            @PathVariable Long usuarioId,
            @Valid @RequestBody EnderecoRequestDTO dto) {

        EnderecoResponseDTO criado = enderecoService.cadastrar(usuarioId, dto);

        return ResponseEntity
                .created(ControllerSupport.locationAtual(criado.getId()))
                .body(criado);
    }

    // BUSCAS

    @GetMapping
    @Operation(
            summary = "Listar endereços do usuário",
            description = """
                    Lista os endereços do usuário com filtros opcionais e combináveis.

                    Filtros disponíveis: ativo, cep, cidade, uf e período
                    (criadoDe/criadoAte ou atualizadoDe/atualizadoAte).
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereços encontrados",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = EnderecoDetalhadoResponseDTO.class)))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido ou período incompleto",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public List<EnderecoDetalhadoResponseDTO> listar(
            @PathVariable Long usuarioId,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) String cep,
            @RequestParam(required = false) String cidade,
            @RequestParam(required = false) String uf,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoDe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoAte,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant atualizadoDe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant atualizadoAte) {

        String cepFiltro = ControllerSupport.textoOpcional(cep, "CEP");
        String cidadeFiltro = ControllerSupport.textoOpcional(cidade, "Cidade");
        String ufFiltro = ControllerSupport.textoOpcional(uf, "UF");

        if (cepFiltro != null && !cepFiltro.matches("\\d{8}")) {
            throw new IllegalArgumentException("O CEP deve conter exatamente 8 números");
        }
        if (ufFiltro != null && !ufFiltro.matches("[a-zA-Z]{2}")) {
            throw new IllegalArgumentException("A UF deve conter exatamente 2 letras");
        }

        boolean porCriacao = ControllerSupport.periodoInformado(criadoDe, criadoAte);
        boolean porAtualizacao = ControllerSupport.periodoInformado(atualizadoDe, atualizadoAte);

        ControllerSupport.validarPeriodoUnico(porCriacao, porAtualizacao);

        if (porCriacao) {
            ControllerSupport.validarPeriodo(criadoDe, criadoAte);
        }
        if (porAtualizacao) {
            ControllerSupport.validarPeriodo(atualizadoDe, atualizadoAte);
        }

        // A lista já vem restrita ao usuário informado. Os filtros são aplicados
        // sobre esse conjunto para nunca expor endereços de outros usuários.
        return enderecoService.listarTodosDetalhados(usuarioId).stream()
                .filter(endereco -> ativo == null || endereco.isAtivo() == ativo)
                .filter(endereco -> cepFiltro == null
                        || cepFiltro.equals(endereco.getCep()))
                .filter(endereco -> cidadeFiltro == null
                        || cidadeFiltro.equalsIgnoreCase(endereco.getCidade()))
                .filter(endereco -> ufFiltro == null
                        || ufFiltro.equalsIgnoreCase(endereco.getUf()))
                .filter(endereco -> !porCriacao
                        || ControllerSupport.dentroDoPeriodo(
                                endereco.getCriadoEm(), criadoDe, criadoAte))
                .filter(endereco -> !porAtualizacao
                        || ControllerSupport.dentroDoPeriodo(
                                endereco.getAtualizadoEm(), atualizadoDe, atualizadoAte))
                .toList();
    }

    @GetMapping("/{enderecoId}")
    @Operation(summary = "Buscar endereço por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço encontrado",
                    content = @Content(schema = @Schema(
                            implementation = EnderecoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Endereço não pertence ao usuário informado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoDetalhadoResponseDTO buscar(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId) {

        return enderecoService.buscarDetalhadoPorId(usuarioId, enderecoId);
    }

    @GetMapping("/principal")
    @Operation(
            summary = "Buscar endereço principal",
            description = "Retorna o endereço principal do usuário.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço principal encontrado",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço principal não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoResponseDTO buscarPrincipal(@PathVariable Long usuarioId) {
        return enderecoService.buscarPrincipalPorUsuario(usuarioId);
    }

    // ATUALIZAÇÃO

    @PutMapping("/{enderecoId}")
    @Operation(
            summary = "Atualizar endereço",
            description = "Atualiza os dados de um endereço do usuário.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço atualizado",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos, endereço inativo ou vinculado a pedidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoResponseDTO atualizar(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId,
            @Valid @RequestBody EnderecoUpdateDTO dto) {

        return enderecoService.atualizar(usuarioId, enderecoId, dto);
    }

    @PatchMapping("/{enderecoId}/principal")
    @Operation(
            summary = "Definir endereço principal",
            description = "Define o endereço como principal e desmarca o anterior.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço definido como principal",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Endereço inativo ou já é o principal",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoResponseDTO definirPrincipal(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId) {

        return enderecoService.definirPrincipal(usuarioId, enderecoId);
    }

    @PatchMapping("/{enderecoId}/ativar")
    @Operation(summary = "Ativar endereço")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço ativado",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Endereço já está ativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoResponseDTO ativar(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId) {

        return enderecoService.ativar(usuarioId, enderecoId);
    }

    @PatchMapping("/{enderecoId}/desativar")
    @Operation(summary = "Desativar endereço")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Endereço desativado",
                    content = @Content(schema = @Schema(implementation = EnderecoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Endereço já está desativado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public EnderecoResponseDTO desativar(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId) {

        return enderecoService.desativar(usuarioId, enderecoId);
    }

    // EXCLUSÃO

    @DeleteMapping("/{enderecoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Excluir endereço",
            description = "Exclui definitivamente um endereço sem pedidos vinculados.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Endereço excluído"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Endereço vinculado a pedidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Endereço não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void excluir(
            @PathVariable Long usuarioId,
            @PathVariable Long enderecoId) {

        enderecoService.excluir(usuarioId, enderecoId);
    }
}
