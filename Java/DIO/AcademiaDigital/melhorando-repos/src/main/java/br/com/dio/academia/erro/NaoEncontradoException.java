package br.com.dio.academia.erro;

/** Recurso inexistente; vira 404. */
public class NaoEncontradoException extends RuntimeException {
    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
