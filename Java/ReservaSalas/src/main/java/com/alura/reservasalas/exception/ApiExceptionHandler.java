package com.alura.reservasalas.exception;

import com.alura.reservasalas.dto.ApiErro;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiErro tratarNaoEncontrado(RecursoNaoEncontradoException exception) {
        return erro(HttpStatus.NOT_FOUND, exception.getMessage(), null);
    }

    @ExceptionHandler({ConflitoDominioException.class, DataIntegrityViolationException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiErro tratarConflito(RuntimeException exception) {
        String mensagem = exception instanceof ConflitoDominioException
                ? exception.getMessage()
                : "A operação viola uma restrição de integridade.";
        return erro(HttpStatus.CONFLICT, mensagem, null);
    }

    @ExceptionHandler(ValidacaoDominioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErro tratarValidacaoDominio(ValidacaoDominioException exception) {
        return erro(HttpStatus.BAD_REQUEST, exception.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErro tratarValidacaoRequisicao(MethodArgumentNotValidException exception) {
        var campo = exception.getBindingResult().getFieldError();
        return erro(
                HttpStatus.BAD_REQUEST,
                campo == null ? "A requisição contém campos inválidos." : campo.getDefaultMessage(),
                campo == null ? null : campo.getField());
    }

    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErro tratarRequisicaoInvalida(Exception exception) {
        return erro(HttpStatus.BAD_REQUEST, "A requisição contém valores inválidos.", null);
    }

    private static ApiErro erro(HttpStatus status, String mensagem, String campo) {
        return new ApiErro(Instant.now(), status.value(), status.getReasonPhrase(), mensagem, campo);
    }
}
