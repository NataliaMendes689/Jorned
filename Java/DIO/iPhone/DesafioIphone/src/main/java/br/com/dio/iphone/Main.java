package br.com.dio.iphone;

/** Usa o mesmo aparelho pelos três papéis, cada um visto pela sua interface. */
public class Main {

    public static void main(String[] args) {
        Iphone iphone = new Iphone();

        ReprodutorMusical reprodutor = iphone;
        reprodutor.selecionarMusica("Bossa no Mar");
        reprodutor.tocar();
        reprodutor.pausar();

        AparelhoTelefonico telefone = iphone;
        telefone.ligar("11 99999-0000");
        telefone.atender();
        telefone.iniciarCorreioVoz();

        NavegadorInternet navegador = iphone;
        navegador.exibirPagina("https://www.dio.me");
        navegador.adicionarNovaAba();
        navegador.atualizarPagina();
    }
}
