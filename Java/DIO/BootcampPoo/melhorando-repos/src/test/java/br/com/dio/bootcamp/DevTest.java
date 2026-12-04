package br.com.dio.bootcamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.dio.bootcamp.DesafioDeProjeto.Dificuldade;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DevTest {

    private static final LocalDate ABERTURA = LocalDate.of(2030, 3, 1);
    private static final LocalDate INICIO = LocalDate.of(2030, 3, 4);

    private RelogioManual relogio;
    private Curso java;
    private Curso streams;
    private Mentoria mentoria;
    private DesafioDeProjeto desafio;
    private Bootcamp bootcamp;
    private Dev bianca;

    @BeforeEach
    void preparar() {
        relogio = new RelogioManual(ABERTURA, ZoneOffset.UTC);
        java = new Curso("Fundamentos de Java", "Sintaxe", 8);
        streams = new Curso("Coleções e Streams", "Pipelines", 4);
        mentoria = new Mentoria("Carreira", "Ao vivo", INICIO.plusDays(6));
        desafio = new DesafioDeProjeto("API de biblioteca", "CRUD", Dificuldade.INTERMEDIARIO);
        bootcamp = Bootcamp.builder("Bootcamp Java")
                .descricao("Trilha de back-end")
                .relogio(relogio)
                .inicio(INICIO)
                .conteudo(java)
                .conteudo(streams)
                .conteudo(mentoria)
                .conteudo(desafio)
                .build();
        bianca = new Dev("Bianca.Rocha", " Bianca Rocha ");
    }

    @Test
    void normalizaUsuarioENome() {
        assertEquals("bianca.rocha", bianca.usuario());
        assertEquals("Bianca Rocha", bianca.nome());
        assertEquals("Bianca Rocha (@bianca.rocha)", bianca.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "_bianca", "bianca rocha", "bianca@dev", "a234567890123456789012345678901"})
    void recusaUsuarioInvalido(String usuario) {
        assertThrows(IllegalArgumentException.class, () -> new Dev(usuario, "Nome"));
    }

    @Test
    void recusaCamposObrigatorios() {
        assertThrows(IllegalArgumentException.class, () -> new Dev(null, "Nome"));
        assertThrows(IllegalArgumentException.class, () -> new Dev("usuario", ""));
        assertEquals("Bootcamp é obrigatório",
                assertThrows(IllegalArgumentException.class, () -> bianca.inscrever(null)).getMessage());
        assertEquals("Bootcamp é obrigatório",
                assertThrows(IllegalArgumentException.class, () -> bianca.progredir(null)).getMessage());
        assertTrue(bianca.matriculas().isEmpty());
    }

    @Test
    void igualdadeEstavelPeloUsuarioMesmoDepoisDeProgredir() {
        Set<Dev> devs = new HashSet<>(Set.of(bianca));
        int hashAntes = bianca.hashCode();
        bianca.inscrever(bootcamp);
        relogio.avancarDias(3);
        bianca.progredir(bootcamp);

        assertEquals(hashAntes, bianca.hashCode());
        assertTrue(devs.contains(bianca));
        assertEquals(bianca, bianca);
        assertEquals(bianca, new Dev("BIANCA.ROCHA", "Outro nome"));
        assertNotEquals(bianca, new Dev("bianca.lima", "Bianca Rocha"));
        assertNotEquals(bianca, "bianca.rocha");
    }

    @Test
    void progrideEmOrdemComPercentualEXp() {
        Matricula matricula = bianca.inscrever(bootcamp);
        assertEquals(Optional.of(java), matricula.proximo());
        assertEquals(List.of(java, streams, mentoria, desafio), matricula.pendentes());
        assertEquals(0, matricula.percentual());
        relogio.avancarDias(3);

        assertSame(java, bianca.progredir(bootcamp));
        assertSame(streams, bianca.progredir(bootcamp));

        assertEquals(List.of(java, streams), matricula.concluidos());
        assertEquals(List.of(mentoria, desafio), matricula.pendentes());
        assertEquals(50, matricula.percentual());
        assertEquals(120, matricula.xp());
        assertEquals(12, matricula.horas());
        assertEquals(120, bianca.xpTotal());
        assertEquals(List.of(new Conclusao(java, INICIO), new Conclusao(streams, INICIO)), matricula.conclusoes());
        assertFalse(matricula.concluida());
    }

    @Test
    void recusaProgressoAntesDoInicioEDepoisDoFim() {
        bianca.inscrever(bootcamp);
        assertEquals("O Bootcamp Java só começa em 04/03/2030",
                assertThrows(ProgressoRecusadoException.class, () -> bianca.progredir(bootcamp)).getMessage());
        relogio.avancarDias(3 + 45 + 1);
        assertEquals("O Bootcamp Java foi encerrado em 18/04/2030",
                assertThrows(ProgressoRecusadoException.class, () -> bianca.progredir(bootcamp)).getMessage());
        assertTrue(bianca.matriculaEm(bootcamp).orElseThrow().conclusoes().isEmpty());
    }

    @Test
    void mentoriaSoPodeSerConcluidaAPartirDaSuaData() {
        bianca.inscrever(bootcamp);
        relogio.avancarDias(3);
        bianca.progredir(bootcamp);
        bianca.progredir(bootcamp);
        assertEquals("'Carreira' ainda não está disponível em 04/03/2030",
                assertThrows(ProgressoRecusadoException.class, () -> bianca.progredir(bootcamp)).getMessage());
        relogio.avancarDias(6);
        assertSame(mentoria, bianca.progredir(bootcamp));
    }

    @Test
    void recusaProgressoSemInscricaoOuSemPendencias() {
        assertEquals("Bianca Rocha não está inscrito(a) no Bootcamp Java",
                assertThrows(ProgressoRecusadoException.class, () -> bianca.progredir(bootcamp)).getMessage());
        bianca.inscrever(bootcamp);
        relogio.avancarDias(10);
        for (int i = 0; i < 4; i++) {
            bianca.progredir(bootcamp);
        }
        assertEquals("Bianca Rocha já concluiu todos os conteúdos do Bootcamp Java",
                assertThrows(ProgressoRecusadoException.class, () -> bianca.progredir(bootcamp)).getMessage());
    }

    @Test
    void emiteCertificadoSoAoConcluirTudo() {
        Matricula matricula = bianca.inscrever(bootcamp);
        relogio.avancarDias(3);
        bianca.progredir(bootcamp);
        assertEquals("Bianca Rocha concluiu 25% do Bootcamp Java; o certificado exige 100%",
                assertThrows(CertificadoIndisponivelException.class, matricula::certificado).getMessage());
        relogio.avancarDias(7);
        bianca.progredir(bootcamp);
        bianca.progredir(bootcamp);
        bianca.progredir(bootcamp);

        Certificado certificado = matricula.certificado();

        assertTrue(matricula.concluida());
        assertEquals(100, matricula.percentual());
        assertTrue(certificado.codigo().matches("CERT-[0-9A-F]{8}"));
        assertEquals(certificado, matricula.certificado());
        assertEquals(new Certificado(certificado.codigo(), "Bianca Rocha", "Bootcamp Java", 22, 250,
                INICIO.plusDays(7)), certificado);
        assertEquals("""
                Certificado %s
                Certificamos que Bianca Rocha concluiu o Bootcamp Java em 11/03/2030,
                com carga horária de 22h e 250 XP.""".formatted(certificado.codigo()), certificado.texto());
    }

    @Test
    void somaXpDeVariosBootcampsEMantemMatriculasImutaveis() {
        Bootcamp outro = Bootcamp.builder("Bootcamp Front-end")
                .descricao("Interfaces")
                .relogio(relogio)
                .inicio(ABERTURA)
                .conteudo(new Curso("HTML", "Marcação", 3))
                .build();
        bianca.inscrever(bootcamp);
        bianca.inscrever(outro);
        bianca.progredir(outro);
        relogio.avancarDias(3);
        bianca.progredir(bootcamp);

        assertEquals(80 + 30, bianca.xpTotal());
        assertEquals(2, bianca.matriculas().size());
        assertSame(outro, bianca.matriculaEm(outro).orElseThrow().bootcamp());
        assertThrows(UnsupportedOperationException.class, () -> bianca.matriculas().clear());
        Matricula matricula = bianca.matriculaEm(bootcamp).orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> matricula.conclusoes().clear());
        assertThrows(UnsupportedOperationException.class, () -> matricula.pendentes().clear());
    }
}
