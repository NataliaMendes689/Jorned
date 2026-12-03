/** Lançada quando o segundo parâmetro não é maior que o primeiro. */
public class ParametrosInvalidosException extends Exception {

    public ParametrosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
