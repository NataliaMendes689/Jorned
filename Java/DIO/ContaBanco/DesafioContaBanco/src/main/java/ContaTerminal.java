import java.util.Locale;
import java.util.Scanner;

/**
 * Desafio de sintaxe da DIO: lê os dados de uma conta bancária pelo terminal
 * e exibe a mensagem de boas-vindas montada com {@link String#concat(String)}.
 */
public class ContaTerminal {

    public static void main(String[] args) {
        // Locale.US faz o Scanner aceitar o saldo com ponto decimal, como no enunciado (237.48).
        Scanner scanner = new Scanner(System.in).useLocale(Locale.US);

        System.out.println("Por favor, digite o número da Conta !");
        int numero = scanner.nextInt();
        scanner.nextLine(); // descarta o ENTER que o nextInt deixa no buffer

        System.out.println("Por favor, digite o número da Agência !");
        String agencia = scanner.nextLine();

        System.out.println("Por favor, digite o seu Nome !");
        String nomeCliente = scanner.nextLine();

        System.out.println("Por favor, digite o seu Saldo !");
        double saldo = scanner.nextDouble();

        String mensagem = "Olá "
                .concat(nomeCliente)
                .concat(", obrigado por criar uma conta em nosso banco, sua agência é ")
                .concat(agencia)
                .concat(", conta ")
                .concat(String.valueOf(numero))
                .concat(" e seu saldo ")
                .concat(String.valueOf(saldo))
                .concat(" já está disponível para saque.");

        System.out.println(mensagem);
        scanner.close();
    }
}
