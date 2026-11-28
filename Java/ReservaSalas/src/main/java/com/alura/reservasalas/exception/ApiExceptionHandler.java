package com.alura.reservasalas.exception;

import com.alura.reservasalas.dto.ApiErro;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.MissingRequestValueException;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public Mono<ResponseEntity<ApiErro>> tratarNaoEncontrado(RecursoNaoEncontradoException exception) {
        return Mono.just(resposta(HttpStatus.NOT_FOUND, exception.getMessage(), null));
    }

    @ExceptionHandler({ConflitoDominioException.class, DataIntegrityViolationException.class})
    public Mono<ResponseEntity<ApiErro>> tratarConflito(RuntimeException exception) {
        String mensagem = exception instanceof ConflitoDominioException
                ? exception.getMessage()
                : "A operação viola uma restrição de integridade.";
        return Mono.just(resposta(HttpStatus.CONFLICT, mensagem, null));
    }

    @ExceptionHandler(ValidacaoDominioException.class)
    public Mono<ResponseEntity<ApiErro>> tratarValidacaoDominio(ValidacaoDominioException exception) {
        return Mono.just(resposta(HttpStatus.BAD_REQUEST, exception.getMessage(), null));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ApiErro>> tratarValidacaoRequisicao(WebExchangeBindException exception) {
        var campo = exception.getBindingResult().getFieldError();
        return Mono.just(resposta(
                HttpStatus.BAD_REQUEST,
                campo == null ? "A requisição contém campos inválidos." : campo.getDefaultMessage(),
                campo == null ? null : campo.getField()));
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            ServerWebInputException.class,
            MissingRequestValueException.class,
            IllegalArgumentException.class
    })
    public Mono<ResponseEntity<ApiErro>> tratarRequisicaoInvalida(Exception exception) {
        return Mono.just(resposta(HttpStatus.BAD_REQUEST, "A requisição contém valores inválidos.", null));
    }

    private static ResponseEntity<ApiErro> resposta(HttpStatus status, String mensagem, String campo) {
        return ResponseEntity.status(status)
                .body(new ApiErro(Instant.now(), status.value(), status.getReasonPhrase(), mensagem, campo));
    }
}
