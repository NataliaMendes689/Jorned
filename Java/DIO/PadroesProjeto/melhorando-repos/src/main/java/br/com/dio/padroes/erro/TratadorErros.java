package br.com.dio.padroes.erro;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Converte as regras de negócio violadas em Problem Details (RFC 9457). */
@RestControllerAdvice
public class TratadorErros {

    @ExceptionHandler(RegraVioladaException.class)
    public ProblemDetail regraViolada(RegraVioladaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(e.status(), e.getMessage());
        problema.setTitle(e.status().getReasonPhrase());
        return problema;
    }
}
