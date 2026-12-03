package br.com.dio.iphone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.dio.iphone.musica.EstadoReproducao;
import br.com.dio.iphone.musica.ReprodutorMusical;
import br.com.dio.iphone.navegador.NavegadorInternet;
import br.com.dio.iphone.telefone.AparelhoTelefonico;
import br.com.dio.iphone.telefone.EstadoLinha;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

class IphoneTest {

    private final Iphone iphone = new Iphone(PapeisTest.BIBLIOTECA);

    @Test
    void umAparelhoCumpreOsTresPapeis() {
        ReprodutorMusical musica = iphone;
        AparelhoTelefonico telefone = iphone;
        NavegadorInternet navegador = iphone;

        musica.selecionarMusica("Bossa no Mar");
        musica.tocar();
        musica.proximaMusica();
        assertEquals("Noite em Sorocaba", musica.musicaAtual().orElseThrow().titulo());
        musica.pausar();

        telefone.ligar("11999990000");
        assertEquals("11999990000", telefone.outraPonta().orElseThrow().digitos());
        telefone.atender();
        telefone.encerrar();

        navegador.exibirPagina("https://www.dio.me");
        navegador.atualizarPagina();
        navegador.adicionarNovaAba();
        navegador.exibirPagina("https://github.com");
        navegador.voltar();
        navegador.trocarParaAba(0);
        assertEquals(0, navegador.abaAtual());
        assertEquals(1, navegador.atualizacoes());
        assertEquals(List.of(URI.create("https://www.dio.me"), URI.create("about:blank")), navegador.paginasAbertas());
    }

    @Test
    void chamadaPausaAMusicaEARetomaNoFim() {
        iphone.selecionarMusica("Bossa no Mar");
        iphone.tocar();
        iphone.receberChamada("11 99999-0000");
        assertEquals(EstadoReproducao.PAUSADO, iphone.estadoReproducao());
        assertThrows(OperacaoInvalidaException.class, iphone::tocar);
        iphone.atender();
        assertEquals(EstadoLinha.EM_CHAMADA, iphone.estadoLinha());
        iphone.encerrar();
        assertEquals(EstadoReproducao.TOCANDO, iphone.estadoReproducao());
    }

    @Test
    void correioDeVozTambemRetomaAMusica() {
        iphone.selecionarMusica("Bossa no Mar");
        iphone.tocar();
        iphone.receberChamada("1133334444");
        iphone.iniciarCorreioVoz();
        assertEquals(EstadoReproducao.TOCANDO, iphone.estadoReproducao());
        assertEquals(1, iphone.correioDeVoz().size());
    }

    @Test
    void musicaPausadaContinuaPausadaDepoisDaChamada() {
        iphone.selecionarMusica("Bossa no Mar");
        iphone.ligar("11999990000");
        iphone.encerrar();
        assertEquals(EstadoReproducao.PAUSADO, iphone.estadoReproducao());
        assertTrue(iphone.outraPonta().isEmpty());
    }
}
