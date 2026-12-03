package br.com.dio.iphone.musica;

import br.com.dio.iphone.OperacaoInvalidaException;
import java.util.List;
import java.util.Optional;

/** Reprodutor sobre uma biblioteca fixa; a faixa atual é um índice dentro dela. */
public final class Reprodutor implements ReprodutorMusical {

    private final List<Musica> biblioteca;
    private int atual = -1;
    private EstadoReproducao estado = EstadoReproducao.PARADO;

    public Reprodutor(List<Musica> biblioteca) {
        this.biblioteca = List.copyOf(biblioteca);
    }

    @Override
    public void selecionarMusica(String titulo) {
        for (int i = 0; i < biblioteca.size(); i++) {
            if (biblioteca.get(i).titulo().equalsIgnoreCase(titulo.strip())) {
                atual = i;
                estado = EstadoReproducao.PAUSADO;
                return;
            }
        }
        throw new OperacaoInvalidaException("Música não encontrada na biblioteca: " + titulo);
    }

    @Override
    public void tocar() {
        if (atual < 0) {
            throw new OperacaoInvalidaException("Selecione uma música antes de tocar");
        }
        estado = EstadoReproducao.TOCANDO;
    }

    @Override
    public void pausar() {
        if (estado != EstadoReproducao.TOCANDO) {
            throw new OperacaoInvalidaException("Não há música tocando para pausar");
        }
        estado = EstadoReproducao.PAUSADO;
    }

    @Override
    public void proximaMusica() {
        if (atual < 0) {
            throw new OperacaoInvalidaException("Selecione uma música antes de avançar");
        }
        atual = (atual + 1) % biblioteca.size();
    }

    @Override
    public EstadoReproducao estadoReproducao() {
        return estado;
    }

    @Override
    public Optional<Musica> musicaAtual() {
        return atual < 0 ? Optional.empty() : Optional.of(biblioteca.get(atual));
    }
}
