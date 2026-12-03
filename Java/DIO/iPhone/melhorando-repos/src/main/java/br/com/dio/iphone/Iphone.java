package br.com.dio.iphone;

import br.com.dio.iphone.musica.EstadoReproducao;
import br.com.dio.iphone.musica.Musica;
import br.com.dio.iphone.musica.Reprodutor;
import br.com.dio.iphone.musica.ReprodutorMusical;
import br.com.dio.iphone.navegador.Navegador;
import br.com.dio.iphone.navegador.NavegadorInternet;
import br.com.dio.iphone.telefone.AparelhoTelefonico;
import br.com.dio.iphone.telefone.EstadoLinha;
import br.com.dio.iphone.telefone.NumeroTelefone;
import br.com.dio.iphone.telefone.Telefone;
import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * O aparelho cumpre os três papéis delegando a um componente de cada (composição), e
 * coordena o que nenhum componente sabe sozinho: a música pausa quando uma chamada começa
 * e volta a tocar quando ela termina.
 */
public final class Iphone implements ReprodutorMusical, AparelhoTelefonico, NavegadorInternet {

    private final Reprodutor reprodutor;
    private final Telefone telefone = new Telefone();
    private final Navegador navegador = new Navegador();
    private boolean retomarMusica;

    public Iphone(List<Musica> biblioteca) {
        this.reprodutor = new Reprodutor(biblioteca);
    }

    @Override
    public void selecionarMusica(String titulo) {
        reprodutor.selecionarMusica(titulo);
    }

    @Override
    public void tocar() {
        if (telefone.estadoLinha() != EstadoLinha.LIVRE) {
            throw new OperacaoInvalidaException("A música não toca durante uma chamada");
        }
        reprodutor.tocar();
    }

    @Override
    public void pausar() {
        reprodutor.pausar();
    }

    @Override
    public void proximaMusica() {
        reprodutor.proximaMusica();
    }

    @Override
    public EstadoReproducao estadoReproducao() {
        return reprodutor.estadoReproducao();
    }

    @Override
    public Optional<Musica> musicaAtual() {
        return reprodutor.musicaAtual();
    }

    @Override
    public void ligar(String numero) {
        telefone.ligar(numero);
        silenciarMusica();
    }

    @Override
    public void receberChamada(String numero) {
        telefone.receberChamada(numero);
        silenciarMusica();
    }

    @Override
    public void atender() {
        telefone.atender();
    }

    @Override
    public void encerrar() {
        telefone.encerrar();
        retomarMusica();
    }

    @Override
    public void iniciarCorreioVoz() {
        telefone.iniciarCorreioVoz();
        retomarMusica();
    }

    @Override
    public EstadoLinha estadoLinha() {
        return telefone.estadoLinha();
    }

    @Override
    public Optional<NumeroTelefone> outraPonta() {
        return telefone.outraPonta();
    }

    @Override
    public List<NumeroTelefone> correioDeVoz() {
        return telefone.correioDeVoz();
    }

    @Override
    public void exibirPagina(String url) {
        navegador.exibirPagina(url);
    }

    @Override
    public void adicionarNovaAba() {
        navegador.adicionarNovaAba();
    }

    @Override
    public void atualizarPagina() {
        navegador.atualizarPagina();
    }

    @Override
    public void voltar() {
        navegador.voltar();
    }

    @Override
    public void trocarParaAba(int indice) {
        navegador.trocarParaAba(indice);
    }

    @Override
    public int abaAtual() {
        return navegador.abaAtual();
    }

    @Override
    public List<URI> paginasAbertas() {
        return navegador.paginasAbertas();
    }

    @Override
    public int atualizacoes() {
        return navegador.atualizacoes();
    }

    private void silenciarMusica() {
        retomarMusica = reprodutor.estadoReproducao() == EstadoReproducao.TOCANDO;
        if (retomarMusica) {
            reprodutor.pausar();
        }
    }

    private void retomarMusica() {
        if (retomarMusica) {
            reprodutor.tocar();
            retomarMusica = false;
        }
    }
}
