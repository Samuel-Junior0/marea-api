package br.com.marea.api.exception.handler;

import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.exception.usuarioException.SenhaIncorretaException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.List;

/**
 * Traduz as exceções da aplicação em respostas HTTP padronizadas.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponseDTO> tratarRecursoNaoEncontrado(
            RecursoNaoEncontradoException excecao,
            HttpServletRequest requisicao) {

        return resposta(HttpStatus.NOT_FOUND, excecao.getMessage(), requisicao, null);
    }

    @ExceptionHandler(InformacaoJaCadastradaException.class)
    public ResponseEntity<ErroResponseDTO> tratarInformacaoJaCadastrada(
            InformacaoJaCadastradaException excecao,
            HttpServletRequest requisicao) {

        return resposta(HttpStatus.CONFLICT, excecao.getMessage(), requisicao, null);
    }

    @ExceptionHandler(SenhaIncorretaException.class)
    public ResponseEntity<ErroResponseDTO> tratarSenhaIncorreta(
            SenhaIncorretaException excecao,
            HttpServletRequest requisicao) {

        return resposta(HttpStatus.BAD_REQUEST, excecao.getMessage(), requisicao, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroResponseDTO> tratarArgumentoInvalido(
            IllegalArgumentException excecao,
            HttpServletRequest requisicao) {

        return resposta(HttpStatus.BAD_REQUEST, excecao.getMessage(), requisicao, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponseDTO> tratarValidacao(
            MethodArgumentNotValidException excecao,
            HttpServletRequest requisicao) {

        List<ErroResponseDTO.CampoErro> campos = excecao.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::converterCampo)
                .toList();

        return resposta(
                HttpStatus.BAD_REQUEST,
                "Um ou mais campos estão inválidos",
                requisicao,
                campos);
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<ErroResponseDTO> tratarRequisicaoInvalida(
            Exception excecao,
            HttpServletRequest requisicao) {

        return resposta(
                HttpStatus.BAD_REQUEST,
                "Requisição inválida: " + excecao.getMessage(),
                requisicao,
                null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponseDTO> tratarIntegridade(
            DataIntegrityViolationException excecao,
            HttpServletRequest requisicao) {

        return resposta(
                HttpStatus.CONFLICT,
                "Os dados informados violam uma restrição do banco de dados",
                requisicao,
                null);
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ErroResponseDTO> tratarRotaNaoEncontrada(
            Exception excecao,
            HttpServletRequest requisicao) {

        return resposta(
                HttpStatus.NOT_FOUND,
                "Recurso não encontrado",
                requisicao,
                null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponseDTO> tratarErroInesperado(
            Exception excecao,
            HttpServletRequest requisicao) {

        return resposta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno inesperado",
                requisicao,
                null);
    }

    private ErroResponseDTO.CampoErro converterCampo(FieldError erro) {
        return new ErroResponseDTO.CampoErro(erro.getField(), erro.getDefaultMessage());
    }

    private ResponseEntity<ErroResponseDTO> resposta(
            HttpStatus status,
            String mensagem,
            HttpServletRequest requisicao,
            List<ErroResponseDTO.CampoErro> campos) {

        ErroResponseDTO erro = new ErroResponseDTO(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                requisicao.getRequestURI(),
                campos);

        return ResponseEntity.status(status).body(erro);
    }
}
