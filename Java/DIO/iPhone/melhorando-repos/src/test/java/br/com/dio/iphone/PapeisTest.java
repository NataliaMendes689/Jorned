package br.com.dio.iphone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.dio.iphone.musica.EstadoReproducao;
import br.com.dio.iphone.musica.Musica;
import br.com.dio.iphone.musica.Reprodutor;
import br.com.dio.iphone.navegador.Navegador;
import br.com.dio.iphone.telefone.EstadoLinha;
import br.com.dio.iphone.telefone.NumeroTelefone;
import br.com.dio.iphone.telefone.Telefone;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PapeisTest {

    static final List<Musica> BIBLIOTECA = List.of(
            new Musica("Bossa no Mar", "Trio Maré", Duration.ofSeconds(214)),
            new Musica("Noite em Sorocaba", "Banda Vinil", Duration.ofSeconds(187)));

    @Test
    void reprodutorSelecionaTocaPausaEAvancaEmCiclo() {
        var r = new Reprodutor(BIBLIOTECA);
        assertTrue(r.musicaAtual().isEmpty());
        assertThrows(OperacaoInvalidaException.class, r::tocar);
        assertThrows(OperacaoInvalidaException.class, r::proximaMusica);
        assertThrows(OperacaoInvalidaException.class, () -> r.selecionarMusica("Inexistente"));

        r.selecionarMusica("  noite em sorocaba ");
        assertEquals(EstadoReproducao.PAUSADO, r.estadoReproducao());
        assertThrows(OperacaoInvalidaException.class, r::pausar);
        r.tocar();
        r.pausar();
        r.proximaMusica();
        assertEquals("Bossa no Mar", r.musicaAtual().orElseThrow().titulo());
    }

    @Test
    void musicaValidaOsPropriosCampos() {
        var duracao = Duration.ofSeconds(1);
        assertThrows(OperacaoInvalidaException.class, () -> new Musica(" ", "A", duracao));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica(null, "A", duracao));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica("T", "", duracao));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica("T", null, duracao));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica("T", "A", Duration.ZERO));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica("T", "A", Duration.ofSeconds(-1)));
        assertThrows(OperacaoInvalidaException.class, () -> new Musica("T", "A", null));
    }

    @Test
    void telefoneSegueAMaquinaDeEstados() {
        var t = new Telefone();
        assertThrows(OperacaoInvalidaException.class, t::atender);
        assertThrows(OperacaoInvalidaException.class, t::encerrar);
        assertThrows(OperacaoInvalidaException.class, t::iniciarCorreioVoz);

        t.ligar("+55 (11) 99999-0000");
        assertEquals(EstadoLinha.CHAMANDO, t.estadoLinha());
        assertEquals("5511999990000", t.outraPonta().orElseThrow().digitos());
        assertThrows(OperacaoInvalidaException.class, () -> t.ligar("11999990000"));
        assertThrows(OperacaoInvalidaException.class, () -> t.receberChamada("11999990000"));
        t.atender();
        assertEquals(EstadoLinha.EM_CHAMADA, t.estadoLinha());
        t.encerrar();
        assertTrue(t.outraPonta().isEmpty());

        t.receberChamada("1133334444");
        t.iniciarCorreioVoz();
        assertEquals(List.of(new NumeroTelefone("1133334444")), t.correioDeVoz());
        assertEquals(EstadoLinha.LIVRE, t.estadoLinha());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1234567", "12345678901234", "11 9999-abcd"})
    void numeroInvalidoEhRecusado(String numero) {
        assertThrows(OperacaoInvalidaException.class, () -> NumeroTelefone.de(numero));
    }

    @Test
    void numeroNuloEhRecusado() {
        assertThrows(OperacaoInvalidaException.class, () -> new NumeroTelefone(null));
    }

    @Test
    void navegadorTemAbasComHistoricoProprio() {
        var n = new Navegador();
        assertEquals(List.of(URI.create("about:blank")), n.paginasAbertas());
        assertThrows(OperacaoInvalidaException.class, n::atualizarPagina);
        assertThrows(OperacaoInvalidaException.class, n::voltar);

        n.exibirPagina("https://www.dio.me");
        n.exibirPagina(" HTTP://exemplo.com/a ");
        n.atualizarPagina();
        n.voltar();
        n.adicionarNovaAba();
        n.exibirPagina("https://github.com");
        assertEquals(1, n.abaAtual());
        assertEquals(List.of(URI.create("https://www.dio.me"), URI.create("https://github.com")), n.paginasAbertas());
        n.trocarParaAba(0);
        assertEquals(0, n.abaAtual());
        assertEquals(1, n.atualizacoes());
        assertThrows(OperacaoInvalidaException.class, () -> n.trocarParaAba(2));
        assertThrows(OperacaoInvalidaException.class, () -> n.trocarParaAba(-1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"dio.me", "ftp://dio.me", "https://", "http://exa mple.com", "mailto:a@b.com", "http:/sem-host"})
    void enderecoInvalidoEhRecusado(String url) {
        assertThrows(OperacaoInvalidaException.class, () -> new Navegador().exibirPagina(url));
    }
}
