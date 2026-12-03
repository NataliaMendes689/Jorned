package br.com.dio.iphone.musica;

import java.util.Optional;

/** Papel de reprodutor musical: escolhe uma faixa da biblioteca, toca, pausa e avança. */
public interface ReprodutorMusical {

    void selecionarMusica(String titulo);

    void tocar();

    void pausar();

    void proximaMusica();

    EstadoReproducao estadoReproducao();

    Optional<Musica> musicaAtual();
}
