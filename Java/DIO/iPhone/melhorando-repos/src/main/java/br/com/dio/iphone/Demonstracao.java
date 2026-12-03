package br.com.dio.iphone;

import br.com.dio.iphone.musica.Musica;
import java.time.Duration;
import java.util.List;

/** Roteiro do lançamento no console: música tocando, chamada chegando e navegação com abas. */
public final class Demonstracao {

    private Demonstracao() {
    }

    public static void main(String[] args) {
        var iphone = new Iphone(List.of(
                new Musica("Bossa no Mar", "Trio Maré", Duration.ofSeconds(214)),
                new Musica("Noite em Sorocaba", "Banda Vinil", Duration.ofSeconds(187))));

        iphone.selecionarMusica("bossa no mar");
        iphone.tocar();
        System.out.println("Tocando: " + iphone.musicaAtual().orElseThrow().titulo() + " → " + iphone.estadoReproducao());

        iphone.receberChamada("(11) 99999-0000");
        System.out.println("Chamada de " + iphone.outraPonta().orElseThrow().digitos() + " → música " + iphone.estadoReproducao());
        iphone.atender();
        iphone.encerrar();
        System.out.println("Chamada encerrada → música " + iphone.estadoReproducao());

        iphone.exibirPagina("https://www.dio.me");
        iphone.adicionarNovaAba();
        iphone.exibirPagina("https://github.com");
        System.out.println("Abas: " + iphone.paginasAbertas());
    }
}
